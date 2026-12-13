package com.rejowan.pdfreaderpro.presentation.screens.reader.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rejowan.pdfreaderpro.data.ai.AiStudyAction
import com.rejowan.pdfreaderpro.data.ai.AiStudyService
import com.rejowan.pdfreaderpro.data.local.AiPreferencesStore
import com.rejowan.pdfreaderpro.data.local.AiProvider
import com.rejowan.pdfreaderpro.util.TextToSpeechHelper
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiStudyAssistantSheet(
    initialText: String,
    onDismiss: () -> Unit
) {
    val aiStore = koinInject<AiPreferencesStore>()
    val aiService = koinInject<AiStudyService>()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val config by aiStore.config.collectAsState(initial = com.rejowan.pdfreaderpro.data.local.AiStudyConfig())
    var input by remember(initialText) { mutableStateOf(initialText) }
    var result by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showApi by remember { mutableStateOf(false) }
    var geminiKey by remember { mutableStateOf("") }
    var customUrl by remember { mutableStateOf("") }
    var customKey by remember { mutableStateOf("") }
    var customModel by remember { mutableStateOf("gpt-4o-mini") }

    LaunchedConfig(config) {
        geminiKey = config.geminiApiKey
        customUrl = config.customBaseUrl
        customKey = config.customApiKey
        customModel = config.customModel
    }

    val tts = remember { TextToSpeechHelper(context) }
    DisposableEffect(Unit) { onDispose { tts.shutdown() } }

    fun run(action: AiStudyAction) {
        scope.launch {
            loading = true
            error = null
            result = ""
            val res = aiService.run(config, action, input)
            loading = false
            res.onSuccess { result = it }.onFailure { error = it.message ?: "Failed" }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("AI Study Assistant", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Text(
                "Summarize, explain, or build MCQs from selected text. API key stays on this device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
            )

            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp),
                label = { Text("Source text") }
            )

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { run(AiStudyAction.SUMMARIZE_BN) }, enabled = !loading) { Text("সামারি") }
                OutlinedButton(onClick = { run(AiStudyAction.KEY_POINTS) }, enabled = !loading) { Text("Key points") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { run(AiStudyAction.EXPLAIN_BN) }, enabled = !loading) { Text("ব্যাখ্যা") }
                OutlinedButton(onClick = { run(AiStudyAction.GENERATE_MCQ) }, enabled = !loading) { Text("MCQ") }
            }

            if (loading) {
                Text("AI working…", modifier = Modifier.padding(top = 12.dp), color = MaterialTheme.colorScheme.primary)
            }
            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
            }
            if (result.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Result", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    IconButton(onClick = { tts.speak(result) }) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = "Speak")
                    }
                }
                Text(result, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(Modifier.height(16.dp))
            TextButton(onClick = { showApi = !showApi }) {
                Text(if (showApi) "Hide API settings" else "API settings (Gemini / Custom)")
            }
            if (showApi) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = config.provider == AiProvider.GEMINI,
                        onClick = { scope.launch { aiStore.setProvider(AiProvider.GEMINI) } },
                        label = { Text("Gemini") }
                    )
                    FilterChip(
                        selected = config.provider == AiProvider.CUSTOM,
                        onClick = { scope.launch { aiStore.setProvider(AiProvider.CUSTOM) } },
                        label = { Text("Custom API") }
                    )
                }
                if (config.provider == AiProvider.GEMINI) {
                    OutlinedTextField(
                        value = geminiKey,
                        onValueChange = { geminiKey = it },
                        label = { Text("Gemini API key") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Button(
                        onClick = { scope.launch { aiStore.setGeminiApiKey(geminiKey) } },
                        modifier = Modifier.padding(top = 8.dp)
                    ) { Text("Save Gemini key") }
                } else {
                    OutlinedTextField(
                        value = customUrl,
                        onValueChange = { customUrl = it },
                        label = { Text("Base URL (OpenAI-compatible)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = customKey,
                        onValueChange = { customKey = it },
                        label = { Text("API key") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = customModel,
                        onValueChange = { customModel = it },
                        label = { Text("Model") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                aiStore.setCustomBaseUrl(customUrl)
                                aiStore.setCustomApiKey(customKey)
                                aiStore.setCustomModel(customModel)
                            }
                        },
                        modifier = Modifier.padding(top = 8.dp)
                    ) { Text("Save custom API") }
                }
            }
        }
    }
}

@Composable
private fun LaunchedConfig(config: com.rejowan.pdfreaderpro.data.local.AiStudyConfig, block: () -> Unit) {
    androidx.compose.runtime.LaunchedEffect(config) { block() }
}
