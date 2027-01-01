package com.rejowan.pdfreaderpro.presentation.screens.reader.book

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Synthesizes realistic, zero-latency physical paper page-turn sound effects offline
 * using filtered noise bursts and a three-phase acoustic envelope (lift -> whoosh -> settle).
 */
class PageTurnSoundPlayer(private val context: Context) {
    private val sampleRate = 44100
    private var forwardTrack: AudioTrack? = null
    private var backwardTrack: AudioTrack? = null
    private var coverOpenTrack: AudioTrack? = null
    private var isReleased = false

    suspend fun prepare() {
        withContext(Dispatchers.Default) {
            if (isReleased) return@withContext
            if (forwardTrack == null) {
                forwardTrack = buildStaticTrack(synthesizePageFlip(seed = 17, durationMs = 315, brightness = 1.0f, heavier = false))
            }
            if (backwardTrack == null) {
                backwardTrack = buildStaticTrack(synthesizePageFlip(seed = 43, durationMs = 285, brightness = 0.88f, heavier = false))
            }
            if (coverOpenTrack == null) {
                coverOpenTrack = buildStaticTrack(synthesizePageFlip(seed = 91, durationMs = 420, brightness = 0.72f, heavier = true))
            }
        }
    }

    fun playForward(isCoverOpen: Boolean = false) {
        if (!canPlayAudio()) return
        val track = if (isCoverOpen) coverOpenTrack ?: forwardTrack else forwardTrack
        playTrack(track)
    }

    fun playBackward() {
        if (!canPlayAudio()) return
        playTrack(backwardTrack ?: forwardTrack)
    }

    fun release() {
        isReleased = true
        runCatching { forwardTrack?.release() }
        runCatching { backwardTrack?.release() }
        runCatching { coverOpenTrack?.release() }
        forwardTrack = null
        backwardTrack = null
        coverOpenTrack = null
    }

    private fun canPlayAudio(): Boolean {
        if (isReleased) return false
        return runCatching {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            audioManager?.ringerMode == AudioManager.RINGER_MODE_NORMAL
        }.getOrDefault(true)
    }

    private fun playTrack(track: AudioTrack?) {
        if (track == null || isReleased) return
        runCatching {
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                track.stop()
            }
            track.reloadStaticData()
            track.play()
        }
    }

    private fun buildStaticTrack(pcm: ShortArray): AudioTrack? {
        return runCatching {
            val byteSize = pcm.size * 2
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setSampleRate(sampleRate)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(format)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(byteSize)
                .build()
                .also { track ->
                    track.write(pcm, 0, pcm.size)
                    track.setVolume(0.68f)
                }
        }.getOrNull()
    }

    /**
     * Generates a physical paper rustle waveform modeled as:
     * 1. Crisp finger lift/edge peel crinkle
     * 2. Sweeping mid-high air whoosh as the sheet arcs over
     * 3. Warm low-mid settle thud as the page lands flat on the opposite stack
     */
    private fun synthesizePageFlip(
        seed: Int,
        durationMs: Int,
        brightness: Float,
        heavier: Boolean
    ): ShortArray {
        val totalSamples = (sampleRate * durationMs) / 1000
        val out = ShortArray(totalSamples)
        val rng = Random(seed)

        // Two cascaded one-pole filters forming a smooth resonant bandpass approximation
        var lpState1 = 0f
        var lpState2 = 0f
        var hpState = 0f
        var prevSample = 0f
        var prevCrinkle = 0f

        for (i in 0 until totalSamples) {
            val t = i.toFloat() / totalSamples.toFloat()
            val white = rng.nextFloat() * 2f - 1f

            // Phase 1: Edge lift & crisp paper crinkle (0.0 .. 0.22)
            val liftEnv = exp(-((t - 0.08f) * (t - 0.08f)) / 0.0045f)
            // Phase 2: Curved sheet air whoosh (0.14 .. 0.78)
            val whooshEnv = sin(PI * ((t - 0.06f).coerceIn(0f, 0.88f) / 0.88f)).toFloat() *
                (if (t < 0.86f) 1f else ((1f - t) / 0.14f).coerceIn(0f, 1f))
            // Phase 3: Soft settle flutter as page lands on stack (0.68 .. 0.98)
            val settleCenter = if (heavier) 0.79f else 0.84f
            val settleEnv = exp(-((t - settleCenter) * (t - settleCenter)) / (if (heavier) 0.011f else 0.0055f))

            // Dynamic bandpass cutoff sweeps higher during mid-arc and warms down at settle
            val sweepHz = when {
                t < 0.25f -> 1500f + (t / 0.25f) * 1450f
                t < 0.72f -> 2950f - ((t - 0.25f) / 0.47f) * 1750f
                else -> 1200f - ((t - 0.72f) / 0.28f) * 580f
            } * brightness

            val lpAlpha = (2f * PI.toFloat() * sweepHz / sampleRate).coerceIn(0.02f, 0.65f)
            lpState1 += lpAlpha * (white - lpState1)
            lpState2 += lpAlpha * (lpState1 - lpState2)

            val hpAlpha = (if (heavier) 0.91f else 0.955f)
            hpState = hpAlpha * (hpState + lpState2 - prevSample)
            prevSample = lpState2

            // Subtle micro-flutter crinkles simulating paper grain fibers bending
            val fiberGate = if (rng.nextFloat() > 0.92f) 1.5f else 0.85f
            val crinkle = (white - prevCrinkle) * 0.18f * liftEnv * fiberGate
            prevCrinkle = white

            // Soft low-body thump for heavier hardcover opening / landing
            val bodyFreq = if (heavier) 115f else 155f
            val thump = sin(2f * PI.toFloat() * bodyFreq * (i.toFloat() / sampleRate)) *
                settleEnv * (if (heavier) 0.28f else 0.11f)

            val combined = hpState * (0.28f * liftEnv + 0.68f * whooshEnv + 0.26f * settleEnv) +
                crinkle +
                thump

            // Gentle soft-clipping keeps output warm & artifact-free
            val shaped = (combined * (if (heavier) 0.95f else 0.86f)).coerceIn(-0.98f, 0.98f)
            out[i] = (shaped * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
