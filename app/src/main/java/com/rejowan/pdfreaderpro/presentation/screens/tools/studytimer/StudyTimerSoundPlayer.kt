package com.rejowan.pdfreaderpro.presentation.screens.tools.studytimer

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class StudyTimerSoundPreset {
    CRYSTAL_CHIME,
    WARM_BELL,
    SOFT_HARMONIC,
    CLASSIC_ALARM,
    CUSTOM_AUDIO
}

class StudyTimerSoundPlayer(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var playJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var audioTrack: AudioTrack? = null

    fun play(
        preset: StudyTimerSoundPreset,
        customAudioUri: String?,
        isPreview: Boolean = false
    ) {
        stop()
        playJob = scope.launch {
            if (preset == StudyTimerSoundPreset.CUSTOM_AUDIO && !customAudioUri.isNullOrBlank()) {
                val playedCustom = playCustomUri(customAudioUri, isPreview)
                if (playedCustom) return@launch
            }
            val effectivePreset = if (preset == StudyTimerSoundPreset.CUSTOM_AUDIO) {
                StudyTimerSoundPreset.CRYSTAL_CHIME
            } else {
                preset
            }
            val repeats = if (isPreview) 1 else 2
            repeat(repeats) { idx ->
                if (!isActive) return@launch
                playSynthesizedChime(effectivePreset)
                if (idx < repeats - 1) delay(350L)
            }
        }
    }

    fun stop() {
        playJob?.cancel()
        playJob = null
        runCatching {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        }
        audioTrack = null
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    private suspend fun playCustomUri(uriStr: String, isPreview: Boolean): Boolean {
        return runCatching {
            val uri = Uri.parse(uriStr)
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, uri)
                prepare()
                isLooping = false
                start()
            }
            mediaPlayer = player
            if (isPreview) {
                delay(4_000L)
                stop()
            }
            true
        }.getOrElse {
            runCatching {
                val fallbackUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                if (fallbackUri != null) {
                    val ring = RingtoneManager.getRingtone(context, fallbackUri)
                    ring.audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    ring.play()
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
        }
    }

    private suspend fun playSynthesizedChime(preset: StudyTimerSoundPreset) {
        val sampleRate = 44100
        val samples: ShortArray = when (preset) {
            StudyTimerSoundPreset.CRYSTAL_CHIME -> synthNotes(
                sampleRate = sampleRate,
                notes = listOf(
                    ToneNote(659.25, 0.0, 0.55, 0.50),
                    ToneNote(987.77, 0.22, 0.65, 0.45),
                    ToneNote(1318.51, 0.44, 0.95, 0.55)
                ),
                totalSeconds = 1.45
            )

            StudyTimerSoundPreset.WARM_BELL -> synthBell(
                sampleRate = sampleRate,
                freqHz = 432.0,
                durationSec = 1.6
            )

            StudyTimerSoundPreset.SOFT_HARMONIC -> synthNotes(
                sampleRate = sampleRate,
                notes = listOf(
                    ToneNote(523.25, 0.0, 1.35, 0.35),
                    ToneNote(659.25, 0.12, 1.25, 0.30),
                    ToneNote(783.99, 0.24, 1.15, 0.30)
                ),
                totalSeconds = 1.45
            )

            StudyTimerSoundPreset.CLASSIC_ALARM, StudyTimerSoundPreset.CUSTOM_AUDIO -> synthPulseBeep(
                sampleRate = sampleRate
            )
        }

        val byteCount = samples.size * 2
        val track = AudioTrack(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
            AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build(),
            byteCount,
            AudioTrack.MODE_STATIC,
            AudioManager.AUDIO_SESSION_ID_GENERATE
        )
        audioTrack = track
        track.write(samples, 0, samples.size)
        track.play()
        delay((samples.size.toLong() * 1000L) / sampleRate + 60L)
        runCatching {
            track.stop()
            track.release()
        }
        if (audioTrack === track) audioTrack = null
    }

    private data class ToneNote(
        val freqHz: Double,
        val startSec: Double,
        val durSec: Double,
        val amplitude: Double
    )

    private fun synthNotes(
        sampleRate: Int,
        notes: List<ToneNote>,
        totalSeconds: Double
    ): ShortArray {
        val len = (sampleRate * totalSeconds).toInt()
        val buf = DoubleArray(len)
        for (note in notes) {
            val startIdx = (note.startSec * sampleRate).toInt().coerceIn(0, len)
            val endIdx = ((note.startSec + note.durSec) * sampleRate).toInt().coerceIn(startIdx, len)
            for (i in startIdx until endIdx) {
                val t = (i - startIdx).toDouble() / sampleRate
                val attack = minOf(1.0, t / 0.015)
                val decay = exp(-3.4 * (t / note.durSec))
                val wave = sin(2.0 * PI * note.freqHz * t) + 0.25 * sin(4.0 * PI * note.freqHz * t)
                buf[i] += note.amplitude * attack * decay * wave
            }
        }
        return normalizeToPcm16(buf)
    }

    private fun synthBell(sampleRate: Int, freqHz: Double, durationSec: Double): ShortArray {
        val len = (sampleRate * durationSec).toInt()
        val buf = DoubleArray(len)
        for (i in 0 until len) {
            val t = i.toDouble() / sampleRate
            val attack = minOf(1.0, t / 0.01)
            val env1 = exp(-2.8 * t)
            val env2 = exp(-5.0 * t)
            val sample = 0.65 * env1 * sin(2.0 * PI * freqHz * t) +
                0.28 * env2 * sin(2.0 * PI * (freqHz * 2.0) * t) +
                0.12 * env2 * sin(2.0 * PI * (freqHz * 3.01) * t)
            buf[i] = attack * sample
        }
        return normalizeToPcm16(buf)
    }

    private fun synthPulseBeep(sampleRate: Int): ShortArray {
        val totalSec = 1.2
        val len = (sampleRate * totalSec).toInt()
        val buf = DoubleArray(len)
        val pulses = listOf(0.0 to 0.14, 0.20 to 0.34, 0.55 to 0.69, 0.75 to 0.89)
        for ((s, e) in pulses) {
            val startIdx = (s * sampleRate).toInt()
            val endIdx = (e * sampleRate).toInt().coerceAtMost(len)
            for (i in startIdx until endIdx) {
                val t = (i - startIdx).toDouble() / sampleRate
                val rel = (endIdx - i).toDouble() / sampleRate
                val env = minOf(1.0, t / 0.008) * minOf(1.0, rel / 0.012)
                buf[i] = 0.55 * env * (sin(2.0 * PI * 880.0 * t) + 0.3 * sin(2.0 * PI * 1760.0 * t))
            }
        }
        return normalizeToPcm16(buf)
    }

    private fun normalizeToPcm16(buf: DoubleArray): ShortArray {
        var maxAbs = 1.0
        for (v in buf) {
            val a = kotlin.math.abs(v)
            if (a > maxAbs) maxAbs = a
        }
        val scale = (Short.MAX_VALUE * 0.88) / maxAbs
        return ShortArray(buf.size) { i ->
            (buf[i] * scale).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    companion object {
        fun resolveAudioDisplayName(context: Context, uri: Uri): String? {
            return runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (idx >= 0) cursor.getString(idx) else null
                        } else null
                    }
            }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')
        }
    }
}
