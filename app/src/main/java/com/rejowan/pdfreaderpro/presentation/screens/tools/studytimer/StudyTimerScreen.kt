package com.rejowan.pdfreaderpro.presentation.screens.tools.studytimer

import android.app.Activity
import android.view.WindowManager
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.rejowan.pdfreaderpro.R
import org.koin.androidx.compose.koinViewModel
import java.util.Locale
import kotlin.math.roundToInt

private val StudioBg = Color(0xFF0A0E17)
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
    var showCustomDialog by remember { mutableStateOf(false) }

    // Keep screen awake when active & enabled
    DisposableEffect(state.keepScreenAwake, state.isRunning) {
        val window = (context as? Activity)?.window
        if (state.keepScreenAwake && state.isRunning) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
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
                        activeAccent.copy(alpha = 0.14f),
                        StudioBg,
                        Color(0xFF06090F)
                    ),
                    radius = 1400f
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            val isLandscapeWide = maxWidth >= 600.dp && maxWidth > maxHeight

            if (isLandscapeWide) {
                val dialSize = minOf(maxHeight * 0.56f, 250.dp).coerceAtLeast(180.dp)
                Column(modifier = Modifier.fillMaxSize()) {
                    StudyTimerTopBar(
                        completedSessions = state.completedSessionsCount,
                        alarmEnabled = state.alarmSoundEnabled,
                        keepAwake = state.keepScreenAwake,
                        accentColor = activeAccent,
                        onBackClick = { navController.popBackStack() },
                        onToggleAlarm = { viewModel.toggleAlarmSound() },
                        onToggleAwake = { viewModel.toggleKeepScreenAwake() }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left Pane: Dial + Transport Controls
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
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

                            Spacer(modifier = Modifier.height(16.dp))

                            TimerControlButtons(
                                mode = state.mode,
                                isRunning = state.isRunning,
                                accentColor = activeAccent,
                                onTogglePlayPause = { viewModel.togglePlayPause() },
                                onReset = { viewModel.reset() },
                                onLap = { viewModel.recordLap() },
                                onEditCustom = { showCustomDialog = true }
                            )
                        }

                        // Right Pane: Mode, Presets, Session Summary & Laps
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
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
                                                .heightIn(min = 120.dp, max = 240.dp)
                                        )
                                    } else {
                                        SessionInfoCard(
                                            completedSessions = state.completedSessionsCount,
                                            accentColor = activeAccent,
                                            subtitle = "Tap Play to track elapsed time and use Flag to mark laps."
                                        )
                                    }
                                }
                            }

                            if (state.mode != TimerMode.STOPWATCH || state.laps.isNotEmpty()) {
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
                        accentColor = activeAccent,
                        onBackClick = { navController.popBackStack() },
                        onToggleAlarm = { viewModel.toggleAlarmSound() },
                        onToggleAwake = { viewModel.toggleKeepScreenAwake() }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    ModeSelectorRow(
                        selectedMode = state.mode,
                        accentColor = activeAccent,
                        onSelectMode = { viewModel.setMode(it) }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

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

                    Spacer(modifier = Modifier.height(14.dp))

                    AnimatedVisibility(
                        visible = state.mode == TimerMode.STOPWATCH && state.laps.isNotEmpty(),
                        modifier = Modifier.weight(1.1f, fill = false)
                    ) {
                        StopwatchLapsCard(
                            laps = state.laps,
                            accentColor = activeAccent,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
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
}

@Composable
private fun StudyTimerTopBar(
    completedSessions: Int,
    alarmEnabled: Boolean,
    keepAwake: Boolean,
    accentColor: Color,
    onBackClick: () -> Unit,
    onToggleAlarm: () -> Unit,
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

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.tool_study_timer),
                color = Color.White,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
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
                onClick = onToggleAwake,
                modifier = Modifier.testTag("study_timer_awake_toggle")
            ) {
                Icon(
                    imageVector = Icons.Rounded.WbSunny,
                    contentDescription = "Keep screen awake",
                    tint = if (keepAwake) accentColor else Color.White.copy(alpha = 0.4f),
                    modifier = Modifier.size(20.dp)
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
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ModeSelectorRow(
    selectedMode: TimerMode,
    accentColor: Color,
    onSelectMode: (TimerMode) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioBorder)
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(4.dp),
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
    onSelectPhase: (PomodoroPhase) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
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

    val isCompactDial = dialSize < 230.dp
    val timeFontSize = when {
        state.mode == TimerMode.STOPWATCH && isCompactDial -> 32.sp
        state.mode == TimerMode.STOPWATCH -> 40.sp
        isCompactDial -> 38.sp
        else -> 50.sp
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
            val strokeWidth = if (isCompactDial) 11.dp.toPx() else 14.dp.toPx()
            val diameter = size.minDimension
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)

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
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = formattedTime,
                color = Color.White,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = timeFontSize,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp
                ),
                maxLines = 1,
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
    onTogglePlayPause: () -> Unit,
    onReset: () -> Unit,
    onLap: () -> Unit,
    onEditCustom: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Reset Button
        FilledTonalIconButton(
            onClick = onReset,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = StudioSurface,
                contentColor = Color.White
            ),
            modifier = Modifier.size(54.dp).testTag("timer_reset_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = stringResource(R.string.reset),
                modifier = Modifier.size(24.dp)
            )
        }

        // Play / Pause Primary FAB
        Surface(
            shape = CircleShape,
            color = accentColor,
            shadowElevation = 14.dp,
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .clickable(onClick = onTogglePlayPause)
                .testTag("timer_play_pause_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isRunning) stringResource(R.string.pause) else stringResource(R.string.start),
                    tint = Color.Black,
                    modifier = Modifier.size(36.dp)
                )
            }
        }

        // Context-specific right action: Lap (Stopwatch) or Edit Time (Custom) or balanced Spacer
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
                modifier = Modifier.size(54.dp).testTag("timer_lap_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Flag,
                    contentDescription = stringResource(R.string.lap),
                    modifier = Modifier.size(22.dp)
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
                modifier = Modifier.size(54.dp).testTag("timer_edit_custom_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.custom_timer_dialog_title),
                    modifier = Modifier.size(22.dp)
                )
            }
        } else {
            Spacer(modifier = Modifier.size(54.dp))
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
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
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
