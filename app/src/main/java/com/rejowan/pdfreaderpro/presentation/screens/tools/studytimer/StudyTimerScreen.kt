package com.rejowan.pdfreaderpro.presentation.screens.tools.studytimer

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.media.RingtoneManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.navigation.NavController
import com.rejowan.pdfreaderpro.data.local.AiPreferencesStore
import com.rejowan.pdfreaderpro.data.local.StudyDayStats
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import java.time.LocalDate
import java.util.Locale

private enum class TimerMode(val label: String, val focusMin: Int, val breakMin: Int) {
    POMODORO("Pomodoro", 25, 5),
    SHORT("Short", 15, 3),
    LONG("Deep", 50, 10),
    CUSTOM("Custom", 25, 5)
}

private enum class Phase { FOCUS, BREAK }

private enum class ToolTab(val label: String) {
    TIMER("Timer"),
    STOPWATCH("Stopwatch")
}

private val BgTop = Color(0xFF0B1020)
private val BgMid = Color(0xFF1A1446)
private val BgBottom = Color(0xFF2A1B5E)

private val FocusAccent = Color(0xFF38BDF8)
private val FocusAccent2 = Color(0xFF6366F1)
private val BreakAccent = Color(0xFFA78BFA)
private val BreakAccent2 = Color(0xFFF472B6)
private val StopwatchAccent = Color(0xFF34D399)
private val StopwatchAccent2 = Color(0xFF22D3EE)

private val TabularNumbers = TextStyle(fontFeatureSettings = "tnum")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyTimerScreen(
    navController: NavController
) {
    val aiStore = koinInject<AiPreferencesStore>()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val view = LocalView.current
    val configuration = LocalConfiguration.current
    val scope = rememberCoroutineScope()
    val stats by aiStore.studyDayStats.collectAsState(initial = StudyDayStats())
    val today = remember { LocalDate.now().toString() }
    val todaySeconds = if (stats.dayKey == today) stats.focusedSeconds else 0L

    // The timer is designed as a TV-facing teacher display. Keep this behavior
    // scoped to this route and restore the user's previous app/window state on exit.
    DisposableEffect(activity, view) {
        if (activity == null) return@DisposableEffect onDispose { }

        val previousOrientation = activity.requestedOrientation
        val hadKeepScreenOn =
            activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0
        val previousSystemBarsBehavior =
            WindowCompat.getInsetsController(activity.window, view).systemBarsBehavior
        val systemBarsWereVisible = view.rootWindowInsets
            ?.let { WindowInsetsCompat.toWindowInsetsCompat(it) }
            ?.isVisible(WindowInsetsCompat.Type.systemBars()) ?: true
        val insetsController = WindowCompat.getInsetsController(activity.window, view)

        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        insetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            activity.requestedOrientation = previousOrientation
            if (!hadKeepScreenOn) {
                activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            insetsController.systemBarsBehavior = previousSystemBarsBehavior
            if (systemBarsWereVisible) {
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            } else {
                insetsController.hide(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // ---- Shared state -------------------------------------------------------------------
    var tab by remember { mutableStateOf(ToolTab.TIMER) }

    // ---- Countdown timer state ----------------------------------------------------------
    var mode by remember { mutableStateOf(TimerMode.POMODORO) }
    var phase by remember { mutableStateOf(Phase.FOCUS) }
    var customFocus by remember { mutableIntStateOf(25) }
    var customBreak by remember { mutableIntStateOf(5) }
    var totalSeconds by remember { mutableIntStateOf(TimerMode.POMODORO.focusMin * 60) }
    var remaining by remember { mutableIntStateOf(totalSeconds) }
    var running by remember { mutableStateOf(false) }
    var sessionFocusAccrued by remember { mutableLongStateOf(0L) }
    var completedFocus by remember { mutableIntStateOf(0) }

    // ---- Stopwatch state ----------------------------------------------------------------
    var swRunning by remember { mutableStateOf(false) }
    var swElapsedMs by remember { mutableLongStateOf(0L) }
    var swCredited by remember { mutableLongStateOf(0L) }
    val laps = remember { mutableStateListOf<Long>() }

    fun focusMinutes(): Int = if (mode == TimerMode.CUSTOM) customFocus else mode.focusMin

    fun breakMinutes(): Int = if (mode == TimerMode.CUSTOM) customBreak else mode.breakMin

    fun goToPhase(next: Phase) {
        phase = next
        totalSeconds = if (next == Phase.FOCUS) focusMinutes() * 60 else breakMinutes() * 60
        remaining = totalSeconds
    }

    fun creditFocus() {
        if (sessionFocusAccrued > 0) {
            val add = sessionFocusAccrued
            sessionFocusAccrued = 0
            scope.launch { aiStore.addFocusedSeconds(add, today) }
        }
    }

    fun creditStopwatch() {
        val seconds = swElapsedMs / 1000L
        val add = seconds - swCredited
        if (add > 0) {
            swCredited = seconds
            scope.launch { aiStore.addFocusedSeconds(add, today) }
        }
    }

    fun applyMode(newMode: TimerMode) {
        creditFocus()
        mode = newMode
        running = false
        goToPhase(Phase.FOCUS)
    }

    fun resetTimer() {
        creditFocus()
        running = false
        goToPhase(phase)
    }

    fun skipPhase() {
        running = false
        if (phase == Phase.FOCUS) {
            creditFocus()
            goToPhase(Phase.BREAK)
        } else {
            goToPhase(Phase.FOCUS)
        }
    }

    fun resetStopwatch() {
        swRunning = false
        creditStopwatch()
        swElapsedMs = 0L
        swCredited = 0L
        laps.clear()
    }

    fun ringAlarm() {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val tone = RingtoneManager.getRingtone(context, uri)
            tone?.play()
            scope.launch {
                delay(2500)
                runCatching { tone?.stop() }
            }
        } catch (_: Throwable) {
        }
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= 31) {
                val vm = context.getSystemService(VibratorManager::class.java)
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Vibrator::class.java)
            }
            vibrator?.vibrate(VibrationEffect.createOneShot(400, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (_: Throwable) {
        }
    }

    // Countdown driven by the monotonic clock so it never drifts, even when frames are delayed.
    LaunchedEffect(running, phase) {
        if (!running) return@LaunchedEffect
        val startedAt = SystemClock.elapsedRealtime()
        val startRemaining = remaining
        while (running && remaining > 0) {
            delay(200)
            val elapsed = ((SystemClock.elapsedRealtime() - startedAt) / 1000L).toInt()
            val next = (startRemaining - elapsed).coerceAtLeast(0)
            if (next != remaining) {
                val delta = remaining - next
                remaining = next
                if (phase == Phase.FOCUS) sessionFocusAccrued += delta
            }
        }
        if (running && remaining <= 0) {
            running = false
            ringAlarm()
            if (phase == Phase.FOCUS) {
                completedFocus += 1
                creditFocus()
                goToPhase(Phase.BREAK)
            } else {
                goToPhase(Phase.FOCUS)
            }
        }
    }

    // Stopwatch with centisecond precision.
    LaunchedEffect(swRunning) {
        if (!swRunning) return@LaunchedEffect
        val base = SystemClock.elapsedRealtime() - swElapsedMs
        while (swRunning) {
            swElapsedMs = SystemClock.elapsedRealtime() - base
            delay(16)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            creditFocus()
            creditStopwatch()
        }
    }

    val timerProgress = if (totalSeconds == 0) 0f else 1f - (remaining.toFloat() / totalSeconds.toFloat())
    val animatedProgress by animateFloatAsState(timerProgress, label = "timer_progress")

    val accent by animateColorAsState(
        targetValue = when {
            tab == ToolTab.STOPWATCH -> StopwatchAccent
            phase == Phase.FOCUS -> FocusAccent
            else -> BreakAccent
        },
        label = "accent"
    )
    val accent2 by animateColorAsState(
        targetValue = when {
            tab == ToolTab.STOPWATCH -> StopwatchAccent2
            phase == Phase.FOCUS -> FocusAccent2
            else -> BreakAccent2
        },
        label = "accent2"
    )

    // ---- Reusable pieces that read the state above --------------------------------------
    @Composable
    fun StatusChip() {
        val text = when {
            tab == ToolTab.STOPWATCH -> if (swRunning) "RUNNING" else "STOPWATCH"
            phase == Phase.FOCUS -> "FOCUS SESSION"
            else -> "BREAK TIME"
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = accent.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
        ) {
            Text(
                text = text,
                color = accent,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }
    }

    @Composable
    fun TodayChip() {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.07f))
                .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Today  ${formatDuration(todaySeconds + sessionFocusAccrued)}",
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium
            )
        }
    }

    @Composable
    fun DialArea(diameter: Dp) {
        Crossfade(targetState = tab, label = "dial_crossfade") { current ->
            if (current == ToolTab.TIMER) {
                PremiumDial(
                    diameter = diameter,
                    progress = { animatedProgress },
                    accent = accent,
                    accent2 = accent2,
                    active = running
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatClock(remaining),
                            color = Color.White,
                            style = TabularNumbers.copy(
                                fontSize = (diameter.value * 0.21f).sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = "${totalSeconds / 60} min",
                            color = Color.White.copy(alpha = 0.55f),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            } else {
                PremiumDial(
                    diameter = diameter,
                    progress = { (swElapsedMs % 60_000L) / 60_000f },
                    accent = accent,
                    accent2 = accent2,
                    active = swRunning
                ) {
                    val ms = swElapsedMs
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = formatStopwatchMain(ms),
                            color = Color.White,
                            style = TabularNumbers.copy(
                                fontSize = (diameter.value * 0.17f).sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = formatCentis(ms),
                            color = Color.White.copy(alpha = 0.6f),
                            style = TabularNumbers.copy(
                                fontSize = (diameter.value * 0.085f).sp,
                                fontWeight = FontWeight.Medium
                            ),
                            modifier = Modifier.padding(bottom = (diameter.value * 0.012f).dp)
                        )
                    }
                }
            }
        }
    }

    @Composable
    fun TimerSettings() {
        Text(
            "SESSION LENGTH",
            color = Color.White.copy(alpha = 0.6f),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.horizontalScrollCompat(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TimerMode.entries.forEach { m ->
                ModePill(
                    label = m.label,
                    selected = mode == m,
                    accent = accent,
                    onClick = { applyMode(m) }
                )
            }
        }

        if (mode == TimerMode.CUSTOM) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MinuteStepper(
                    label = "Focus",
                    value = customFocus,
                    min = 1,
                    max = 180,
                    step = 5,
                    modifier = Modifier.weight(1f),
                    onChange = {
                        customFocus = it
                        if (!running && phase == Phase.FOCUS) goToPhase(Phase.FOCUS)
                    }
                )
                MinuteStepper(
                    label = "Break",
                    value = customBreak,
                    min = 1,
                    max = 60,
                    step = 1,
                    modifier = Modifier.weight(1f),
                    onChange = {
                        customBreak = it
                        if (!running && phase == Phase.BREAK) goToPhase(Phase.BREAK)
                    }
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val filled = if (completedFocus == 0) 0 else ((completedFocus - 1) % 4) + 1
            repeat(4) { index ->
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (index < filled) accent else Color.White.copy(alpha = 0.16f))
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = if (completedFocus == 0) "No sessions yet" else "$completedFocus completed",
                color = Color.White.copy(alpha = 0.6f),
                style = MaterialTheme.typography.labelMedium
            )
        }
    }

    @Composable
    fun TimerControls(buttonSize: Dp) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconButton(
                icon = Icons.Rounded.Refresh,
                description = "Reset",
                onClick = { resetTimer() },
                size = 56.dp
            )
            PrimaryRoundButton(
                icon = if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                description = if (running) "Pause" else "Start",
                onClick = { running = !running },
                accent = accent,
                accent2 = accent2,
                size = buttonSize
            )
            GlassIconButton(
                icon = Icons.Rounded.SkipNext,
                description = "Skip",
                onClick = { skipPhase() },
                size = 56.dp
            )
        }
    }

    @Composable
    fun StopwatchControls(buttonSize: Dp) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconButton(
                icon = Icons.Rounded.Refresh,
                description = "Reset",
                onClick = { resetStopwatch() },
                size = 56.dp,
                enabled = swElapsedMs > 0L
            )
            PrimaryRoundButton(
                icon = if (swRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                description = if (swRunning) "Pause" else "Start",
                onClick = {
                    if (swRunning) {
                        swRunning = false
                        creditStopwatch()
                    } else {
                        swRunning = true
                    }
                },
                accent = accent,
                accent2 = accent2,
                size = buttonSize
            )
            GlassIconButton(
                icon = Icons.Rounded.Flag,
                description = "Lap",
                onClick = { laps.add(swElapsedMs) },
                size = 56.dp,
                enabled = swRunning
            )
        }
    }

    // ---- Screen -------------------------------------------------------------------------
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Study Timer", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(BgTop, BgMid, BgBottom)))
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.20f), Color.Transparent),
                            center = Offset(size.width * 0.18f, size.height * 0.20f),
                            radius = size.minDimension * 0.75f
                        ),
                        radius = size.minDimension * 0.75f,
                        center = Offset(size.width * 0.18f, size.height * 0.20f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accent2.copy(alpha = 0.16f), Color.Transparent),
                            center = Offset(size.width * 0.88f, size.height * 0.85f),
                            radius = size.minDimension * 0.7f
                        ),
                        radius = size.minDimension * 0.7f,
                        center = Offset(size.width * 0.88f, size.height * 0.85f)
                    )
                }
                .padding(padding)
        ) {
            val landscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            if (landscape) {
                val dialSize = (maxHeight - 56.dp).coerceIn(150.dp, 320.dp)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        StatusChip()
                        DialArea(dialSize)
                        TodayChip()
                    }

                    Column(
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(start = 24.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        ToolTabSwitcher(selected = tab, onSelect = { tab = it })
                        Spacer(Modifier.height(18.dp))
                        if (tab == ToolTab.TIMER) {
                            TimerSettings()
                            Spacer(Modifier.height(18.dp))
                            TimerControls(buttonSize = 72.dp)
                        } else {
                            StopwatchControls(buttonSize = 72.dp)
                            Spacer(Modifier.height(14.dp))
                            LapList(
                                laps = laps,
                                accent = accent,
                                modifier = Modifier.heightIn(max = 150.dp)
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ToolTabSwitcher(selected = tab, onSelect = { tab = it })
                    Spacer(Modifier.height(18.dp))
                    StatusChip()
                    Spacer(Modifier.height(18.dp))
                    DialArea(268.dp)
                    Spacer(Modifier.height(16.dp))
                    TodayChip()
                    Spacer(Modifier.height(22.dp))
                    if (tab == ToolTab.TIMER) {
                        Column(modifier = Modifier.fillMaxWidth()) { TimerSettings() }
                        Spacer(Modifier.height(22.dp))
                        TimerControls(buttonSize = 76.dp)
                    } else {
                        StopwatchControls(buttonSize = 76.dp)
                        Spacer(Modifier.height(16.dp))
                        LapList(
                            laps = laps,
                            accent = accent,
                            modifier = Modifier.heightIn(max = 220.dp)
                        )
                    }
                    Spacer(Modifier.height(32.dp))
                }
            }
        }
    }
}

// ---- Components -----------------------------------------------------------------------------

@Composable
private fun PremiumDial(
    diameter: Dp,
    progress: () -> Float,
    accent: Color,
    accent2: Color,
    active: Boolean,
    content: @Composable () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "dial_breath")
    val breath = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(diameter)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val p = progress().coerceIn(0f, 1f)
            val c = Offset(size.width / 2f, size.height / 2f)
            val stroke = size.minDimension * 0.055f
            val ringRadius = size.minDimension / 2f - stroke / 2f - 2.dp.toPx()
            val glowAlpha = if (active) 0.16f + 0.14f * breath.value else 0.12f

            // Ambient glow.
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = glowAlpha), Color.Transparent),
                    center = c,
                    radius = size.minDimension / 2f
                ),
                radius = size.minDimension / 2f,
                center = c
            )

            // Frosted inner disc.
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.02f)),
                    center = c,
                    radius = ringRadius
                ),
                radius = ringRadius - stroke * 0.9f,
                center = c
            )

            // Tick marks: elapsed ticks light up in the accent colour.
            val tickOuter = ringRadius - stroke / 2f - 6.dp.toPx()
            for (i in 0 until 60) {
                val major = i % 5 == 0
                val len = if (major) 9.dp.toPx() else 4.dp.toPx()
                val rad = (i * 6f - 90f) * (PI.toFloat() / 180f)
                val reached = i / 60f <= p && p > 0f
                drawLine(
                    color = if (reached) accent.copy(alpha = 0.9f) else Color.White.copy(alpha = if (major) 0.28f else 0.14f),
                    start = Offset(c.x + tickOuter * cos(rad), c.y + tickOuter * sin(rad)),
                    end = Offset(c.x + (tickOuter - len) * cos(rad), c.y + (tickOuter - len) * sin(rad)),
                    strokeWidth = if (major) 2.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Track.
            drawCircle(
                color = Color.White.copy(alpha = 0.09f),
                radius = ringRadius,
                center = c,
                style = Stroke(width = stroke)
            )

            // Progress arc with a gradient that follows the sweep.
            if (p > 0f) {
                val sweep = Brush.sweepGradient(
                    0f to accent2,
                    p.coerceAtLeast(0.02f) to accent,
                    1f to accent,
                    center = c
                )
                rotate(degrees = -90f, pivot = c) {
                    drawArc(
                        brush = sweep,
                        startAngle = 0f,
                        sweepAngle = 360f * p,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                        topLeft = Offset(c.x - ringRadius, c.y - ringRadius),
                        size = Size(ringRadius * 2f, ringRadius * 2f)
                    )
                }

                // Glowing head.
                val headRad = (360f * p - 90f) * (PI.toFloat() / 180f)
                val head = Offset(c.x + ringRadius * cos(headRad), c.y + ringRadius * sin(headRad))
                drawCircle(color = accent.copy(alpha = 0.35f), radius = stroke * 0.95f, center = head)
                drawCircle(color = Color.White, radius = stroke * 0.32f, center = head)
            }
        }
        content()
    }
}

@Composable
private fun ToolTabSwitcher(selected: ToolTab, onSelect: (ToolTab) -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(50))
            .padding(4.dp)
    ) {
        ToolTab.entries.forEach { t ->
            val isSelected = t == selected
            val bg by animateColorAsState(
                targetValue = if (isSelected) Color.White.copy(alpha = 0.18f) else Color.Transparent,
                label = "tab_bg"
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(bg)
                    .clickable { onSelect(t) }
                    .padding(horizontal = 18.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (t == ToolTab.TIMER) Icons.Rounded.HourglassEmpty else Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = if (isSelected) 1f else 0.55f),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = t.label,
                    color = Color.White.copy(alpha = if (isSelected) 1f else 0.6f),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun ModePill(label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    val bg by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.07f),
        label = "pill_bg"
    )
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(
                width = 1.dp,
                color = if (selected) accent.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.10f),
                shape = RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.7f),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun MinuteStepper(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    step: Int,
    modifier: Modifier = Modifier,
    onChange: (Int) -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(18.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label.uppercase(Locale.US),
            color = Color.White.copy(alpha = 0.55f),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassIconButton(
                icon = Icons.Rounded.Remove,
                description = "Decrease $label",
                onClick = { onChange((value - step).coerceAtLeast(min)) },
                size = 36.dp,
                enabled = value > min
            )
            Text(
                text = "$value",
                color = Color.White,
                style = TabularNumbers.copy(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
                modifier = Modifier.widthIn(min = 36.dp),
                textAlign = TextAlign.Center
            )
            GlassIconButton(
                icon = Icons.Rounded.Add,
                description = "Increase $label",
                onClick = { onChange((value + step).coerceAtMost(max)) },
                size = 36.dp,
                enabled = value < max
            )
        }
        Text(
            text = "min",
            color = Color.White.copy(alpha = 0.45f),
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
private fun GlassIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    enabled: Boolean = true
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Color.White.copy(alpha = if (enabled) 1f else 0.3f),
            modifier = Modifier.size(size * 0.45f)
        )
    }
}

@Composable
private fun PrimaryRoundButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    accent: Color,
    accent2: Color,
    size: Dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .shadow(
                elevation = 18.dp,
                shape = CircleShape,
                ambientColor = accent,
                spotColor = accent
            )
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(accent2, accent)))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Color.White,
            modifier = Modifier.size(size * 0.48f)
        )
    }
}

@Composable
private fun LapList(laps: List<Long>, accent: Color, modifier: Modifier = Modifier) {
    if (laps.isEmpty()) return
    val lapTimes = laps.mapIndexed { i, t -> t - (if (i == 0) 0L else laps[i - 1]) }
    val best = if (lapTimes.size >= 3) lapTimes.min() else null
    val worst = if (lapTimes.size >= 3) lapTimes.max() else null

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(18.dp))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        for (index in lapTimes.indices.reversed()) {
            val lapTime = lapTimes[index]
            val tint = when (lapTime) {
                best -> Color(0xFF4ADE80)
                worst -> Color(0xFFF87171)
                else -> Color.White
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Lap ${index + 1}",
                    color = accent,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = formatLap(lapTime),
                    color = tint,
                    style = TabularNumbers.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium),
                    modifier = Modifier.padding(end = 16.dp)
                )
                Text(
                    text = formatLap(laps[index]),
                    color = Color.White.copy(alpha = 0.5f),
                    style = TabularNumbers.copy(fontSize = 14.sp)
                )
            }
        }
    }
}

// Horizontal scroll that tolerates being used inside a vertically scrolling parent.
@Composable
private fun Modifier.horizontalScrollCompat(): Modifier =
    this.then(Modifier.horizontalScroll(rememberScrollState()))

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun formatClock(totalSec: Int): String {
    val m = totalSec / 60
    val s = totalSec % 60
    return String.format(Locale.US, "%02d:%02d", m, s)
}

private fun formatStopwatchMain(ms: Long): String {
    val totalSec = ms / 1000L
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%02d:%02d", m, s)
    }
}

private fun formatCentis(ms: Long): String = String.format(Locale.US, ".%02d", (ms % 1000L) / 10L)

private fun formatLap(ms: Long): String = formatStopwatchMain(ms) + formatCentis(ms)

private fun formatDuration(totalSec: Long): String {
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    return if (h > 0) "${h}h ${m}m" else "${m}m"
}
