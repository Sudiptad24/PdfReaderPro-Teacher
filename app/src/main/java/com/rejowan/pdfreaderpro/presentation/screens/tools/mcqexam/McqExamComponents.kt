package com.rejowan.pdfreaderpro.presentation.screens.tools.mcqexam

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VoiceOverOff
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
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.unit.sp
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
private val OptionLettersBn = listOf("ক", "খ", "গ", "ঘ")

private data class ScratchPoint(val x: Float, val y: Float)
private data class QuizLaserPoint(val x: Float, val y: Float, val timestampMs: Long)

@Composable
fun LandscapeTeacherQuizStage(
    state: McqExamState,
    onSelectAnswer: (Int) -> Unit,
    onClearAnswer: () -> Unit,
    onRevealExplanation: () -> Unit,
    onToggleShowAllOptions: () -> Unit,
    onPrevious: () -> Unit,
    onNextOrFinish: () -> Unit,
    onFinishNow: () -> Unit,
    onConfirmSubmit: () -> Unit,
    onCancelSubmit: () -> Unit,
    onGoToQuestion: (Int) -> Unit,
    onToggleScratchTool: (ScratchTool) -> Unit,
    onToggleMute: () -> Unit,
    onToggleVoiceMic: () -> Unit,
    onCycleVoiceLanguage: () -> Unit,
    onToggleReadAloud: () -> Unit,
    onSpeakCurrentQuestion: () -> Unit,
    onTogglePalette: () -> Unit,
    onExitToSetup: () -> Unit
) {
    val question = state.currentQuestion ?: return
    val fontScale = state.fontScale.coerceIn(0.75f, 1.40f)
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
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Compact Top Studio Header Bar to maximize vertical stage height
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ClassroomSurface
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = onExitToSetup,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("mcq_active_exit")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.go_back),
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(min = 96.dp)
                        ) {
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

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {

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

                        // Voice Control Mic Pill + Language Cycle + TTS Read-Aloud
                        VoiceMicHudPill(
                            voiceEnabled = state.voiceControlEnabled,
                            isMuted = state.isVoiceMuted,
                            status = state.voiceStatus,
                            serviceAvailable = state.isSpeechServiceAvailable,
                            onClick = onToggleVoiceMic
                        )

                        if (state.voiceControlEnabled) {
                            val langChipLabel = when (state.voiceLanguageMode) {
                                VoiceLanguageMode.AUTO -> "AUTO"
                                VoiceLanguageMode.ENGLISH -> "EN"
                                VoiceLanguageMode.BENGALI -> "বাং"
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.09f),
                                border = BorderStroke(1.dp, QuizTeal.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onCycleVoiceLanguage)
                                    .testTag("mcq_voice_lang_cycle")
                            ) {
                                Text(
                                    text = langChipLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = QuizTeal,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onToggleReadAloud,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .testTag("mcq_voice_tts_toggle")
                        ) {
                            Icon(
                                imageVector = if (state.readQuestionsAloud) {
                                    Icons.Rounded.RecordVoiceOver
                                } else {
                                    Icons.Rounded.VoiceOverOff
                                },
                                contentDescription = stringResource(R.string.mcq_voice_toggle_tts),
                                tint = if (state.readQuestionsAloud) QuizAmber else Color.White.copy(alpha = 0.55f),
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        IconButton(
                            onClick = onToggleMute,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .testTag("mcq_sound_toggle")
                        ) {
                            Icon(
                                imageVector = if (state.isMuted) {
                                    Icons.AutoMirrored.Rounded.VolumeOff
                                } else {
                                    Icons.AutoMirrored.Rounded.VolumeUp
                                },
                                contentDescription = stringResource(R.string.mcq_toggle_sound),
                                tint = if (state.isMuted) Color.White.copy(alpha = 0.45f) else QuizTeal,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        Button(
                            onClick = onFinishNow,
                            colors = ButtonDefaults.buttonColors(containerColor = QuizTeal),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .testTag("mcq_finish_top_button")
                        ) {
                            Text(
                                text = stringResource(R.string.mcq_finish),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF082026)
                            )
                        }
                        }
                    }

                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp),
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
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // LEFT PANE: Question Prompt + Quick Scratchboard Overlay
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ClassroomSurface,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = QuizTeal.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = "Q${state.currentQuestionIndex + 1}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = QuizTeal,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                                val qChapter = question.chapter.ifBlank { state.selectedExam?.chapter.orEmpty() }
                                if (qChapter.isNotBlank()) {
                                    Text(
                                        text = qChapter,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.65f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = onSpeakCurrentQuestion,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(32.dp)
                                        .testTag("mcq_speak_question_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = stringResource(R.string.mcq_voice_read_current),
                                        tint = QuizTeal,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Text(
                                text = question.question,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontSize = (20f * fontScale).sp,
                                    lineHeight = (28f * fontScale).sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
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

                            // When picked right answer in Practice mode, show optional reasoning card cleanly on Left pane
                            // so the 4 options on Right pane remain compact and scroll-free!
                            if (isCorrectPicked && isRevealed && question.explanation.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = QuizGreen.copy(alpha = 0.13f),
                                    border = BorderStroke(1.dp, QuizGreen.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("mcq_correct_explanation_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lightbulb,
                                                contentDescription = null,
                                                tint = QuizGreen,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.mcq_explanation_card_title),
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = QuizGreen
                                            )
                                        }
                                        Text(
                                            text = question.explanation,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = (13.5f * fontScale).sp,
                                                lineHeight = (19.5f * fontScale).sp
                                            ),
                                            color = Color.White.copy(alpha = 0.92f)
                                        )
                                    }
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

                        // Live partial transcript or confirmed voice action badge at bottom of Left Pane
                        val banner = state.voiceFeedbackBanner
                        val liveTranscript = state.voicePartialText
                        androidx.compose.animation.AnimatedVisibility(
                            visible = banner != null || (state.voiceControlEnabled && liveTranscript.isNotBlank()),
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            val isTranscript = banner == null && liveTranscript.isNotBlank()
                            val bgColor = when {
                                isTranscript -> ClassroomCard.copy(alpha = 0.94f)
                                banner?.isSuccess == true -> QuizGreen.copy(alpha = 0.24f)
                                else -> QuizAmber.copy(alpha = 0.22f)
                            }
                            val borderColor = when {
                                isTranscript -> QuizTeal.copy(alpha = 0.65f)
                                banner?.isSuccess == true -> QuizGreen
                                else -> QuizAmber
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = bgColor,
                                border = BorderStroke(1.dp, borderColor),
                                modifier = Modifier.testTag("mcq_voice_feedback_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isTranscript) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                                        contentDescription = null,
                                        tint = borderColor,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (isTranscript) "\"$liveTranscript\"" else banner?.message.orEmpty(),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // RIGHT PANE: Zero-Scroll 4 Options + Focused Wrong-Answer Explanation View + Compact Bottom Nav
                Column(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val showFocusedMistakeView = isWrongPicked && !state.showAllOptionsInMistakeReview
                    val nonBlankOptions = remember(question.id, question.options) {
                        question.options.mapIndexedNotNull { idx, text ->
                            if (text.isBlank()) null else idx to text
                        }
                    }

                    AnimatedContent(
                        targetState = showFocusedMistakeView,
                        transitionSpec = {
                            fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        label = "right_pane_mode"
                    ) { focusedMistake ->
                        if (focusedMistake && picked != null) {
                            FocusedMistakeExplanationPane(
                                question = question,
                                pickedIndex = picked,
                                fontScale = fontScale,
                                onShowAllOptions = onToggleShowAllOptions
                            )
                        } else {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isWrongPicked) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = QuizAmber.copy(alpha = 0.16f),
                                            border = BorderStroke(1.dp, QuizAmber.copy(alpha = 0.5f)),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable(onClick = onToggleShowAllOptions)
                                                .testTag("mcq_back_to_explanation_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Lightbulb,
                                                    contentDescription = null,
                                                    tint = QuizAmber,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = stringResource(R.string.mcq_back_to_explanation),
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    color = QuizAmber
                                                )
                                            }
                                        }
                                    }
                                }

                                BoxWithConstraints(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                ) {
                                    val paneMaxHeight = maxHeight
                                    val optCount = nonBlankOptions.size.coerceAtLeast(1)
                                    val canFitZeroScroll = paneMaxHeight >= (optCount * 42).dp &&
                                        fontScale <= 1.24f &&
                                        nonBlankOptions.sumOf { it.second.length } <= 240

                                    val showBengaliHint = state.voiceControlEnabled &&
                                        state.voiceLanguageMode != VoiceLanguageMode.ENGLISH

                                    if (canFitZeroScroll) {
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            nonBlankOptions.forEach { (idx, optionText) ->
                                                QuizOptionCard(
                                                    optionIndex = idx,
                                                    optionText = optionText,
                                                    isSelected = picked == idx,
                                                    isCorrectOption = question.correctIndex == idx,
                                                    isRevealed = isRevealed,
                                                    fontScale = fontScale,
                                                    compactMode = paneMaxHeight < 235.dp,
                                                    showBengaliVoiceHint = showBengaliHint,
                                                    onClick = { onSelectAnswer(idx) },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxWidth()
                                                )
                                            }
                                        }
                                    } else {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .verticalScroll(rememberScrollState()),
                                            verticalArrangement = Arrangement.spacedBy(7.dp)
                                        ) {
                                            nonBlankOptions.forEach { (idx, optionText) ->
                                                QuizOptionCard(
                                                    optionIndex = idx,
                                                    optionText = optionText,
                                                    isSelected = picked == idx,
                                                    isCorrectOption = question.correctIndex == idx,
                                                    isRevealed = isRevealed,
                                                    fontScale = fontScale,
                                                    compactMode = false,
                                                    showBengaliVoiceHint = showBengaliHint,
                                                    onClick = { onSelectAnswer(idx) },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 50.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Compact Bottom Prev / Next Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onPrevious,
                            enabled = state.currentQuestionIndex > 0,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .testTag("mcq_prev_question")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(stringResource(R.string.teacher_prev), color = Color.White)
                        }

                        if (picked != null && !isRevealed) {
                            OutlinedButton(
                                onClick = onClearAnswer,
                                border = BorderStroke(1.dp, QuizAmber.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 42.dp)
                                    .testTag("mcq_clear_answer")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = null,
                                    tint = QuizAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.mcq_clear_answer), color = QuizAmber)
                            }
                        }

                        if (isCorrectPicked) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = QuizGreen.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = stringResource(R.string.mcq_correct_badge),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = QuizGreen,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 42.dp)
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
                            Spacer(modifier = Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = Color(0xFF071B1E),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }

        // Safe Exam-Mode Voice Submit Confirmation Banner
        AnimatedVisibility(
            visible = state.isPendingSubmitConfirm,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 56.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ClassroomSurface,
                border = BorderStroke(1.5.dp, QuizAmber),
                shadowElevation = 8.dp,
                modifier = Modifier.testTag("mcq_voice_submit_confirm_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = null,
                        tint = QuizAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.mcq_voice_submit_confirm_prompt),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    TextButton(
                        onClick = onCancelSubmit,
                        modifier = Modifier.testTag("mcq_voice_submit_cancel")
                    ) {
                        Text(stringResource(R.string.cancel), color = Color.White.copy(alpha = 0.8f))
                    }
                    Button(
                        onClick = onConfirmSubmit,
                        colors = ButtonDefaults.buttonColors(containerColor = QuizAmber),
                        modifier = Modifier.testTag("mcq_voice_submit_confirm")
                    ) {
                        Text(
                            text = stringResource(R.string.mcq_voice_submit_confirm_btn),
                            color = Color.Black,
                            fontWeight = FontWeight.Bold
                        )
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ClassroomBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // LEFT PANEL: Scorecard, Stats, and Action Buttons (40% width)
            Surface(
                modifier = Modifier
                    .weight(0.40f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(20.dp),
                color = ClassroomSurface,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Header + Exam Title
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = QuizTeal.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = if (state.mode == ExamMode.EXAM) "পরীক্ষা স্কোরকার্ড" else "প্র্যাকটিস ফলাফল",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = QuizTeal,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            if (state.isTimedOut) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = QuizAmber.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = stringResource(R.string.mcq_time_up_submitted),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = QuizAmber,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = state.selectedExam?.title.orEmpty().ifBlank { "MCQ Test" },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        // Circular Accuracy Gauge + Performance Badge
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ClassroomCard, RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(80.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawArc(
                                        color = Color.White.copy(alpha = 0.08f),
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = if (pct >= 70) QuizGreen else if (pct >= 40) QuizAmber else QuizCoral,
                                        startAngle = -90f,
                                        sweepAngle = animatedSweep,
                                        useCenter = false,
                                        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "$pct%",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "$correct/$total",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.65f)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val (badgeText, badgeColor) = when {
                                    pct >= 80 -> "চমৎকার ফলাফল!" to QuizGreen
                                    pct >= 50 -> "ভালো প্রস্তুতি!" to QuizTeal
                                    else -> "আরও অনুশীলনের সুযোগ" to QuizAmber
                                }
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = badgeColor
                                )
                                Text(
                                    text = if (state.mode == ExamMode.EXAM) {
                                        "সময়: ${formatTimer(state.elapsedSeconds)}"
                                    } else {
                                        "অ্যাকুরেসি: $pct%"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.7f)
                                )
                            }
                        }

                        // 4 Stat Chips Grid
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Correct
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = QuizGreen.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, QuizGreen.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(text = "$correct", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = QuizGreen)
                                    Text(text = "সঠিক", style = MaterialTheme.typography.labelSmall, color = QuizGreen)
                                }
                            }
                            // Wrong
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = QuizCoral.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, QuizCoral.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(text = "$wrong", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = QuizCoral)
                                    Text(text = "ভুল", style = MaterialTheme.typography.labelSmall, color = QuizCoral)
                                }
                            }
                            // Skipped
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = QuizAmber.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, QuizAmber.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(text = "$skipped", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = QuizAmber)
                                    Text(text = "অনুর্ত্তীর্ণ", style = MaterialTheme.typography.labelSmall, color = QuizAmber)
                                }
                            }
                            // Time
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = QuizTeal.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, QuizTeal.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = formatTimer(state.elapsedSeconds),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = QuizTeal
                                    )
                                    Text(text = "সময়", style = MaterialTheme.typography.labelSmall, color = QuizTeal)
                                }
                            }
                        }
                    }

                    // Action Buttons at bottom of left pane
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (wrong + skipped > 0) {
                            Button(
                                onClick = onRetryMistakes,
                                colors = ButtonDefaults.buttonColors(containerColor = QuizAmber),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("mcq_retry_mistakes")
                            ) {
                                Icon(Icons.Rounded.Replay, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.mcq_retry_mistakes), color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onRetakeFull,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mcq_retake_all")
                            ) {
                                Text(stringResource(R.string.mcq_retake_all), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }

                            OutlinedButton(
                                onClick = onBackToSetup,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mcq_back_to_setup")
                            ) {
                                Text(stringResource(R.string.mcq_back_to_hub), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            // RIGHT PANEL: Question Review & Analysis (60% width)
            Surface(
                modifier = Modifier
                    .weight(0.60f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(20.dp),
                color = ClassroomSurface,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                ) {
                    // Review Header & Filter Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = QuizAmber,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "প্রশ্নোত্তর ও ব্যাখ্যা",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = state.showMistakesOnlyInReview,
                                onClick = { onToggleMistakesOnly(true) },
                                label = { Text(stringResource(R.string.mcq_filter_mistakes_only, wrong + skipped)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = QuizCoral.copy(alpha = 0.25f),
                                    selectedLabelColor = QuizCoral
                                )
                            )
                            FilterChip(
                                selected = !state.showMistakesOnlyInReview,
                                onClick = { onToggleMistakesOnly(false) },
                                label = { Text(stringResource(R.string.mcq_filter_all_questions, total)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = QuizTeal.copy(alpha = 0.25f),
                                    selectedLabelColor = QuizTeal
                                )
                            )
                        }
                    }

                    if (reviewList.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(ClassroomCard, RoundedCornerShape(16.dp))
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = QuizGreen,
                                    modifier = Modifier.size(52.dp)
                                )
                                Text(
                                    text = stringResource(R.string.mcq_perfect_score_message),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = QuizGreen
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 8.dp)
                        ) {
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
                                    shape = RoundedCornerShape(14.dp),
                                    color = ClassroomCard,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isCorrect) QuizGreen.copy(alpha = 0.45f) else QuizCoral.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (isCorrect) QuizGreen.copy(alpha = 0.2f) else QuizCoral.copy(alpha = 0.2f)
                                            ) {
                                                Text(
                                                    text = "Q${origIdx + 1}",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = if (isCorrect) QuizGreen else QuizCoral,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }

                                            Text(
                                                text = q.question,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = Color.White,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (!isCorrect) {
                                                Surface(
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = QuizCoral.copy(alpha = 0.14f),
                                                    border = BorderStroke(1.dp, QuizCoral.copy(alpha = 0.3f))
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.mcq_your_answer_format, pickedLabel),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = QuizCoral,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }

                                            Surface(
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(8.dp),
                                                color = QuizGreen.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, QuizGreen.copy(alpha = 0.3f))
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.mcq_correct_answer_format, "$correctLetter: $correctText"),
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = QuizGreen,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                                )
                                            }
                                        }

                                        if (q.explanation.isNotBlank()) {
                                            Surface(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color.White.copy(alpha = 0.05f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(8.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.Top
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Lightbulb,
                                                        contentDescription = null,
                                                        tint = QuizAmber,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = q.explanation,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = Color.White.copy(alpha = 0.85f)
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
        }
    }
}

@Composable
private fun QuizOptionCard(
    optionIndex: Int,
    optionText: String,
    isSelected: Boolean,
    isCorrectOption: Boolean,
    isRevealed: Boolean,
    fontScale: Float,
    compactMode: Boolean,
    showBengaliVoiceHint: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerTarget = when {
        isRevealed && isCorrectOption -> QuizGreen.copy(alpha = 0.22f)
        isRevealed && isSelected && !isCorrectOption -> QuizCoral.copy(alpha = 0.24f)
        !isRevealed && isSelected -> QuizTeal.copy(alpha = 0.2f)
        else -> ClassroomCard
    }
    val borderTarget = when {
        isRevealed && isCorrectOption -> QuizGreen
        isRevealed && isSelected && !isCorrectOption -> QuizCoral
        !isRevealed && isSelected -> QuizTeal
        else -> Color.White.copy(alpha = 0.12f)
    }
    val badgeTarget = when {
        isRevealed && isCorrectOption -> QuizGreen
        isRevealed && isSelected && !isCorrectOption -> QuizCoral
        !isRevealed && isSelected -> QuizTeal
        else -> Color.White.copy(alpha = 0.14f)
    }

    val containerColor by animateColorAsState(containerTarget, label = "opt_bg")
    val borderColor by animateColorAsState(borderTarget, label = "opt_border")
    val badgeColor by animateColorAsState(badgeTarget, label = "opt_badge")

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.5.dp, borderColor),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("mcq_option_card_$optionIndex")
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = if (compactMode) 4.dp else 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val enLetter = OptionLetters.getOrElse(optionIndex) { "${optionIndex + 1}" }
                val bnLetter = OptionLettersBn.getOrElse(optionIndex) { "" }
                Surface(
                    shape = if (showBengaliVoiceHint) RoundedCornerShape(10.dp) else CircleShape,
                    color = badgeColor,
                    modifier = Modifier.size(
                        width = if (showBengaliVoiceHint) 42.dp else if (compactMode) 28.dp else 32.dp,
                        height = if (compactMode) 28.dp else 32.dp
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (showBengaliVoiceHint && bnLetter.isNotEmpty()) {
                                "$enLetter/$bnLetter"
                            } else {
                                enLetter
                            },
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = if (showBengaliVoiceHint) {
                                    (11.5f * fontScale).coerceIn(10f, 14f).sp
                                } else {
                                    (13.5f * fontScale).coerceIn(11f, 18f).sp
                                },
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }

                Text(
                    text = optionText,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = (14.5f * fontScale).sp,
                        lineHeight = (19.5f * fontScale).sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = Color.White,
                    maxLines = if (compactMode) 2 else 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (isRevealed && isCorrectOption) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = stringResource(R.string.mcq_correct_badge),
                        tint = QuizGreen,
                        modifier = Modifier.size(20.dp)
                    )
                } else if (isRevealed && isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Cancel,
                        contentDescription = stringResource(R.string.mcq_wrong_badge),
                        tint = QuizCoral,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FocusedMistakeExplanationPane(
    question: McqQuestion,
    pickedIndex: Int,
    fontScale: Float,
    onShowAllOptions: () -> Unit
) {
    val pickedLetter = OptionLetters.getOrElse(pickedIndex) { "${pickedIndex + 1}" }
    val pickedText = question.options.getOrElse(pickedIndex) { "" }
    val correctLetter = OptionLetters.getOrElse(question.correctIndex) { "A" }
    val correctText = question.options.getOrElse(question.correctIndex) { "" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("mcq_focused_mistake_pane"),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // 1. User's Wrong Answer Row
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = QuizCoral.copy(alpha = 0.18f),
            border = BorderStroke(1.2.dp, QuizCoral.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = QuizCoral,
                    modifier = Modifier.size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = pickedLetter,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
                Text(
                    text = pickedText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = (13.5f * fontScale).sp,
                        lineHeight = (18f * fontScale).sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = QuizCoral.copy(alpha = 0.24f)
                ) {
                    Text(
                        text = stringResource(R.string.mcq_mistake_your_pick_tag),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = QuizCoral,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }

        // 2. Correct Answer Row
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = QuizGreen.copy(alpha = 0.18f),
            border = BorderStroke(1.2.dp, QuizGreen.copy(alpha = 0.75f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = QuizGreen,
                    modifier = Modifier.size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = correctLetter,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
                Text(
                    text = correctText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = (13.5f * fontScale).sp,
                        lineHeight = (18f * fontScale).sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = QuizGreen.copy(alpha = 0.24f)
                ) {
                    Text(
                        text = stringResource(R.string.mcq_mistake_correct_tag),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = QuizGreen,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }

        // 3. Expanded Auto-Explanation Card occupying remaining right-pane height (zero scroll needed!)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = QuizAmber.copy(alpha = 0.13f),
            border = BorderStroke(1.2.dp, QuizAmber.copy(alpha = 0.6f)),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("mcq_auto_explanation_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = QuizAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.mcq_explanation_card_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = QuizAmber,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = 0.1f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onShowAllOptions)
                            .testTag("mcq_show_all_options_button")
                    ) {
                        Text(
                            text = stringResource(R.string.mcq_show_all_options),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                HorizontalDivider(color = QuizAmber.copy(alpha = 0.22f))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = question.explanation.ifBlank {
                            stringResource(R.string.mcq_default_explanation_fallback, "$correctLetter — $correctText")
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = (14.5f * fontScale).sp,
                            lineHeight = (21.5f * fontScale).sp
                        ),
                        color = Color.White.copy(alpha = 0.94f)
                    )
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

@Composable
private fun VoiceMicHudPill(
    voiceEnabled: Boolean,
    isMuted: Boolean,
    status: VoiceListenStatus,
    serviceAvailable: Boolean,
    onClick: () -> Unit
) {
    val isListening = voiceEnabled && !isMuted && status == VoiceListenStatus.LISTENING
    val isSpeakingTts = voiceEnabled && !isMuted && status == VoiceListenStatus.PAUSED_FOR_TTS

    val pulseTransition = rememberInfiniteTransition(label = "mic_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(750),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mic_pulse_alpha"
    )

    val accent = when {
        !serviceAvailable -> QuizCoral
        isListening -> QuizTeal
        isSpeakingTts -> QuizAmber
        voiceEnabled && isMuted -> Color.White.copy(alpha = 0.55f)
        else -> Color.White.copy(alpha = 0.65f)
    }

    val label = when {
        !serviceAvailable -> stringResource(R.string.mcq_voice_mic_unavailable)
        isListening -> stringResource(R.string.mcq_voice_mic_listening)
        isSpeakingTts -> stringResource(R.string.mcq_voice_mic_paused_tts)
        voiceEnabled && isMuted -> stringResource(R.string.mcq_voice_mic_muted)
        else -> stringResource(R.string.mcq_voice_mic_off)
    }

    val bgColor = when {
        isListening -> QuizTeal.copy(alpha = 0.22f)
        isSpeakingTts -> QuizAmber.copy(alpha = 0.18f)
        else -> Color.White.copy(alpha = 0.08f)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(
            width = if (isListening) 1.4.dp else 1.dp,
            color = if (isListening) accent.copy(alpha = pulseAlpha) else accent.copy(alpha = 0.35f)
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("mcq_voice_mic_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (isListening || isSpeakingTts) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                contentDescription = stringResource(R.string.mcq_voice_toggle_mic),
                tint = if (isListening) accent.copy(alpha = pulseAlpha) else accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = accent,
                maxLines = 1
            )
        }
    }
}

internal fun formatTimer(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%02d:%02d".format(mins, secs)
}

