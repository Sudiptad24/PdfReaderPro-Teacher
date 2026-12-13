package com.rejowan.pdfreaderpro.presentation.screens.tools.mcqexam

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.ActivityInfo
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentPasteGo
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.navigation.NavController
import com.rejowan.pdfreaderpro.R
import com.rejowan.pdfreaderpro.domain.model.ExamMode
import com.rejowan.pdfreaderpro.domain.model.McqExamPaper
import com.rejowan.pdfreaderpro.domain.model.McqJsonCodec
import com.rejowan.pdfreaderpro.presentation.navigation.navigateToMcqCreatorTool
import org.koin.androidx.compose.koinViewModel

private val ExamAccent = Color(0xFF26C6DA)
private val PracticeAccent = Color(0xFF4CAF50)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun McqExamScreen(
    navController: NavController,
    initialExamId: String? = null,
    viewModel: McqExamViewModel = koinViewModel()
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = context as? Activity
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(initialExamId) {
        viewModel.selectExamByIdIfPresent(initialExamId)
    }

    LaunchedEffect(state.statusMessage, state.errorMessage) {
        val msg = state.statusMessage ?: state.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessages()
    }

    // Automatically launch Landscape Teacher Presentation Mode + Keep Screen On during active quiz
    val isActivePhase = state.phase == McqExamPhase.ACTIVE
    DisposableEffect(isActivePhase) {
        if (isActivePhase && activity != null) {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            val controller = WindowCompat.getInsetsController(activity.window, view)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (isActivePhase && activity != null) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val controller = WindowCompat.getInsetsController(activity.window, view)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    BackHandler(enabled = state.phase != McqExamPhase.SETUP) {
        when (state.phase) {
            McqExamPhase.ACTIVE -> {
                if (state.isPaletteVisible) {
                    viewModel.togglePalette()
                } else {
                    viewModel.returnToSetup()
                }
            }
            McqExamPhase.RESULT -> viewModel.returnToSetup()
            McqExamPhase.SETUP -> Unit
        }
    }

    val openJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importJsonFromUri(it) }
    }

    when (state.phase) {
        McqExamPhase.ACTIVE -> {
            LandscapeTeacherQuizStage(
                state = state,
                onSelectAnswer = viewModel::selectAnswer,
                onRevealExplanation = viewModel::revealCurrentExplanationForTeaching,
                onPrevious = viewModel::previousQuestion,
                onNextOrFinish = viewModel::nextQuestion,
                onFinishNow = { viewModel.finishQuiz(timedOut = false) },
                onGoToQuestion = viewModel::goToQuestion,
                onToggleScratchTool = viewModel::setScratchTool,
                onToggleMute = viewModel::toggleMute,
                onTogglePalette = viewModel::togglePalette,
                onExitToSetup = viewModel::returnToSetup
            )
        }

        McqExamPhase.RESULT -> {
            QuizScorecardScreen(
                state = state,
                onToggleMistakesOnly = viewModel::setShowMistakesOnlyInReview,
                onRetryMistakes = viewModel::retryMistakesOnly,
                onRetakeFull = { viewModel.startQuiz() },
                onBackToSetup = viewModel::returnToSetup
            )
        }

        McqExamPhase.SETUP -> {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = stringResource(R.string.tool_mcq_exam),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = stringResource(R.string.mcq_exam_hub_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = { navController.popBackStack() },
                                modifier = Modifier.testTag("mcq_exam_back")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.go_back)
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = viewModel::toggleMute,
                                modifier = Modifier.testTag("mcq_setup_sound_toggle")
                            ) {
                                Icon(
                                    imageVector = if (state.isMuted) {
                                        Icons.AutoMirrored.Rounded.VolumeOff
                                    } else {
                                        Icons.AutoMirrored.Rounded.VolumeUp
                                    },
                                    contentDescription = stringResource(R.string.mcq_toggle_sound)
                                )
                            }
                            IconButton(
                                onClick = { navController.navigateToMcqCreatorTool(null) },
                                modifier = Modifier.testTag("mcq_hub_create_new")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.tool_mcq_creator)
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                }
            ) { paddingValues ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 780.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Import Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    openJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                modifier = Modifier.testTag("mcq_import_file_button")
                            ) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.mcq_import_json_file))
                            }

                            OutlinedButton(
                                onClick = viewModel::showPasteDialog,
                                modifier = Modifier.testTag("mcq_import_paste_button")
                            ) {
                                Icon(Icons.Rounded.ContentPasteGo, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.mcq_paste_json))
                            }

                            OutlinedButton(
                                onClick = { navController.navigateToMcqCreatorTool(null) },
                                modifier = Modifier.testTag("mcq_open_creator_button")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.tool_mcq_creator))
                            }
                        }

                        // Mode Switcher: Practice Mode vs Exam Mode (Timed from JSON)
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.mcq_select_mode_title),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ModeOptionCard(
                                        title = stringResource(R.string.mcq_mode_practice),
                                        subtitle = stringResource(R.string.mcq_mode_practice_desc),
                                        icon = Icons.Rounded.School,
                                        accent = PracticeAccent,
                                        selected = state.mode == ExamMode.PRACTICE,
                                        onClick = { viewModel.setMode(ExamMode.PRACTICE) },
                                        testTag = "mcq_mode_practice_card",
                                        modifier = Modifier.weight(1f)
                                    )
                                    ModeOptionCard(
                                        title = stringResource(R.string.mcq_mode_exam),
                                        subtitle = stringResource(R.string.mcq_mode_exam_desc),
                                        icon = Icons.Rounded.Timer,
                                        accent = ExamAccent,
                                        selected = state.mode == ExamMode.EXAM,
                                        onClick = { viewModel.setMode(ExamMode.EXAM) },
                                        testTag = "mcq_mode_exam_card",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Subject & Chapter Filters
                        if (state.subjects.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(R.string.mcq_filter_subject),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = state.selectedSubjectFilter == null,
                                        onClick = { viewModel.setSubjectFilter(null) },
                                        label = { Text(stringResource(R.string.all_selected)) }
                                    )
                                    state.subjects.forEach { subj ->
                                        FilterChip(
                                            selected = state.selectedSubjectFilter == subj,
                                            onClick = { viewModel.setSubjectFilter(subj) },
                                            label = { Text(subj) }
                                        )
                                    }
                                }

                                if (state.chaptersForSubjectFilter.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilterChip(
                                            selected = state.selectedChapterFilter == null,
                                            onClick = { viewModel.setChapterFilter(null) },
                                            label = { Text(stringResource(R.string.mcq_all_chapters)) }
                                        )
                                        state.chaptersForSubjectFilter.forEach { ch ->
                                            FilterChip(
                                                selected = state.selectedChapterFilter == ch,
                                                onClick = { viewModel.setChapterFilter(ch) },
                                                label = { Text(ch) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Exam Paper Library Cards
                        Text(
                            text = stringResource(R.string.mcq_available_papers),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            state.filteredExams.forEach { exam ->
                                ExamPaperCard(
                                    paper = exam,
                                    isSelected = state.selectedExam?.id == exam.id,
                                    onSelect = { viewModel.selectExam(exam) },
                                    onEdit = { navController.navigateToMcqCreatorTool(exam.id) },
                                    onDelete = if (!exam.isBuiltIn) {
                                        { viewModel.deleteExam(exam.id) }
                                    } else {
                                        null
                                    }
                                )
                            }
                        }

                        // Big Landscape Teacher Mode Launch CTA
                        Button(
                            onClick = { viewModel.startQuiz() },
                            enabled = state.selectedExam != null,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (state.mode == ExamMode.EXAM) ExamAccent else PracticeAccent
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("mcq_start_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color(0xFF061B1E),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    if (state.mode == ExamMode.EXAM) {
                                        R.string.mcq_start_landscape_exam
                                    } else {
                                        R.string.mcq_start_landscape_practice
                                    }
                                ),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF061B1E)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }

            if (state.isPasteDialogVisible) {
                PasteImportDialog(
                    input = state.pasteJsonInput,
                    error = state.pasteJsonError,
                    onInputChange = viewModel::updatePasteJsonInput,
                    onCopySample = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("MCQ JSON Sample", McqJsonCodec.sampleJsonTemplate()))
                    },
                    onImport = viewModel::importPastedJson,
                    onDismiss = viewModel::hidePasteDialog
                )
            }
        }
    }
}

@Composable
private fun ModeOptionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        ),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ExamPaperCard(
    paper: McqExamPaper,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) ExamAccent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) ExamAccent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onSelect)
            .testTag("mcq_paper_card_${paper.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ExamAccent.copy(alpha = 0.16f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Quiz,
                        contentDescription = null,
                        tint = ExamAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = paper.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val chapterPart = if (paper.chapter.isNotBlank()) " • ${paper.chapter}" else ""
                Text(
                    text = "${paper.subject}$chapterPart • ${paper.questions.size} MCQs • ${formatTimer(paper.effectiveTimerSeconds)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("mcq_edit_paper_${paper.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.mcq_reedit_action),
                    modifier = Modifier.size(20.dp)
                )
            }

            if (onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("mcq_delete_paper_${paper.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.delete_note),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PasteImportDialog(
    input: String,
    error: String?,
    onInputChange: (String) -> Unit,
    onCopySample: () -> Unit,
    onImport: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .heightIn(max = 480.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.mcq_paste_json),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onDismiss) {
                            Text(stringResource(R.string.cancel))
                        }
                        Button(
                            onClick = onImport,
                            enabled = input.isNotBlank(),
                            modifier = Modifier.testTag("mcq_confirm_paste_import")
                        ) {
                            Text(stringResource(R.string.mcq_import_action))
                        }
                    }

                    HorizontalDivider()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(onClick = onCopySample) {
                            Text(stringResource(R.string.mcq_copy_sample_format))
                        }

                        OutlinedTextField(
                            value = input,
                            onValueChange = onInputChange,
                            label = { Text(stringResource(R.string.mcq_json_input_label)) },
                            placeholder = { Text(stringResource(R.string.mcq_json_input_hint)) },
                            minLines = 5,
                            maxLines = 9,
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (error != null) {
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}
