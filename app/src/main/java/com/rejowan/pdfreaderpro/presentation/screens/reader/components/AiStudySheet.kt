package com.rejowan.pdfreaderpro.presentation.screens.reader.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rejowan.pdfreaderpro.R
import com.rejowan.pdfreaderpro.data.local.AiProvider
import com.rejowan.pdfreaderpro.presentation.components.AiApiConfigSheet
import com.rejowan.pdfreaderpro.presentation.screens.reader.ai.AiMcqItem
import com.rejowan.pdfreaderpro.presentation.screens.reader.ai.AiQuizUiState
import com.rejowan.pdfreaderpro.presentation.screens.reader.ai.AiStudyTab
import com.rejowan.pdfreaderpro.presentation.screens.reader.ai.AiStudyViewModel
import com.rejowan.pdfreaderpro.presentation.screens.reader.ai.AiTextUiState
import kotlinx.coroutines.launch

private val AiAccent = Color(0xFF8B5CF6)
private val CorrectGreen = Color(0xFF10B981)
private val WrongRed = Color(0xFFEF4444)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiStudySheet(
    viewModel: AiStudyViewModel,
    onSpeakText: (String) -> Unit,
    onOpenInExamTool: (String) -> Unit = {},
    onOpenInCreatorTool: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()

    var followUpInput by remember { mutableStateOf("") }
    var customTextInput by remember { mutableStateOf("") }
    var showPageJumpDialog by remember { mutableStateOf(false) }
    var showApiSettingsSheet by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = 760.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isLandscape = maxWidth >= 560.dp
            val maxSheetHeight = if (isLandscape) 520.dp else 680.dp

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 340.dp, max = maxSheetHeight)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp)
            ) {
                // Header: AI Badge + Title + Inline Page Switcher + API Config + Refresh + Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AiAccent.copy(alpha = 0.14f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = AiAccent,
                            modifier = Modifier.padding(8.dp).size(18.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.ai_study_assistant),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                        val providerLabel = when (state.activeConfig.provider) {
                            AiProvider.BUILTIN -> stringResource(R.string.ai_provider_builtin)
                            AiProvider.GEMINI -> state.activeConfig.geminiModel
                            AiProvider.CUSTOM -> state.activeConfig.customModel
                        }
                        Text(
                            text = providerLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }

                    // Page Stepper Pill (< Page X / Y >)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { viewModel.loadPage(state.currentPage0 - 1) },
                                enabled = state.currentPage0 > 0,
                                modifier = Modifier.size(36.dp).testTag("ai_page_prev_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronLeft,
                                    contentDescription = stringResource(R.string.previous_page),
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Text(
                                text = "${state.currentPage0 + 1} / ${state.totalPages}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = AiAccent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showPageJumpDialog = true }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .testTag("ai_page_selector_pill")
                            )

                            IconButton(
                                onClick = { viewModel.loadPage(state.currentPage0 + 1) },
                                enabled = state.currentPage0 < state.totalPages - 1,
                                modifier = Modifier.size(36.dp).testTag("ai_page_next_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = stringResource(R.string.next_page),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { showApiSettingsSheet = true },
                        modifier = Modifier.size(40.dp).testTag("ai_api_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = stringResource(R.string.ai_api_settings_title),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = { viewModel.regenerateCurrentTab() },
                        modifier = Modifier.size(40.dp).testTag("ai_regenerate_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_refresh),
                            tint = AiAccent
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(40.dp).testTag("ai_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.close),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 3 Tabs: Summary | Easy Explanation (BN) | Generate MCQs
                val tabs = listOf(
                    AiStudyTab.SUMMARY to R.string.ai_summary_tab,
                    AiStudyTab.EXPLAIN_BN to R.string.ai_explain_tab,
                    AiStudyTab.MCQ_QUIZ to R.string.ai_quiz_tab
                )
                val selectedIdx = tabs.indexOfFirst { it.first == state.activeTab }.coerceAtLeast(0)

                TabRow(
                    selectedTabIndex = selectedIdx,
                    containerColor = Color.Transparent,
                    contentColor = AiAccent
                ) {
                    tabs.forEach { (tab, titleRes) ->
                        Tab(
                            selected = state.activeTab == tab,
                            onClick = { viewModel.selectTab(tab) },
                            modifier = Modifier.testTag("ai_tab_${tab.name.lowercase()}"),
                            text = {
                                Text(
                                    text = stringResource(titleRes),
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (state.activeTab == tab) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Body Content
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    when {
                        state.isExtractingText -> {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(color = AiAccent)
                                    Text(
                                        text = stringResource(R.string.ai_extracting_page, state.currentPage0 + 1),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        state.sourceText.isBlank() -> {
                            EmptyPageSourceView(
                                pageNumber = state.currentPage0 + 1,
                                customText = customTextInput,
                                onCustomTextChange = { customTextInput = it },
                                onGenerateWithCustomText = {
                                    viewModel.useCustomSourceText(customTextInput)
                                },
                                onRetryExtract = { viewModel.loadPage(state.currentPage0, forceReload = true) },
                                onPickAnotherPage = { showPageJumpDialog = true }
                            )
                        }

                        else -> when (state.activeTab) {
                            AiStudyTab.SUMMARY -> AiTextContentView(
                                uiState = state.summaryState,
                                onRetry = { viewModel.regenerateCurrentTab() },
                                onOpenApiSettings = { showApiSettingsSheet = true },
                                onSpeakText = onSpeakText
                            )
                            AiStudyTab.EXPLAIN_BN -> AiTextContentView(
                                uiState = state.explainState,
                                onRetry = { viewModel.regenerateCurrentTab() },
                                onOpenApiSettings = { showApiSettingsSheet = true },
                                onSpeakText = onSpeakText
                            )
                            AiStudyTab.MCQ_QUIZ -> AiQuizContentView(
                                uiState = state.quizState,
                                mcqCount = state.mcqCount,
                                selectedAnswers = state.selectedAnswers,
                                onSelectMcqCount = { viewModel.setMcqCount(it) },
                                onSelectOption = { qIdx, optIdx -> viewModel.selectQuizOption(qIdx, optIdx) },
                                onResetQuiz = { viewModel.resetQuizAnswers() },
                                onOpenInExamTool = {
                                    coroutineScope.launch {
                                        val saved = viewModel.saveMcqsToExamStore()
                                        if (saved != null) {
                                            onDismiss()
                                            onOpenInExamTool(saved.id)
                                        }
                                    }
                                },
                                onOpenInCreatorTool = {
                                    coroutineScope.launch {
                                        val saved = viewModel.saveMcqsToExamStore()
                                        if (saved != null) {
                                            onDismiss()
                                            onOpenInCreatorTool(saved.id)
                                        }
                                    }
                                },
                                onOpenApiSettings = { showApiSettingsSheet = true },
                                onRetry = { viewModel.regenerateCurrentTab() }
                            )
                        }
                    }
                }

                // Follow-up Ask Bar (shown on Summary & Explain tabs when source text is loaded)
                if (state.activeTab != AiStudyTab.MCQ_QUIZ && state.sourceText.isNotBlank() && !state.isExtractingText) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = followUpInput,
                            onValueChange = { followUpInput = it },
                            placeholder = { Text(stringResource(R.string.ai_ask_placeholder)) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f).testTag("ai_followup_input")
                        )
                        IconButton(
                            onClick = {
                                val q = followUpInput.trim()
                                if (q.isNotEmpty()) {
                                    viewModel.askFollowUp(q)
                                    followUpInput = ""
                                }
                            },
                            enabled = followUpInput.isNotBlank(),
                            modifier = Modifier.size(48.dp).testTag("ai_followup_send")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = stringResource(R.string.ai_ask_send),
                                tint = if (followUpInput.isNotBlank()) AiAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPageJumpDialog) {
        AiPageJumpDialog(
            currentPage1 = state.currentPage0 + 1,
            totalPages = state.totalPages,
            onConfirm = { target1 ->
                showPageJumpDialog = false
                viewModel.loadPage(target1 - 1)
            },
            onDismiss = { showPageJumpDialog = false }
        )
    }

    if (showApiSettingsSheet) {
        AiApiConfigSheet(
            currentConfig = state.activeConfig,
            onSave = { provider, geminiKey, geminiModel, customBaseUrl, customKey, customModel ->
                viewModel.saveAiConfig(
                    provider = provider,
                    geminiApiKey = geminiKey,
                    geminiModel = geminiModel,
                    customBaseUrl = customBaseUrl,
                    customApiKey = customKey,
                    customModel = customModel
                )
            },
            onDismiss = { showApiSettingsSheet = false }
        )
    }
}

@Composable
private fun EmptyPageSourceView(
    pageNumber: Int,
    customText: String,
    onCustomTextChange: (String) -> Unit,
    onGenerateWithCustomText: () -> Unit,
    onRetryExtract: () -> Unit,
    onPickAnotherPage: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.ai_no_text_on_page_title, pageNumber),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = stringResource(R.string.ai_no_text_on_page_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRetryExtract,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.cd_retry))
                    }
                    OutlinedButton(
                        onClick = onPickAnotherPage,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(stringResource(R.string.ai_select_page_title))
                    }
                }
            }
        }

        OutlinedTextField(
            value = customText,
            onValueChange = onCustomTextChange,
            label = { Text(stringResource(R.string.ai_manual_text_label)) },
            placeholder = { Text(stringResource(R.string.ai_manual_text_hint)) },
            minLines = 3,
            maxLines = 6,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("ai_manual_text_input")
        )

        Button(
            onClick = onGenerateWithCustomText,
            enabled = customText.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = AiAccent),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("ai_manual_generate_button")
        ) {
            Text(stringResource(R.string.ai_generate_from_text), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AiTextContentView(
    uiState: AiTextUiState,
    onRetry: () -> Unit,
    onOpenApiSettings: () -> Unit,
    onSpeakText: (String) -> Unit
) {
    when (uiState) {
        AiTextUiState.Idle, AiTextUiState.Loading -> {
            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(color = AiAccent)
                    Text(
                        text = stringResource(R.string.ai_thinking),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        is AiTextUiState.Streaming -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                SelectionContainer {
                    Text(
                        text = uiState.text,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("ai_streaming_text")
                    )
                }
            }
        }
        is AiTextUiState.Success -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = { onSpeakText(uiState.text) },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("ai_speak_result_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = AiAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.tts_read_aloud), style = MaterialTheme.typography.labelMedium)
                    }
                }
                SelectionContainer {
                    Text(
                        text = uiState.text,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 23.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("ai_result_text")
                    )
                }
            }
        }
        is AiTextUiState.Error -> {
            AiErrorCard(
                message = uiState.message,
                onRetry = onRetry,
                onOpenApiSettings = onOpenApiSettings
            )
        }
    }
}

@Composable
private fun AiQuizContentView(
    uiState: AiQuizUiState,
    mcqCount: Int,
    selectedAnswers: Map<Int, Int>,
    onSelectMcqCount: (Int) -> Unit,
    onSelectOption: (Int, Int) -> Unit,
    onResetQuiz: () -> Unit,
    onOpenInExamTool: () -> Unit,
    onOpenInCreatorTool: () -> Unit,
    onOpenApiSettings: () -> Unit,
    onRetry: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        // Compact MCQ Count Selector Bar (5 / 10 / 15 / 20 questions)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(R.string.ai_mcq_count_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 4.dp)
            )
            listOf(5, 10, 15, 20).forEach { count ->
                val isSelected = mcqCount == count
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) AiAccent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, if (isSelected) AiAccent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectMcqCount(count) }
                        .testTag("ai_mcq_count_$count")
                ) {
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) AiAccent else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when (uiState) {
                AiQuizUiState.Idle, AiQuizUiState.Loading -> {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(color = AiAccent)
                            Text(
                                text = stringResource(R.string.ai_generating_quiz),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                is AiQuizUiState.Success -> {
                    val total = uiState.questions.size
                    val answered = selectedAnswers.size
                    val correctCount = selectedAnswers.count { (qIdx, optIdx) ->
                        uiState.questions.getOrNull(qIdx)?.correctIndex == optIdx
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        // Connect directly to App MCQ Exam & MCQ Creator Tools
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = AiAccent.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, AiAccent.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = onOpenInExamTool,
                                        colors = ButtonDefaults.buttonColors(containerColor = AiAccent),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.weight(1f).testTag("ai_mcq_start_exam_button")
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = stringResource(R.string.ai_mcq_start_exam),
                                            maxLines = 1,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = onOpenInCreatorTool,
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.weight(1f).testTag("ai_mcq_edit_creator_button")
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = AiAccent, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = stringResource(R.string.ai_mcq_edit_in_creator),
                                            maxLines = 1,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }

                        if (answered > 0) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Rounded.Quiz, contentDescription = null, tint = AiAccent, modifier = Modifier.size(18.dp))
                                            Text(
                                                text = "$correctCount / $total (${answered}/$total)",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = AiAccent
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = onResetQuiz,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(stringResource(R.string.reset), style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }

                        itemsIndexed(uiState.questions) { qIdx, item ->
                            AiMcqCard(
                                index = qIdx,
                                item = item,
                                pickedIndex = selectedAnswers[qIdx],
                                onPick = { optIdx -> onSelectOption(qIdx, optIdx) }
                            )
                        }
                    }
                }
                is AiQuizUiState.Error -> {
                    AiErrorCard(
                        message = uiState.message,
                        onRetry = onRetry,
                        onOpenApiSettings = onOpenApiSettings
                    )
                }
            }
        }
    }
}

@Composable
private fun AiMcqCard(
    index: Int,
    item: AiMcqItem,
    pickedIndex: Int?,
    onPick: (Int) -> Unit
) {
    val isAnswered = pickedIndex != null
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth().testTag("ai_mcq_card_$index")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "${index + 1}. ${item.question}",
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )

            item.options.forEachIndexed { optIdx, optionText ->
                val isPicked = pickedIndex == optIdx
                val isCorrectOption = optIdx == item.correctIndex

                val bgColor = when {
                    !isAnswered -> MaterialTheme.colorScheme.surface
                    isCorrectOption -> CorrectGreen.copy(alpha = 0.16f)
                    isPicked -> WrongRed.copy(alpha = 0.16f)
                    else -> MaterialTheme.colorScheme.surface
                }
                val borderColor = when {
                    !isAnswered -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    isCorrectOption -> CorrectGreen
                    isPicked -> WrongRed
                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = bgColor,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !isAnswered) { onPick(optIdx) }
                        .testTag("ai_mcq_${index}_opt_$optIdx")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val label = ('A' + optIdx).toString()
                        Surface(
                            shape = CircleShape,
                            color = borderColor.copy(alpha = 0.18f),
                            modifier = Modifier.size(26.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Text(
                            text = optionText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )

                        if (isAnswered && isCorrectOption) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = CorrectGreen, modifier = Modifier.size(18.dp))
                        } else if (isAnswered && isPicked && !isCorrectOption) {
                            Icon(Icons.Rounded.Cancel, contentDescription = null, tint = WrongRed, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            if (isAnswered && item.explanation.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AiAccent.copy(alpha = 0.1f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.explanation,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AiErrorCard(
    message: String,
    onRetry: () -> Unit,
    onOpenApiSettings: () -> Unit
) {
    val displayMsg = message.trim().ifBlank {
        "Unable to generate response. Check your internet or configure an AI API key in Settings."
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WrongRed.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, WrongRed.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = WrongRed, modifier = Modifier.size(32.dp))
            Text(
                text = displayMsg,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(containerColor = AiAccent),
                    modifier = Modifier.testTag("ai_error_retry_button")
                ) {
                    Text(stringResource(R.string.cd_retry))
                }
                OutlinedButton(
                    onClick = onOpenApiSettings,
                    modifier = Modifier.testTag("ai_error_api_settings_button")
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = AiAccent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.ai_api_settings_title))
                }
            }
        }
    }
}

@Composable
private fun AiPageJumpDialog(
    currentPage1: Int,
    totalPages: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember { mutableStateOf(currentPage1.toString()) }
    val parsed = input.toIntOrNull()
    val isValid = parsed != null && parsed in 1..totalPages

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ai_select_page_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.ai_select_page_hint, totalPages),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = { value ->
                        if (value.all { it.isDigit() } && value.length <= 5) {
                            input = value
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text(stringResource(R.string.ai_page_number_label)) },
                    modifier = Modifier.fillMaxWidth().testTag("ai_page_jump_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { parsed?.let(onConfirm) },
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(containerColor = AiAccent),
                modifier = Modifier.testTag("ai_page_jump_confirm")
            ) {
                Text(stringResource(R.string.go))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
