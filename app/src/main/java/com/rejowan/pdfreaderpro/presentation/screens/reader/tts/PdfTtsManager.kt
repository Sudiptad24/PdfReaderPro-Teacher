package com.rejowan.pdfreaderpro.presentation.screens.reader.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import java.util.UUID

data class TtsUiState(
    val isReady: Boolean = false,
    val isVisible: Boolean = false,
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val speed: Float = 1.0f,
    val currentChunkIndex: Int = 0,
    val totalChunks: Int = 0,
    val label: String = ""
)

/**
 * On-device Text-to-Speech controller supporting Bengali & English automatic language selection,
 * chunked long-page playback, speed control (0.75x - 1.5x), and pause/resume.
 */
class PdfTtsManager(context: Context) {

    private val _state = MutableStateFlow(TtsUiState())
    val state: StateFlow<TtsUiState> = _state.asStateFlow()

    private var tts: TextToSpeech? = null
    private var chunks: List<String> = emptyList()
    private var activeIndex: Int = 0
    private var activeUtteranceId: String = ""
    private var pendingSpeak: Pair<String, String>? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                configureListener()
                _state.update { it.copy(isReady = true) }
                pendingSpeak?.let { (text, label) ->
                    pendingSpeak = null
                    speakText(text, label)
                }
            }
        }
    }

    private fun configureListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}

            override fun onDone(utteranceId: String?) {
                if (utteranceId != activeUtteranceId) return
                val nextIndex = activeIndex + 1
                if (nextIndex < chunks.size && _state.value.isPlaying) {
                    activeIndex = nextIndex
                    speakCurrentChunk()
                } else {
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            isPaused = false,
                            currentChunkIndex = 0
                        )
                    }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _state.update { it.copy(isPlaying = false, isPaused = false) }
            }
        })
    }

    fun speakText(rawText: String, label: String) {
        val cleaned = rawText.replace(Regex("\\s+"), " ").trim()
        if (cleaned.isEmpty()) return

        if (!_state.value.isReady) {
            pendingSpeak = cleaned to label
            _state.update { it.copy(isVisible = true, label = label) }
            return
        }

        chunks = splitIntoChunks(cleaned)
        activeIndex = 0

        _state.update {
            it.copy(
                isVisible = true,
                isPlaying = true,
                isPaused = false,
                currentChunkIndex = 0,
                totalChunks = chunks.size,
                label = label
            )
        }
        speakCurrentChunk()
    }

    fun togglePlayPause() {
        val current = _state.value
        if (current.isPlaying) {
            tts?.stop()
            activeUtteranceId = ""
            _state.update { it.copy(isPlaying = false, isPaused = true) }
        } else if (chunks.isNotEmpty()) {
            _state.update { it.copy(isPlaying = true, isPaused = false) }
            speakCurrentChunk()
        }
    }

    fun cycleSpeed() {
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f)
        val currentIdx = speeds.indexOfFirst { kotlin.math.abs(it - _state.value.speed) < 0.05f }
        val nextSpeed = speeds[(currentIdx + 1) % speeds.size]
        _state.update { it.copy(speed = nextSpeed) }
        tts?.setSpeechRate(nextSpeed)
        if (_state.value.isPlaying) {
            speakCurrentChunk()
        }
    }

    fun stopAndHide() {
        activeUtteranceId = ""
        pendingSpeak = null
        tts?.stop()
        chunks = emptyList()
        activeIndex = 0
        _state.update {
            it.copy(
                isVisible = false,
                isPlaying = false,
                isPaused = false,
                currentChunkIndex = 0,
                totalChunks = 0
            )
        }
    }

    fun shutdown() {
        stopAndHide()
        tts?.shutdown()
        tts = null
    }

    private fun speakCurrentChunk() {
        val engine = tts ?: return
        val chunk = chunks.getOrNull(activeIndex) ?: return

        selectBestLocale(engine, chunk)
        engine.setSpeechRate(_state.value.speed)

        val uid = UUID.randomUUID().toString()
        activeUtteranceId = uid
        _state.update {
            it.copy(
                isPlaying = true,
                isPaused = false,
                currentChunkIndex = activeIndex
            )
        }
        engine.speak(chunk, TextToSpeech.QUEUE_FLUSH, null, uid)
    }

    private fun selectBestLocale(engine: TextToSpeech, text: String) {
        val hasBengali = text.any { it in '\u0980'..'\u09FF' }
        if (hasBengali) {
            val bnBd = Locale.Builder().setLanguage("bn").setRegion("BD").build()
            val resBd = engine.isLanguageAvailable(bnBd)
            if (resBd >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = bnBd
                return
            }
            val bnIn = Locale.Builder().setLanguage("bn").setRegion("IN").build()
            val resIn = engine.isLanguageAvailable(bnIn)
            if (resIn >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = bnIn
                return
            }
        }
        val enRes = engine.isLanguageAvailable(Locale.US)
        if (enRes >= TextToSpeech.LANG_AVAILABLE) {
            engine.language = Locale.US
        } else {
            engine.language = Locale.getDefault()
        }
    }

    private fun splitIntoChunks(text: String, maxChunkSize: Int = 550): List<String> {
        val sentences = text.split(Regex("(?<=[.!?।\\n])\\s+"))
        val result = mutableListOf<String>()
        val current = StringBuilder()

        for (sentence in sentences) {
            val s = sentence.trim()
            if (s.isEmpty()) continue
            if (current.length + s.length + 1 <= maxChunkSize) {
                if (current.isNotEmpty()) current.append(' ')
                current.append(s)
            } else {
                if (current.isNotEmpty()) {
                    result.add(current.toString())
                    current.clear()
                }
                if (s.length <= maxChunkSize) {
                    current.append(s)
                } else {
                    s.chunked(maxChunkSize).forEach { result.add(it) }
                }
            }
        }
        if (current.isNotEmpty()) {
            result.add(current.toString())
        }
        return if (result.isEmpty()) listOf(text.take(maxChunkSize)) else result
    }
}
