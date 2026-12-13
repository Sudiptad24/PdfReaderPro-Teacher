package com.rejowan.pdfreaderpro.presentation.screens.reader.components

import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import com.rejowan.pdfreaderpro.util.TextToSpeechHelper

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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Adjust
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.sp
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
 * - Tapping that hidden top-right spot reveals Draw, Laser, and Unlock pills for 4.5 seconds.
 */
@Composable
fun StealthCornerLockButton(
    isScreenLocked: Boolean,
    isUnlockHintVisible: Boolean,
    isUnlockedButtonVisible: Boolean,
    onLockClick: () -> Unit,
    onRevealUnlockHint: () -> Unit,
    onHideUnlockHint: () -> Unit,
    onQuickDrawClick: () -> Unit,
    onQuickLaserClick: () -> Unit,
    onUnlockClick: () -> Unit,
    modifier: Modifier = Modifier,
    currentPage: Int = 0,
    totalPages: Int = 0,
    onPageJumpClick: (() -> Unit)? = null
) {
    LaunchedEffect(isScreenLocked, isUnlockHintVisible) {
        if (isScreenLocked && isUnlockHintVisible) {
            delay(4500L)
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
                    color = Color(0xEB1B1F2B),
                    tonalElevation = 8.dp,
                    shadowElevation = 10.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(onClick = onQuickDrawClick)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("stealth_quick_draw_pill"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Brush,
                                contentDescription = stringResource(R.string.teacher_draw),
                                tint = Color(0xFFFF8A80),
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = stringResource(R.string.teacher_draw),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White
                            )
                        }

                        Row(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(onClick = onQuickLaserClick)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("stealth_quick_laser_pill"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Adjust,
                                contentDescription = stringResource(R.string.teacher_laser),
                                tint = Color(0xFFFF5252),
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = stringResource(R.string.teacher_laser),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White
                            )
                        }

                        BarDivider()

                        Row(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(onClick = onUnlockClick)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("stealth_unlock_pill"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LockOpen,
                                contentDescription = stringResource(R.string.unlock_screen),
                                tint = Color(0xFF80DEEA),
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = stringResource(R.string.unlock_screen),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFF80DEEA)
                            )
                        }
                    }
                }
            } else {
                // Stealth 56dp invisible corner tap zone: zero visible pixels on TV,
                // one tap reveals quick Draw / Laser / Unlock actions right here.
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onPageJumpClick != null && totalPages > 0) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xD9222633),
                        tonalElevation = 6.dp,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onPageJumpClick)
                            .testTag("stealth_page_jump_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = stringResource(R.string.jump_to_page),
                                tint = Color(0xFF80DEEA),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${currentPage + 1} / $totalPages",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }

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
    modifier: Modifier = Modifier,
    onPageJumpClick: (() -> Unit)? = null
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

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .then(if (onPageJumpClick != null) Modifier.clickable(onClick = onPageJumpClick) else Modifier)
                        .padding(horizontal = 2.dp)
                        .testTag("class_page_jump_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapVert,
                            contentDescription = stringResource(R.string.jump_to_page),
                            tint = Color(0xFF80DEEA),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${currentPage + 1} / $totalPages",
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }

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

/**
 * Landscape & IME-safe note editor dialog.
 *
 * Places Cancel, Delete, and Save in a pinned top action bar inside a `Dialog` configured with
 * `decorFitsSystemWindows = false` + `imePadding()`, ensuring the Save button is NEVER hidden
 * behind the soft keyboard in phone landscape mode.
 */
@Composable
fun ImeSafeNoteDialog(
    title: String,
    initialText: String,
    label: String,
    placeholder: String,
    subtitleQuote: String? = null,
    showDelete: Boolean,
    allowEmptySave: Boolean = false,
    deleteContentDescription: String = stringResource(R.string.delete_note),
    onSave: (String) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var draft by remember(initialText) { mutableStateOf(initialText) }
    val canSave = allowEmptySave || draft.isNotBlank()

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
                    .widthIn(max = 560.dp)
                    .heightIn(max = 420.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Pinned Header with Cancel, optional Delete, and Save — always visible above IME
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        if (showDelete && onDelete != null) {
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier.testTag("note_dialog_delete")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = deleteContentDescription,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("note_dialog_cancel")
                        ) {
                            Text(stringResource(R.string.cancel))
                        }

                        Button(
                            onClick = {
                                val trimmed = draft.trim()
                                if (allowEmptySave || trimmed.isNotEmpty()) {
                                    onSave(trimmed)
                                }
                            },
                            enabled = canSave,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .testTag("note_dialog_save")
                        ) {
                            Text(stringResource(R.string.save_note))
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!subtitleQuote.isNullOrBlank()) {
                            Text(
                                text = subtitleQuote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sticky_note_input"),
                            label = { Text(label) },
                            placeholder = { Text(placeholder) },
                            minLines = 2,
                            maxLines = 4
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
    ImeSafeNoteDialog(
        title = stringResource(R.string.sticky_note_title),
        initialText = initialText,
        label = stringResource(R.string.sticky_note_title),
        placeholder = stringResource(R.string.sticky_note_placeholder),
        showDelete = isEditing && onDelete != null,
        allowEmptySave = false,
        deleteContentDescription = stringResource(R.string.delete_note),
        onSave = onSave,
        onDelete = onDelete,
        onDismiss = onDismiss
    )
}

/**
 * Premium realistic yellow notebook paper viewer for sticky notes with typewriter text animation.
 * Features top-right Edit and Close icons as requested by user.
 */
@Composable
fun StickyNotePaperViewerDialog(
    note: StickyNote,
    onEdit: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tts = remember(context) { TextToSpeechHelper(context) }
    DisposableEffect(Unit) { onDispose { tts.shutdown() } }
    var displayedChars by remember(note.id, note.text) { mutableIntStateOf(0) }
    val fullText = note.text.trim()

    LaunchedEffect(note.id, note.text) {
        displayedChars = 0
        for (i in 1..fullText.length) {
            displayedChars = i
            delay(16L) // pleasant typewriter speed
        }
    }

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
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 24.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFFFFF9C4), // warm yellow ruled paper
                shadowElevation = 14.dp,
                tonalElevation = 6.dp,
                border = BorderStroke(1.5.dp, Color(0xFFFBC02D).copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            // Tap paper to instantly reveal entire text
                            displayedChars = fullText.length
                        }
                    )
                    .testTag("sticky_note_paper_card")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header: Binder pill + Page label, with Edit and Close icons on the top-right
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFFFF176).copy(alpha = 0.5f))
                            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFFBC02D).copy(alpha = 0.35f),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.StickyNote2,
                                    contentDescription = null,
                                    tint = Color(0xFF5D4037),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = stringResource(R.string.sticky_note_title),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF4E342E)
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.page_current, note.pageNumber + 1),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = Color(0xFF6D4C41),
                            modifier = Modifier.weight(1f)
                        )

                        IconButton(
                            onClick = { tts.speak(fullText) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VolumeUp,
                                contentDescription = stringResource(R.string.listen_note),
                                tint = Color(0xFF4E342E),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Top-right Edit button
                        if (note.isEditable && onEdit != null) {
                            IconButton(
                                onClick = onEdit,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("sticky_note_viewer_edit")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.edit_note),
                                    tint = Color(0xFF4E342E),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Top-right Close (cross) button
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("sticky_note_viewer_close")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cancel),
                                tint = Color(0xFF4E342E),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    HorizontalDivider(
                        color = Color(0xFFE0E0E0).copy(alpha = 0.8f),
                        thickness = 1.dp
                    )

                    // Lined Paper Body with Left Red Rule & Typewriter Text
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 160.dp, max = 340.dp)
                            .padding(16.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            // Red vertical notebook margin rule
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .fillMaxHeight()
                                    .background(Color(0xFFEF9A9A).copy(alpha = 0.7f))
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            val textRevealed = fullText.take(displayedChars)
                            val isTyping = displayedChars < fullText.length

                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Text(
                                    text = if (isTyping) "$textRevealed ▍" else textRevealed,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 17.sp,
                                        lineHeight = 26.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = Color(0xFF3E2723),
                                    modifier = Modifier.testTag("sticky_note_typewriter_text")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
