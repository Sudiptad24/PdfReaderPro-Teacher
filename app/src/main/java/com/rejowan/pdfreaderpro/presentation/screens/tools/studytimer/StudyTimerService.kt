package com.rejowan.pdfreaderpro.presentation.screens.tools.studytimer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.rejowan.pdfreaderpro.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Foreground service that keeps the Study Timer running reliably when the app is in the
 * background or the activity is swiped away, and shows a live countdown notification.
 *
 * Time is anchored to wall-clock timestamps (end time for countdown, start time for the
 * stopwatch), so force-stopping or pausing the process never drifts the timer.
 */
class StudyTimerService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
    private var tickerJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopTicker()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START, ACTION_UPDATE -> {
                val mode = intent.getStringExtra(EXTRA_MODE) ?: TimerMode.POMODORO.name
                val endAt = intent.getLongExtra(EXTRA_END_AT, 0L)
                val stopwatchStart = intent.getLongExtra(EXTRA_STOPWATCH_START, 0L)
                val stopwatchBase = intent.getLongExtra(EXTRA_STOPWATCH_BASE, 0L)
                startTicker(mode, endAt, stopwatchStart, stopwatchBase)
            }
            else -> {
                // Restarted by the system: restore from prefs if still running
                val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val running = prefs.getBoolean(KEY_TIMER_RUNNING, false)
                if (!running) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                startTicker(
                    mode = prefs.getString(KEY_ACTIVE_MODE, TimerMode.POMODORO.name) ?: TimerMode.POMODORO.name,
                    endAt = prefs.getLong(KEY_END_AT, 0L),
                    stopwatchStart = prefs.getLong(KEY_STOPWATCH_START, 0L),
                    stopwatchBase = prefs.getLong(KEY_STOPWATCH_BASE, 0L)
                )
            }
        }
        return START_STICKY
    }

    private fun startTicker(
        mode: String,
        endAt: Long,
        stopwatchStart: Long,
        stopwatchBase: Long
    ) {
        acquireWakeLock()
        // Ensure we are in foreground immediately so the process is not killed
        startForegroundInternal(buildNotification(getString(R.string.study_timer_notification_title), formatInitial(mode, endAt, stopwatchStart, stopwatchBase), finished = false))
        tickerJob?.cancel()
        tickerJob = serviceScope.launch {
            var lastShown: Long = -1L
            while (isActive) {
                val now = System.currentTimeMillis()
                if (mode == TimerMode.STOPWATCH.name) {
                    val elapsed = (now - stopwatchStart).coerceAtLeast(0L) + stopwatchBase
                    val shownSeconds = elapsed / 1000L
                    if (shownSeconds != lastShown) {
                        lastShown = shownSeconds
                        updateNotification(
                            buildNotification(
                                getString(R.string.study_timer_notification_title),
                                formatElapsed(elapsed),
                                finished = false
                            )
                        )
                    }
                    delay(500L)
                } else {
                    val remainingMs = (endAt - now).coerceAtLeast(0L)
                    val shownSeconds = (remainingMs + 999L) / 1000L
                    if (remainingMs <= 0L) {
                        markFinishedInPrefs(mode)
                        updateNotification(
                            buildNotification(
                                getString(R.string.study_timer_notification_finished),
                                formatSeconds(0),
                                finished = true
                            )
                        )
                        stopTicker()
                        stopForeground(STOP_FOREGROUND_DETACH)
                        stopSelf()
                        break
                    }
                    if (shownSeconds != lastShown) {
                        lastShown = shownSeconds
                        updateNotification(
                            buildNotification(
                                getString(R.string.study_timer_notification_title),
                                formatSeconds(shownSeconds.toInt()),
                                finished = false
                            )
                        )
                    }
                    delay(500L)
                }
            }
        }
    }

    private fun markFinishedInPrefs(mode: String) {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val phase = prefs.getString(KEY_PHASE, PomodoroPhase.FOCUS.name)
        val completed = prefs.getInt(KEY_COMPLETED_SESSIONS, 0)
        prefs.edit()
            .putBoolean(KEY_TIMER_RUNNING, false)
            .putInt(KEY_REMAINING, 0)
            .putBoolean(KEY_ALARM_PENDING, true)
            .putInt(
                KEY_COMPLETED_SESSIONS,
                if (mode != TimerMode.STOPWATCH.name && phase == PomodoroPhase.FOCUS.name) completed + 1 else completed
            )
            .apply()
    }

    private fun formatInitial(mode: String, endAt: Long, stopwatchStart: Long, stopwatchBase: Long): String {
        return if (mode == TimerMode.STOPWATCH.name) {
            val elapsed = if (stopwatchStart > 0L) (System.currentTimeMillis() - stopwatchStart).coerceAtLeast(0L) + stopwatchBase else stopwatchBase
            formatElapsed(elapsed)
        } else {
            val remaining = ((endAt - System.currentTimeMillis()).coerceAtLeast(0L) + 999L) / 1000L
            formatSeconds(remaining.toInt())
        }
    }

    private fun formatSeconds(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val h = safe / 3600
        val m = (safe % 3600) / 60
        val s = safe % 60
        return if (h > 0) {
            String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%02d:%02d", m, s)
        }
    }

    private fun formatElapsed(elapsedMillis: Long): String {
        val totalSeconds = (elapsedMillis / 1000L).toInt()
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        val centis = ((elapsedMillis % 1000L) / 10L).toInt()
        return if (h > 0) {
            String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%02d:%02d.%02d", m, s, centis)
        }
    }

    private fun buildNotification(title: String, text: String, finished: Boolean): Notification {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val contentIntent = launchIntent?.let {
            PendingIntent.getActivity(
                this,
                0,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(contentIntent)
            .setOngoing(!finished)
            .setAutoCancel(finished)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
        if (finished) {
            builder.setDefaults(NotificationCompat.DEFAULT_ALL)
        }
        return builder.build()
    }

    private fun startForegroundInternal(notification: Notification) {
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(notification: Notification) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.study_timer_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.study_timer_notification_title)
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PdfReaderPro:StudyTimer").apply {
            setReferenceCounted(false)
            acquire(6 * 60 * 60 * 1000L)
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        wakeLock = null
    }

    override fun onDestroy() {
        stopTicker()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.rejowan.pdfreaderpro.action.STUDY_TIMER_START"
        const val ACTION_UPDATE = "com.rejowan.pdfreaderpro.action.STUDY_TIMER_UPDATE"
        const val ACTION_STOP = "com.rejowan.pdfreaderpro.action.STUDY_TIMER_STOP"
        const val EXTRA_MODE = "mode"
        const val EXTRA_END_AT = "end_at"
        const val EXTRA_STOPWATCH_START = "stopwatch_start"
        const val EXTRA_STOPWATCH_BASE = "stopwatch_base"

        private const val CHANNEL_ID = "study_timer_channel"
        private const val NOTIFICATION_ID = 4201

        // Shared with StudyTimerViewModel (same prefs file)
        const val PREFS_NAME = "study_timer_prefs"
        const val KEY_TIMER_RUNNING = "timer_running"
        const val KEY_ACTIVE_MODE = "timer_active_mode"
        const val KEY_END_AT = "timer_end_at"
        const val KEY_STOPWATCH_START = "timer_stopwatch_start"
        const val KEY_STOPWATCH_BASE = "timer_stopwatch_base"
        const val KEY_REMAINING = "timer_remaining"
        const val KEY_ALARM_PENDING = "timer_alarm_pending"
        const val KEY_PHASE = "timer_pomodoro_phase"
        const val KEY_COMPLETED_SESSIONS = "timer_completed_sessions"

        fun start(context: Context, mode: TimerMode, endAt: Long, stopwatchStart: Long, stopwatchBase: Long) {
            val intent = Intent(context, StudyTimerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_MODE, mode.name)
                putExtra(EXTRA_END_AT, endAt)
                putExtra(EXTRA_STOPWATCH_START, stopwatchStart)
                putExtra(EXTRA_STOPWATCH_BASE, stopwatchBase)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, StudyTimerService::class.java).apply {
                action = ACTION_STOP
            }
            context.stopService(intent)
        }
    }
}
