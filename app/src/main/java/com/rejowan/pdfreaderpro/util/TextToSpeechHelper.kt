package com.rejowan.pdfreaderpro.util

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.util.UUID

class TextToSpeechHelper(context: Context) {
    private var tts: TextToSpeech? = null
    private var ready = false
    private val bnLocale = Locale("bn", "BD")
    private val enLocale = Locale.US

    @Volatile
    private var currentUtteranceId: String? = null

    @Volatile
    private var onUtteranceDoneCallback: (() -> Unit)? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                val result = tts?.setLanguage(bnLocale)
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.language = Locale.getDefault()
                }
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit

                    override fun onDone(utteranceId: String?) {
                        if (utteranceId != null && utteranceId == currentUtteranceId) {
                            val cb = onUtteranceDoneCallback
                            onUtteranceDoneCallback = null
                            currentUtteranceId = null
                            cb?.invoke()
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (utteranceId != null && utteranceId == currentUtteranceId) {
                            val cb = onUtteranceDoneCallback
                            onUtteranceDoneCallback = null
                            currentUtteranceId = null
                            cb?.invoke()
                        }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        if (utteranceId != null && utteranceId == currentUtteranceId) {
                            val cb = onUtteranceDoneCallback
                            onUtteranceDoneCallback = null
                            currentUtteranceId = null
                            cb?.invoke()
                        }
                    }
                })
            }
        }
    }

    fun speak(text: String) {
        speak(text = text, preferredLocale = null, onDone = null)
    }

    fun speak(
        text: String,
        preferredLocale: Locale? = null,
        onDone: (() -> Unit)? = null,
        speechRate: Float = 1.0f,
        pitch: Float = 1.0f
    ) {
        if (!ready || text.isBlank()) {
            onDone?.invoke()
            return
        }
        val targetLocale = preferredLocale ?: detectLocaleForText(text)
        val langResult = tts?.setLanguage(targetLocale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            val fallback = if (targetLocale.language == "bn") Locale.getDefault() else enLocale
            tts?.setLanguage(fallback)
        }
        tts?.setSpeechRate(speechRate.coerceIn(0.6f, 1.6f))
        tts?.setPitch(pitch.coerceIn(0.7f, 1.4f))
        val utteranceId = "pdfreader_tts_${UUID.randomUUID()}"
        currentUtteranceId = utteranceId
        onUtteranceDoneCallback = onDone
        val queued = tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        if (queued == TextToSpeech.ERROR) {
            currentUtteranceId = null
            onUtteranceDoneCallback = null
            onDone?.invoke()
        }
    }

    fun stop() {
        currentUtteranceId = null
        onUtteranceDoneCallback = null
        tts?.stop()
    }

    fun shutdown() {
        stop()
        tts?.shutdown()
        tts = null
        ready = false
    }

    private fun detectLocaleForText(text: String): Locale {
        val hasBengali = text.any { it in '\u0980'..'\u09FF' }
        return if (hasBengali) bnLocale else enLocale
    }
}

