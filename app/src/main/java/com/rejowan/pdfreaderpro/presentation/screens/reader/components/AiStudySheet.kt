package com.rejowan.pdfreaderpro.presentation.screens.reader.components

import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rejowan.pdfreaderpro.R
import com.rejowan.pdfreaderpro.data.local.AiProvider
import com.rejowan.pdfreaderpro.presentation.components.AiApiConfigSheet
import com.rejowan.pdfreaderpro.presentation.screens.reader.ai.AiMcqItem
import com.rejowan.pdfreaderpro.presentation.screens.reader.ai.AiQuizUiState
import com.rejowan.pdfreaderpro.presentation.screens.reader.ai.AiStudyState
import com.rejowan.pdfreaderpro.presentation.screens.reader.ai.AiStudyTab
import com.rejowan.pdfreaderpro.presentation.screens.reader.ai.AiStudyViewModel
import com.rejowan.pdfreaderpro.presentation.screens.reader.ai.AiTextUiState
import kotlinx.coroutines.launch

private val AiAccent = Color(0xFF8B5CF6)
private val CorrectGreen = Color(0xFF10B981)
private val WrongRed = Color(0xFFEF4444)

@Composable
fun AiStudySheet(
    viewModel: AiStudyViewModel,
    onSpeakText: (String) -> Unit,
    onOpenInExamTool: (String) -> Unit = {},
    onOpenInCreatorTool: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    var followUpInput by remember { mutableStateOf("") }
    var customTextInput by remember { mutableStateOf("") }
    var showPageRangeDialog by remember { mutableStateOf(false) }
    var showAskPromptDialog by remember { mutableStateOf(false) }
    var showApiSettingsSheet by remember { mutableStateOf(false) }
    var isOutputFullscreen by remember { mutableStateOf(false) }
    var isExportingPdf by remember { mutableStateOf(false) }

    fun handleExportPdf() {
        if (isExportingPdf) return
        coroutineScope.launch {
            isExportingPdf = true
            val res = viewModel.exportCurrentOutputToPdf(context)
            isExportingPdf = false
            res.fold(
                onSuccess = { file ->
                    Toast.makeText(context, context.getString(R.string.study_exported_pdf_toast, file.name), Toast.LENGTH_LONG).show()
                },
                onFailure = { err ->
                    Toast.makeText(context, err.localizedMessage ?: "Export failed", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    fun handleSaveNote() {
        coroutineScope.launch {
            val res = viewModel.saveCurrentOutputToStudyNotes()
            res.fold(
                onSuccess = {
                    Toast.makeText(context, context.getString(R.string.study_note_saved_toast), Toast.LENGTH_SHORT).show()
                },
                onFailure = { err ->
                    Toast.makeText(context, err.localizedMessage ?: "Failed to save note", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    val canExpandOutput = hasExpandableOutput(state)
    val effectiveFullscreen = isOutputFullscreen && canExpandOutput

    BackHandler(enabled = effectiveFullscreen) {
        isOutputFullscreen = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface
        ) {
            if (effectiveFullscreen) {
                AiFullscreenOutputView(
                    state = state,
                    onSpeakText = onSpeakText,
                    onSelectOption = { qIdx, optIdx -> viewModel.selectQuizOption(qIdx, optIdx) },
                    onResetQuiz = { viewModel.resetQuizAnswers() },
                    onOpenInExamTool = {
                        coroutineScope.launch {
                            val saved = viewModel.saveMcqsToExamStore()
                            if (saved != null) {
                                isOutputFullscreen = false
                                onDismiss()
                                onOpenInExamTool(saved.id)
                            }
                        }
                    },
                    onOpenInCreatorTool = {
                        coroutineScope.launch {
                            val saved = viewModel.saveMcqsToExamStore()
                            if (saved != null) {
                                isOutputFullscreen = false
                                onDismiss()
                                onOpenInCreatorTool(saved.id)
                            }
                        }
                    },
                    onExportPdf = ::handleExportPdf,
                    onSaveNote = ::handleSaveNote,
                    onExitFullscreen = { isOutputFullscreen = false }
                )
            } else {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .imePadding()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    val isWideSplitLayout = maxWidth >= 840.dp && maxHeight >= 520.dp
                    val isCompactLandscape = !isWideSplitLayout && maxWidth > maxHeight

                    Column(modifier = Modifier.fillMaxSize()) {
                        AiWorkspaceHeader(
                            state = state,
                            isCompact = isCompactLandscape,
                            showExpandButton = canExpandOutput,
                            onExpandOutput = { isOutputFullscreen = true },
                            onPrevPage = {
                                val span = (state.rangeEndPage0 - state.rangeStartPage0).coerceAtLeast(0)
                                val newStart = (state.rangeStartPage0 - 1).coerceAtLeast(0)
                                val newEnd = (newStart + span).coerceAtMost(state.totalPages - 1)
                                viewModel.loadPageRange(newStart, newEnd)
                            },
                            onNextPage = {
                                val span = (state.rangeEndPage0 - state.rangeStartPage0).coerceAtLeast(0)
                                val newStart = (state.rangeStartPage0 + 1).coerceAtMost(state.totalPages - 1)
                                val newEnd = (newStart + span).coerceAtMost(state.totalPages - 1)
                                viewModel.loadPageRange(newStart, newEnd)
                            },
                            onOpenRangeDialog = { showPageRangeDialog = true },
                            onOpenApiSettings = { showApiSettingsSheet = true },
                            onRefresh = { viewModel.regenerateCurrentTab() },
                            onDismiss = onDismiss
                        )

                        Spacer(modifier = Modifier.height(if (isCompactLandscape) 3.dp else 6.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                        Spacer(modifier = Modifier.height(if (isCompactLandscape) 4.dp else 8.dp))

                        if (isWideSplitLayout) {
                            // Two-column TV & Tablet Landscape Workspace
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                // Left Control Rail
                                Column(
                                    modifier = Modifier
                                        .width(310.dp)
                                        .fillMaxHeight()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    AiSourceScopeCard(
                                        state = state,
                                        onOpenRangeDialog = { showPageRangeDialog = true },
                                        onToggleVision = { viewModel.toggleIncludeVision(it) }
                                    )

                                    AiModeVerticalSelector(
                                        activeTab = state.activeTab,
                                        onSelectTab = { viewModel.selectTab(it) }
                                    )

                                    if (state.activeTab == AiStudyTab.MCQ_QUIZ) {
                                        McqCountSelectorRow(
                                            mcqCount = state.mcqCount,
                                            onSelectMcqCount = { viewModel.setMcqCount(it) }
                                        )
                                    }

                                    Button(
                                        onClick = { viewModel.generateActiveTab() },
                                        enabled = !state.isExtractingText && state.hasSourceMaterial && !isActiveTabLoading(state),
                                        colors = ButtonDefaults.buttonColors(containerColor = AiAccent),
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(vertical = 13.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("ai_generate_primary_button")
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.ai_generate_action),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }

                                    if (state.hasSourceMaterial && !state.isExtractingText) {
                                        AiQuestionBar(
                                            value = followUpInput,
                                            onValueChange = { followUpInput = it },
                                            onSend = {
                                                val q = followUpInput.trim()
                                                if (q.isNotEmpty()) {
                                                    viewModel.askFollowUp(q)
                                                    followUpInput = ""
                                                }
                                            }
                                        )
                                    }
                                }

                                // Right Main Output Stage
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(18.dp)
                                    ) {
                                        AiMainStageContent(
                                            state = state,
                                            isLargeDisplay = true,
                                            customTextInput = customTextInput,
                                            onCustomTextChange = { customTextInput = it },
                                            onGenerateCustomText = { viewModel.useCustomSourceText(customTextInput) },
                                            onGenerateNow = { viewModel.generateActiveTab() },
                                            onRetryExtract = {
                                                viewModel.loadPageRange(state.rangeStartPage0, state.rangeEndPage0, forceReload = true)
                                            },
                                            onPickRange = { showPageRangeDialog = true },
                                            onSpeakText = onSpeakText,
                                            onExpandOutput = { isOutputFullscreen = true },
                                            onOpenApiSettings = { showApiSettingsSheet = true },
                                            onSelectMcqCount = { viewModel.setMcqCount(it) },
                                            showMcqCountRow = false,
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
                                            }
                                        )
                                    }
                                }
                            }
                        } else if (isCompactLandscape) {
                            // Phone Compact Landscape: 1 ultra-slim horizontal control bar + maximum vertical height for output
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AiSourceScopeChipsOnly(
                                    state = state,
                                    isCompact = true,
                                    onOpenRangeDialog = { showPageRangeDialog = true },
                                    onToggleVision = { viewModel.toggleIncludeVision(it) }
                                )

                                AiModePillRow(
                                    activeTab = state.activeTab,
                                    onSelectTab = { viewModel.selectTab(it) },
                                    enableScroll = false,
                                    isCompact = true
                                )

                                if (state.hasSourceMaterial && !state.isExtractingText) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, AiAccent.copy(alpha = 0.4f)),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { showAskPromptDialog = true }
                                            .testTag("ai_compact_ask_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ChatBubbleOutline,
                                                contentDescription = null,
                                                tint = AiAccent,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.ai_ask_chip),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = AiAccent,
                                                maxLines = 1
                                            )
                                        }
                                    }

                                    if (!isActiveTabLoading(state)) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = AiAccent,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { viewModel.generateActiveTab() }
                                                .testTag("ai_compact_generate_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = stringResource(R.string.ai_generate_action),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(12.dp)
                                ) {
                                    AiMainStageContent(
                                        state = state,
                                        isLargeDisplay = false,
                                        customTextInput = customTextInput,
                                        onCustomTextChange = { customTextInput = it },
                                        onGenerateCustomText = { viewModel.useCustomSourceText(customTextInput) },
                                        onGenerateNow = { viewModel.generateActiveTab() },
                                        onRetryExtract = {
                                            viewModel.loadPageRange(state.rangeStartPage0, state.rangeEndPage0, forceReload = true)
                                        },
                                        onPickRange = { showPageRangeDialog = true },
                                        onSpeakText = onSpeakText,
                                        onExpandOutput = { isOutputFullscreen = true },
                                        onOpenApiSettings = { showApiSettingsSheet = true },
                                        onSelectMcqCount = { viewModel.setMcqCount(it) },
                                        showMcqCountRow = true,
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
                                        }
                                    )
                                }
                            }
                        } else {
                            // Portrait Phone Full-Screen Workspace
                            AiSourceScopeCompactBar(
                                state = state,
                                onOpenRangeDialog = { showPageRangeDialog = true },
                                onToggleVision = { viewModel.toggleIncludeVision(it) }
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            AiModePillRow(
                                activeTab = state.activeTab,
                                onSelectTab = { viewModel.selectTab(it) }
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(14.dp)
                                ) {
                                    AiMainStageContent(
                                        state = state,
                                        isLargeDisplay = false,
                                        customTextInput = customTextInput,
                                        onCustomTextChange = { customTextInput = it },
                                        onGenerateCustomText = { viewModel.useCustomSourceText(customTextInput) },
                                        onGenerateNow = { viewModel.generateActiveTab() },
                                        onRetryExtract = {
                                            viewModel.loadPageRange(state.rangeStartPage0, state.rangeEndPage0, forceReload = true)
                                        },
                                        onPickRange = { showPageRangeDialog = true },
                                        onSpeakText = onSpeakText,
                                        onExpandOutput = { isOutputFullscreen = true },
                                        onOpenApiSettings = { showApiSettingsSheet = true },
                                        onSelectMcqCount = { viewModel.setMcqCount(it) },
                                        showMcqCountRow = true,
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
                                        }
                                    )
                                }
                            }

                            if (state.hasSourceMaterial && !state.isExtractingText) {
                                Spacer(modifier = Modifier.height(10.dp))
                                AiQuestionBar(
                                    value = followUpInput,
                                    onValueChange = { followUpInput = it },
                                    onSend = {
                                        val q = followUpInput.trim()
                                        if (q.isNotEmpty()) {
                                            viewModel.askFollowUp(q)
                                            followUpInput = ""
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAskPromptDialog) {
        AiCustomPromptDialog(
            onAsk = { prompt ->
                showAskPromptDialog = false
                viewModel.askFollowUp(prompt)
            },
            onDismiss = { showAskPromptDialog = false }
        )
    }

    if (showPageRangeDialog) {
        AiPageRangeDialog(
            currentStart1 = state.rangeStartPage0 + 1,
            currentEnd1 = state.rangeEndPage0 + 1,
            totalPages = state.totalPages,
            onConfirm = { start1, end1 ->
                showPageRangeDialog = false
                viewModel.loadPageRange(start1 - 1, end1 - 1)
            },
            onDismiss = { showPageRangeDialog = false }
        )
    }

    if (showApiSettingsSheet) {
        AiApiConfigSheet(
            currentConfig = state.activeConfig,
            onSave = { provider, geminiKey, geminiModel, customBaseUrl, customKey, customModel, builtinModel ->
                viewModel.saveAiConfig(
                    provider = provider,
                    geminiApiKey = geminiKey,
                    geminiModel = geminiModel,
                    customBaseUrl = customBaseUrl,
                    customApiKey = customKey,
                    customModel = customModel,
                    builtinModel = builtinModel
                )
            },
            onDismiss = { showApiSettingsSheet = false }
        )
    }
}

private fun isActiveTabLoading(state: AiStudyState): Boolean = when (state.activeTab) {
    AiStudyTab.SUMMARY -> state.summaryState is AiTextUiState.Loading || state.summaryState is AiTextUiState.Streaming
    AiStudyTab.EXPLAIN_BN -> state.explainState is AiTextUiState.Loading || state.explainState is AiTextUiState.Streaming
    AiStudyTab.MCQ_QUIZ -> state.quizState is AiQuizUiState.Loading
    AiStudyTab.CUSTOM -> state.customState is AiTextUiState.Loading || state.customState is AiTextUiState.Streaming
}

private fun hasExpandableOutput(state: AiStudyState): Boolean = when (state.activeTab) {
    AiStudyTab.SUMMARY -> state.summaryState is AiTextUiState.Streaming || state.summaryState is AiTextUiState.Success
    AiStudyTab.EXPLAIN_BN -> state.explainState is AiTextUiState.Streaming || state.explainState is AiTextUiState.Success
    AiStudyTab.MCQ_QUIZ -> state.quizState is AiQuizUiState.Success
    AiStudyTab.CUSTOM -> state.customState is AiTextUiState.Streaming || state.customState is AiTextUiState.Success
}

@Composable
private fun AiWorkspaceHeader(
    state: AiStudyState,
    isCompact: Boolean = false,
    showExpandButton: Boolean = false,
    onExpandOutput: () -> Unit = {},
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit,
    onOpenRangeDialog: () -> Unit,
    onOpenApiSettings: () -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    val modelLabel = when (state.activeConfig.provider) {
        AiProvider.BUILTIN -> state.activeConfig.builtinModel.ifBlank { "gemini-4-hydrogen" }
        AiProvider.GEMINI -> state.activeConfig.geminiModel.ifBlank { "gemini-2.5-flash" }
        AiProvider.CUSTOM -> state.activeConfig.customModel.ifBlank { "gpt-4o-mini" }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (isCompact) 32.dp else 42.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(if (isCompact) 7.dp else 10.dp),
            color = AiAccent.copy(alpha = 0.14f)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = AiAccent,
                modifier = Modifier
                    .padding(if (isCompact) 4.dp else 7.dp)
                    .size(if (isCompact) 14.dp else 18.dp)
            )
        }

        if (isCompact) {
            // Single ultra-slim header line in landscape so maximum vertical room stays for content
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.ai_study_assistant),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "• $modelLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        } else {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.ai_study_assistant),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${state.documentTitle.ifBlank { "Document" }} • $modelLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(if (isCompact) 9.dp else 12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(if (isCompact) 26.dp else 34.dp)
                        .clip(CircleShape)
                        .clickable(enabled = state.rangeStartPage0 > 0, onClick = onPrevPage)
                        .testTag("ai_page_prev_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = stringResource(R.string.previous_page),
                        tint = if (state.rangeStartPage0 > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                        modifier = Modifier.size(if (isCompact) 15.dp else 18.dp)
                    )
                }

                val pillText = if (state.rangeStartPage0 == state.rangeEndPage0) {
                    "${state.rangeStartPage0 + 1}/${state.totalPages}"
                } else {
                    "${state.rangeStartPage0 + 1}–${state.rangeEndPage0 + 1}/${state.totalPages}"
                }

                Text(
                    text = pillText,
                    style = (if (isCompact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium).copy(fontWeight = FontWeight.Bold),
                    color = AiAccent,
                    maxLines = 1,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenRangeDialog)
                        .padding(horizontal = if (isCompact) 4.dp else 7.dp, vertical = if (isCompact) 2.dp else 5.dp)
                        .testTag("ai_page_selector_pill")
                )

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(if (isCompact) 26.dp else 34.dp)
                        .clip(CircleShape)
                        .clickable(enabled = state.rangeEndPage0 < state.totalPages - 1, onClick = onNextPage)
                        .testTag("ai_page_next_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = stringResource(R.string.next_page),
                        tint = if (state.rangeEndPage0 < state.totalPages - 1) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                        modifier = Modifier.size(if (isCompact) 15.dp else 18.dp)
                    )
                }
            }
        }

        if (showExpandButton) {
            HeaderCompactIconButton(
                icon = Icons.Rounded.Fullscreen,
                contentDescription = stringResource(R.string.study_output_fullscreen),
                tint = AiAccent,
                isCompact = isCompact,
                onClick = onExpandOutput,
                testTag = "ai_header_fullscreen_button"
            )
        }

        HeaderCompactIconButton(
            icon = Icons.Rounded.Tune,
            contentDescription = stringResource(R.string.ai_api_settings_title),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            isCompact = isCompact,
            onClick = onOpenApiSettings,
            testTag = "ai_api_settings_button"
        )

        HeaderCompactIconButton(
            icon = Icons.Rounded.Refresh,
            contentDescription = stringResource(R.string.cd_refresh),
            tint = AiAccent,
            isCompact = isCompact,
            onClick = onRefresh,
            testTag = "ai_regenerate_button"
        )

        HeaderCompactIconButton(
            icon = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.close),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            isCompact = isCompact,
            onClick = onDismiss,
            testTag = "ai_close_button"
        )
    }
}

@Composable
private fun HeaderCompactIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    isCompact: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(if (isCompact) 28.dp else 36.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(if (isCompact) 16.dp else 19.dp)
        )
    }
}

@Composable
private fun AiSourceScopeCard(
    state: AiStudyState,
    onOpenRangeDialog: () -> Unit,
    onToggleVision: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (state.isVisionActive) Icons.Rounded.ImageSearch else Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        tint = AiAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = state.pageLabel.ifBlank { "Page ${state.currentPage0 + 1}" },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        val statusLabel = when {
                            state.isExtractingText -> stringResource(R.string.ai_extracting_page, state.rangeStartPage0 + 1)
                            state.isVisionActive -> stringResource(R.string.ai_vision_ready_count, state.sourceImages.size)
                            state.sourceText.isNotBlank() -> stringResource(R.string.ai_text_ready_chars, state.sourceText.length)
                            else -> stringResource(R.string.ai_no_source_yet)
                        }
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(
                    onClick = onOpenRangeDialog,
                    modifier = Modifier.testTag("ai_range_edit_button")
                ) {
                    Text(stringResource(R.string.ai_range_button))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.ai_vision_toggle_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = state.includeVisionImages || state.isVisionActive,
                    onCheckedChange = onToggleVision,
                    colors = SwitchDefaults.colors(checkedTrackColor = AiAccent),
                    modifier = Modifier.testTag("ai_vision_switch")
                )
            }
        }
    }
}

@Composable
private fun AiSourceScopeCompactBar(
    state: AiStudyState,
    onOpenRangeDialog: () -> Unit,
    onToggleVision: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AiSourceScopeChipsOnly(
            state = state,
            onOpenRangeDialog = onOpenRangeDialog,
            onToggleVision = onToggleVision
        )
    }
}

@Composable
private fun AiSourceScopeChipsOnly(
    state: AiStudyState,
    isCompact: Boolean = false,
    onOpenRangeDialog: () -> Unit,
    onToggleVision: (Boolean) -> Unit
) {
    val hPad = if (isCompact) 9.dp else 12.dp
    val vPad = if (isCompact) 5.dp else 7.dp
    val textStyle = if (isCompact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium
    val radius = if (isCompact) 10.dp else 12.dp

    Surface(
        shape = RoundedCornerShape(radius),
        color = AiAccent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, AiAccent.copy(alpha = 0.35f)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(radius))
            .clickable(onClick = onOpenRangeDialog)
            .testTag("ai_range_compact_chip")
    ) {
        Text(
            text = "${state.pageLabel.ifBlank { "Page ${state.currentPage0 + 1}" }} • ${stringResource(R.string.ai_range_button)}",
            style = textStyle.copy(fontWeight = FontWeight.SemiBold),
            color = AiAccent,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = hPad, vertical = vPad)
        )
    }

    val visionOn = state.includeVisionImages || state.isVisionActive
    Surface(
        shape = RoundedCornerShape(radius),
        color = if (visionOn) CorrectGreen.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            1.dp,
            if (visionOn) CorrectGreen.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(radius))
            .clickable { onToggleVision(!state.includeVisionImages) }
            .testTag("ai_vision_compact_chip")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = hPad, vertical = vPad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ImageSearch,
                contentDescription = null,
                tint = if (visionOn) CorrectGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(if (isCompact) 13.dp else 15.dp)
            )
            Text(
                text = if (state.isVisionActive) {
                    stringResource(R.string.ai_vision_badge_count, state.sourceImages.size)
                } else {
                    stringResource(R.string.ai_vision_chip)
                },
                style = textStyle.copy(
                    fontWeight = if (visionOn) FontWeight.Bold else FontWeight.Medium
                ),
                maxLines = 1,
                color = if (visionOn) CorrectGreen else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AiModeVerticalSelector(
    activeTab: AiStudyTab,
    onSelectTab: (AiStudyTab) -> Unit
) {
    val tabs = listOf(
        AiStudyTab.SUMMARY to R.string.ai_summary_tab,
        AiStudyTab.EXPLAIN_BN to R.string.ai_explain_tab,
        AiStudyTab.MCQ_QUIZ to R.string.ai_quiz_tab
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        tabs.forEach { (tab, titleRes) ->
            val selected = activeTab == tab
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) AiAccent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    1.dp,
                    if (selected) AiAccent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectTab(tab) }
                    .testTag("ai_tab_${tab.name.lowercase()}")
            ) {
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (selected) AiAccent else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                )
            }
        }
    }
}

@Composable
private fun AiModePillRow(
    activeTab: AiStudyTab,
    onSelectTab: (AiStudyTab) -> Unit,
    enableScroll: Boolean = true,
    isCompact: Boolean = false
) {
    val tabs = listOf(
        AiStudyTab.SUMMARY to R.string.ai_summary_tab,
        AiStudyTab.EXPLAIN_BN to R.string.ai_explain_tab,
        AiStudyTab.MCQ_QUIZ to R.string.ai_quiz_tab
    )
    val rowModifier = if (enableScroll) {
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    } else {
        Modifier
    }
    val radius = if (isCompact) 10.dp else 14.dp
    val hPad = if (isCompact) 10.dp else 14.dp
    val vPad = if (isCompact) 5.dp else 9.dp
    val textStyle = if (isCompact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge

    Row(
        modifier = rowModifier,
        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp)
    ) {
        tabs.forEach { (tab, titleRes) ->
            val selected = activeTab == tab
            Surface(
                shape = RoundedCornerShape(radius),
                color = if (selected) AiAccent else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    1.dp,
                    if (selected) AiAccent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(radius))
                    .clickable { onSelectTab(tab) }
                    .testTag("ai_tab_${tab.name.lowercase()}")
            ) {
                Text(
                    text = stringResource(titleRes),
                    maxLines = 1,
                    style = textStyle.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = hPad, vertical = vPad)
                )
            }
        }
    }
}

@Composable
private fun AiQuestionBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(stringResource(R.string.ai_ask_placeholder)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { if (value.isNotBlank()) onSend() }),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("ai_followup_input")
        )
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (value.isNotBlank()) AiAccent else MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(enabled = value.isNotBlank(), onClick = onSend)
                .testTag("ai_followup_send")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = stringResource(R.string.ai_ask_send),
                    tint = if (value.isNotBlank()) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                )
            }
        }
    }
}

@Composable
private fun AiMainStageContent(
    state: AiStudyState,
    isLargeDisplay: Boolean,
    customTextInput: String,
    onCustomTextChange: (String) -> Unit,
    onGenerateCustomText: () -> Unit,
    onGenerateNow: () -> Unit,
    onRetryExtract: () -> Unit,
    onPickRange: () -> Unit,
    onSpeakText: (String) -> Unit,
    onExpandOutput: () -> Unit,
    onOpenApiSettings: () -> Unit,
    onSelectMcqCount: (Int) -> Unit,
    showMcqCountRow: Boolean,
    onSelectOption: (Int, Int) -> Unit,
    onResetQuiz: () -> Unit,
    onOpenInExamTool: () -> Unit,
    onOpenInCreatorTool: () -> Unit
) {
    when {
        state.isExtractingText -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = AiAccent)
                    Text(
                        text = stringResource(R.string.ai_extracting_page, state.rangeStartPage0 + 1),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        !state.hasSourceMaterial -> {
            EmptyPageSourceView(
                pageNumber = state.rangeStartPage0 + 1,
                customText = customTextInput,
                onCustomTextChange = onCustomTextChange,
                onGenerateWithCustomText = onGenerateCustomText,
                onRetryExtract = onRetryExtract,
                onPickAnotherPage = onPickRange
            )
        }

        else -> when (state.activeTab) {
            AiStudyTab.SUMMARY -> AiTextContentView(
                uiState = state.summaryState,
                state = state,
                isLargeDisplay = isLargeDisplay,
                onGenerateNow = onGenerateNow,
                onOpenApiSettings = onOpenApiSettings,
                onSpeakText = onSpeakText,
                onExpandOutput = onExpandOutput
            )
            AiStudyTab.EXPLAIN_BN -> AiTextContentView(
                uiState = state.explainState,
                state = state,
                isLargeDisplay = isLargeDisplay,
                onGenerateNow = onGenerateNow,
                onOpenApiSettings = onOpenApiSettings,
                onSpeakText = onSpeakText,
                onExpandOutput = onExpandOutput
            )
            AiStudyTab.MCQ_QUIZ -> AiQuizContentView(
                uiState = state.quizState,
                state = state,
                mcqCount = state.mcqCount,
                selectedAnswers = state.selectedAnswers,
                showMcqCountRow = showMcqCountRow,
                onSelectMcqCount = onSelectMcqCount,
                onGenerateNow = onGenerateNow,
                onSelectOption = onSelectOption,
                onResetQuiz = onResetQuiz,
                onOpenInExamTool = onOpenInExamTool,
                onOpenInCreatorTool = onOpenInCreatorTool,
                onExpandOutput = onExpandOutput,
                onOpenApiSettings = onOpenApiSettings
            )
            AiStudyTab.CUSTOM -> AiTextContentView(
                uiState = state.customState,
                state = state,
                isLargeDisplay = isLargeDisplay,
                onGenerateNow = onGenerateNow,
                onOpenApiSettings = onOpenApiSettings,
                onSpeakText = onSpeakText,
                onExpandOutput = onExpandOutput
            )
        }
    }
}

@Composable
private fun AiReadyIdleView(
    state: AiStudyState,
    title: String,
    subtitle: String,
    onGenerateNow: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = AiAccent.copy(alpha = 0.14f),
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (state.isVisionActive) Icons.Rounded.ImageSearch else Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = AiAccent,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center
            )

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            val scopeSummary = buildString {
                append(state.pageLabel.ifBlank { "Page ${state.currentPage0 + 1}" })
                if (state.isVisionActive) {
                    append(" • ")
                    append(stringResource(R.string.ai_vision_ready_count, state.sourceImages.size))
                } else if (state.sourceText.isNotBlank()) {
                    append(" • ")
                    append(stringResource(R.string.ai_text_ready_chars, state.sourceText.length))
                }
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Text(
                    text = scopeSummary,
                    style = MaterialTheme.typography.labelMedium,
                    color = AiAccent,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            Button(
                onClick = onGenerateNow,
                colors = ButtonDefaults.buttonColors(containerColor = AiAccent),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                modifier = Modifier.testTag("ai_idle_generate_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.ai_generate_action),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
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
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onRetryExtract, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.cd_retry))
                    }
                    OutlinedButton(onClick = onPickAnotherPage, shape = RoundedCornerShape(12.dp)) {
                        Text(stringResource(R.string.ai_range_button))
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
    state: AiStudyState,
    isLargeDisplay: Boolean,
    onGenerateNow: () -> Unit,
    onOpenApiSettings: () -> Unit,
    onSpeakText: (String) -> Unit,
    onExpandOutput: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current

    when (uiState) {
        AiTextUiState.Idle -> {
            AiReadyIdleView(
                state = state,
                title = if (state.activeTab == AiStudyTab.SUMMARY) {
                    stringResource(R.string.ai_ready_summary_title)
                } else {
                    stringResource(R.string.ai_ready_explain_title)
                },
                subtitle = stringResource(R.string.ai_ready_on_demand_desc),
                onGenerateNow = onGenerateNow
            )
        }

        AiTextUiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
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
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onExpandOutput,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("ai_expand_output_button")
                    ) {
                        Icon(Icons.Rounded.Fullscreen, contentDescription = null, tint = AiAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.study_output_fullscreen), style = MaterialTheme.typography.labelMedium)
                    }
                }
                AiFormattedMarkdown(
                    markdown = uiState.text,
                    accentColor = AiAccent,
                    isLargeDisplay = isLargeDisplay,
                    modifier = Modifier.testTag("ai_streaming_text")
                )
            }
        }

        is AiTextUiState.Success -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { clipboardManager.setText(AnnotatedString(uiState.text)) },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("ai_copy_result_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            tint = AiAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.copy), style = MaterialTheme.typography.labelMedium)
                    }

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

                    OutlinedButton(
                        onClick = onExpandOutput,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("ai_expand_output_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fullscreen,
                            contentDescription = null,
                            tint = AiAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.study_output_fullscreen), style = MaterialTheme.typography.labelMedium)
                    }
                }

                AiFormattedMarkdown(
                    markdown = uiState.text,
                    accentColor = AiAccent,
                    isLargeDisplay = isLargeDisplay,
                    modifier = Modifier.testTag("ai_result_text")
                )
            }
        }

        is AiTextUiState.Error -> {
            AiErrorCard(
                message = uiState.message,
                onRetry = onGenerateNow,
                onOpenApiSettings = onOpenApiSettings
            )
        }
    }
}

@Composable
private fun McqCountSelectorRow(
    mcqCount: Int,
    onSelectMcqCount: (Int) -> Unit,
    onGenerateNow: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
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
        if (onGenerateNow != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = AiAccent,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onGenerateNow)
                    .testTag("ai_mcq_inline_generate_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Text(
                        text = stringResource(R.string.ai_generate_action),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun AiQuizContentView(
    uiState: AiQuizUiState,
    state: AiStudyState,
    mcqCount: Int,
    selectedAnswers: Map<Int, Int>,
    showMcqCountRow: Boolean,
    onSelectMcqCount: (Int) -> Unit,
    onGenerateNow: () -> Unit,
    onSelectOption: (Int, Int) -> Unit,
    onResetQuiz: () -> Unit,
    onOpenInExamTool: () -> Unit,
    onOpenInCreatorTool: () -> Unit,
    onExpandOutput: () -> Unit,
    onOpenApiSettings: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (showMcqCountRow) {
            McqCountSelectorRow(
                mcqCount = mcqCount,
                onSelectMcqCount = onSelectMcqCount,
                onGenerateNow = if (uiState !is AiQuizUiState.Idle && uiState !is AiQuizUiState.Loading) onGenerateNow else null
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when (uiState) {
                AiQuizUiState.Idle -> {
                    AiReadyIdleView(
                        state = state,
                        title = stringResource(R.string.ai_ready_quiz_title, mcqCount),
                        subtitle = stringResource(R.string.ai_ready_on_demand_desc),
                        onGenerateNow = onGenerateNow
                    )
                }

                AiQuizUiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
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
                                            overflow = TextOverflow.Ellipsis,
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
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }

                                    IconButton(
                                        onClick = onExpandOutput,
                                        modifier = Modifier.size(40.dp).testTag("ai_quiz_expand_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Fullscreen,
                                            contentDescription = stringResource(R.string.study_output_fullscreen),
                                            tint = AiAccent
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
                        onRetry = onGenerateNow,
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
private fun AiCustomPromptDialog(
    onAsk: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember { mutableStateOf("") }
    val quickPrompts = listOf(
        stringResource(R.string.ai_chip_key_points),
        stringResource(R.string.ai_chip_important_qa),
        stringResource(R.string.ai_chip_translate_bn),
        stringResource(R.string.ai_chip_short_note),
        stringResource(R.string.ai_chip_explain_example)
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 8.dp,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .heightIn(max = 360.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Pinned Header with Ask button — always reachable even when landscape IME is open
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = AiAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.ai_ask_dialog_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val clean = draft.trim()
                                if (clean.isNotEmpty()) onAsk(clean)
                            },
                            enabled = draft.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = AiAccent),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .testTag("ai_custom_prompt_header_send")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.ai_ask_send),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("ai_custom_prompt_close")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.close),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            quickPrompts.forEach { prompt ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = AiAccent.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, AiAccent.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onAsk(prompt) }
                                ) {
                                    Text(
                                        text = prompt,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                        color = AiAccent,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = draft,
                                onValueChange = { draft = it },
                                placeholder = { Text(stringResource(R.string.ai_ask_custom_hint)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(
                                    onSend = {
                                        val clean = draft.trim()
                                        if (clean.isNotEmpty()) onAsk(clean)
                                    }
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ai_custom_prompt_input")
                            )

                            Button(
                                onClick = {
                                    val clean = draft.trim()
                                    if (clean.isNotEmpty()) onAsk(clean)
                                },
                                enabled = draft.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = AiAccent),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("ai_custom_prompt_send")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = stringResource(R.string.ai_ask_send),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiPageRangeDialog(
    currentStart1: Int,
    currentEnd1: Int,
    totalPages: Int,
    onConfirm: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var startInput by remember { mutableStateOf(currentStart1.toString()) }
    var endInput by remember { mutableStateOf(currentEnd1.toString()) }

    val startParsed = startInput.toIntOrNull()
    val endParsed = endInput.toIntOrNull()
    val isValid = startParsed != null &&
        endParsed != null &&
        startParsed in 1..totalPages &&
        endParsed in startParsed..totalPages &&
        (endParsed - startParsed + 1) <= 15

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 8.dp,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .heightIn(max = 380.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Pinned Header with Cancel & Go — always reachable above landscape IME
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.ai_range_dialog_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onDismiss) {
                            Text(stringResource(R.string.cancel))
                        }
                        Button(
                            onClick = {
                                if (startParsed != null && endParsed != null) {
                                    onConfirm(startParsed, endParsed)
                                }
                            },
                            enabled = isValid,
                            colors = ButtonDefaults.buttonColors(containerColor = AiAccent),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .testTag("ai_range_confirm")
                        ) {
                            Text(stringResource(R.string.go))
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.ai_range_dialog_hint, totalPages),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = startInput,
                                onValueChange = { value ->
                                    if (value.all { it.isDigit() } && value.length <= 5) {
                                        startInput = value
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Next
                                ),
                                label = { Text(stringResource(R.string.ai_range_from_label)) },
                                modifier = Modifier.weight(1f).testTag("ai_range_from_input")
                            )
                            OutlinedTextField(
                                value = endInput,
                                onValueChange = { value ->
                                    if (value.all { it.isDigit() } && value.length <= 5) {
                                        endInput = value
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (isValid && startParsed != null && endParsed != null) {
                                            onConfirm(startParsed, endParsed)
                                        }
                                    }
                                ),
                                label = { Text(stringResource(R.string.ai_range_to_label)) },
                                modifier = Modifier.weight(1f).testTag("ai_range_to_input")
                            )
                        }

                        // Quick range presets relative to From page
                        val baseFrom = (startParsed ?: currentStart1).coerceIn(1, totalPages)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(1, 3, 5).forEach { span ->
                                val targetEnd = (baseFrom + span - 1).coerceAtMost(totalPages)
                                val label = if (span == 1) {
                                    stringResource(R.string.ai_range_single)
                                } else {
                                    stringResource(R.string.ai_range_span_pages, span)
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            startInput = baseFrom.toString()
                                            endInput = targetEnd.toString()
                                        }
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AiAccent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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

@Composable
private fun AiFullscreenOutputView(
    state: AiStudyState,
    onSpeakText: (String) -> Unit,
    onSelectOption: (Int, Int) -> Unit,
    onResetQuiz: () -> Unit,
    onOpenInExamTool: () -> Unit,
    onOpenInCreatorTool: () -> Unit,
    onExportPdf: () -> Unit,
    onSaveNote: () -> Unit,
    onExitFullscreen: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val tabLabel = when (state.activeTab) {
        AiStudyTab.SUMMARY -> stringResource(R.string.ai_summary_tab)
        AiStudyTab.EXPLAIN_BN -> stringResource(R.string.ai_explain_tab)
        AiStudyTab.MCQ_QUIZ -> stringResource(R.string.ai_quiz_tab)
        AiStudyTab.CUSTOM -> stringResource(R.string.ai_ask_chip)
    }

    val activeText = when (state.activeTab) {
        AiStudyTab.SUMMARY -> when (val s = state.summaryState) {
            is AiTextUiState.Streaming -> s.text
            is AiTextUiState.Success -> s.text
            else -> ""
        }
        AiStudyTab.EXPLAIN_BN -> when (val s = state.explainState) {
            is AiTextUiState.Streaming -> s.text
            is AiTextUiState.Success -> s.text
            else -> ""
        }
        AiStudyTab.CUSTOM -> when (val s = state.customState) {
            is AiTextUiState.Streaming -> s.text
            is AiTextUiState.Success -> s.text
            else -> ""
        }
        AiStudyTab.MCQ_QUIZ -> ""
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 36.dp, max = 42.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = AiAccent.copy(alpha = 0.14f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = AiAccent,
                        modifier = Modifier.padding(5.dp).size(15.dp)
                    )
                }
                Text(
                    text = tabLabel,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = AiAccent.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = state.pageLabel.ifBlank { "Page ${state.currentPage0 + 1}" },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = AiAccent,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // PDF Export button
                IconButton(
                    onClick = onExportPdf,
                    modifier = Modifier.size(34.dp).testTag("ai_fullscreen_export_pdf_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PictureAsPdf,
                        contentDescription = stringResource(R.string.study_action_export_pdf),
                        tint = AiAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Save to Study Notes button
                IconButton(
                    onClick = onSaveNote,
                    modifier = Modifier.size(34.dp).testTag("ai_fullscreen_save_note_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = stringResource(R.string.study_action_save_note),
                        tint = AiAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (state.activeTab != AiStudyTab.MCQ_QUIZ && activeText.isNotBlank()) {
                    IconButton(
                        onClick = { clipboardManager.setText(AnnotatedString(activeText)) },
                        modifier = Modifier.size(34.dp).testTag("ai_fullscreen_copy_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.copy),
                            tint = AiAccent,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    IconButton(
                        onClick = { onSpeakText(activeText) },
                        modifier = Modifier.size(34.dp).testTag("ai_fullscreen_speak_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = stringResource(R.string.tts_read_aloud),
                            tint = AiAccent,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                } else if (state.activeTab == AiStudyTab.MCQ_QUIZ && state.quizState is AiQuizUiState.Success) {
                    IconButton(
                        onClick = onOpenInExamTool,
                        modifier = Modifier.size(34.dp).testTag("ai_fullscreen_start_exam_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = stringResource(R.string.ai_mcq_start_exam), tint = AiAccent, modifier = Modifier.size(18.dp))
                    }

                    IconButton(
                        onClick = onOpenInCreatorTool,
                        modifier = Modifier.size(34.dp).testTag("ai_fullscreen_edit_creator_button")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.ai_mcq_edit_in_creator), tint = AiAccent, modifier = Modifier.size(16.dp))
                    }

                    if (state.selectedAnswers.isNotEmpty()) {
                        IconButton(
                            onClick = onResetQuiz,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.reset), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                IconButton(
                    onClick = onExitFullscreen,
                    modifier = Modifier.size(34.dp).testTag("ai_exit_fullscreen_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FullscreenExit,
                        contentDescription = stringResource(R.string.study_output_exit_fullscreen),
                        tint = AiAccent,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 4.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (state.activeTab) {
                AiStudyTab.SUMMARY, AiStudyTab.EXPLAIN_BN, AiStudyTab.CUSTOM -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 24.dp)
                    ) {
                        AiFormattedMarkdown(
                            markdown = activeText,
                            accentColor = AiAccent,
                            isLargeDisplay = true,
                            modifier = Modifier.testTag("ai_fullscreen_result_text")
                        )
                    }
                }

                AiStudyTab.MCQ_QUIZ -> {
                    val quiz = state.quizState as? AiQuizUiState.Success
                    if (quiz != null) {
                        val total = quiz.questions.size
                        val answered = state.selectedAnswers.size
                        val correctCount = state.selectedAnswers.count { (qIdx, optIdx) ->
                            quiz.questions.getOrNull(qIdx)?.correctIndex == optIdx
                        }

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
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
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Rounded.Quiz, contentDescription = null, tint = AiAccent, modifier = Modifier.size(18.dp))
                                            Text(
                                                text = "$correctCount / $total (${answered}/$total)",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = AiAccent
                                            )
                                        }
                                    }
                                }
                            }

                            itemsIndexed(quiz.questions) { qIdx, item ->
                                AiMcqCard(
                                    index = qIdx,
                                    item = item,
                                    pickedIndex = state.selectedAnswers[qIdx],
                                    onPick = { optIdx -> onSelectOption(qIdx, optIdx) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}


