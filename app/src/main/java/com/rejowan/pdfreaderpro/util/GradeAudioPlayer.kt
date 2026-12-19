package com.rejowan.pdfreaderpro.util

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import java.io.File

/**
 * Lightweight offline MediaPlayer wrapper for playing custom per-grade audio clips
 * stored inside the app's private directory. Ensures only one clip plays at a time
 * and safely cleans up resources on completion, error, or release.
 */
class GradeAudioPlayer {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var mediaPlayer: MediaPlayer? = null

    @Volatile
    var currentFilePath: String? = null
        private set

    fun playFile(
        filePath: String,
        onPlayingChanged: (Boolean) -> Unit = {},
        onComplete: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        stop()
        val file = File(filePath)
        if (!file.exists() || file.length() == 0L) {
            mainHandler.post {
                onPlayingChanged(false)
                onError("অডিও ফাইলটি খুঁজে পাওয়া যায়নি।")
            }
            return
        }

        val player = MediaPlayer()
        mediaPlayer = player
        currentFilePath = filePath

        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            player.setDataSource(file.absolutePath)
            player.setOnPreparedListener { mp ->
                if (mediaPlayer === mp) {
                    mp.start()
                    mainHandler.post { onPlayingChanged(true) }
                }
            }
            player.setOnCompletionListener { mp ->
                if (mediaPlayer === mp) {
                    releasePlayer(mp)
                    mainHandler.post {
                        onPlayingChanged(false)
                        onComplete()
                    }
                }
            }
            player.setOnErrorListener { mp, _, _ ->
                if (mediaPlayer === mp) {
                    releasePlayer(mp)
                    mainHandler.post {
                        onPlayingChanged(false)
                        onError("অডিও ফাইলটি প্লে করা যায়নি।")
                    }
                }
                true
            }
            player.prepareAsync()
        } catch (e: Exception) {
            releasePlayer(player)
            mainHandler.post {
                onPlayingChanged(false)
                onError("অডিও চালু করা যায়নি।")
            }
        }
    }

    fun stop() {
        val player = mediaPlayer
        mediaPlayer = null
        currentFilePath = null
        if (player != null) {
            runCatching {
                if (player.isPlaying) player.stop()
            }
            runCatching { player.reset() }
            runCatching { player.release() }
        }
    }

    fun release() {
        stop()
    }

    private fun releasePlayer(mp: MediaPlayer) {
        if (mediaPlayer === mp) {
            mediaPlayer = null
            currentFilePath = null
        }
        runCatching { mp.reset() }
        runCatching { mp.release() }
    }
}
