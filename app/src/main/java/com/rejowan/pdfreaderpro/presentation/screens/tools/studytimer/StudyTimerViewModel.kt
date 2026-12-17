package com.rejowan.pdfreaderpro.presentation.screens.tools.studytimer

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class TimerMode {
    POMODORO,
    STOPWATCH,
    CUSTOM
}

enum class PomodoroPhase(val defaultMinutes: Int) {
    FOCUS(25),
    SHORT_BREAK(5),
    LONG_BREAK(15)
}

data class LapRecord(
    val lapNumber: Int,
    val lapTimeMillis: Long,
    val totalTimeMillis: Long
)

data class StudyTimerState(
    val mode: TimerMode = TimerMode.POMODORO,
    val pomodoroPhase: PomodoroPhase = PomodoroPhase.FOCUS,
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val completedSessionsCount: Int = 0,
    val stopwatchMillis: Long = 0L,
    val laps: List<LapRecord> = emptyList(),
    val alarmSoundEnabled: Boolean = true,
    val isAlarmTriggered: Boolean = false,
    val keepScreenAwake: Boolean = true,
    val isFullscreenClock: Boolean = false,
    val soundPreset: StudyTimerSoundPreset = StudyTimerSoundPreset.CRYSTAL_CHIME,
    val customAudioUri: String? = null,
    val customAudioName: String? = null
)

class StudyTimerViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val soundPlayer = StudyTimerSoundPlayer(application)

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<StudyTimerState> = _state.asStateFlow()

    private var countdownJob: Job? = null
    private var stopwatchJob: Job? = null

    /** Wall-clock anchor for countdown mode: the moment the timer should hit zero. */
    private var countdownEndAt: Long = 0L

    /** Wall-clock anchor for stopwatch mode: System.currentTimeMillis() - elapsed. */
    private var stopwatchAnchorStart: Long = 0L
    private var stopwatchBase: Long = 0L

    init {
        restorePersistedTimer()
    }

    private fun loadInitialState(): StudyTimerState {
        val savedPreset = prefs.getString(KEY_SOUND_PRESET, null)?.let {
            runCatching { StudyTimerSoundPreset.valueOf(it) }.getOrNull()
        } ?: StudyTimerSoundPreset.CRYSTAL_CHIME
        val savedUri = prefs.getString(KEY_CUSTOM_URI, null)?.takeIf { it.isNotBlank() }
        val savedName = prefs.getString(KEY_CUSTOM_NAME, null)?.takeIf { it.isNotBlank() }
        val resolvedPreset = if (savedPreset == StudyTimerSoundPreset.CUSTOM_AUDIO && savedUri == null) {
            StudyTimerSoundPreset.CRYSTAL_CHIME
        } else {
            savedPreset
        }
        return StudyTimerState(
            soundPreset = resolvedPreset,
            customAudioUri = savedUri,
            customAudioName = savedName,
            alarmSoundEnabled = prefs.getBoolean(KEY_ALARM_ENABLED, true)
        )
    }

    /**
     * Restores the timer after process death / reopen. Because the countdown and stopwatch
     * are anchored to wall-clock time, a killed app resumes at the correct time instead of
     * restarting from scratch. If a countdown finished while the app was gone, the alarm is
     * triggered on return.
     */
    private fun restorePersistedTimer() {
        val now = System.currentTimeMillis()
        val running = prefs.getBoolean(KEY_TIMER_RUNNING, false)
        val mode = runCatching {
            TimerMode.valueOf(prefs.getString(KEY_ACTIVE_MODE, TimerMode.POMODORO.name) ?: TimerMode.POMODORO.name)
        }.getOrDefault(TimerMode.POMODORO)
        val phase = runCatching {
            PomodoroPhase.valueOf(prefs.getString(KEY_PHASE, PomodoroPhase.FOCUS.name) ?: PomodoroPhase.FOCUS.name)
        }.getOrDefault(PomodoroPhase.FOCUS)
        val completed = prefs.getInt(KEY_COMPLETED_SESSIONS, 0)
        val alarmPending = prefs.getBoolean(KEY_ALARM_PENDING, false)
        val pausedFlag = prefs.getBoolean(KEY_PAUSED, false)

        if (running) {
            if (mode == TimerMode.STOPWATCH) {
                stopwatchAnchorStart = prefs.getLong(KEY_STOPWATCH_START, 0L)
                stopwatchBase = prefs.getLong(KEY_STOPWATCH_BASE, 0L)
                val elapsed = (now - stopwatchAnchorStart).coerceAtLeast(0L) + stopwatchBase
                _state.update {
                    it.copy(
                        mode = TimerMode.STOPWATCH,
                        pomodoroPhase = phase,
                        stopwatchMillis = elapsed,
                        isRunning = true,
                        isPaused = false,
                        completedSessionsCount = completed
                    )
                }
                startStopwatchLoop()
            } else {
                val endAt = prefs.getLong(KEY_END_AT, 0L)
                val remaining = ((endAt - now + 999L) / 1000L).toInt().coerceAtLeast(0)
                if (remaining > 0) {
                    countdownEndAt = endAt
                    val savedTotal = prefs.getInt(KEY_TOTAL_SECONDS, remaining)
                    _state.update {
                        it.copy(
                            mode = mode,
                            pomodoroPhase = phase,
                            totalSeconds = savedTotal.coerceAtLeast(remaining),
                            remainingSeconds = remaining,
                            isRunning = true,
                            isPaused = false,
                            completedSessionsCount = completed
                        )
                    }
                    startCountdownLoop()
                } else {
                    prefs.edit()
                        .putBoolean(KEY_TIMER_RUNNING, false)
                        .putBoolean(KEY_PAUSED, false)
                        .putInt(KEY_REMAINING, 0)
                        .putBoolean(KEY_ALARM_PENDING, false)
                        .apply()
                    _state.update {
                        it.copy(
                            mode = mode,
                            pomodoroPhase = phase,
                            remainingSeconds = 0,
                            isRunning = false,
                            isPaused = false,
                            isAlarmTriggered = true,
                            completedSessionsCount = completed
                        )
                    }
                    StudyTimerService.stop(getApplication())
                }
            }
            return
        }

        // Not running: restore the last paused/stopped snapshot
        val savedRemaining = prefs.getInt(KEY_REMAINING, -1)
        _state.update { current ->
            var next = current.copy(
                mode = mode,
                pomodoroPhase = phase,
                completedSessionsCount = completed,
                isRunning = false,
                isPaused = pausedFlag
            )
            if (mode == TimerMode.STOPWATCH) {
                next = next.copy(stopwatchMillis = prefs.getLong(KEY_STOPWATCH_BASE, 0L))
            } else if (savedRemaining >= 0) {
                val total = prefs.getInt(KEY_TOTAL_SECONDS, current.totalSeconds).coerceAtLeast(savedRemaining)
                next = next.copy(totalSeconds = total, remainingSeconds = savedRemaining)
            } else if (mode == TimerMode.POMODORO) {
                val default = phase.defaultMinutes * 60
                next = next.copy(totalSeconds = default, remainingSeconds = default)
            }
            if (alarmPending) next = next.copy(isAlarmTriggered = true)
            next
        }
        if (alarmPending) {
            prefs.edit().putBoolean(KEY_ALARM_PENDING, false).apply()
            if (_state.value.alarmSoundEnabled) playAlarmSound()
        }
    }

    fun setMode(mode: TimerMode) {
        if (_state.value.mode == mode) return
        stopTimers()
        StudyTimerService.stop(getApplication())
        stopAlarmSound()
        _state.update { current ->
            when (mode) {
                TimerMode.POMODORO -> {
                    val phase = current.pomodoroPhase
                    current.copy(
                        mode = TimerMode.POMODORO,
                        totalSeconds = phase.defaultMinutes * 60,
                        remainingSeconds = phase.defaultMinutes * 60,
                        isRunning = false,
                        isPaused = false,
                        isAlarmTriggered = false
                    )
                }
                TimerMode.STOPWATCH -> {
                    current.copy(
                        mode = TimerMode.STOPWATCH,
                        stopwatchMillis = 0L,
                        laps = emptyList(),
                        isRunning = false,
                        isPaused = false,
                        isAlarmTriggered = false
                    )
                }
                TimerMode.CUSTOM -> {
                    current.copy(
                        mode = TimerMode.CUSTOM,
                        totalSeconds = 45 * 60,
                        remainingSeconds = 45 * 60,
                        isRunning = false,
                        isPaused = false,
                        isAlarmTriggered = false
                    )
                }
            }
        }
        persistSnapshot(paused = false)
    }

    fun setPomodoroPhase(phase: PomodoroPhase) {
        stopTimers()
        StudyTimerService.stop(getApplication())
        stopAlarmSound()
        _state.update {
            it.copy(
                pomodoroPhase = phase,
                totalSeconds = phase.defaultMinutes * 60,
                remainingSeconds = phase.defaultMinutes * 60,
                isRunning = false,
                isPaused = false,
                isAlarmTriggered = false
            )
        }
        persistSnapshot(paused = false)
    }

    fun setCustomDurationMinutes(minutes: Int) {
        val validMinutes = minutes.coerceIn(1, 360)
        stopTimers()
        StudyTimerService.stop(getApplication())
        stopAlarmSound()
        _state.update {
            it.copy(
                totalSeconds = validMinutes * 60,
                remainingSeconds = validMinutes * 60,
                isRunning = false,
                isPaused = false,
                isAlarmTriggered = false
            )
        }
        persistSnapshot(paused = false)
    }

    fun togglePlayPause() {
        if (_state.value.isRunning) {
            pause()
        } else {
            start()
        }
    }

    fun start() {
        if (_state.value.isRunning) return
        val current = _state.value
        val now = System.currentTimeMillis()

        if (current.mode == TimerMode.STOPWATCH) {
            stopwatchAnchorStart = now
            stopwatchBase = current.stopwatchMillis
            _state.update { it.copy(isRunning = true, isPaused = false, isAlarmTriggered = false) }
            prefs.edit()
                .putBoolean(KEY_TIMER_RUNNING, true)
                .putBoolean(KEY_PAUSED, false)
                .putString(KEY_ACTIVE_MODE, TimerMode.STOPWATCH.name)
                .putLong(KEY_STOPWATCH_START, stopwatchAnchorStart)
                .putLong(KEY_STOPWATCH_BASE, stopwatchBase)
                .putString(KEY_PHASE, current.pomodoroPhase.name)
                .putInt(KEY_COMPLETED_SESSIONS, current.completedSessionsCount)
                .putBoolean(KEY_ALARM_PENDING, false)
                .apply()
            startStopwatchLoop()
            StudyTimerService.start(
                getApplication(),
                TimerMode.STOPWATCH,
                endAt = 0L,
                stopwatchStart = stopwatchAnchorStart,
                stopwatchBase = stopwatchBase
            )
        } else {
            val remaining = if (current.remainingSeconds <= 0) current.totalSeconds else current.remainingSeconds
            countdownEndAt = now + remaining * 1000L
            _state.update {
                it.copy(
                    remainingSeconds = remaining,
                    isRunning = true,
                    isPaused = false,
                    isAlarmTriggered = false
                )
            }
            prefs.edit()
                .putBoolean(KEY_TIMER_RUNNING, true)
                .putBoolean(KEY_PAUSED, false)
                .putString(KEY_ACTIVE_MODE, current.mode.name)
                .putLong(KEY_END_AT, countdownEndAt)
                .putInt(KEY_TOTAL_SECONDS, current.totalSeconds)
                .putString(KEY_PHASE, current.pomodoroPhase.name)
                .putInt(KEY_COMPLETED_SESSIONS, current.completedSessionsCount)
                .putBoolean(KEY_ALARM_PENDING, false)
                .apply()
            startCountdownLoop()
            StudyTimerService.start(
                getApplication(),
                current.mode,
                endAt = countdownEndAt,
                stopwatchStart = 0L,
                stopwatchBase = 0L
            )
        }
    }

    fun pause() {
        val current = _state.value
        val now = System.currentTimeMillis()
        if (current.mode == TimerMode.STOPWATCH) {
            stopwatchBase = (now - stopwatchAnchorStart).coerceAtLeast(0L) + stopwatchBase
            _state.update { it.copy(stopwatchMillis = stopwatchBase) }
        } else if (current.isRunning) {
            val remaining = ((countdownEndAt - now + 999L) / 1000L).toInt().coerceAtLeast(0)
            _state.update { it.copy(remainingSeconds = remaining) }
        }
        stopTimers()
        StudyTimerService.stop(getApplication())
        _state.update { it.copy(isRunning = false, isPaused = true) }
        persistSnapshot(paused = true)
    }

    fun reset() {
        stopTimers()
        StudyTimerService.stop(getApplication())
        stopAlarmSound()
        _state.update { current ->
            when (current.mode) {
                TimerMode.POMODORO -> {
                    current.copy(
                        remainingSeconds = current.pomodoroPhase.defaultMinutes * 60,
                        totalSeconds = current.pomodoroPhase.defaultMinutes * 60,
                        isRunning = false,
                        isPaused = false,
                        isAlarmTriggered = false
                    )
                }
                TimerMode.STOPWATCH -> {
                    current.copy(
                        stopwatchMillis = 0L,
                        laps = emptyList(),
                        isRunning = false,
                        isPaused = false,
                        isAlarmTriggered = false
                    )
                }
                TimerMode.CUSTOM -> {
                    current.copy(
                        remainingSeconds = current.totalSeconds,
                        isRunning = false,
                        isPaused = false,
                        isAlarmTriggered = false
                    )
                }
            }
        }
        persistSnapshot(paused = false)
    }

    fun recordLap() {
        val current = _state.value
        if (current.mode != TimerMode.STOPWATCH || !current.isRunning) return

        val totalMillis = current.stopwatchMillis
        val lastLapTotal = current.laps.firstOrNull()?.totalTimeMillis ?: 0L
        val lapSplit = totalMillis - lastLapTotal

        val newRecord = LapRecord(
            lapNumber = current.laps.size + 1,
            lapTimeMillis = lapSplit,
            totalTimeMillis = totalMillis
        )

        _state.update { it.copy(laps = listOf(newRecord) + it.laps) }
    }

    fun toggleAlarmSound() {
        val next = !_state.value.alarmSoundEnabled
        prefs.edit().putBoolean(KEY_ALARM_ENABLED, next).apply()
        _state.update { it.copy(alarmSoundEnabled = next) }
        if (!next) stopAlarmSound()
    }

    fun toggleKeepScreenAwake() {
        _state.update { it.copy(keepScreenAwake = !it.keepScreenAwake) }
    }

    fun setFullscreenClock(enabled: Boolean) {
        _state.update { it.copy(isFullscreenClock = enabled) }
    }

    fun toggleFullscreenClock() {
        _state.update { it.copy(isFullscreenClock = !it.isFullscreenClock) }
    }

    fun selectSoundPreset(preset: StudyTimerSoundPreset) {
        prefs.edit().putString(KEY_SOUND_PRESET, preset.name).apply()
        _state.update { it.copy(soundPreset = preset, alarmSoundEnabled = true) }
        prefs.edit().putBoolean(KEY_ALARM_ENABLED, true).apply()
    }

    fun setCustomAudioUri(uri: Uri) {
        val displayName = StudyTimerSoundPlayer.resolveAudioDisplayName(getApplication(), uri)
            ?.takeIf { it.isNotBlank() } ?: "Custom Audio"
        val uriString = uri.toString()
        prefs.edit()
            .putString(KEY_SOUND_PRESET, StudyTimerSoundPreset.CUSTOM_AUDIO.name)
            .putString(KEY_CUSTOM_URI, uriString)
            .putString(KEY_CUSTOM_NAME, displayName)
            .putBoolean(KEY_ALARM_ENABLED, true)
            .apply()
        _state.update {
            it.copy(
                soundPreset = StudyTimerSoundPreset.CUSTOM_AUDIO,
                customAudioUri = uriString,
                customAudioName = displayName,
                alarmSoundEnabled = true
            )
        }
        soundPlayer.play(StudyTimerSoundPreset.CUSTOM_AUDIO, uriString, isPreview = true)
    }

    fun previewSound(preset: StudyTimerSoundPreset) {
        soundPlayer.play(preset, _state.value.customAudioUri, isPreview = true)
    }

    fun stopSoundPreview() {
        soundPlayer.stop()
    }

    fun dismissAlarm() {
        stopAlarmSound()
        prefs.edit().putBoolean(KEY_ALARM_PENDING, false).apply()
        _state.update { it.copy(isAlarmTriggered = false) }
    }

    private fun startCountdownLoop() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                val remainingMs = (countdownEndAt - now).coerceAtLeast(0L)
                val remaining = ((remainingMs + 999L) / 1000L).toInt()
                if (remaining <= 0) {
                    finishCountdown()
                    break
                }
                if (_state.value.remainingSeconds != remaining) {
                    _state.update { it.copy(remainingSeconds = remaining) }
                }
                delay(200L)
            }
        }
    }

    private fun finishCountdown() {
        _state.update { current ->
            current.copy(
                remainingSeconds = 0,
                isRunning = false,
                isPaused = false,
                isAlarmTriggered = true,
                completedSessionsCount = if (current.pomodoroPhase == PomodoroPhase.FOCUS) {
                    current.completedSessionsCount + 1
                } else current.completedSessionsCount
            )
        }
        val finished = _state.value
        prefs.edit()
            .putBoolean(KEY_TIMER_RUNNING, false)
            .putBoolean(KEY_PAUSED, false)
            .putInt(KEY_REMAINING, 0)
            .putInt(KEY_COMPLETED_SESSIONS, finished.completedSessionsCount)
            .putBoolean(KEY_ALARM_PENDING, false)
            .apply()
        StudyTimerService.stop(getApplication())
        if (finished.alarmSoundEnabled) playAlarmSound()
    }

    private fun startStopwatchLoop() {
        stopwatchJob?.cancel()
        stopwatchJob = viewModelScope.launch {
            while (isActive) {
                val elapsed = (System.currentTimeMillis() - stopwatchAnchorStart).coerceAtLeast(0L) + stopwatchBase
                _state.update { it.copy(stopwatchMillis = elapsed) }
                delay(33L)
            }
        }
    }

    private fun stopTimers() {
        countdownJob?.cancel()
        countdownJob = null
        stopwatchJob?.cancel()
        stopwatchJob = null
    }

    private fun persistSnapshot(paused: Boolean) {
        val s = _state.value
        prefs.edit()
            .putBoolean(KEY_TIMER_RUNNING, false)
            .putBoolean(KEY_PAUSED, paused)
            .putString(KEY_ACTIVE_MODE, s.mode.name)
            .putInt(KEY_REMAINING, if (s.mode == TimerMode.STOPWATCH) 0 else s.remainingSeconds)
            .putInt(KEY_TOTAL_SECONDS, s.totalSeconds)
            .putLong(KEY_STOPWATCH_BASE, if (s.mode == TimerMode.STOPWATCH) s.stopwatchMillis else 0L)
            .putString(KEY_PHASE, s.pomodoroPhase.name)
            .putInt(KEY_COMPLETED_SESSIONS, s.completedSessionsCount)
            .putBoolean(KEY_ALARM_PENDING, false)
            .apply()
    }

    private fun playAlarmSound() {
        val current = _state.value
        soundPlayer.play(current.soundPreset, current.customAudioUri, isPreview = false)
    }

    private fun stopAlarmSound() {
        soundPlayer.stop()
    }

    override fun onCleared() {
        super.onCleared()
        stopTimers()
        stopAlarmSound()
        // Note: the foreground service keeps running in the background on purpose.
    }

    private companion object {
        const val PREFS_NAME = "study_timer_prefs"
        const val KEY_SOUND_PRESET = "sound_preset"
        const val KEY_CUSTOM_URI = "custom_audio_uri"
        const val KEY_CUSTOM_NAME = "custom_audio_name"
        const val KEY_ALARM_ENABLED = "alarm_sound_enabled"
        const val KEY_TIMER_RUNNING = "timer_running"
        const val KEY_PAUSED = "timer_paused"
        const val KEY_ACTIVE_MODE = "timer_active_mode"
        const val KEY_END_AT = "timer_end_at"
        const val KEY_STOPWATCH_START = "timer_stopwatch_start"
        const val KEY_STOPWATCH_BASE = "timer_stopwatch_base"
        const val KEY_REMAINING = "timer_remaining"
        const val KEY_TOTAL_SECONDS = "timer_total_seconds"
        const val KEY_ALARM_PENDING = "timer_alarm_pending"
        const val KEY_PHASE = "timer_pomodoro_phase"
        const val KEY_COMPLETED_SESSIONS = "timer_completed_sessions"
    }
}
