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

    fun setMode(mode: TimerMode) {
        if (_state.value.mode == mode) return
        stopTimers()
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
    }

    fun setPomodoroPhase(phase: PomodoroPhase) {
        stopTimers()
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
    }

    fun setCustomDurationMinutes(minutes: Int) {
        val validMinutes = minutes.coerceIn(1, 360)
        stopTimers()
        _state.update {
            it.copy(
                totalSeconds = validMinutes * 60,
                remainingSeconds = validMinutes * 60,
                isRunning = false,
                isPaused = false,
                isAlarmTriggered = false
            )
        }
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
        _state.update { it.copy(isRunning = true, isPaused = false, isAlarmTriggered = false) }

        if (_state.value.mode == TimerMode.STOPWATCH) {
            startStopwatch()
        } else {
            startCountdown()
        }
    }

    fun pause() {
        stopTimers()
        _state.update { it.copy(isRunning = false, isPaused = true) }
    }

    fun reset() {
        stopTimers()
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
        _state.update { it.copy(isAlarmTriggered = false) }
    }

    private fun startCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            while (isActive && _state.value.remainingSeconds > 0) {
                delay(1000L)
                val newRemaining = _state.value.remainingSeconds - 1
                if (newRemaining <= 0) {
                    _state.update {
                        it.copy(
                            remainingSeconds = 0,
                            isRunning = false,
                            isPaused = false,
                            isAlarmTriggered = true,
                            completedSessionsCount = if (it.pomodoroPhase == PomodoroPhase.FOCUS) it.completedSessionsCount + 1 else it.completedSessionsCount
                        )
                    }
                    if (_state.value.alarmSoundEnabled) {
                        playAlarmSound()
                    }
                    break
                } else {
                    _state.update { it.copy(remainingSeconds = newRemaining) }
                }
            }
        }
    }

    private fun startStopwatch() {
        stopwatchJob?.cancel()
        stopwatchJob = viewModelScope.launch {
            val startTime = System.currentTimeMillis() - _state.value.stopwatchMillis
            while (isActive) {
                delay(33L)
                val elapsed = System.currentTimeMillis() - startTime
                _state.update { it.copy(stopwatchMillis = elapsed) }
            }
        }
    }

    private fun stopTimers() {
        countdownJob?.cancel()
        countdownJob = null
        stopwatchJob?.cancel()
        stopwatchJob = null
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
    }

    private companion object {
        const val PREFS_NAME = "study_timer_prefs"
        const val KEY_SOUND_PRESET = "sound_preset"
        const val KEY_CUSTOM_URI = "custom_audio_uri"
        const val KEY_CUSTOM_NAME = "custom_audio_name"
        const val KEY_ALARM_ENABLED = "alarm_sound_enabled"
    }
}
