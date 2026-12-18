package com.rejowan.pdfreaderpro.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import timber.log.Timber
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight zero-asset PCM sound synthesizer for MCQ quizzes.
 * Produces distinct tactile tones for correct answers, wrong answers, and exam completion.
 */
class QuizSoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    var isMuted: Boolean = false

    fun playCorrect() {
        if (isMuted) return
        scope.launch {
            playSequence(
                listOf(
                    ToneNote(freqHz = 783.99, durationMs = 95, amplitude = 0.42), // G5
                    ToneNote(freqHz = 1046.50, durationMs = 175, amplitude = 0.48) // C6
                )
            )
        }
    }

    fun playWrong() {
        if (isMuted) return
        scope.launch {
            playSequence(
                listOf(
                    ToneNote(freqHz = 233.08, durationMs = 115, amplitude = 0.46, richHarmonic = true), // Bb3
                    ToneNote(freqHz = 174.61, durationMs = 190, amplitude = 0.48, richHarmonic = true) // F3
                )
            )
        }
    }

    fun playFinish() {
        if (isMuted) return
        scope.launch {
            playSequence(
                listOf(
                    ToneNote(freqHz = 523.25, durationMs = 85, amplitude = 0.36), // C5
                    ToneNote(freqHz = 659.25, durationMs = 85, amplitude = 0.40), // E5
                    ToneNote(freqHz = 783.99, durationMs = 95, amplitude = 0.44), // G5
                    ToneNote(freqHz = 1046.50, durationMs = 210, amplitude = 0.48) // C6
                )
            )
        }
    }

    /** Joyful ascending fanfare arpeggio played when scoring >= 50%. */
    fun playCelebration() {
        if (isMuted) return
        scope.launch {
            playSequence(
                listOf(
                    ToneNote(freqHz = 523.25, durationMs = 80, amplitude = 0.36),  // C5
                    ToneNote(freqHz = 659.25, durationMs = 80, amplitude = 0.40),  // E5
                    ToneNote(freqHz = 783.99, durationMs = 85, amplitude = 0.42),  // G5
                    ToneNote(freqHz = 1046.50, durationMs = 120, amplitude = 0.48), // C6
                    ToneNote(freqHz = 987.77, durationMs = 75, amplitude = 0.38),  // B5
                    ToneNote(freqHz = 1046.50, durationMs = 110, amplitude = 0.46), // C6
                    ToneNote(freqHz = 1318.51, durationMs = 300, amplitude = 0.50) // E6
                )
            )
        }
    }

    /** Gentle empathetic descending minor tone with crystalline chime for scores < 50%. */
    fun playSadIceTone() {
        if (isMuted) return
        scope.launch {
            playSequence(
                listOf(
                    ToneNote(freqHz = 392.00, durationMs = 160, amplitude = 0.36, richHarmonic = true), // G4
                    ToneNote(freqHz = 349.23, durationMs = 175, amplitude = 0.34, richHarmonic = true), // F4
                    ToneNote(freqHz = 311.13, durationMs = 220, amplitude = 0.38, richHarmonic = true), // Eb4
                    ToneNote(freqHz = 261.63, durationMs = 360, amplitude = 0.34, richHarmonic = true)  // C4
                )
            )
        }
    }

    fun release() {
        scope.cancel()
    }

    private data class ToneNote(
        val freqHz: Double,
        val durationMs: Int,
        val amplitude: Double,
        val richHarmonic: Boolean = false
    )

    private fun playSequence(notes: List<ToneNote>) {
        runCatching {
            val sampleRate = 44100
            val totalSamples = notes.sumOf { (sampleRate * it.durationMs) / 1000 }
            if (totalSamples <= 0) return

            val pcm = ShortArray(totalSamples)
            var cursor = 0
            notes.forEach { note ->
                val count = (sampleRate * note.durationMs) / 1000
                for (i in 0 until count) {
                    val t = i.toDouble() / sampleRate
                    val progress = i.toDouble() / count
                    val attack = (i / (sampleRate * 0.006)).coerceAtMost(1.0)
                    val decay = exp(-3.4 * progress)
                    val base = sin(2.0 * PI * note.freqHz * t)
                    val overtone = if (note.richHarmonic) {
                        0.32 * sin(2.0 * PI * (note.freqHz * 1.5) * t) +
                            0.18 * sin(2.0 * PI * (note.freqHz * 2.0) * t)
                    } else {
                        0.22 * sin(2.0 * PI * (note.freqHz * 2.0) * t)
                    }
                    val sampleVal = ((base + overtone) / 1.4) * note.amplitude * attack * decay
                    pcm[cursor++] = (sampleVal * Short.MAX_VALUE)
                        .toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }
            }

            val byteCount = pcm.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(byteCount)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            try {
                track.write(pcm, 0, pcm.size)
                track.play()
                val sleepMs = notes.sumOf { it.durationMs }.toLong() + 45L
                Thread.sleep(sleepMs)
            } finally {
                runCatching { track.stop() }
                runCatching { track.release() }
            }
        }.onFailure { err ->
            Timber.d(err, "QuizSoundEngine skipped playback")
        }
    }
}
