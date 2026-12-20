package com.rejowan.pdfreaderpro.presentation.components

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rejowan.pdfreaderpro.data.local.CustomFontConfig
import com.rejowan.pdfreaderpro.data.local.CustomFontImportResult
import com.rejowan.pdfreaderpro.data.local.CustomFontLanguage
import com.rejowan.pdfreaderpro.data.local.CustomFontSlot
import com.rejowan.pdfreaderpro.data.local.CustomFontStore
import kotlinx.coroutines.launch

/**
 * ModalBottomSheet for importing separate custom Bengali (.ttf/.otf) and English (.ttf/.otf) fonts
 * from device storage using zero-permission OpenDocument picker.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomFontConfigSheet(
    customFontStore: CustomFontStore,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val config by customFontStore.configFlow.collectAsState(initial = CustomFontConfig())
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pendingLanguage by remember { mutableStateOf<CustomFontLanguage?>(null) }

    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val lang = pendingLanguage
        pendingLanguage = null
        if (uri != null && lang != null) {
            scope.launch {
                when (val result = customFontStore.importFontFromUri(lang, uri)) {
                    is CustomFontImportResult.Success -> {
                        val label = if (lang == CustomFontLanguage.BENGALI) "বাংলা" else "ইংরেজি"
                        Toast.makeText(
                            context,
                            "$label ফন্ট যুক্ত হয়েছে: ${result.slot.displayName}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    is CustomFontImportResult.Error -> {
                        Toast.makeText(context, result.messageBn, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FontDownload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "কাস্টম ফন্ট (বাংলা ও ইংরেজি)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "ডিভাইস থেকে আলাদা .ttf বা .otf ফন্ট সেট করুন",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
                }
            }

            // Apply globally toggle
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "পুরো অ্যাপে প্রয়োগ করুন",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "বন্ধ থাকলে শুধু প্রশ্নোত্তর / ফ্ল্যাশকার্ড টুলে ব্যবহার হবে",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = config.applyGlobally,
                        onCheckedChange = { enabled ->
                            scope.launch { customFontStore.setApplyGlobally(enabled) }
                        },
                        modifier = Modifier.testTag("custom_font_global_switch")
                    )
                }
            }

            // Bengali Font Card
            CustomFontSlotCard(
                title = "বাংলা ফন্ট (Bengali)",
                defaultName = "Hind Siliguri (ডিফল্ট)",
                previewText = "আমার সোনার বাংলা, আমি তোমায় ভালোবাসি। ক খ গ ঘ — ১২৩৪৫",
                slot = config.validBengaliSlot,
                previewFamily = config.resolveFontFamily(CustomFontLanguage.BENGALI),
                onPick = {
                    pendingLanguage = CustomFontLanguage.BENGALI
                    fontPickerLauncher.launch(arrayOf("font/*", "application/x-font-ttf", "application/x-font-otf", "application/octet-stream", "*/*"))
                },
                onReset = {
                    scope.launch {
                        customFontStore.clearSlot(CustomFontLanguage.BENGALI)
                        Toast.makeText(context, "বাংলা ফন্ট ডিফল্টে ফিরেছে।", Toast.LENGTH_SHORT).show()
                    }
                },
                pickTag = "custom_font_pick_bengali",
                resetTag = "custom_font_reset_bengali"
            )

            // English Font Card
            CustomFontSlotCard(
                title = "ইংরেজি ফন্ট (English)",
                defaultName = "Hind Siliguri (ডিফল্ট)",
                previewText = "The quick brown fox jumps over the lazy dog. 0123456789",
                slot = config.validEnglishSlot,
                previewFamily = config.resolveFontFamily(CustomFontLanguage.ENGLISH),
                onPick = {
                    pendingLanguage = CustomFontLanguage.ENGLISH
                    fontPickerLauncher.launch(arrayOf("font/*", "application/x-font-ttf", "application/x-font-otf", "application/octet-stream", "*/*"))
                },
                onReset = {
                    scope.launch {
                        customFontStore.clearSlot(CustomFontLanguage.ENGLISH)
                        Toast.makeText(context, "ইংরেজি ফন্ট ডিফল্টে ফিরেছে।", Toast.LENGTH_SHORT).show()
                    }
                },
                pickTag = "custom_font_pick_english",
                resetTag = "custom_font_reset_english"
            )
        }
    }
}

@Composable
private fun CustomFontSlotCard(
    title: String,
    defaultName: String,
    previewText: String,
    slot: CustomFontSlot?,
    previewFamily: FontFamily,
    onPick: () -> Unit,
    onReset: () -> Unit,
    pickTag: String,
    resetTag: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (slot != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = slot?.displayName ?: defaultName,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (slot != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = previewText,
                    fontFamily = previewFamily,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onPick,
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag(pickTag)
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (slot != null) "ফন্ট বদলান" else "ফন্ট সিলেক্ট", fontWeight = FontWeight.Bold)
                }
                if (slot != null) {
                    OutlinedButton(
                        onClick = onReset,
                        shape = RoundedCornerShape(11.dp),
                        modifier = Modifier.testTag(resetTag)
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("রিসেট")
                    }
                }
            }
        }
    }
}
