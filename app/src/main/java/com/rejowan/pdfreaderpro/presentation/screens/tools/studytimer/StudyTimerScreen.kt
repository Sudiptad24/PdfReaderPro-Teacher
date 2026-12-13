package com.rejowan.pdfreaderpro.presentation.screens.tools.studytimer

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.rejowan.pdfreaderpro.data.local.AiPreferencesStore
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
    val stats by aiStore.studyDayStats.collectAsState(
        initial = com.rejowan.pdfreaderpro.data.local.StudyDayStats()
    )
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

    var mode by remember { mutableStateOf(TimerMode.POMODORO) }
    var phase by remember { mutableStateOf(Phase.FOCUS) }
    var customFocus by remember { mutableStateOf("25") }
    var customBreak by remember { mutableStateOf("5") }
    var totalSeconds by remember { mutableIntStateOf(mode.focusMin * 60) }
    var remaining by remember { mutableIntStateOf(totalSeconds) }
    var running by remember { mutableStateOf(false) }
    var sessionFocusAccrued by remember { mutableLongStateOf(0L) }

    fun focusMinutes(): Int =
        if (mode == TimerMode.CUSTOM) customFocus.toIntOrNull()?.coerceIn(1, 180) ?: 25 else mode.focusMin

    fun breakMinutes(): Int =
        if (mode == TimerMode.CUSTOM) customBreak.toIntOrNull()?.coerceIn(1, 60) ?: 5 else mode.breakMin

    fun applyMode(newMode: TimerMode) {
        mode = newMode
        phase = Phase.FOCUS
        totalSeconds = focusMinutes() * 60
        remaining = totalSeconds
        running = false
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

    LaunchedEffect(running, remaining, phase) {
        if (!running) return@LaunchedEffect
        while (running && remaining > 0) {
            delay(1000)
            remaining -= 1
            if (phase == Phase.FOCUS) {
                sessionFocusAccrued += 1
            }
        }
        if (running && remaining <= 0) {
            running = false
            ringAlarm()
            if (phase == Phase.FOCUS && sessionFocusAccrued > 0) {
                val add = sessionFocusAccrued
                sessionFocusAccrued = 0
                scope.launch { aiStore.addFocusedSeconds(add, today) }
            }
            phase = if (phase == Phase.FOCUS) Phase.BREAK else Phase.FOCUS
            totalSeconds = if (phase == Phase.FOCUS) focusMinutes() * 60 else breakMinutes() * 60
            remaining = totalSeconds
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (sessionFocusAccrued > 0) {
                val add = sessionFocusAccrued
                sessionFocusAccrued = 0
                scope.launch { aiStore.addFocusedSeconds(add, today) }
            }
        }
    }

    val progress = if (totalSeconds == 0) 0f else 1f - (remaining.toFloat() / totalSeconds.toFloat())
    val animatedProgress by animateFloatAsState(progress, label = "timer")

    val bg = Brush.verticalGradient(
        listOf(Color(0xFF0F172A), Color(0xFF1E1B4B), Color(0xFF312E81))
    )
    val accent = if (phase == Phase.FOCUS) Color(0xFF38BDF8) else Color(0xFFA78BFA)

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
                .background(bg)
                .padding(padding)
        ) {
            val landscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            if (landscape) {
                val dialSize = (maxHeight - 64.dp).coerceIn(150.dp, 300.dp)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Text(
                            text = if (phase == Phase.FOCUS) "FOCUS SESSION" else "BREAK TIME",
                            color = accent,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        TimerDial(
                            remaining = remaining,
                            progress = animatedProgress,
                            accent = accent,
                            diameter = dialSize
                        )
                        Text(
                            text = "TODAY  ${formatDuration(todaySeconds + sessionFocusAccrued)}",
                            color = Color.White.copy(alpha = 0.75f),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            "SESSION LENGTH",
                            color = Color.White.copy(alpha = 0.65f),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TimerMode.entries.take(2).forEach { m ->
                                FilterChip(
                                    selected = mode == m,
                                    onClick = { applyMode(m) },
                                    label = { Text(m.label) }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TimerMode.entries.drop(2).forEach { m ->
                                FilterChip(
                                    selected = mode == m,
                                    onClick = { applyMode(m) },
                                    label = { Text(m.label) }
                                )
                            }
                        }

                        if (mode == TimerMode.CUSTOM) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = customFocus,
                                    onValueChange = { customFocus = it.filter(Char::isDigit).take(3) },
                                    label = { Text("Focus min") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = customBreak,
                                    onValueChange = { customBreak = it.filter(Char::isDigit).take(2) },
                                    label = { Text("Break min") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                            }
                            TextButton(
                                onClick = {
                                    phase = Phase.FOCUS
                                    totalSeconds = focusMinutes() * 60
                                    remaining = totalSeconds
                                    running = false
                                }
                            ) { Text("Apply custom time") }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    totalSeconds = if (phase == Phase.FOCUS) focusMinutes() * 60 else breakMinutes() * 60
                                    remaining = totalSeconds
                                    running = false
                                }
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Reset")
                            }
                            Button(onClick = { running = !running }) {
                                Icon(
                                    if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (running) "Pause" else "Start session")
                            }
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
                    Text(
                        text = if (phase == Phase.FOCUS) "Focus session" else "Break time",
                        color = accent,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Today focused: ${formatDuration(todaySeconds + sessionFocusAccrued)}",
                        color = Color.White.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(20.dp))
                    TimerDial(
                        remaining = remaining,
                        progress = animatedProgress,
                        accent = accent,
                        diameter = 260.dp
                    )
                    Spacer(Modifier.height(24.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TimerMode.entries.forEach { m ->
                            FilterChip(
                                selected = mode == m,
                                onClick = { applyMode(m) },
                                label = { Text(m.label) }
                            )
                        }
                    }
                    if (mode == TimerMode.CUSTOM) {
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = customFocus,
                                onValueChange = { customFocus = it.filter(Char::isDigit).take(3) },
                                label = { Text("Focus min") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = customBreak,
                                onValueChange = { customBreak = it.filter(Char::isDigit).take(2) },
                                label = { Text("Break min") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }
                        TextButton(
                            onClick = {
                                phase = Phase.FOCUS
                                totalSeconds = focusMinutes() * 60
                                remaining = totalSeconds
                                running = false
                            }
                        ) { Text("Apply custom") }
                    }
                    Spacer(Modifier.height(20.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledIconButton(
                            onClick = {
                                totalSeconds = if (phase == Phase.FOCUS) focusMinutes() * 60 else breakMinutes() * 60
                                remaining = totalSeconds
                                running = false
                            },
                            modifier = Modifier.size(56.dp),
                            shape = CircleShape
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reset")
                        }
                        FilledIconButton(
                            onClick = { running = !running },
                            modifier = Modifier.size(76.dp),
                            shape = CircleShape
                        ) {
                            Icon(
                                if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (running) "Pause" else "Start",
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(32.dp))
                }
            }
        }
    }
}

@Composable
private fun TimerDial(
    remaining: Int,
    progress: Float,
    accent: Color,
    diameter: androidx.compose.ui.unit.Dp
) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(diameter)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 16.dp.toPx()
            val arcSize = Size(size.minDimension - stroke, size.minDimension - stroke)
            val arcTopLeft = Offset(stroke / 2f, stroke / 2f)
            drawArc(
                color = Color.White.copy(alpha = 0.10f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
                size = arcSize,
                topLeft = arcTopLeft
            )
            drawArc(
                color = accent,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
                size = arcSize,
                topLeft = arcTopLeft
            )
        }
        Text(
            text = formatClock(remaining),
            color = Color.White,
            fontSize = (diameter.value * 0.20f).sp,
            fontWeight = FontWeight.Bold
        )
    }
}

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

private fun formatDuration(totalSec: Long): String {
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    return if (h > 0) "${h}h ${m}m" else "${m}m"
}
