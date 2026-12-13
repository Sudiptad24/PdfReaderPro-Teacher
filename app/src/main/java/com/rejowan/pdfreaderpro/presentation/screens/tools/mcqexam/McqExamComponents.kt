package com.rejowan.pdfreaderpro.presentation.screens.tools.mcqexam

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Adjust
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rejowan.pdfreaderpro.R
import com.rejowan.pdfreaderpro.domain.model.ExamMode
import com.rejowan.pdfreaderpro.domain.model.McqQuestion
import kotlinx.coroutines.delay

private val ClassroomBg = Color(0xFF0E121B)
private val ClassroomSurface = Color(0xFF171D2B)
private val ClassroomCard = Color(0xFF1E2638)
private val QuizTeal = Color(0xFF26C6DA)
private val QuizGreen = Color(0xFF4CAF50)
private val QuizCoral = Color(0xFFFF5252)
private val QuizAmber = Color(0xFFFFCA28)
private val OptionLetters = listOf("A", "B", "C", "D")

private data class ScratchPoint(val x: Float, val y: Float)
private data class QuizLaserPoint(val x: Float, val y: Float, val timestampMs: Long)

@Composable
fun LandscapeTeacherQuizStage(
    state: McqExamState,
    onSelectAnswer: (Int) -> Unit,
    onRevealExplanation: () -> Unit,
    onPrevious: () -> Unit,
    onNextOrFinish: () -> Unit,
    onFinishNow: () -> Unit,
    onGoToQuestion: (Int) -> Unit,
    onToggleScratchTool: (ScratchTool) -> Unit,
    onToggleMute: () -> Unit,
    onTogglePalette: () -> Unit,
    onExitToSetup: () -> Unit
) {
    val question = state.currentQuestion ?: return
    val scratchStrokes = remember(question.id) { mutableStateListOf<List<ScratchPoint>>() }
    val activeScratch = remember(question.id) { mutableStateListOf<ScratchPoint>() }
    val laserTrail = remember { mutableStateListOf<QuizLaserPoint>() }
    var laserTickMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(laserTrail.size) {
        while (laserTrail.isNotEmpty()) {
            val now = System.currentTimeMillis()
            laserTickMs = now
            laserTrail.removeAll { now - it.timestampMs > 700L }
            delay(16L)
        }
    }

    val picked = state.selectedAnswers[question.id]
    val isRevealed = question.id in state.revealedQuestionIds ||
        (state.mode == ExamMode.PRACTICE && picked != null)
    val isWrongPicked = isRevealed && picked != null && picked != question.correctIndex
    val isCorrectPicked = isRevealed && picked == question.correctIndex

    val progress = ((state.currentQuestionIndex + 1).toFloat() / state.activeQuestions.size.coerceAtLeast(1))
        .coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "quiz_progress"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ClassroomBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Studio Header Bar
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ClassroomSurface
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onExitToSetup,
                            modifier = Modifier.testTag("mcq_active_exit")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.go_back),
                                tint = Color.White
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.selectedExam?.title.orEmpty(),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subtitle = buildString {
                                append(state.selectedExam?.subject.orEmpty())
                                val ch = question.chapter.ifBlank { state.selectedExam?.chapter.orEmpty() }
                                if (ch.isNotBlank()) {
                                    append("  •  ")
                                    append(ch)
                                }
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.7f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Question Index Pill
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = QuizTeal.copy(alpha = 0.18f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onTogglePalette)
                                .testTag("mcq_palette_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GridView,
                                    contentDescription = stringResource(R.string.mcq_question_palette),
                                    tint = QuizTeal,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${state.currentQuestionIndex + 1} / ${state.activeQuestions.size}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = QuizTeal
                                )
                            }
                        }

                        // Timer Badge (Exam Mode countdown or Practice Mode elapsed)
                        if (state.mode == ExamMode.EXAM) {
                            val timerColor = when {
                                state.remainingSeconds <= 15 -> QuizCoral
                                state.remainingSeconds <= 60 -> QuizAmber
                                else -> Color(0xFF80DEEA)
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = timerColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, timerColor.copy(alpha = 0.45f)),
                                modifier = Modifier.testTag("mcq_exam_timer_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = null,
                                        tint = timerColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = formatTimer(state.remainingSeconds),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = timerColor
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = QuizGreen.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = stringResource(R.string.mcq_mode_practice),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = QuizGreen,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        // Teacher Scratch Pen / Laser Quick Tools
                        ScratchToggleChip(
                            icon = Icons.Rounded.Brush,
                            contentDescription = stringResource(R.string.teacher_pen),
                            isSelected = state.scratchTool == ScratchTool.PEN,
                            activeColor = QuizAmber,
                            onClick = { onToggleScratchTool(ScratchTool.PEN) },
                            testTag = "mcq_scratch_pen"
                        )
                        ScratchToggleChip(
                            icon = Icons.Rounded.Adjust,
                            contentDescription = stringResource(R.string.teacher_laser),
                            isSelected = state.scratchTool == ScratchTool.LASER,
                            activeColor = QuizCoral,
                            onClick = { onToggleScratchTool(ScratchTool.LASER) },
                            testTag = "mcq_scratch_laser"
                        )
                        if (scratchStrokes.isNotEmpty()) {
                            IconButton(
                                onClick = { scratchStrokes.clear() },
                                modifier = Modifier.testTag("mcq_scratch_clear")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = stringResource(R.string.teacher_clear_drawing),
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onToggleMute,
                            modifier = Modifier.testTag("mcq_sound_toggle")
                        ) {
                            Icon(
                                imageVector = if (state.isMuted) {
                                    Icons.AutoMirrored.Rounded.VolumeOff
                                } else {
                                    Icons.AutoMirrored.Rounded.VolumeUp
                                },
                                contentDescription = stringResource(R.string.mcq_toggle_sound),
                                tint = if (state.isMuted) Color.White.copy(alpha = 0.45f) else QuizTeal
                            )
                        }

                        Button(
                            onClick = onFinishNow,
                            colors = ButtonDefaults.buttonColors(containerColor = QuizTeal),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .testTag("mcq_finish_top_button")
                        ) {
                            Text(
                                text = stringResource(R.string.mcq_finish),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF082026)
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp),
                        color = QuizTeal,
                        trackColor = Color.White.copy(alpha = 0.1f)
                    )
                }
            }

            // 2-Column Landscape Classroom Split Pane
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // LEFT PANE: Question Prompt + Quick Scratchboard Overlay
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ClassroomSurface,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                    modifier = Modifier
                        .weight(0.46f)
                        .fillMaxHeight()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = QuizTeal.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = "Q${state.currentQuestionIndex + 1}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = QuizTeal,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                val qChapter = question.chapter.ifBlank { state.selectedExam?.chapter.orEmpty() }
                                if (qChapter.isNotBlank()) {
                                    Text(
                                        text = qChapter,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.65f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Text(
                                text = question.question,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White
                            )

                            if (state.mode == ExamMode.EXAM && !isRevealed && picked != null) {
                                OutlinedButton(
                                    onClick = onRevealExplanation,
                                    border = BorderStroke(1.dp, QuizAmber.copy(alpha = 0.5f)),
                                    modifier = Modifier.testTag("mcq_teacher_reveal_answer")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Visibility,
                                        contentDescription = null,
                                        tint = QuizAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.mcq_check_explain),
                                        color = QuizAmber
                                    )
                                }
                            }
                        }

                        // Transparent Scratch Ink & Laser Overlay on Left Prompt Pane (only active when Pen/Laser chosen)
                        val latestScratchTool by rememberUpdatedState(state.scratchTool)
                        val touchMod = if (state.scratchTool != ScratchTool.NONE) {
                            Modifier.pointerInput(question.id, state.scratchTool) {
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    down.consume()
                                    val pt = ScratchPoint(
                                        (down.position.x / w).coerceIn(0f, 1f),
                                        (down.position.y / h).coerceIn(0f, 1f)
                                    )
                                    if (latestScratchTool == ScratchTool.PEN) {
                                        activeScratch.clear()
                                        activeScratch.add(pt)
                                        var pid = down.id
                                        while (true) {
                                            val ev = awaitPointerEvent()
                                            val ch = ev.changes.firstOrNull { it.id == pid }
                                                ?: ev.changes.firstOrNull()
                                                ?: break
                                            pid = ch.id
                                            if (!ch.pressed) {
                                                ch.consume()
                                                break
                                            }
                                            activeScratch.add(
                                                ScratchPoint(
                                                    (ch.position.x / w).coerceIn(0f, 1f),
                                                    (ch.position.y / h).coerceIn(0f, 1f)
                                                )
                                            )
                                            ch.consume()
                                        }
                                        if (activeScratch.isNotEmpty()) {
                                            scratchStrokes.add(activeScratch.toList())
                                            activeScratch.clear()
                                        }
                                    } else if (latestScratchTool == ScratchTool.LASER) {
                                        laserTrail.add(QuizLaserPoint(pt.x, pt.y, System.currentTimeMillis()))
                                        var pid = down.id
                                        while (true) {
                                            val ev = awaitPointerEvent()
                                            val ch = ev.changes.firstOrNull { it.id == pid }
                                                ?: ev.changes.firstOrNull()
                                                ?: break
                                            pid = ch.id
                                            if (!ch.pressed) {
                                                ch.consume()
                                                break
                                            }
                                            laserTrail.add(
                                                QuizLaserPoint(
                                                    (ch.position.x / w).coerceIn(0f, 1f),
                                                    (ch.position.y / h).coerceIn(0f, 1f),
                                                    System.currentTimeMillis()
                                                )
                                            )
                                            ch.consume()
                                        }
                                    }
                                }
                            }
                        } else {
                            Modifier
                        }

                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(touchMod)
                        ) {
                            fun drawNormPath(pts: List<ScratchPoint>) {
                                if (pts.size < 2) return
                                val path = Path()
                                path.moveTo(pts.first().x * size.width, pts.first().y * size.height)
                                for (i in 1 until pts.size) {
                                    path.lineTo(pts[i].x * size.width, pts[i].y * size.height)
                                }
                                drawPath(
                                    path = path,
                                    color = QuizAmber,
                                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                            scratchStrokes.forEach { drawNormPath(it) }
                            if (activeScratch.isNotEmpty()) drawNormPath(activeScratch)

                            if (laserTrail.isNotEmpty()) {
                                val now = if (laserTickMs > 0L) laserTickMs else System.currentTimeMillis()
                                val head = laserTrail.last()
                                val alpha = (1f - (now - head.timestampMs).toFloat() / 700f).coerceIn(0f, 1f)
                                if (alpha > 0f) {
                                    val c = Offset(head.x * size.width, head.y * size.height)
                                    drawCircle(QuizCoral.copy(alpha = 0.25f * alpha), 18.dp.toPx(), c)
                                    drawCircle(QuizCoral.copy(alpha = 0.7f * alpha), 9.dp.toPx(), c)
                                    drawCircle(Color.White.copy(alpha = alpha), 4.dp.toPx(), c)
                                }
                            }
                        }
                    }
                }

                // RIGHT PANE: Options + Auto Wrong-Answer Explanation + Bottom Nav
                Column(
                    modifier = Modifier
                        .weight(0.54f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        question.options.forEachIndexed { idx, optionText ->
                            if (optionText.isBlank()) return@forEachIndexed
                            val isSelected = picked == idx
                            val isCorrectOpt = question.correctIndex == idx

                            val containerTarget = when {
                                isRevealed && isCorrectOpt -> QuizGreen.copy(alpha = 0.2f)
                                isRevealed && isSelected && !isCorrectOpt -> QuizCoral.copy(alpha = 0.22f)
                                !isRevealed && isSelected -> QuizTeal.copy(alpha = 0.2f)
                                else -> ClassroomCard
                            }
                            val borderTarget = when {
                                isRevealed && isCorrectOpt -> QuizGreen
                                isRevealed && isSelected && !isCorrectOpt -> QuizCoral
                                !isRevealed && isSelected -> QuizTeal
                                else -> Color.White.copy(alpha = 0.1f)
                            }
                            val badgeTarget = when {
                                isRevealed && isCorrectOpt -> QuizGreen
                                isRevealed && isSelected && !isCorrectOpt -> QuizCoral
                                !isRevealed && isSelected -> QuizTeal
                                else -> Color.White.copy(alpha = 0.14f)
                            }

                            val containerColor by animateColorAsState(containerTarget, label = "opt_bg")
                            val borderColor by animateColorAsState(borderTarget, label = "opt_border")
                            val badgeColor by animateColorAsState(badgeTarget, label = "opt_badge")

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = containerColor,
                                border = BorderStroke(1.5.dp, borderColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSelectAnswer(idx) }
                                    .testTag("mcq_option_card_$idx")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = badgeColor,
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = OptionLetters.getOrElse(idx) { "${idx + 1}" },
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White
                                            )
                                        }
                                    }

                                    Text(
                                        text = optionText,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                        color = Color.White,
                                        modifier = Modifier.weight(1f)
                                    )

                                    if (isRevealed && isCorrectOpt) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = stringResource(R.string.mcq_correct_badge),
                                            tint = QuizGreen,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    } else if (isRevealed && isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Cancel,
                                            contentDescription = stringResource(R.string.mcq_wrong_badge),
                                            tint = QuizCoral,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Auto-expanding Explanation Card (opens immediately on wrong answer, or shows on reveal)
                        val showExplanationCard = isWrongPicked || (isRevealed && question.explanation.isNotBlank())
                        AnimatedVisibility(
                            visible = showExplanationCard,
                            enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            val accent = if (isWrongPicked) QuizAmber else QuizGreen
                            val correctLetter = OptionLetters.getOrElse(question.correctIndex) { "A" }
                            val correctText = question.options.getOrElse(question.correctIndex) { "" }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = accent.copy(alpha = 0.13f),
                                border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("mcq_auto_explanation_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lightbulb,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (isWrongPicked) {
                                                stringResource(R.string.mcq_wrong_answer_explanation_title, "$correctLetter: $correctText")
                                            } else {
                                                stringResource(R.string.mcq_explanation_card_title)
                                            },
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = accent
                                        )
                                    }

                                    Text(
                                        text = question.explanation.ifBlank {
                                            stringResource(R.string.mcq_default_explanation_fallback, "$correctLetter — $correctText")
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.92f)
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Prev / Next Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onPrevious,
                            enabled = state.currentQuestionIndex > 0,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("mcq_prev_question")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.teacher_prev), color = Color.White)
                        }

                        if (isCorrectPicked) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = QuizGreen.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = stringResource(R.string.mcq_correct_badge),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = QuizGreen,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        val isLast = state.currentQuestionIndex >= state.activeQuestions.lastIndex
                        Button(
                            onClick = onNextOrFinish,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isLast) QuizGreen else QuizTeal
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("mcq_next_question")
                        ) {
                            Text(
                                text = if (isLast) {
                                    stringResource(R.string.mcq_finish_view_results)
                                } else {
                                    stringResource(R.string.teacher_next)
                                },
                                color = Color(0xFF071B1E),
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = Color(0xFF071B1E),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Question Palette Overlay
        AnimatedVisibility(
            visible = state.isPaletteVisible,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .clickable(onClick = onTogglePalette),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ClassroomSurface,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier
                        .padding(24.dp)
                        .clickable(enabled = false, onClick = {})
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.mcq_question_palette),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            IconButton(onClick = onTogglePalette) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cancel), tint = Color.White)
                            }
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.activeQuestions.forEachIndexed { idx, q ->
                                val pickedIdx = state.selectedAnswers[q.id]
                                val revealed = q.id in state.revealedQuestionIds
                                val isCurr = idx == state.currentQuestionIndex
                                val bg = when {
                                    revealed && pickedIdx == q.correctIndex -> QuizGreen
                                    revealed && pickedIdx != null -> QuizCoral
                                    pickedIdx != null -> QuizTeal
                                    else -> ClassroomCard
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = bg,
                                    border = if (isCurr) BorderStroke(2.dp, Color.White) else null,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .clickable { onGoToQuestion(idx) }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuizScorecardScreen(
    state: McqExamState,
    onToggleMistakesOnly: (Boolean) -> Unit,
    onRetryMistakes: () -> Unit,
    onRetakeFull: () -> Unit,
    onBackToSetup: () -> Unit
) {
    val total = state.activeQuestions.size.coerceAtLeast(1)
    val correct = state.correctCount
    val wrong = state.wrongCount
    val skipped = state.skippedCount
    val pct = ((correct * 100f) / total).toInt()
    val animatedSweep by animateFloatAsState(
        targetValue = (correct.toFloat() / total) * 360f,
        animationSpec = tween(750),
        label = "score_ring"
    )

    val reviewList = remember(state.activeQuestions, state.selectedAnswers, state.showMistakesOnlyInReview) {
        state.activeQuestions.mapIndexedNotNull { idx, q ->
            val picked = state.selectedAnswers[q.id]
            val isCorrect = picked == q.correctIndex
            if (state.showMistakesOnlyInReview && isCorrect) null else idx to q
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (state.isTimedOut) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = QuizAmber.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = stringResource(R.string.mcq_time_up_submitted),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = QuizAmber,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(92.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawArc(
                                    color = QuizTeal.copy(alpha = 0.16f),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = if (pct >= 70) QuizGreen else if (pct >= 40) QuizAmber else QuizCoral,
                                    startAngle = -90f,
                                    sweepAngle = animatedSweep,
                                    useCenter = false,
                                    style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$pct%",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "$correct/$total",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = state.selectedExam?.title.orEmpty(),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(
                                    R.string.mcq_result_summary_line,
                                    correct,
                                    wrong,
                                    skipped,
                                    formatTimer(state.elapsedSeconds)
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (wrong + skipped > 0) {
                            Button(
                                onClick = onRetryMistakes,
                                colors = ButtonDefaults.buttonColors(containerColor = QuizAmber),
                                modifier = Modifier.testTag("mcq_retry_mistakes")
                            ) {
                                Icon(Icons.Rounded.Replay, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.mcq_retry_mistakes), color = Color.Black)
                            }
                        }

                        FilledTonalButton(
                            onClick = onRetakeFull,
                            modifier = Modifier.testTag("mcq_retake_all")
                        ) {
                            Text(stringResource(R.string.mcq_retake_all))
                        }

                        OutlinedButton(
                            onClick = onBackToSetup,
                            modifier = Modifier.testTag("mcq_back_to_setup")
                        ) {
                            Text(stringResource(R.string.mcq_back_to_hub))
                        }
                    }
                }
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = state.showMistakesOnlyInReview,
                    onClick = { onToggleMistakesOnly(true) },
                    label = { Text(stringResource(R.string.mcq_filter_mistakes_only, wrong + skipped)) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = QuizCoral.copy(alpha = 0.2f))
                )
                FilterChip(
                    selected = !state.showMistakesOnlyInReview,
                    onClick = { onToggleMistakesOnly(false) },
                    label = { Text(stringResource(R.string.mcq_filter_all_questions, total)) }
                )
            }
        }

        if (reviewList.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = QuizGreen.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = stringResource(R.string.mcq_perfect_score_message),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = QuizGreen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    )
                }
            }
        } else {
            itemsIndexed(reviewList, key = { _, item -> item.second.id }) { _, (origIdx, q) ->
                val picked = state.selectedAnswers[q.id]
                val isCorrect = picked == q.correctIndex
                val correctLetter = OptionLetters.getOrElse(q.correctIndex) { "A" }
                val correctText = q.options.getOrElse(q.correctIndex) { "" }
                val pickedLabel = if (picked != null) {
                    "${OptionLetters.getOrElse(picked) { "?" }}: ${q.options.getOrElse(picked) { "" }}"
                } else {
                    stringResource(R.string.mcq_not_answered)
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (isCorrect) QuizGreen.copy(alpha = 0.35f) else QuizCoral.copy(alpha = 0.45f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Q${origIdx + 1}. ${q.question}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                        if (!isCorrect) {
                            Text(
                                text = stringResource(R.string.mcq_your_answer_format, pickedLabel),
                                style = MaterialTheme.typography.bodySmall,
                                color = QuizCoral
                            )
                        }
                        Text(
                            text = stringResource(R.string.mcq_correct_answer_format, "$correctLetter: $correctText"),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = QuizGreen
                        )
                        if (q.explanation.isNotBlank()) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                            Text(
                                text = q.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScratchToggleChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    isSelected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(if (isSelected) activeColor.copy(alpha = 0.22f) else Color.Transparent)
            .border(
                width = if (isSelected) 1.5.dp else 0.dp,
                color = if (isSelected) activeColor else Color.Transparent,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isSelected) activeColor else Color.White.copy(alpha = 0.8f),
            modifier = Modifier.size(19.dp)
        )
    }
}

internal fun formatTimer(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%02d:%02d".format(mins, secs)
}
