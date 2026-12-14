package com.rejowan.pdfreaderpro.presentation.screens.reader.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rejowan.pdfreaderpro.R
import com.rejowan.pdfreaderpro.presentation.screens.reader.ai.AiMcqItem
import com.rejowan.pdfreaderpro.presentation.screens.reader.ai.AiQuizUiState
import com.rejowan.pdfreaderpro.presentation.screens.reader.ai.AiStudyTab
import com.rejowan.pdfreaderpro.presentation.screens.reader.ai.AiStudyViewModel
import com.rejowan.pdfreaderpro.presentation.screens.reader.ai.AiTextUiState

private val AiAccent = Color(0xFF8B5CF6)
private val CorrectGreen = Color(0xFF10B981)
private val WrongRed = Color(0xFFEF4444)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiStudySheet(
    viewModel: AiStudyViewModel,
    onSpeakText: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var followUpInput by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 380.dp, max = 640.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AiAccent.copy(alpha = 0.14f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = AiAccent,
                            modifier = Modifier.padding(8.dp).size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.ai_study_assistant),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        if (state.pageLabel.isNotEmpty()) {
                            Text(
                                text = state.pageLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                IconButton(
                    onClick = { viewModel.regenerateCurrentTab() },
                    modifier = Modifier.testTag("ai_regenerate_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh),
                        tint = AiAccent
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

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

            Spacer(modifier = Modifier.height(12.dp))

            // Body Content
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (state.activeTab) {
                    AiStudyTab.SUMMARY -> AiTextContentView(
                        uiState = state.summaryState,
                        onRetry = { viewModel.regenerateCurrentTab() },
                        onSpeakText = onSpeakText
                    )
                    AiStudyTab.EXPLAIN_BN -> AiTextContentView(
                        uiState = state.explainState,
                        onRetry = { viewModel.regenerateCurrentTab() },
                        onSpeakText = onSpeakText
                    )
                    AiStudyTab.MCQ_QUIZ -> AiQuizContentView(
                        uiState = state.quizState,
                        selectedAnswers = state.selectedAnswers,
                        onSelectOption = { qIdx, optIdx -> viewModel.selectQuizOption(qIdx, optIdx) },
                        onResetQuiz = { viewModel.resetQuizAnswers() },
                        onRetry = { viewModel.regenerateCurrentTab() }
                    )
                }
            }

            // Follow-up Ask Bar (shown on Summary & Explain tabs)
            if (state.activeTab != AiStudyTab.MCQ_QUIZ) {
                Spacer(modifier = Modifier.height(10.dp))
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

@Composable
private fun AiTextContentView(
    uiState: AiTextUiState,
    onRetry: () -> Unit,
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
            AiErrorCard(message = uiState.message, onRetry = onRetry)
        }
    }
}

@Composable
private fun AiQuizContentView(
    uiState: AiQuizUiState,
    selectedAnswers: Map<Int, Int>,
    onSelectOption: (Int, Int) -> Unit,
    onResetQuiz: () -> Unit,
    onRetry: () -> Unit
) {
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
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                if (answered > 0) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AiAccent.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "$correctCount / $total (${answered}/$total)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = AiAccent
                                )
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
            AiErrorCard(message = uiState.message, onRetry = onRetry)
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
    onRetry: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WrongRed.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, WrongRed.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = WrongRed, modifier = Modifier.size(32.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = AiAccent),
                modifier = Modifier.testTag("ai_error_retry_button")
            ) {
                Text(stringResource(R.string.cd_retry))
            }
        }
    }
}
