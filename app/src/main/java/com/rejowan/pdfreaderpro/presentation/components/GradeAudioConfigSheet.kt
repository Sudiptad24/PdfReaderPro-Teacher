package com.rejowan.pdfreaderpro.presentation.components

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rejowan.pdfreaderpro.data.local.GradeAudioConfig
import com.rejowan.pdfreaderpro.data.local.GradeAudioImportResult
import com.rejowan.pdfreaderpro.data.local.GradeAudioSlot
import com.rejowan.pdfreaderpro.data.local.GradeAudioStore
import com.rejowan.pdfreaderpro.util.GradeAudioPlayer
import kotlinx.coroutines.launch

private fun gradeBadgeColor(gradeKey: String): Color = when (gradeKey) {
    "A+" -> Color(0xFF00C853)
    "A" -> Color(0xFF26A69A)
    "A-" -> Color(0xFF26C6DA)
    "B" -> Color(0xFF42A5F5)
    "C" -> Color(0xFFFFCA28)
    "D" -> Color(0xFFFF9800)
    else -> Color(0xFFEF5350)
}

/**
 * Shared Material 3 bottom sheet for picking, replacing, previewing, and clearing
 * offline per-grade custom audio clips (A+, A, A-, B, C, D, F).
 * Uses zero-permission ActivityResultContracts.OpenDocument for audio files.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GradeAudioConfigSheet(
    gradeAudioStore: GradeAudioStore,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val config by gradeAudioStore.configFlow.collectAsStateWithLifecycle(initialValue = GradeAudioConfig())

    val audioPlayer = remember { GradeAudioPlayer() }
    var playingGrade by remember { mutableStateOf<String?>(null) }
    var pendingPickGrade by remember { mutableStateOf<String?>(null) }
    var importingGrade by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            audioPlayer.release()
        }
    }

    val openAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val targetGrade = pendingPickGrade
        pendingPickGrade = null
        if (uri != null && targetGrade != null) {
            importingGrade = targetGrade
            if (playingGrade == targetGrade) {
                audioPlayer.stop()
                playingGrade = null
            }
            scope.launch {
                when (val result = gradeAudioStore.importAudioFromUri(targetGrade, uri)) {
                    is GradeAudioImportResult.Success -> {
                        Toast.makeText(
                            context,
                            "গ্রেড $targetGrade-এর অডিও সংরক্ষিত হয়েছে!",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    is GradeAudioImportResult.Error -> {
                        Toast.makeText(context, result.messageBn, Toast.LENGTH_LONG).show()
                    }
                }
                importingGrade = null
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            audioPlayer.stop()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LibraryMusic,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "গ্রেড অনুযায়ী কাস্টম অডিও",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "ইন্টারনেট ছাড়াই ফলাফল অনুযায়ী নিজের ভয়েস প্লে হবে (${config.configuredCount}/৭)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = {
                        audioPlayer.stop()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("grade_audio_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "বন্ধ করুন"
                    )
                }
            }

            // Switches card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "ফলাফলে স্বয়ংক্রিয় প্লে",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "রেজাল্ট স্ক্রিন ও ব্যাটেল পোডিয়ামে অডিও নিজে থেকে বাজবে",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = config.autoPlayOnResult,
                            onCheckedChange = { checked ->
                                scope.launch { gradeAudioStore.setAutoPlay(checked) }
                            },
                            modifier = Modifier.testTag("grade_audio_autoplay_switch")
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "ফাঁকা থাকলে ডিফল্ট টোন",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "কোনো গ্রেডে অডিও না থাকলে অ্যাপের নিজস্ব মিউজিক টোন বাজবে",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = config.fallbackToBuiltInTone,
                            onCheckedChange = { checked ->
                                scope.launch { gradeAudioStore.setFallbackTone(checked) }
                            },
                            modifier = Modifier.testTag("grade_audio_fallback_switch")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // 7 grade rows
            GradeAudioStore.GRADE_KEYS.forEach { gradeKey ->
                val slot = config.slotFor(gradeKey)
                val isPlaying = playingGrade == gradeKey
                val isImporting = importingGrade == gradeKey
                GradeAudioSlotRow(
                    gradeKey = gradeKey,
                    rangeLabel = GradeAudioStore.gradeRangeLabel(gradeKey),
                    badgeColor = gradeBadgeColor(gradeKey),
                    slot = slot,
                    isPlaying = isPlaying,
                    isImporting = isImporting,
                    onPickOrReplace = {
                        pendingPickGrade = gradeKey
                        openAudioPicker.launch(arrayOf("audio/*"))
                    },
                    onTogglePreview = {
                        if (slot == null) return@GradeAudioSlotRow
                        if (isPlaying) {
                            audioPlayer.stop()
                            playingGrade = null
                        } else {
                            audioPlayer.playFile(
                                filePath = slot.filePath,
                                onPlayingChanged = { playing ->
                                    playingGrade = if (playing) gradeKey else null
                                },
                                onError = { msg ->
                                    playingGrade = null
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    },
                    onClear = {
                        if (isPlaying) {
                            audioPlayer.stop()
                            playingGrade = null
                        }
                        scope.launch {
                            gradeAudioStore.clearGrade(gradeKey)
                            Toast.makeText(
                                context,
                                "গ্রেড $gradeKey-এর অডিও মুছে ফেলা হয়েছে",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
            }

            Text(
                text = "সমর্থিত ফরম্যাট: MP3, M4A, WAV, OGG, AAC (সর্বোচ্চ ২৫ MB)। ফাইলগুলো অ্যাপের ভেতরে নিরাপদভাবে কপি হয়ে থাকে।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun GradeAudioSlotRow(
    gradeKey: String,
    rangeLabel: String,
    badgeColor: Color,
    slot: GradeAudioSlot?,
    isPlaying: Boolean,
    isImporting: Boolean,
    onPickOrReplace: () -> Unit,
    onTogglePreview: () -> Unit,
    onClear: () -> Unit
) {
    val safeTag = GradeAudioStore.safeKey(gradeKey)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (slot != null) {
            badgeColor.copy(alpha = 0.08f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (isPlaying) badgeColor else badgeColor.copy(alpha = if (slot != null) 0.35f else 0.14f),
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Grade Badge
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(badgeColor.copy(alpha = 0.18f))
                    .border(1.5.dp, badgeColor.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = gradeKey,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = badgeColor
                )
            }

            // Info column
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = rangeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (isPlaying) {
                        Icon(
                            imageVector = Icons.Outlined.GraphicEq,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                if (isImporting) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = badgeColor
                        )
                        Text(
                            text = "অডিও কপি হচ্ছে...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (slot != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AudioFile,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (slot.formattedDuration.isNotBlank()) {
                                "${slot.displayName} • ${slot.formattedDuration}"
                            } else {
                                slot.displayName
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Text(
                        text = "কোনো অডিও সেট করা নেই",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                    )
                }
            }

            // Action buttons (all guaranteed 48.dp touch targets)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (slot != null) {
                    IconButton(
                        onClick = onTogglePreview,
                        enabled = !isImporting,
                        modifier = Modifier.testTag("grade_audio_play_$safeTag")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "থামান" else "শুনুন",
                            tint = badgeColor
                        )
                    }
                    IconButton(
                        onClick = onPickOrReplace,
                        enabled = !isImporting,
                        modifier = Modifier.testTag("grade_audio_replace_$safeTag")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = "পরিবর্তন করুন",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onClear,
                        enabled = !isImporting,
                        modifier = Modifier.testTag("grade_audio_clear_$safeTag")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "মুছে ফেলুন",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                } else {
                    Surface(
                        onClick = onPickOrReplace,
                        enabled = !isImporting,
                        shape = RoundedCornerShape(12.dp),
                        color = badgeColor.copy(alpha = 0.16f),
                        modifier = Modifier
                            .testTag("grade_audio_add_$safeTag")
                            .padding(end = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = badgeColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "যুক্ত করুন",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = badgeColor
                            )
                        }
                    }
                }
            }
        }
    }
}
