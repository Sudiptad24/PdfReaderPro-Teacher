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

    val isRecognitionAvailable: Boolean = runCatching {
        SpeechRecognizer.isRecognitionAvailable(context)
    }.getOrDefault(false)

    private val restartRunnable = Runnable {
        if (!isDestroyed && canListenNow() && !isListeningActive) {
            startListeningInternal()
        }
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
                    onStatusChanged(VoiceListenStatus.UNAVAILABLE, "")
                } else {
                    onStatusChanged(VoiceListenStatus.IDLE, "")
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
                onStatusChanged(idleStatus, "")
            } else if (!prevCanListen || langChanged || !isListeningActive) {
                consecutiveFailures = 0
                if (langChanged && isListeningActive) {
                    stopListeningInternal()
                }
                scheduleRestart(delayMs = if (isTtsSpeaking) 260L else 120L)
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
            onStatusChanged(VoiceListenStatus.UNAVAILABLE, "")
            return
        }

        val localeTag = resolveActiveLocaleTag()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 900L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 750L)
        }

        runCatching {
            isListeningActive = true
            onStatusChanged(VoiceListenStatus.LISTENING, "")
            recognizer.startListening(intent)
        }.onFailure { err ->
            isListeningActive = false
            Timber.e(err, "SpeechRecognizer startListening failed")
            onStatusChanged(VoiceListenStatus.ERROR, "")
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
                onStatusChanged(VoiceListenStatus.LISTENING, "")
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
                    onStatusChanged(VoiceListenStatus.ERROR, "")
                }
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                    consecutiveFailures = (consecutiveFailures + 1).coerceAtMost(5)
                    if (languageMode == VoiceLanguageMode.AUTO && consecutiveFailures % 2 == 0) {
                        autoUseAlternateLocale = !autoUseAlternateLocale
                    }
                    val backoffMs = (320L * consecutiveFailures).coerceAtMost(1400L)
                    scheduleRestart(backoffMs)
                }
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                    runCatching { speechRecognizer?.cancel() }
                    consecutiveFailures = (consecutiveFailures + 1).coerceAtMost(5)
                    scheduleRestart(650L)
                }
                SpeechRecognizer.ERROR_CLIENT -> {
                    // Destroy and recreate cleanly on next cycle if recognizer entered stale client state.
                    runCatching { speechRecognizer?.destroy() }
                    speechRecognizer = null
                    consecutiveFailures = (consecutiveFailures + 1).coerceAtMost(4)
                    scheduleRestart(550L)
                }
                else -> {
                    consecutiveFailures = (consecutiveFailures + 1).coerceAtMost(5)
                    onStatusChanged(VoiceListenStatus.ERROR, "")
                    scheduleRestart(1200L)
                }
            }
        }

        override fun onResults(results: Bundle?) {
            isListeningActive = false
            consecutiveFailures = 0
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            if (matches.isNotEmpty()) {
                onHypotheses(matches, false)
            }
            if (canListenNow()) {
                scheduleRestart(240L)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            val top = matches.firstOrNull().orEmpty().trim()
            if (top.isNotBlank() && canListenNow()) {
                onStatusChanged(VoiceListenStatus.LISTENING, top)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }
}
