package com.rejowan.pdfreaderpro.presentation.screens.tools.studytimer

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.navigation.NavController
import com.rejowan.pdfreaderpro.R
import com.rejowan.pdfreaderpro.util.findActivity
import org.koin.androidx.compose.koinViewModel
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val StudioBg = Color(0xFF0A0E17)
private val StudioChassis = Color(0xFF101624)
private val StudioSurface = Color(0xFF141A29)
private val StudioSurfaceElevated = Color(0xFF1A2235)
private val StudioBorder = Color(0x26FFFFFF)
private val AccentFocus = Color(0xFFFFB300)
private val AccentBreak = Color(0xFF00E676)
private val AccentStopwatch = Color(0xFF00E5FF)
private val AccentCustom = Color(0xFF9575CD)

@Composable
fun StudyTimerScreen(
    navController: NavController,
    viewModel: StudyTimerViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(context) { context.findActivity() }

    var showCustomDialog by remember { mutableStateOf(false) }
    var showSoundDialog by remember { mutableStateOf(false) }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.setCustomAudioUri(uri)
        }
    }

    // Keep screen awake when active & enabled (or in fullscreen desk-clock mode)
    DisposableEffect(state.keepScreenAwake, state.isRunning, state.isFullscreenClock) {
        val window = activity?.window
        if ((state.keepScreenAwake && state.isRunning) || state.isFullscreenClock) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Handle true fullscreen immersive landscape mode for real physical study-clock experience
    val initialOrientation = remember(activity) {
        activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
    DisposableEffect(state.isFullscreenClock) {
        val window = activity?.window
        if (window != null && activity != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            if (state.isFullscreenClock) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_USER_LANDSCAPE
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                activity.requestedOrientation = initialOrientation
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            if (window != null && activity != null) {
                WindowCompat.getInsetsController(window, view).show(WindowInsetsCompat.Type.systemBars())
                activity.requestedOrientation = initialOrientation
            }
        }
    }

    BackHandler(enabled = state.isFullscreenClock) {
        viewModel.setFullscreenClock(false)
    }

    val activeAccent by animateColorAsState(
        targetValue = when (state.mode) {
            TimerMode.POMODORO -> if (state.pomodoroPhase == PomodoroPhase.FOCUS) AccentFocus else AccentBreak
            TimerMode.STOPWATCH -> AccentStopwatch
            TimerMode.CUSTOM -> AccentCustom
        },
        animationSpec = tween(400),
        label = "accentColor"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        activeAccent.copy(alpha = if (state.isFullscreenClock) 0.18f else 0.14f),
                        StudioBg,
                        Color(0xFF05080E)
                    ),
                    radius = 1500f
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        if (state.isFullscreenClock) {
            FullscreenStudioDeskClock(
                state = state,
                accentColor = activeAccent,
                onTogglePlayPause = { viewModel.togglePlayPause() },
                onReset = { viewModel.reset() },
                onLap = { viewModel.recordLap() },
                onEditCustom = { showCustomDialog = true },
                onSelectMode = { viewModel.setMode(it) },
                onSelectPhase = { viewModel.setPomodoroPhase(it) },
                onOpenSoundPicker = { showSoundDialog = true },
                onExitFullscreen = { viewModel.setFullscreenClock(false) }
            )
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                val isLandscapeWide = maxWidth >= 600.dp && maxWidth > maxHeight

                if (isLandscapeWide) {
                    val isShortLandscape = maxHeight < 440.dp
                    val dialSize = minOf(maxHeight * 0.48f, maxWidth * 0.34f, 248.dp).coerceAtLeast(140.dp)
                    Column(modifier = Modifier.fillMaxSize()) {
                        StudyTimerTopBar(
                            completedSessions = state.completedSessionsCount,
                            alarmEnabled = state.alarmSoundEnabled,
                            keepAwake = state.keepScreenAwake,
                            isFullscreen = state.isFullscreenClock,
                            accentColor = activeAccent,
                            onBackClick = { navController.popBackStack() },
                            onToggleAlarm = { viewModel.toggleAlarmSound() },
                            onOpenSoundPicker = { showSoundDialog = true },
                            onToggleFullscreen = { viewModel.toggleFullscreenClock() },
                            onToggleAwake = { viewModel.toggleKeepScreenAwake() }
                        )

                        Spacer(modifier = Modifier.height(if (isShortLandscape) 4.dp else 8.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(if (isShortLandscape) 16.dp else 24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Left Pane: Dial + Transport Controls inside subtle studio frame
                            Surface(
                                shape = RoundedCornerShape(if (isShortLandscape) 22.dp else 28.dp),
                                color = StudioChassis.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.22f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(if (isShortLandscape) 8.dp else 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    TimerDialCanvas(
                                        state = state,
                                        accentColor = activeAccent,
                                        dialSize = dialSize,
                                        onDialClick = {
                                            if (state.mode == TimerMode.CUSTOM && !state.isRunning) {
                                                showCustomDialog = true
                                            }
                                        }
                                    )

                                    Spacer(modifier = Modifier.height(if (isShortLandscape) 8.dp else 14.dp))

                                    TimerControlButtons(
                                        mode = state.mode,
                                        isRunning = state.isRunning,
                                        accentColor = activeAccent,
                                        isCompact = isShortLandscape,
                                        onTogglePlayPause = { viewModel.togglePlayPause() },
                                        onReset = { viewModel.reset() },
                                        onLap = { viewModel.recordLap() },
                                        onEditCustom = { showCustomDialog = true }
                                    )
                                }
                            }

                            // Right Pane: Mode, Presets, Sound, Session Summary & Laps
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
                            ) {
                                ModeSelectorRow(
                                    selectedMode = state.mode,
                                    accentColor = activeAccent,
                                    onSelectMode = { viewModel.setMode(it) }
                                )

                                when (state.mode) {
                                    TimerMode.POMODORO -> {
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = StudioSurface,
                                            border = BorderStroke(1.dp, StudioBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                PomodoroPhaseChips(
                                                    selectedPhase = state.pomodoroPhase,
                                                    accentColor = activeAccent,
                                                    onSelectPhase = { viewModel.setPomodoroPhase(it) }
                                                )
                                                Text(
                                                    text = if (state.pomodoroPhase == PomodoroPhase.FOCUS) {
                                                        "Deep focus block • Stay distraction-free"
                                                    } else {
                                                        "Rest & recharge before the next block"
                                                    },
                                                    color = Color.White.copy(alpha = 0.7f),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }

                                    TimerMode.CUSTOM -> {
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = StudioSurface,
                                            border = BorderStroke(1.dp, StudioBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                CustomDurationControls(
                                                    totalMinutes = state.totalSeconds / 60,
                                                    isRunning = state.isRunning,
                                                    accentColor = activeAccent,
                                                    onSelectPreset = { viewModel.setCustomDurationMinutes(it) },
                                                    onOpenDialog = { showCustomDialog = true }
                                                )
                                            }
                                        }
                                    }

                                    TimerMode.STOPWATCH -> {
                                        if (state.laps.isNotEmpty()) {
                                            StopwatchLapsCard(
                                                laps = state.laps,
                                                accentColor = activeAccent,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 120.dp, max = 220.dp)
                                            )
                                        }
                                    }
                                }

                                SoundSummaryRowCard(
                                    state = state,
                                    accentColor = activeAccent,
                                    onClick = { showSoundDialog = true }
                                )

                                SessionInfoCard(
                                    completedSessions = state.completedSessionsCount,
                                    accentColor = activeAccent,
                                    subtitle = if (state.keepScreenAwake) {
                                        "Screen stays awake while timer runs"
                                    } else {
                                        "Screen timeout follows system settings"
                                    }
                                )
                            }
                        }
                    }
                } else {
                    // Portrait / Compact Layout
                    val dialSize = minOf(maxWidth * 0.68f, maxHeight * 0.38f, 270.dp).coerceAtLeast(190.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 600.dp)
                            .align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        StudyTimerTopBar(
                            completedSessions = state.completedSessionsCount,
                            alarmEnabled = state.alarmSoundEnabled,
                            keepAwake = state.keepScreenAwake,
                            isFullscreen = state.isFullscreenClock,
                            accentColor = activeAccent,
                            onBackClick = { navController.popBackStack() },
                            onToggleAlarm = { viewModel.toggleAlarmSound() },
                            onOpenSoundPicker = { showSoundDialog = true },
                            onToggleFullscreen = { viewModel.toggleFullscreenClock() },
                            onToggleAwake = { viewModel.toggleKeepScreenAwake() }
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        ModeSelectorRow(
                            selectedMode = state.mode,
                            accentColor = activeAccent,
                            onSelectMode = { viewModel.setMode(it) }
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        AnimatedVisibility(
                            visible = state.mode == TimerMode.POMODORO,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            PomodoroPhaseChips(
                                selectedPhase = state.pomodoroPhase,
                                accentColor = activeAccent,
                                onSelectPhase = { viewModel.setPomodoroPhase(it) }
                            )
                        }

                        if (state.mode == TimerMode.CUSTOM) {
                            CustomDurationControls(
                                totalMinutes = state.totalSeconds / 60,
                                isRunning = state.isRunning,
                                accentColor = activeAccent,
                                onSelectPreset = { viewModel.setCustomDurationMinutes(it) },
                                onOpenDialog = { showCustomDialog = true }
                            )
                        }

                        Spacer(modifier = Modifier.weight(0.55f))

                        TimerDialCanvas(
                            state = state,
                            accentColor = activeAccent,
                            dialSize = dialSize,
                            onDialClick = {
                                if (state.mode == TimerMode.CUSTOM && !state.isRunning) {
                                    showCustomDialog = true
                                }
                            }
                        )

                        Spacer(modifier = Modifier.weight(0.55f))

                        TimerControlButtons(
                            mode = state.mode,
                            isRunning = state.isRunning,
                            accentColor = activeAccent,
                            onTogglePlayPause = { viewModel.togglePlayPause() },
                            onReset = { viewModel.reset() },
                            onLap = { viewModel.recordLap() },
                            onEditCustom = { showCustomDialog = true }
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        SoundSummaryRowCard(
                            state = state,
                            accentColor = activeAccent,
                            onClick = { showSoundDialog = true }
                        )

                        AnimatedVisibility(
                            visible = state.mode == TimerMode.STOPWATCH && state.laps.isNotEmpty(),
                            modifier = Modifier
                                .padding(top = 10.dp)
                                .weight(1.0f, fill = false)
                        ) {
                            StopwatchLapsCard(
                                laps = state.laps,
                                accentColor = activeAccent,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }

        // Alarm Complete Overlay Dialog
        AnimatedVisibility(
            visible = state.isAlarmTriggered,
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            AlertDialog(
                onDismissRequest = { viewModel.dismissAlarm() },
                containerColor = StudioSurface,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Alarm,
                        contentDescription = null,
                        tint = activeAccent,
                        modifier = Modifier.size(40.dp)
                    )
                },
                title = {
                    Text(
                        text = stringResource(R.string.timer_alarm_title),
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.timer_alarm_body),
                        color = Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { viewModel.dismissAlarm() },
                        colors = ButtonDefaults.buttonColors(containerColor = activeAccent, contentColor = Color.Black),
                        modifier = Modifier.testTag("timer_alarm_dismiss_button")
                    ) {
                        Text(stringResource(R.string.done), fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    }

    if (showCustomDialog) {
        CustomDurationDialog(
            currentMinutes = (state.totalSeconds / 60).coerceIn(1, 360),
            accentColor = activeAccent,
            onDismiss = { showCustomDialog = false },
            onConfirm = { mins ->
                viewModel.setCustomDurationMinutes(mins)
                showCustomDialog = false
            }
        )
    }

    if (showSoundDialog) {
        AlarmSoundPickerDialog(
            state = state,
            accentColor = activeAccent,
            onSelectPreset = { preset ->
                viewModel.selectSoundPreset(preset)
                viewModel.previewSound(preset)
            },
            onPreviewPreset = { preset -> viewModel.previewSound(preset) },
            onPickPhoneAudio = { audioPickerLauncher.launch(arrayOf("audio/*")) },
            onDismiss = {
                viewModel.stopSoundPreview()
                showSoundDialog = false
            }
        )
    }
}

@Composable
private fun FullscreenStudioDeskClock(
    state: StudyTimerState,
    accentColor: Color,
    onTogglePlayPause: () -> Unit,
    onReset: () -> Unit,
    onLap: () -> Unit,
    onEditCustom: () -> Unit,
    onSelectMode: (TimerMode) -> Unit,
    onSelectPhase: (PomodoroPhase) -> Unit,
    onOpenSoundPicker: () -> Unit,
    onExitFullscreen: () -> Unit
) {
    val progress = when (state.mode) {
        TimerMode.STOPWATCH -> ((state.stopwatchMillis % 60_000L) / 60_000f)
        else -> if (state.totalSeconds > 0) state.remainingSeconds.toFloat() / state.totalSeconds else 0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = if (state.mode == TimerMode.STOPWATCH) 50 else 500, easing = FastOutSlowInEasing),
        label = "deskClockProgress"
    )

    val formattedTime = when (state.mode) {
        TimerMode.STOPWATCH -> formatStopwatchMillis(state.stopwatchMillis)
        else -> formatCountdownSeconds(state.remainingSeconds)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "deskPulse")
    val ledAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(750), repeatMode = RepeatMode.Reverse),
        label = "ledAlpha"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        val isShortDesk = maxHeight < 380.dp
        val digitFontSize = when {
            maxHeight < 320.dp -> 52.sp
            isShortDesk -> 66.sp
            maxWidth >= 820.dp && maxHeight >= 460.dp -> 108.sp
            maxWidth >= 650.dp -> 84.sp
            else -> 64.sp
        }

        // Physical Desk Study Clock Chassis
        Surface(
            shape = RoundedCornerShape(if (isShortDesk) 24.dp else 32.dp),
            color = StudioChassis,
            border = BorderStroke(2.dp, accentColor.copy(alpha = 0.32f)),
            shadowElevation = 20.dp,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = if (isShortDesk) 16.dp else 24.dp,
                        vertical = if (isShortDesk) 10.dp else 16.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Bezel Hardware Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Status LED indicator
                        Surface(
                            shape = CircleShape,
                            color = if (state.isRunning) accentColor.copy(alpha = ledAlpha) else accentColor.copy(alpha = 0.3f),
                            modifier = Modifier.size(10.dp)
                        ) {}
                        val modeLabel = when (state.mode) {
                            TimerMode.POMODORO -> "POMODORO • ${state.pomodoroPhase.name.replace('_', ' ')}"
                            TimerMode.STOPWATCH -> "PRECISION STOPWATCH"
                            TimerMode.CUSTOM -> "CUSTOM TIMER (${state.totalSeconds / 60}M)"
                        }
                        Text(
                            text = modeLabel,
                            color = accentColor,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.6.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (state.completedSessionsCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = AccentBreak.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "${state.completedSessionsCount} DONE",
                                    color = AccentBreak,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = StudioSurfaceElevated,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onOpenSoundPicker)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = accentColor, modifier = Modifier.size(15.dp))
                                Text(
                                    text = soundPresetDisplayName(state),
                                    color = Color.White.copy(alpha = 0.85f),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(
                            onClick = onExitFullscreen,
                            modifier = Modifier.testTag("timer_fullscreen_exit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FullscreenExit,
                                contentDescription = stringResource(R.string.timer_exit_fullscreen),
                                tint = Color.White
                            )
                        }
                    }
                }

                // Centerpiece Huge Digital Clock Display + Sleek Horizontal Hardware Progress Track
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (isShortDesk) 8.dp else 14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AnimatedClockDigits(
                        timeText = formattedTime,
                        fontSize = digitFontSize,
                        textColor = Color.White,
                        animateDigits = state.mode != TimerMode.STOPWATCH,
                        modifier = Modifier.testTag("timer_fullscreen_display_text")
                    )

                    // Sleek Hardware LED Progress Track
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.74f)
                            .height(if (isShortDesk) 6.dp else 8.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedProgress)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(accentColor.copy(alpha = 0.65f), accentColor)
                                    )
                                )
                        )
                    }
                }

                // Bottom Desk-Clock Transport & Quick Mode Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Quick Mode + Phase pills (single horizontalScroll avoids nested infinite width crash)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ModeSelectorRow(
                            selectedMode = state.mode,
                            accentColor = accentColor,
                            onSelectMode = onSelectMode,
                            enableHorizontalScroll = false
                        )
                        if (state.mode == TimerMode.POMODORO) {
                            PomodoroPhaseChips(
                                selectedPhase = state.pomodoroPhase,
                                accentColor = accentColor,
                                onSelectPhase = onSelectPhase,
                                enableHorizontalScroll = false,
                                fillMaxWidth = false
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    TimerControlButtons(
                        mode = state.mode,
                        isRunning = state.isRunning,
                        accentColor = accentColor,
                        isCompact = isShortDesk,
                        onTogglePlayPause = onTogglePlayPause,
                        onReset = onReset,
                        onLap = onLap,
                        onEditCustom = onEditCustom
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedClockDigits(
    timeText: String,
    fontSize: TextUnit,
    textColor: Color,
    animateDigits: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        timeText.forEachIndexed { idx, ch ->
            val shouldAnimateChar = animateDigits && ch.isDigit()
            if (shouldAnimateChar) {
                AnimatedContent(
                    targetState = ch,
                    transitionSpec = {
                        (slideInVertically(animationSpec = tween(220)) { -it / 3 } + fadeIn(tween(180))) togetherWith
                            (slideOutVertically(animationSpec = tween(180)) { it / 3 } + fadeOut(tween(140)))
                    },
                    label = "clockDigit_$idx"
                ) { digitChar ->
                    Text(
                        text = digitChar.toString(),
                        color = textColor,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = fontSize,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp
                        ),
                        maxLines = 1
                    )
                }
            } else {
                Text(
                    text = ch.toString(),
                    color = if (ch == ':' || ch == '.') textColor.copy(alpha = 0.72f) else textColor,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = fontSize,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun StudyTimerTopBar(
    completedSessions: Int,
    alarmEnabled: Boolean,
    keepAwake: Boolean,
    isFullscreen: Boolean,
    accentColor: Color,
    onBackClick: () -> Unit,
    onToggleAlarm: () -> Unit,
    onOpenSoundPicker: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onToggleAwake: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(
            onClick = onBackClick,
            modifier = Modifier.testTag("study_timer_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                tint = Color.White
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.tool_study_timer),
                color = Color.White,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (completedSessions > 0) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = AccentBreak,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "$completedSessions focus completed",
                        color = AccentBreak,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onOpenSoundPicker,
                modifier = Modifier.testTag("study_timer_sound_picker_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = stringResource(R.string.timer_sound_title),
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onToggleFullscreen,
                modifier = Modifier.testTag("study_timer_fullscreen_button")
            ) {
                Icon(
                    imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                    contentDescription = stringResource(R.string.timer_fullscreen_mode),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(
                onClick = onToggleAwake,
                modifier = Modifier.testTag("study_timer_awake_toggle")
            ) {
                Icon(
                    imageVector = Icons.Rounded.WbSunny,
                    contentDescription = "Keep screen awake",
                    tint = if (keepAwake) accentColor else Color.White.copy(alpha = 0.4f),
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(
                onClick = onToggleAlarm,
                modifier = Modifier.testTag("study_timer_alarm_toggle")
            ) {
                Icon(
                    imageVector = if (alarmEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                    contentDescription = "Toggle alarm sound",
                    tint = if (alarmEnabled) accentColor else Color.White.copy(alpha = 0.4f),
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun SoundSummaryRowCard(
    state: StudyTimerState,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("timer_sound_summary_card")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.timer_sound_title),
                    color = Color.White.copy(alpha = 0.65f),
                    style = MaterialTheme.typography.labelSmall
                )
                Text(
                    text = if (state.alarmSoundEnabled) soundPresetDisplayName(state) else stringResource(R.string.timer_sound_muted),
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = stringResource(R.string.timer_sound_change),
                color = accentColor,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
private fun soundPresetDisplayName(state: StudyTimerState): String = when (state.soundPreset) {
    StudyTimerSoundPreset.CRYSTAL_CHIME -> stringResource(R.string.timer_sound_crystal)
    StudyTimerSoundPreset.WARM_BELL -> stringResource(R.string.timer_sound_bell)
    StudyTimerSoundPreset.SOFT_HARMONIC -> stringResource(R.string.timer_sound_harmonic)
    StudyTimerSoundPreset.CLASSIC_ALARM -> stringResource(R.string.timer_sound_classic)
    StudyTimerSoundPreset.CUSTOM_AUDIO -> state.customAudioName ?: stringResource(R.string.timer_sound_custom_file)
}

@Composable
private fun ModeSelectorRow(
    selectedMode: TimerMode,
    accentColor: Color,
    onSelectMode: (TimerMode) -> Unit,
    enableHorizontalScroll: Boolean = true
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioBorder)
    ) {
        val scrollModifier = if (enableHorizontalScroll) {
            Modifier.horizontalScroll(rememberScrollState())
        } else {
            Modifier
        }
        Row(
            modifier = scrollModifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val modes = listOf(
                TimerMode.POMODORO to R.string.pomodoro,
                TimerMode.STOPWATCH to R.string.stopwatch,
                TimerMode.CUSTOM to R.string.custom_timer
            )
            modes.forEach { (mode, labelRes) ->
                val isSelected = selectedMode == mode
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSelected) accentColor else Color.Transparent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onSelectMode(mode) }
                        .testTag("timer_mode_${mode.name.lowercase()}")
                ) {
                    Text(
                        text = stringResource(labelRes),
                        color = if (isSelected) Color.Black else Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PomodoroPhaseChips(
    selectedPhase: PomodoroPhase,
    accentColor: Color,
    onSelectPhase: (PomodoroPhase) -> Unit,
    enableHorizontalScroll: Boolean = true,
    fillMaxWidth: Boolean = true
) {
    val rowModifier = Modifier
        .let { if (fillMaxWidth) it.fillMaxWidth() else it }
        .let { if (enableHorizontalScroll) it.horizontalScroll(rememberScrollState()) else it }
    Row(
        modifier = rowModifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val phases = listOf(
            PomodoroPhase.FOCUS to R.string.pomodoro,
            PomodoroPhase.SHORT_BREAK to R.string.short_break,
            PomodoroPhase.LONG_BREAK to R.string.long_break
        )
        phases.forEach { (phase, labelRes) ->
            val isSelected = selectedPhase == phase
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected) accentColor.copy(alpha = 0.2f) else StudioSurfaceElevated,
                border = BorderStroke(1.dp, if (isSelected) accentColor else StudioBorder),
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectPhase(phase) }
                    .testTag("pomodoro_phase_${phase.name.lowercase()}")
            ) {
                Text(
                    text = "${stringResource(labelRes)} (${phase.defaultMinutes}m)",
                    color = if (isSelected) accentColor else Color.White.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    ),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun CustomDurationControls(
    totalMinutes: Int,
    isRunning: Boolean,
    accentColor: Color,
    onSelectPreset: (Int) -> Unit,
    onOpenDialog: () -> Unit
) {
    val quickPresets = listOf(15, 25, 45, 60)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        quickPresets.forEach { preset ->
            val isSelected = totalMinutes == preset
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected) accentColor.copy(alpha = 0.2f) else StudioSurfaceElevated,
                border = BorderStroke(1.dp, if (isSelected) accentColor else StudioBorder),
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = !isRunning) { onSelectPreset(preset) }
            ) {
                Text(
                    text = "${preset}m",
                    color = if (isSelected) accentColor else Color.White.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    ),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = accentColor.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .clickable(enabled = !isRunning) { onOpenDialog() }
                .testTag("custom_timer_edit_chip")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "${totalMinutes}m",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun SessionInfoCard(
    completedSessions: Int,
    accentColor: Color,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = accentColor.copy(alpha = 0.16f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (completedSessions == 1) {
                        "1 focus session completed"
                    } else {
                        "$completedSessions focus sessions completed"
                    },
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.68f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun TimerDialCanvas(
    state: StudyTimerState,
    accentColor: Color,
    dialSize: Dp,
    onDialClick: () -> Unit
) {
    val progress = when (state.mode) {
        TimerMode.STOPWATCH -> ((state.stopwatchMillis % 60_000L) / 60_000f)
        else -> if (state.totalSeconds > 0) state.remainingSeconds.toFloat() / state.totalSeconds else 0f
    }

    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = if (state.mode == TimerMode.STOPWATCH) 50 else 500, easing = FastOutSlowInEasing),
        label = "dialProgress"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (state.isRunning && state.mode != TimerMode.STOPWATCH && state.remainingSeconds <= 60) 1.03f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val formattedTime = when (state.mode) {
        TimerMode.STOPWATCH -> formatStopwatchMillis(state.stopwatchMillis)
        else -> formatCountdownSeconds(state.remainingSeconds)
    }

    val isUltraCompactDial = dialSize < 175.dp
    val isCompactDial = dialSize < 230.dp
    val timeFontSize = when {
        state.mode == TimerMode.STOPWATCH && isUltraCompactDial -> 22.sp
        state.mode == TimerMode.STOPWATCH && isCompactDial -> 30.sp
        state.mode == TimerMode.STOPWATCH -> 38.sp
        isUltraCompactDial -> 28.sp
        isCompactDial -> 38.sp
        else -> 48.sp
    }

    Box(
        modifier = Modifier
            .size(dialSize)
            .scale(pulseScale)
            .clip(CircleShape)
            .clickable(enabled = state.mode == TimerMode.CUSTOM && !state.isRunning, onClick = onDialClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            val strokeWidth = if (isCompactDial) 11.dp.toPx() else 13.dp.toPx()
            val diameter = size.minDimension
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = diameter / 2f

            // Precision 60 hardware tick marks inside bezel
            val tickOuter = radius - strokeWidth * 0.9f
            for (t in 0 until 60) {
                val isMajor = t % 5 == 0
                val angleRad = (-90.0 + t * 6.0) * (PI / 180.0)
                val innerR = tickOuter - if (isMajor) 8.dp.toPx() else 4.dp.toPx()
                val start = Offset(
                    x = center.x + (innerR * cos(angleRad)).toFloat(),
                    y = center.y + (innerR * sin(angleRad)).toFloat()
                )
                val end = Offset(
                    x = center.x + (tickOuter * cos(angleRad)).toFloat(),
                    y = center.y + (tickOuter * sin(angleRad)).toFloat()
                )
                drawLine(
                    color = Color.White.copy(alpha = if (isMajor) 0.25f else 0.10f),
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Background Track
            drawArc(
                color = Color.White.copy(alpha = 0.08f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Outer ambient glow ring
            drawArc(
                color = accentColor.copy(alpha = 0.16f),
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth + 10.dp.toPx(), cap = StrokeCap.Round)
            )

            // Foreground Progress Arc
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.7f),
                        accentColor,
                        accentColor
                    )
                ),
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Glowing active tip dot on the arc perimeter
            if (animatedProgress > 0.01f) {
                val tipAngle = (-90.0 + 360.0 * animatedProgress) * (PI / 180.0)
                val tipOffset = Offset(
                    x = center.x + (radius * cos(tipAngle)).toFloat(),
                    y = center.y + (radius * sin(tipAngle)).toFloat()
                )
                drawCircle(
                    color = Color.White,
                    radius = strokeWidth * 0.35f,
                    center = tipOffset
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedClockDigits(
                timeText = formattedTime,
                fontSize = timeFontSize,
                textColor = Color.White,
                animateDigits = state.mode != TimerMode.STOPWATCH,
                modifier = Modifier.testTag("timer_display_text")
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = when {
                    state.isRunning -> "ACTIVE"
                    state.isPaused -> "PAUSED"
                    state.mode == TimerMode.STOPWATCH -> "READY"
                    else -> "FOCUS READY"
                },
                color = accentColor,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.sp
                )
            )
        }
    }
}

@Composable
private fun TimerControlButtons(
    mode: TimerMode,
    isRunning: Boolean,
    accentColor: Color,
    isCompact: Boolean = false,
    onTogglePlayPause: () -> Unit,
    onReset: () -> Unit,
    onLap: () -> Unit,
    onEditCustom: () -> Unit
) {
    val secondarySize = if (isCompact) 44.dp else 52.dp
    val primarySize = if (isCompact) 54.dp else 68.dp
    val spacing = if (isCompact) 14.dp else 22.dp

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing)
    ) {
        FilledTonalIconButton(
            onClick = onReset,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = StudioSurface,
                contentColor = Color.White
            ),
            modifier = Modifier.size(secondarySize).testTag("timer_reset_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = stringResource(R.string.reset),
                modifier = Modifier.size(if (isCompact) 20.dp else 23.dp)
            )
        }

        Surface(
            shape = CircleShape,
            color = accentColor,
            shadowElevation = 14.dp,
            modifier = Modifier
                .size(primarySize)
                .clip(CircleShape)
                .clickable(onClick = onTogglePlayPause)
                .testTag("timer_play_pause_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isRunning) stringResource(R.string.pause) else stringResource(R.string.start),
                    tint = Color.Black,
                    modifier = Modifier.size(if (isCompact) 28.dp else 34.dp)
                )
            }
        }

        if (mode == TimerMode.STOPWATCH) {
            FilledTonalIconButton(
                onClick = onLap,
                enabled = isRunning,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = StudioSurface,
                    contentColor = accentColor,
                    disabledContainerColor = StudioSurface.copy(alpha = 0.4f),
                    disabledContentColor = Color.White.copy(alpha = 0.25f)
                ),
                modifier = Modifier.size(secondarySize).testTag("timer_lap_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Flag,
                    contentDescription = stringResource(R.string.lap),
                    modifier = Modifier.size(if (isCompact) 19.dp else 22.dp)
                )
            }
        } else if (mode == TimerMode.CUSTOM) {
            FilledTonalIconButton(
                onClick = onEditCustom,
                enabled = !isRunning,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = StudioSurface,
                    contentColor = accentColor,
                    disabledContainerColor = StudioSurface.copy(alpha = 0.4f),
                    disabledContentColor = Color.White.copy(alpha = 0.25f)
                ),
                modifier = Modifier.size(secondarySize).testTag("timer_edit_custom_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.custom_timer_dialog_title),
                    modifier = Modifier.size(if (isCompact) 19.dp else 22.dp)
                )
            }
        } else {
            Spacer(modifier = Modifier.size(secondarySize))
        }
    }
}

@Composable
private fun StopwatchLapsCard(
    laps: List<LapRecord>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioBorder),
        modifier = modifier
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(laps, key = { it.lapNumber }) { lap ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${stringResource(R.string.lap)} ${lap.lapNumber}",
                        color = accentColor,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "+${formatStopwatchMillis(lap.lapTimeMillis)}",
                        color = Color.White.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
                    )
                    Text(
                        text = formatStopwatchMillis(lap.totalTimeMillis),
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomDurationDialog(
    currentMinutes: Int,
    accentColor: Color,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var sliderMinutes by remember { mutableFloatStateOf(currentMinutes.toFloat()) }
    val presets = listOf(10, 20, 30, 45, 60, 90)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Timer, contentDescription = null, tint = accentColor)
                Text(
                    text = stringResource(R.string.custom_timer_dialog_title),
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "${sliderMinutes.roundToInt()} min",
                    color = accentColor,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                )
                Slider(
                    value = sliderMinutes,
                    onValueChange = { sliderMinutes = it },
                    valueRange = 1f..180f,
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = Color.White.copy(alpha = 0.15f)
                    )
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        val isPicked = sliderMinutes.roundToInt() == preset
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isPicked) accentColor.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.08f),
                            border = if (isPicked) BorderStroke(1.dp, accentColor) else null,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { sliderMinutes = preset.toFloat() }
                        ) {
                            Text(
                                text = "${preset}m",
                                color = if (isPicked) accentColor else Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(sliderMinutes.roundToInt()) },
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.Black),
                modifier = Modifier.testTag("custom_timer_confirm")
            ) {
                Text(stringResource(R.string.save), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = Color.White.copy(alpha = 0.7f))
            }
        }
    )
}

@Composable
private fun AlarmSoundPickerDialog(
    state: StudyTimerState,
    accentColor: Color,
    onSelectPreset: (StudyTimerSoundPreset) -> Unit,
    onPreviewPreset: (StudyTimerSoundPreset) -> Unit,
    onPickPhoneAudio: () -> Unit,
    onDismiss: () -> Unit
) {
    val builtInPresets = listOf(
        StudyTimerSoundPreset.CRYSTAL_CHIME to R.string.timer_sound_crystal,
        StudyTimerSoundPreset.WARM_BELL to R.string.timer_sound_bell,
        StudyTimerSoundPreset.SOFT_HARMONIC to R.string.timer_sound_harmonic,
        StudyTimerSoundPreset.CLASSIC_ALARM to R.string.timer_sound_classic
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = accentColor)
                Text(
                    text = stringResource(R.string.timer_sound_dialog_title),
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                builtInPresets.forEach { (preset, labelRes) ->
                    val selected = state.soundPreset == preset
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) accentColor.copy(alpha = 0.16f) else StudioSurfaceElevated,
                        border = BorderStroke(1.dp, if (selected) accentColor else StudioBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectPreset(preset) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (selected) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (selected) accentColor else Color.White.copy(alpha = 0.5f),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(labelRes),
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onPreviewPreset(preset) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VolumeUp,
                                    contentDescription = stringResource(R.string.timer_sound_preview),
                                    tint = accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Custom Phone Audio File Picker
                val customSelected = state.soundPreset == StudyTimerSoundPreset.CUSTOM_AUDIO && !state.customAudioUri.isNullOrBlank()
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (customSelected) accentColor.copy(alpha = 0.16f) else StudioSurfaceElevated,
                    border = BorderStroke(1.dp, if (customSelected) accentColor else StudioBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            if (!state.customAudioUri.isNullOrBlank()) {
                                onSelectPreset(StudyTimerSoundPreset.CUSTOM_AUDIO)
                            } else {
                                onPickPhoneAudio()
                            }
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (customSelected) Icons.Rounded.RadioButtonChecked else Icons.Rounded.AudioFile,
                                contentDescription = null,
                                tint = if (customSelected) accentColor else Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.timer_sound_custom_file),
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (customSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                                if (!state.customAudioName.isNullOrBlank()) {
                                    Text(
                                        text = state.customAudioName,
                                        color = accentColor,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (!state.customAudioUri.isNullOrBlank()) {
                                IconButton(
                                    onClick = { onPreviewPreset(StudyTimerSoundPreset.CUSTOM_AUDIO) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VolumeUp,
                                        contentDescription = stringResource(R.string.timer_sound_preview),
                                        tint = accentColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onPickPhoneAudio,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.fillMaxWidth().testTag("timer_pick_custom_audio_button")
                        ) {
                            Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.timer_sound_choose_phone),
                                color = accentColor,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.Black)
            ) {
                Text(stringResource(R.string.done), fontWeight = FontWeight.Bold)
            }
        }
    )
}

private fun formatCountdownSeconds(totalSecs: Int): String {
    val hours = totalSecs / 3600
    val mins = (totalSecs % 3600) / 60
    val secs = totalSecs % 60
    return if (hours > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

private fun formatStopwatchMillis(millis: Long): String {
    val totalSeconds = millis / 1000L
    val mins = totalSeconds / 60L
    val secs = totalSeconds % 60L
    val hundredths = (millis % 1000L) / 10L
    return String.format(Locale.US, "%02d:%02d.%02d", mins, secs, hundredths)
}
