package com.rejowan.pdfreaderpro.presentation.screens.reader.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.rejowan.pdfreaderpro.R
import com.rejowan.pdfreaderpro.domain.model.StickyNote
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Top-right stealth corner lock control for distraction-free screen mirroring.
 *
 * - When unlocked (and [isUnlockedButtonVisible] is true): displays a compact Lock icon button.
 * - When [isScreenLocked] is true and ![isUnlockHintVisible]: completely invisible (`alpha = 0f`)
 *   at the exact same top-right corner spot so the mirrored TV displays zero UI clutter.
 * - Tapping that hidden top-right spot reveals the Unlock pill for 3.5 seconds; tapping it unlocks.
 */
@Composable
fun StealthCornerLockButton(
    isScreenLocked: Boolean,
    isUnlockHintVisible: Boolean,
    isUnlockedButtonVisible: Boolean,
    onLockClick: () -> Unit,
    onRevealUnlockHint: () -> Unit,
    onHideUnlockHint: () -> Unit,
    onUnlockClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(isScreenLocked, isUnlockHintVisible) {
        if (isScreenLocked && isUnlockHintVisible) {
            delay(3500L)
            onHideUnlockHint()
        }
    }

    Box(
        modifier = modifier
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(top = 8.dp, end = 12.dp)
    ) {
        if (isScreenLocked) {
            if (isUnlockHintVisible) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xE6222633),
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onUnlockClick)
                        .testTag("stealth_unlock_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LockOpen,
                            contentDescription = stringResource(R.string.unlock_screen),
                            tint = Color(0xFF80DEEA),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.unlock_screen),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }
                }
            } else {
                // Stealth 56dp invisible corner tap zone: zero visible pixels on TV,
                // one tap reveals the Unlock pill right here.
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .alpha(0f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onRevealUnlockHint
                        )
                        .testTag("stealth_lock_hotspot")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = stringResource(R.string.unlock_screen),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        } else if (isUnlockedButtonVisible) {
            Surface(
                shape = CircleShape,
                color = Color(0xD9222633),
                tonalElevation = 6.dp,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onLockClick)
                    .testTag("stealth_lock_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = stringResource(R.string.lock_screen),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Compact mirror-ready Teacher Class Mode bottom bar with navigation, Draw, Sticky Note, Notes, Fit, and Exit.
 */
@Composable
fun TeacherClassControlBar(
    isVisible: Boolean,
    currentPage: Int,
    totalPages: Int,
    onPreviousPage: () -> Unit,
    onNextPage: () -> Unit,
    onOpenDraw: () -> Unit,
    onPlaceStickyNote: () -> Unit,
    onOpenNotesList: () -> Unit,
    onFitPage: () -> Unit,
    onExitClassMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = isVisible,
        modifier = modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 16.dp),
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xEB1B1F2B),
            tonalElevation = 8.dp,
            shadowElevation = 10.dp
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TextButton(
                    onClick = onPreviousPage,
                    modifier = Modifier.testTag("class_prev_button")
                ) {
                    Text("‹  ${stringResource(R.string.teacher_prev)}", color = Color.White)
                }

                Text(
                    text = "${currentPage + 1} / $totalPages",
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                TextButton(
                    onClick = onNextPage,
                    modifier = Modifier.testTag("class_next_button")
                ) {
                    Text("${stringResource(R.string.teacher_next)}  ›", color = Color.White)
                }

                BarDivider()

                // Drawing Mode
                TextButton(
                    onClick = onOpenDraw,
                    modifier = Modifier.testTag("class_draw_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Brush,
                        contentDescription = null,
                        tint = Color(0xFFFF8A80),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(stringResource(R.string.teacher_draw), color = Color(0xFFFF8A80))
                }

                // Place Sticky Note
                TextButton(
                    onClick = onPlaceStickyNote,
                    modifier = Modifier.testTag("class_sticky_note_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NoteAdd,
                        contentDescription = null,
                        tint = Color(0xFFFFD54F),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(stringResource(R.string.add_sticky_note), color = Color(0xFFFFD54F))
                }

                // Highlights & Notes Panel
                TextButton(
                    onClick = onOpenNotesList,
                    modifier = Modifier.testTag("class_notes_list_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FormatListBulleted,
                        contentDescription = null,
                        tint = Color(0xFFB39DDB),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(stringResource(R.string.teacher_notes), color = Color(0xFFB39DDB))
                }

                BarDivider()

                TextButton(
                    onClick = onFitPage,
                    modifier = Modifier.testTag("class_fit_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FitScreen,
                        contentDescription = null,
                        tint = Color(0xFF80DEEA),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.teacher_fit), color = Color(0xFF80DEEA))
                }

                TextButton(
                    onClick = onExitClassMode,
                    modifier = Modifier.testTag("class_exit_button")
                ) {
                    Text(stringResource(R.string.teacher_exit), color = Color(0xFFFFAB91))
                }
            }
        }
    }
}

@Composable
private fun BarDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(22.dp)
            .background(Color.White.copy(alpha = 0.18f))
    )
}

/**
 * Interactive sticky-note pins overlay for the current PDF page.
 *
 * When [isPlacingStickyNote] is false, zero full-screen touch interception occurs — only the
 * individual pin buttons intercept taps so WebView text selection and highlighting work normally.
 */
@Composable
fun StickyNotesPageOverlay(
    notes: List<StickyNote>,
    isPlacingStickyNote: Boolean,
    isPinInteractive: Boolean = true,
    onPlaceAtNormalized: (x: Float, y: Float) -> Unit,
    onCancelPlacement: () -> Unit,
    onNoteClick: (StickyNote) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val pinSizePx = with(density) { 48.dp.toPx() }

        if (isPlacingStickyNote) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.12f))
                    .pointerInput(widthPx, heightPx) {
                        detectTapGestures { offset ->
                            onPlaceAtNormalized(
                                (offset.x / widthPx).coerceIn(0.05f, 0.95f),
                                (offset.y / heightPx).coerceIn(0.08f, 0.92f)
                            )
                        }
                    }
            )

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xEB1B1F2B),
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 12.dp, start = 16.dp, end = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.StickyNote2,
                        contentDescription = null,
                        tint = Color(0xFFFFD54F),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.place_sticky_note_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White
                    )
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onCancelPlacement)
                            .testTag("cancel_sticky_place"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cancel),
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        notes.forEach { note ->
            val targetX = (note.x * widthPx - pinSizePx / 2f)
                .coerceIn(0f, (widthPx - pinSizePx).coerceAtLeast(0f))
            val targetY = (note.y * heightPx - pinSizePx / 2f)
                .coerceIn(0f, (heightPx - pinSizePx).coerceAtLeast(0f))

            Box(
                modifier = Modifier
                    .offset { IntOffset(targetX.roundToInt(), targetY.roundToInt()) }
                    .size(48.dp)
                    .clip(CircleShape)
                    .then(
                        if (isPinInteractive) {
                            Modifier.clickable { onNoteClick(note) }
                        } else {
                            Modifier
                        }
                    )
                    .testTag("sticky_note_pin_${note.id}"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFFFC107),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .size(32.dp)
                        .border(1.5.dp, Color.White, CircleShape)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.StickyNote2,
                            contentDescription = note.text,
                            tint = Color(0xFF3E2723),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StickyNoteEditorDialog(
    initialText: String,
    isEditing: Boolean,
    onSave: (String) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    var draft by remember(initialText) { mutableStateOf(initialText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.sticky_note_title)) },
        text = {
            Column {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sticky_note_input"),
                    label = { Text(stringResource(R.string.sticky_note_title)) },
                    placeholder = { Text(stringResource(R.string.sticky_note_placeholder)) },
                    minLines = 3,
                    maxLines = 6
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = draft.trim()
                    if (trimmed.isNotEmpty()) {
                        onSave(trimmed)
                    }
                },
                enabled = draft.isNotBlank()
            ) {
                Text(stringResource(R.string.save_note))
            }
        },
        dismissButton = {
            Row {
                if (isEditing && onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text(
                            text = stringResource(R.string.delete_note),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
            }
        }
    )
}
