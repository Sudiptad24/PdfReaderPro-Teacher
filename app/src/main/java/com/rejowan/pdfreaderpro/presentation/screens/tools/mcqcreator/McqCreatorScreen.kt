package com.rejowan.pdfreaderpro.presentation.screens.tools.mcqcreator

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPasteGo
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.NavController
import com.rejowan.pdfreaderpro.R
import com.rejowan.pdfreaderpro.domain.model.McqExamPaper
import com.rejowan.pdfreaderpro.domain.model.McqJsonCodec
import com.rejowan.pdfreaderpro.presentation.navigation.navigateToMcqExamTool
import org.koin.androidx.compose.koinViewModel

private val CreatorAccent = Color(0xFF26A69A)
private val CorrectGreen = Color(0xFF4CAF50)
private val OptionLetters = listOf("A", "B", "C", "D")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun McqCreatorScreen(
    navController: NavController,
    initialExamId: String? = null,
    viewModel: McqCreatorViewModel = koinViewModel()
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(initialExamId) {
        viewModel.loadExamByIdIfPresent(initialExamId)
    }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { err ->
            snackbarHostState.showSnackbar(err)
            viewModel.clearErrorMessage()
        }
    }

    val openJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.openJsonFromUri(it) }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { viewModel.exportToUri(it) }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.tool_mcq_creator),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.mcq_questions_count_format, state.questions.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = { navController.popBackStack() },
                        modifier = Modifier.testTag("mcq_creator_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.go_back)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.showJsonPreview() },
                        modifier = Modifier.testTag("mcq_creator_preview_json")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = stringResource(R.string.mcq_preview_json)
                        )
                    }
                    IconButton(
                        onClick = { viewModel.resetNewExam() },
                        modifier = Modifier.testTag("mcq_creator_reset")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = stringResource(R.string.mcq_new_exam)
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
                .padding(paddingValues)
                .imePadding(),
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
                // Quick Import / Re-Edit Action Strip
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, CreatorAccent.copy(alpha = 0.28f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.mcq_quick_import_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = CreatorAccent
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { viewModel.showPasteJsonDialog() },
                                modifier = Modifier.testTag("mcq_paste_json_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentPasteGo,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.mcq_paste_json_autofill))
                            }

                            OutlinedButton(
                                onClick = {
                                    openJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                modifier = Modifier.testTag("mcq_open_json_file_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FolderOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.mcq_open_json_file))
                            }

                            OutlinedButton(
                                onClick = { viewModel.showLoadLibraryDialog() },
                                modifier = Modifier.testTag("mcq_load_saved_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LibraryBooks,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.mcq_reedit_saved))
                            }
                        }
                    }
                }

                // Exam Metadata Section
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.mcq_exam_details_header),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )

                        OutlinedTextField(
                            value = state.title,
                            onValueChange = viewModel::updateTitle,
                            label = { Text(stringResource(R.string.mcq_exam_title_label)) },
                            placeholder = { Text(stringResource(R.string.mcq_exam_title_hint)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mcq_creator_title_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = state.subject,
                                onValueChange = viewModel::updateSubject,
                                label = { Text(stringResource(R.string.mcq_subject_label)) },
                                placeholder = { Text(stringResource(R.string.mcq_subject_hint)) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mcq_creator_subject_input")
                            )

                            OutlinedTextField(
                                value = state.chapter,
                                onValueChange = viewModel::updateChapter,
                                label = { Text(stringResource(R.string.mcq_chapter_label)) },
                                placeholder = { Text(stringResource(R.string.mcq_chapter_hint)) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mcq_creator_chapter_input")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = state.durationMinutesText,
                                onValueChange = viewModel::updateDurationMinutes,
                                label = { Text(stringResource(R.string.mcq_timer_minutes_label)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .width(150.dp)
                                    .testTag("mcq_creator_timer_input")
                            )

                            OutlinedTextField(
                                value = state.description,
                                onValueChange = viewModel::updateDescription,
                                label = { Text(stringResource(R.string.mcq_description_label)) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mcq_creator_desc_input")
                            )
                        }
                    }
                }

                // Question Navigator Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    state.questions.forEachIndexed { idx, q ->
                        val isSelected = idx == state.selectedQuestionIndex
                        val isComplete = q.question.isNotBlank() && q.options.count { it.isNotBlank() } >= 2
                        Surface(
                            shape = CircleShape,
                            color = when {
                                isSelected -> CreatorAccent
                                isComplete -> CreatorAccent.copy(alpha = 0.16f)
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable { viewModel.selectQuestion(idx) }
                                .testTag("mcq_q_chip_$idx")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    FilledTonalButton(
                        onClick = viewModel::addQuestion,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("mcq_add_question_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.mcq_add_question))
                    }
                }

                // Active Question Card
                val activeQ = state.activeQuestion
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.mcq_question_number_of,
                                    state.selectedQuestionIndex + 1,
                                    state.questions.size
                                ),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = CreatorAccent
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(
                                    onClick = viewModel::duplicateActiveQuestion,
                                    modifier = Modifier.testTag("mcq_duplicate_question")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = stringResource(R.string.mcq_duplicate_question),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = viewModel::removeActiveQuestion,
                                    modifier = Modifier.testTag("mcq_delete_question")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.mcq_delete_question),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = activeQ.question,
                            onValueChange = viewModel::updateActiveQuestionText,
                            label = { Text(stringResource(R.string.mcq_question_prompt_label)) },
                            placeholder = { Text(stringResource(R.string.mcq_question_prompt_hint)) },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mcq_question_input")
                        )

                        OutlinedTextField(
                            value = activeQ.chapter,
                            onValueChange = viewModel::updateActiveQuestionChapter,
                            label = { Text(stringResource(R.string.mcq_question_chapter_optional)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mcq_question_chapter_input")
                        )

                        Text(
                            text = stringResource(R.string.mcq_options_tap_correct_hint),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OptionLetters.forEachIndexed { optIdx, letter ->
                            val isCorrect = activeQ.correctIndex == optIdx
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isCorrect) CorrectGreen else MaterialTheme.colorScheme.surfaceContainerHighest,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .clickable { viewModel.updateActiveQuestionCorrectIndex(optIdx) }
                                        .testTag("mcq_option_correct_$optIdx")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = stringResource(R.string.mcq_mark_option_correct, letter),
                                            tint = if (isCorrect) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = activeQ.options.getOrElse(optIdx) { "" },
                                    onValueChange = { viewModel.updateActiveQuestionOption(optIdx, it) },
                                    label = { Text(stringResource(R.string.mcq_option_label, letter)) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("mcq_option_input_$optIdx")
                                )
                            }
                        }

                        OutlinedTextField(
                            value = activeQ.explanation,
                            onValueChange = viewModel::updateActiveQuestionExplanation,
                            label = { Text(stringResource(R.string.mcq_explanation_label)) },
                            placeholder = { Text(stringResource(R.string.mcq_explanation_hint)) },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mcq_explanation_input")
                        )
                    }
                }

                // Bottom Save / Export / Launch Bar
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.saveToLibrary() },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mcq_save_library_button")
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.mcq_save_library))
                            }

                            OutlinedButton(
                                onClick = {
                                    exportJsonLauncher.launch(viewModel.suggestedExportFilename())
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mcq_export_json_button")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.mcq_export_json))
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val jsonText = viewModel.buildCurrentJsonString()
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/json"
                                        putExtra(Intent.EXTRA_SUBJECT, state.title.ifBlank { "MCQ Exam JSON" })
                                        putExtra(Intent.EXTRA_TEXT, jsonText)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.mcq_share_json)))
                                },
                                modifier = Modifier
                                    .weight(0.45f)
                                    .testTag("mcq_share_json_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.share_pdf))
                            }

                            Button(
                                onClick = {
                                    viewModel.saveToLibrary { saved ->
                                        navController.navigateToMcqExamTool(saved.id)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CreatorAccent),
                                modifier = Modifier
                                    .weight(0.55f)
                                    .testTag("mcq_creator_start_quiz")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.mcq_launch_quiz))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (state.isPasteJsonDialogVisible) {
        PasteJsonAutoFillDialog(
            input = state.pasteJsonInput,
            error = state.pasteJsonError,
            preview = state.pasteJsonPreview,
            onInputChange = viewModel::updatePasteJsonInput,
            onCopySample = {
                copyTextToClipboard(context, "MCQ Sample JSON", McqJsonCodec.sampleJsonTemplate())
            },
            onPasteClipboard = {
                val clip = readClipboardText(context)
                if (!clip.isNullOrBlank()) {
                    viewModel.updatePasteJsonInput(clip)
                }
            },
            onApply = viewModel::applyPastedJson,
            onDismiss = viewModel::hidePasteJsonDialog
        )
    }

    if (state.isLoadLibraryDialogVisible) {
        LoadSavedExamDialog(
            exams = state.savedExams,
            onSelect = viewModel::loadPaperFromLibrary,
            onDismiss = viewModel::hideLoadLibraryDialog
        )
    }

    if (state.isJsonPreviewVisible) {
        val currentJson = remember(state.title, state.subject, state.chapter, state.durationMinutesText, state.description, state.questions) {
            viewModel.buildCurrentJsonString()
        }
        AlertDialog(
            onDismissRequest = viewModel::hideJsonPreview,
            title = { Text(stringResource(R.string.mcq_preview_json)) },
            text = {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    Text(
                        text = currentJson,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    copyTextToClipboard(context, "MCQ JSON", currentJson)
                    viewModel.hideJsonPreview()
                }) {
                    Text(stringResource(R.string.mcq_copy_json))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::hideJsonPreview) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun PasteJsonAutoFillDialog(
    input: String,
    error: String?,
    preview: McqExamPaper?,
    onInputChange: (String) -> Unit,
    onCopySample: () -> Unit,
    onPasteClipboard: () -> Unit,
    onApply: () -> Unit,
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
                tonalElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .heightIn(max = 540.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.mcq_paste_json_autofill),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onDismiss) {
                            Text(stringResource(R.string.cancel))
                        }
                        Button(
                            onClick = onApply,
                            enabled = preview != null,
                            modifier = Modifier.testTag("mcq_apply_pasted_json")
                        ) {
                            Text(stringResource(R.string.mcq_autofill_apply))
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onPasteClipboard,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.mcq_paste_from_clipboard))
                            }
                            OutlinedButton(
                                onClick = onCopySample,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.mcq_copy_sample_format))
                            }
                        }

                        OutlinedTextField(
                            value = input,
                            onValueChange = onInputChange,
                            label = { Text(stringResource(R.string.mcq_json_input_label)) },
                            placeholder = { Text(stringResource(R.string.mcq_json_input_hint)) },
                            minLines = 5,
                            maxLines = 9,
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mcq_paste_json_field")
                        )

                        AnimatedVisibility(visible = error != null) {
                            Text(
                                text = error.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        AnimatedVisibility(visible = preview != null) {
                            preview?.let { p ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CorrectGreen.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, CorrectGreen.copy(alpha = 0.4f))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = p.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = CorrectGreen
                                        )
                                        Text(
                                            text = "${p.subject} • ${p.chapter.ifBlank { "-" }} • ${p.durationMinutes} min • ${p.questions.size} MCQs",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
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
private fun LoadSavedExamDialog(
    exams: List<McqExamPaper>,
    onSelect: (McqExamPaper) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.mcq_reedit_saved)) },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(exams, key = { it.id }) { paper ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(paper) }
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = paper.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${paper.subject} • ${paper.chapter.ifBlank { "-" }} • ${paper.questions.size} MCQs",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

private fun copyTextToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun readClipboardText(context: Context): String? {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
    val clip = cm.primaryClip ?: return null
    if (clip.itemCount == 0) return null
    return clip.getItemAt(0).coerceToText(context)?.toString()
}
