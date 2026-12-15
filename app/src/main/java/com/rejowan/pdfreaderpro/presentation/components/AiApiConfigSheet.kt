package com.rejowan.pdfreaderpro.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.rejowan.pdfreaderpro.R
import com.rejowan.pdfreaderpro.data.ai.AiStudyService
import com.rejowan.pdfreaderpro.data.local.AiProvider
import com.rejowan.pdfreaderpro.data.local.AiStudyConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

private val AiAccent = Color(0xFF8B5CF6)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiApiConfigSheet(
    currentConfig: AiStudyConfig,
    onSave: (
        provider: AiProvider,
        geminiApiKey: String,
        geminiModel: String,
        customBaseUrl: String,
        customApiKey: String,
        customModel: String,
        builtinModel: String
    ) -> Unit,
    onDismiss: () -> Unit,
    aiStudyService: AiStudyService = koinInject()
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()

    var provider by remember(currentConfig) { mutableStateOf(currentConfig.provider) }
    var builtinModel by remember(currentConfig) { mutableStateOf(currentConfig.builtinModel.ifBlank { "gemini-4-hydrogen" }) }
    var geminiKey by remember(currentConfig) { mutableStateOf(currentConfig.geminiApiKey) }
    var geminiModel by remember(currentConfig) { mutableStateOf(currentConfig.geminiModel.ifBlank { "gemini-2.5-flash" }) }
    var customBaseUrl by remember(currentConfig) { mutableStateOf(currentConfig.customBaseUrl) }
    var customApiKey by remember(currentConfig) { mutableStateOf(currentConfig.customApiKey) }
    var customModel by remember(currentConfig) { mutableStateOf(currentConfig.customModel.ifBlank { "gpt-4o-mini" }) }
    var showGeminiKey by remember { mutableStateOf(false) }
    var showCustomKey by remember { mutableStateOf(false) }

    var fetchedGeminiModels by remember { mutableStateOf<List<String>>(emptyList()) }
    var fetchedCustomModels by remember { mutableStateOf<List<String>>(emptyList()) }
    var isFetchingModels by remember { mutableStateOf(false) }
    var fetchError by remember { mutableStateOf<String?>(null) }

    fun triggerFetch(p: AiProvider) {
        if (p == AiProvider.BUILTIN) {
            fetchError = null
            return
        }
        coroutineScope.launch {
            isFetchingModels = true
            fetchError = null
            val res = aiStudyService.fetchAvailableModels(
                provider = p,
                geminiApiKey = geminiKey,
                customBaseUrl = customBaseUrl,
                customApiKey = customApiKey
            )
            res.fold(
                onSuccess = { models ->
                    when (p) {
                        AiProvider.GEMINI -> {
                            fetchedGeminiModels = models
                            if (geminiModel.isBlank() || geminiModel !in models) {
                                geminiModel = models.firstOrNull().orEmpty().ifBlank { "gemini-2.5-flash" }
                            }
                        }
                        AiProvider.CUSTOM -> {
                            fetchedCustomModels = models
                            if (customModel.isBlank() || customModel !in models) {
                                customModel = models.firstOrNull().orEmpty().ifBlank { "gpt-4o-mini" }
                            }
                        }
                        AiProvider.BUILTIN -> Unit
                    }
                },
                onFailure = { e ->
                    fetchError = e.localizedMessage ?: "Failed to fetch models"
                }
            )
            isFetchingModels = false
        }
    }

    // Auto-fetch available models when provider opens or valid credentials are entered
    LaunchedEffect(provider, geminiKey, customBaseUrl, customApiKey) {
        fetchError = null
        when (provider) {
            AiProvider.GEMINI -> {
                if (geminiKey.trim().length >= 20) {
                    delay(450)
                    triggerFetch(AiProvider.GEMINI)
                }
            }
            AiProvider.CUSTOM -> {
                if (customBaseUrl.trim().startsWith("http") && customApiKey.trim().length >= 8) {
                    delay(450)
                    triggerFetch(AiProvider.CUSTOM)
                }
            }
            AiProvider.BUILTIN -> Unit
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        sheetMaxWidth = 640.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AiAccent.copy(alpha = 0.14f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = AiAccent,
                        modifier = Modifier.padding(10.dp).size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ai_api_settings_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.ai_api_settings_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Provider cards
            ProviderOptionCard(
                selected = provider == AiProvider.BUILTIN,
                icon = Icons.Rounded.AutoAwesome,
                title = stringResource(R.string.ai_provider_builtin),
                subtitle = stringResource(R.string.ai_provider_builtin_desc),
                onClick = { provider = AiProvider.BUILTIN },
                modifier = Modifier.testTag("ai_provider_builtin")
            )

            ProviderOptionCard(
                selected = provider == AiProvider.GEMINI,
                icon = Icons.Rounded.Key,
                title = stringResource(R.string.ai_provider_gemini),
                subtitle = stringResource(R.string.ai_provider_gemini_desc),
                onClick = { provider = AiProvider.GEMINI },
                modifier = Modifier.testTag("ai_provider_gemini")
            )

            ProviderOptionCard(
                selected = provider == AiProvider.CUSTOM,
                icon = Icons.Rounded.SettingsEthernet,
                title = stringResource(R.string.ai_provider_custom),
                subtitle = stringResource(R.string.ai_provider_custom_desc),
                onClick = { provider = AiProvider.CUSTOM },
                modifier = Modifier.testTag("ai_provider_custom")
            )

            if (provider == AiProvider.BUILTIN) {
                val builtinModels = listOf("gemini-4-hydrogen", "gemini-3.5-flash-lite", "gemini-3.8-flash")
                Text(
                    text = stringResource(R.string.ai_default_model_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ModelChipSelectorRow(
                    models = builtinModels,
                    selectedModel = builtinModel,
                    onSelectModel = { builtinModel = it }
                )
            }

            if (provider == AiProvider.GEMINI) {
                Spacer(Modifier.height(2.dp))
                OutlinedTextField(
                    value = geminiKey,
                    onValueChange = { geminiKey = it },
                    label = { Text(stringResource(R.string.ai_gemini_key_label)) },
                    placeholder = { Text("AIza...") },
                    singleLine = true,
                    visualTransformation = if (showGeminiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showGeminiKey = !showGeminiKey }) {
                            Icon(
                                imageVector = if (showGeminiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = null
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("ai_gemini_key_input")
                )

                ModelFetchHeaderRow(
                    isFetching = isFetchingModels,
                    canFetch = geminiKey.isNotBlank(),
                    onRefresh = { triggerFetch(AiProvider.GEMINI) }
                )

                fetchError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                val geminiModels = fetchedGeminiModels.ifEmpty {
                    listOf("gemini-2.5-flash", "gemini-2.5-pro", "gemini-2.5-flash-lite")
                }
                ModelChipSelectorRow(
                    models = geminiModels,
                    selectedModel = geminiModel,
                    onSelectModel = { geminiModel = it }
                )

                OutlinedTextField(
                    value = geminiModel,
                    onValueChange = { geminiModel = it },
                    label = { Text(stringResource(R.string.ai_model_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("ai_gemini_model_input")
                )
            }

            if (provider == AiProvider.CUSTOM) {
                Spacer(Modifier.height(2.dp))
                OutlinedTextField(
                    value = customBaseUrl,
                    onValueChange = { customBaseUrl = it },
                    label = { Text(stringResource(R.string.ai_custom_url_label)) },
                    placeholder = { Text("https://api.openai.com/v1") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("ai_custom_url_input")
                )

                OutlinedTextField(
                    value = customApiKey,
                    onValueChange = { customApiKey = it },
                    label = { Text(stringResource(R.string.ai_custom_key_label)) },
                    placeholder = { Text("sk-...") },
                    singleLine = true,
                    visualTransformation = if (showCustomKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showCustomKey = !showCustomKey }) {
                            Icon(
                                imageVector = if (showCustomKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = null
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("ai_custom_key_input")
                )

                ModelFetchHeaderRow(
                    isFetching = isFetchingModels,
                    canFetch = customBaseUrl.isNotBlank() && customApiKey.isNotBlank(),
                    onRefresh = { triggerFetch(AiProvider.CUSTOM) }
                )

                fetchError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (fetchedCustomModels.isNotEmpty()) {
                    ModelChipSelectorRow(
                        models = fetchedCustomModels,
                        selectedModel = customModel,
                        onSelectModel = { customModel = it }
                    )
                }

                OutlinedTextField(
                    value = customModel,
                    onValueChange = { customModel = it },
                    label = { Text(stringResource(R.string.ai_model_label)) },
                    placeholder = { Text("gpt-4o-mini") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("ai_custom_model_input")
                )
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.cancel))
                }
                Button(
                    onClick = {
                        onSave(
                            provider,
                            geminiKey,
                            geminiModel,
                            customBaseUrl,
                            customApiKey,
                            customModel,
                            builtinModel
                        )
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AiAccent),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier.weight(2f).testTag("ai_api_save_button")
                ) {
                    Text(stringResource(R.string.save), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ModelFetchHeaderRow(
    isFetching: Boolean,
    canFetch: Boolean,
    onRefresh: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(R.string.ai_default_model_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedButton(
            onClick = onRefresh,
            enabled = canFetch && !isFetching,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier.testTag("ai_fetch_models_button")
        ) {
            if (isFetching) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = AiAccent
                )
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.ai_fetching_models), style = MaterialTheme.typography.labelSmall)
            } else {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = AiAccent,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(stringResource(R.string.ai_fetch_models), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun ModelChipSelectorRow(
    models: List<String>,
    selectedModel: String,
    onSelectModel: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        models.forEach { preset ->
            val active = selectedModel == preset
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (active) AiAccent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    width = if (active) 1.5.dp else 1.dp,
                    color = if (active) AiAccent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectModel(preset) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (active) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = AiAccent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = preset,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (active) AiAccent else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun ProviderOptionCard(
    selected: Boolean,
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) AiAccent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) AiAccent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (selected) AiAccent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) AiAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(8.dp).size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (selected) AiAccent else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = AiAccent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
