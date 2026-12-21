package com.rejowan.pdfreaderpro.presentation.screens.tools.mcqexam

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import timber.log.Timber

/**
 * Main-thread coordinator around Android's platform [SpeechRecognizer] supporting
 * continuous hands-free listening with TTS half-duplex gating and exponential backoff.
 */
class McqVoiceCoordinator(
    private val context: Context,
    private val onHypotheses: (hypotheses: List<String>, isPartial: Boolean) -> Unit,
    private val onStatusChanged: (status: VoiceListenStatus, partialText: String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null

    private var desiredEnabled = false
    private var isMuted = false
    private var isTtsSpeaking = false
    private var languageMode = VoiceLanguageMode.AUTO
    private var questionIsBengali = false

    private var isListeningActive = false
    private var consecutiveFailures = 0
    private var autoUseAlternateLocale = false
    private var isDestroyed = false
    private var lastEmittedStatus: VoiceListenStatus? = null
    private var lastEmittedPartial: String = ""
    private var suppressCurrentUtteranceResults = false
    private var lastMatchedAtMs = 0L

    val isRecognitionAvailable: Boolean = runCatching {
        SpeechRecognizer.isRecognitionAvailable(context)
    }.getOrDefault(false)

    private val restartRunnable = Runnable {
        if (!isDestroyed && canListenNow() && !isListeningActive) {
            startListeningInternal()
        }
    }

    /**
     * Called by the host screen whenever a partial hypothesis immediately matched a valid command.
     * Cancels the rest of the current utterance so it isn't double-dispatched on final onResults,
     * and quickly restarts listening for the next command.
     */
    fun notifyCommandMatched() {
        mainHandler.post {
            if (isDestroyed) return@post
            val now = System.currentTimeMillis()
            lastMatchedAtMs = now
            suppressCurrentUtteranceResults = true
            isListeningActive = false
            runCatching { speechRecognizer?.cancel() }
            if (canListenNow()) {
                emitStatus(VoiceListenStatus.LISTENING, "")
                scheduleRestart(delayMs = 190L)
            }
        }
    }

    private fun emitStatus(status: VoiceListenStatus, partialText: String) {
        if (lastEmittedStatus == status && lastEmittedPartial == partialText) return
        lastEmittedStatus = status
        lastEmittedPartial = partialText
        onStatusChanged(status, partialText)
    }

    fun updateSessionConfig(
        enabled: Boolean,
        muted: Boolean,
        ttsSpeaking: Boolean,
        langMode: VoiceLanguageMode,
        questionContainsBengali: Boolean
    ) {
        mainHandler.post {
            if (isDestroyed) return@post

            val prevCanListen = canListenNow()
            val langChanged = languageMode != langMode || questionIsBengali != questionContainsBengali

            desiredEnabled = enabled
            isMuted = muted
            isTtsSpeaking = ttsSpeaking
            languageMode = langMode
            if (questionIsBengali != questionContainsBengali) {
                autoUseAlternateLocale = false
            }
            questionIsBengali = questionContainsBengali

            val nowCanListen = canListenNow()

            if (!isRecognitionAvailable) {
                if (desiredEnabled) {
                    emitStatus(VoiceListenStatus.UNAVAILABLE, "")
                } else {
                    emitStatus(VoiceListenStatus.IDLE, "")
                }
                return@post
            }

            if (!nowCanListen) {
                mainHandler.removeCallbacks(restartRunnable)
                stopListeningInternal()
                val idleStatus = when {
                    !desiredEnabled -> VoiceListenStatus.IDLE
                    isTtsSpeaking -> VoiceListenStatus.PAUSED_FOR_TTS
                    isMuted -> VoiceListenStatus.MUTED
                    else -> VoiceListenStatus.IDLE
                }
                emitStatus(idleStatus, "")
            } else if (!prevCanListen || langChanged || !isListeningActive) {
                consecutiveFailures = 0
                if (langChanged && isListeningActive) {
                    stopListeningInternal()
                }
                emitStatus(VoiceListenStatus.LISTENING, "")
                scheduleRestart(delayMs = if (langChanged) 180L else 120L)
            }
        }
    }

    fun destroy() {
        mainHandler.post {
            isDestroyed = true
            mainHandler.removeCallbacks(restartRunnable)
            stopListeningInternal()
            runCatching { speechRecognizer?.destroy() }
            speechRecognizer = null
        }
    }

    private fun canListenNow(): Boolean {
        return desiredEnabled && !isMuted && !isTtsSpeaking && isRecognitionAvailable
    }

    private fun resolveActiveLocaleTag(): String {
        return when (languageMode) {
            VoiceLanguageMode.ENGLISH -> "en-US"
            VoiceLanguageMode.BENGALI -> "bn-BD"
            VoiceLanguageMode.AUTO -> {
                val primaryBn = questionIsBengali
                val useBn = if (autoUseAlternateLocale) !primaryBn else primaryBn
                if (useBn) "bn-BD" else "en-US"
            }
        }
    }

    private fun ensureRecognizer(): SpeechRecognizer? {
        if (!isRecognitionAvailable) return null
        if (speechRecognizer == null) {
            speechRecognizer = runCatching {
                SpeechRecognizer.createSpeechRecognizer(context).also { recognizer ->
                    recognizer.setRecognitionListener(listener)
                }
            }.onFailure { err ->
                Timber.e(err, "Failed to create SpeechRecognizer")
            }.getOrNull()
        }
        return speechRecognizer
    }

    private fun startListeningInternal() {
        if (!canListenNow() || isDestroyed) return
        val recognizer = ensureRecognizer() ?: run {
            emitStatus(VoiceListenStatus.UNAVAILABLE, "")
            return
        }

        val localeTag = resolveActiveLocaleTag()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 8)
            // Snappy end-of-speech thresholds tuned for short option/command utterances
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 220L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 380L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 560L)
        }

        runCatching {
            suppressCurrentUtteranceResults = false
            isListeningActive = true
            // Keep UI status calmly LISTENING without wiping or flipping layout during silent cycles.
            emitStatus(VoiceListenStatus.LISTENING, "")
            recognizer.startListening(intent)
        }.onFailure { err ->
            isListeningActive = false
            Timber.e(err, "SpeechRecognizer startListening failed")
            emitStatus(VoiceListenStatus.ERROR, "")
        }
    }

    private fun stopListeningInternal() {
        isListeningActive = false
        runCatching { speechRecognizer?.cancel() }
    }

    private fun scheduleRestart(delayMs: Long) {
        mainHandler.removeCallbacks(restartRunnable)
        if (!isDestroyed && canListenNow()) {
            mainHandler.postDelayed(restartRunnable, delayMs)
        }
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            if (canListenNow()) {
                emitStatus(VoiceListenStatus.LISTENING, "")
            }
        }

        override fun onBeginningOfSpeech() = Unit

        override fun onRmsChanged(rmsdB: Float) = Unit

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            isListeningActive = false
        }

        override fun onError(error: Int) {
            isListeningActive = false
            if (!canListenNow() || isDestroyed) return

            when (error) {
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    desiredEnabled = false
                    emitStatus(VoiceListenStatus.ERROR, "")
                }
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                    consecutiveFailures = (consecutiveFailures + 1).coerceAtMost(5)
                    if (languageMode == VoiceLanguageMode.AUTO && consecutiveFailures % 2 == 0) {
                        autoUseAlternateLocale = !autoUseAlternateLocale
                    }
                    // Keep restart crisp so voice commands stay responsive
                    val backoffMs = (200L * consecutiveFailures).coerceAtMost(650L)
                    scheduleRestart(backoffMs)
                }
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                    runCatching { speechRecognizer?.cancel() }
                    consecutiveFailures = (consecutiveFailures + 1).coerceAtMost(4)
                    scheduleRestart(380L)
                }
                SpeechRecognizer.ERROR_CLIENT -> {
                    runCatching { speechRecognizer?.destroy() }
                    speechRecognizer = null
                    consecutiveFailures = (consecutiveFailures + 1).coerceAtMost(4)
                    scheduleRestart(360L)
                }
                else -> {
                    consecutiveFailures = (consecutiveFailures + 1).coerceAtMost(5)
                    if (consecutiveFailures >= 3) {
                        emitStatus(VoiceListenStatus.ERROR, "")
                    }
                    scheduleRestart(700L)
                }
            }
        }

        override fun onResults(results: Bundle?) {
            isListeningActive = false
            consecutiveFailures = 0
            val suppressed = suppressCurrentUtteranceResults
            suppressCurrentUtteranceResults = false
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            if (!suppressed && matches.isNotEmpty()) {
                onHypotheses(matches, false)
            }
            if (canListenNow()) {
                emitStatus(VoiceListenStatus.LISTENING, "")
                scheduleRestart(120L)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            if (!canListenNow() || suppressCurrentUtteranceResults) return
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            if (matches.isEmpty()) return
            val top = matches.firstOrNull().orEmpty().trim()
            if (top.isNotBlank()) {
                emitStatus(VoiceListenStatus.LISTENING, top)
                // Avoid firing right on top of a just-matched command
                if (System.currentTimeMillis() - lastMatchedAtMs >= 320L) {
                    onHypotheses(matches, true)
                }
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }
}

