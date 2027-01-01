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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Adjust
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.HighlightAlt
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.rejowan.pdfreaderpro.util.StickyNoteImageStore
import kotlinx.coroutines.launch
import java.io.File
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
    onQuickArrowClick: (() -> Unit)? = null,
    onQuickUnderlineClick: (() -> Unit)? = null,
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
            .padding(top = 6.dp, end = 10.dp)
    ) {
        if (isScreenLocked) {
            if (isUnlockHintVisible) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0x7A101521),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.22f)),
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        StealthQuickToolChip(
                            icon = Icons.Rounded.Brush,
                            contentDescription = stringResource(R.string.teacher_draw),
                            tint = Color(0xFFFF8A80),
                            onClick = onQuickDrawClick,
                            testTag = "stealth_quick_draw_pill"
                        )

                        if (onQuickArrowClick != null) {
                            StealthQuickToolChip(
                                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = stringResource(R.string.teacher_arrow),
                                tint = Color(0xFFFFD54F),
                                onClick = onQuickArrowClick,
                                testTag = "stealth_quick_arrow_pill"
                            )
                        }

                        if (onQuickUnderlineClick != null) {
                            StealthQuickToolChip(
                                icon = Icons.Rounded.HorizontalRule,
                                contentDescription = stringResource(R.string.teacher_underline),
                                tint = Color(0xFF81C784),
                                onClick = onQuickUnderlineClick,
                                testTag = "stealth_quick_underline_pill"
                            )
                        }

                        StealthQuickToolChip(
                            icon = Icons.Rounded.Adjust,
                            contentDescription = stringResource(R.string.teacher_laser),
                            tint = Color(0xFFFF5252),
                            onClick = onQuickLaserClick,
                            testTag = "stealth_quick_laser_pill"
                        )

                        BarDivider()

                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(onClick = onUnlockClick)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("stealth_unlock_pill"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LockOpen,
                                contentDescription = stringResource(R.string.unlock_screen),
                                tint = Color(0xFF80DEEA),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.unlock_screen),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFF80DEEA)
                            )
                        }
                    }
                }
            } else {
                // Stealth 56dp invisible corner tap zone: zero visible pixels on TV,
                // one tap reveals quick Draw / Arrow / Underline / Laser / Unlock actions right here.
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
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (onPageJumpClick != null && totalPages > 0) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0x75101521),
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.2f)),
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onPageJumpClick)
                            .testTag("stealth_page_jump_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = stringResource(R.string.jump_to_page),
                                tint = Color(0xFF80DEEA),
                                modifier = Modifier.size(16.dp)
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
                    color = Color(0x75101521),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.2f)),
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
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
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StealthQuickToolChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(36.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

/**
 * Ultra-slim transparent-glass Teacher Class Mode center pill bar.
 * Prev/Next navigation buttons are positioned on left/right corners via [GamingHudPageButtons].
 */
@Composable
fun TeacherClassControlBar(
    isVisible: Boolean,
    currentPage: Int,
    totalPages: Int,
    onOpenDraw: () -> Unit,
    onPlaceStickyNote: () -> Unit,
    onOpenNotesList: () -> Unit,
    onFitPage: () -> Unit,
    onExitClassMode: () -> Unit,
    modifier: Modifier = Modifier,
    hasAnyAnnotations: Boolean = true,
    onSaveToPdf: (() -> Unit)? = null,
    onPageJumpClick: (() -> Unit)? = null,
    onOpenAiStudy: (() -> Unit)? = null,
    onAreaHighlight: (() -> Unit)? = null,
    onUserInteraction: () -> Unit = {}
) {
    var isCollapsed by remember { mutableStateOf(false) }

    AnimatedVisibility(
        visible = isVisible,
        modifier = modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 64.dp, vertical = 8.dp),
        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0x73121724),
            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.2f)),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            if (isCollapsed) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .then(
                                if (onPageJumpClick != null) {
                                    Modifier.clickable {
                                        onUserInteraction()
                                        onPageJumpClick()
                                    }
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${currentPage + 1}/$totalPages",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    BarDivider()

                    HudIconButton(
                        icon = Icons.Rounded.Brush,
                        contentDescription = stringResource(R.string.teacher_draw),
                        tint = Color(0xFFFF8A80),
                        onClick = {
                            onUserInteraction()
                            onOpenDraw()
                        },
                        testTag = "class_draw_mini"
                    )

                    HudIconButton(
                        icon = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = stringResource(R.string.dock_expand),
                        tint = Color(0xFF80DEEA),
                        onClick = {
                            isCollapsed = false
                            onUserInteraction()
                        },
                        testTag = "class_expand_button"
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Compact page indicator / jump pill
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .then(
                                if (onPageJumpClick != null) {
                                    Modifier.clickable {
                                        onUserInteraction()
                                        onPageJumpClick()
                                    }
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("class_page_jump_pill")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = stringResource(R.string.jump_to_page),
                                tint = Color(0xFF80DEEA),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${currentPage + 1}/$totalPages",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    BarDivider()

                    // Drawing Mode
                    HudIconButton(
                        icon = Icons.Rounded.Brush,
                        contentDescription = stringResource(R.string.teacher_draw),
                        tint = Color(0xFFFF8A80),
                        onClick = {
                            onUserInteraction()
                            onOpenDraw()
                        },
                        testTag = "class_draw_button"
                    )

                    // Place Sticky Note
                    HudIconButton(
                        icon = Icons.Rounded.NoteAdd,
                        contentDescription = stringResource(R.string.add_sticky_note),
                        tint = Color(0xFFFFD54F),
                        onClick = {
                            onUserInteraction()
                            onPlaceStickyNote()
                        },
                        testTag = "class_sticky_note_button"
                    )

                    // Area / Box Highlight (for scanned or non-selectable PDFs)
                    if (onAreaHighlight != null) {
                        HudIconButton(
                            icon = Icons.Rounded.HighlightAlt,
                            contentDescription = stringResource(R.string.area_highlight_title),
                            tint = Color(0xFF80EBFF),
                            onClick = {
                                onUserInteraction()
                                onAreaHighlight()
                            },
                            testTag = "class_area_highlight_button"
                        )
                    }

                    // Highlights & Notes Panel
                    HudIconButton(
                        icon = Icons.Rounded.FormatListBulleted,
                        contentDescription = stringResource(R.string.teacher_notes),
                        tint = Color(0xFFB39DDB),
                        onClick = {
                            onUserInteraction()
                            onOpenNotesList()
                        },
                        testTag = "class_notes_list_button"
                    )

                    // Study Assistant (icon only — no "AI" text in TV mirror)
                    if (onOpenAiStudy != null) {
                        HudIconButton(
                            icon = Icons.Rounded.AutoAwesome,
                            contentDescription = stringResource(R.string.ai_study_assistant),
                            tint = Color(0xFFCE93D8),
                            onClick = {
                                onUserInteraction()
                                onOpenAiStudy()
                            },
                            testTag = "class_ai_study_button"
                        )
                    }

                    // Direct Save / Bake Annotations to PDF
                    if (onSaveToPdf != null) {
                        HudIconButton(
                            icon = Icons.Rounded.SaveAlt,
                            contentDescription = stringResource(R.string.save_to_pdf),
                            tint = if (hasAnyAnnotations) Color(0xFF80CBC4) else Color.White.copy(alpha = 0.4f),
                            onClick = {
                                onUserInteraction()
                                onSaveToPdf()
                            },
                            testTag = "class_save_pdf_button"
                        )
                    }

                    BarDivider()

                    // Fit Page
                    HudIconButton(
                        icon = Icons.Rounded.FitScreen,
                        contentDescription = stringResource(R.string.teacher_fit),
                        tint = Color(0xFF80DEEA),
                        onClick = {
                            onUserInteraction()
                            onFitPage()
                        },
                        testTag = "class_fit_button"
                    )

                    // Exit Class Mode
                    HudIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.teacher_exit),
                        tint = Color(0xFFFFAB91),
                        onClick = onExitClassMode,
                        testTag = "class_exit_button"
                    )

                    // Collapse HUD pill
                    HudIconButton(
                        icon = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.dock_minimize),
                        tint = Color.White.copy(alpha = 0.72f),
                        onClick = {
                            isCollapsed = true
                            onUserInteraction()
                        },
                        testTag = "class_collapse_button"
                    )
                }
            }
        }
    }
}

/**
 * Gaming HUD style thumb buttons at bottom-left (< Previous) and bottom-right (> Next)
 * for effortless landscape page navigation during live presentations.
 */
@Composable
fun GamingHudPageButtons(
    isVisible: Boolean,
    currentPage: Int,
    totalPages: Int,
    onPreviousPage: () -> Unit,
    onNextPage: () -> Unit,
    modifier: Modifier = Modifier,
    onUserInteraction: () -> Unit = {}
) {
    AnimatedVisibility(
        visible = isVisible && totalPages > 1,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val canGoPrev = currentPage > 0
            Surface(
                shape = CircleShape,
                color = Color(0x6E121724),
                border = BorderStroke(
                    width = 0.85.dp,
                    color = Color.White.copy(alpha = if (canGoPrev) 0.28f else 0.1f)
                ),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(enabled = canGoPrev) {
                        onUserInteraction()
                        onPreviousPage()
                    }
                    .testTag("gaming_hud_prev_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = stringResource(R.string.previous_page),
                        tint = Color.White.copy(alpha = if (canGoPrev) 0.92f else 0.3f),
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            val canGoNext = currentPage < totalPages - 1
            Surface(
                shape = CircleShape,
                color = Color(0x6E121724),
                border = BorderStroke(
                    width = 0.85.dp,
                    color = Color.White.copy(alpha = if (canGoNext) 0.28f else 0.1f)
                ),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(enabled = canGoNext) {
                        onUserInteraction()
                        onNextPage()
                    }
                    .testTag("gaming_hud_next_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = stringResource(R.string.next_page),
                        tint = Color.White.copy(alpha = if (canGoNext) 0.92f else 0.3f),
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HudIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(34.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun BarDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(18.dp)
            .background(Color.White.copy(alpha = 0.2f))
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
                        tint = Color(0xFFFF5252),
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
                    .semantics { contentDescription = note.text }
                    .testTag("sticky_note_pin_${note.id}"),
                contentAlignment = Alignment.Center
            ) {
                RedPushPin(pinSize = 34.dp, pulse = isPinInteractive)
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
    extraContentValid: Boolean = false,
    deleteContentDescription: String = stringResource(R.string.delete_note),
    headerContent: (@Composable () -> Unit)? = null,
    onSave: (String) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var draft by remember(initialText) { mutableStateOf(initialText) }
    val canSave = allowEmptySave || draft.isNotBlank() || extraContentValid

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
                                if (allowEmptySave || trimmed.isNotEmpty() || extraContentValid) {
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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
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

                        headerContent?.invoke()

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
    initialImagePath: String? = null,
    isEditing: Boolean,
    onSave: (text: String, imagePath: String?) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedImagePath by remember(initialImagePath) { mutableStateOf(initialImagePath?.takeIf { it.isNotBlank() }) }
    var isImportingImage by remember { mutableStateOf(false) }
    var imageError by remember { mutableStateOf<String?>(null) }
    val copyFailedMessage = stringResource(R.string.sticky_note_image_copy_failed)
    // Track temporary image files copied during this dialog session so Cancel cleans them up.
    val sessionAddedPaths = remember { mutableListOf<String>() }

    val cleanupUnsavedCopies: (String?) -> Unit = { keepPath ->
        sessionAddedPaths.forEach { tempPath ->
            if (tempPath != keepPath) {
                StickyNoteImageStore.deleteIfManaged(context, tempPath)
            }
        }
        sessionAddedPaths.clear()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        isImportingImage = true
        imageError = null
        scope.launch {
            val savedPath = StickyNoteImageStore.importFromUri(context, uri)
            isImportingImage = false
            if (savedPath != null) {
                val previous = selectedImagePath
                if (previous != null && previous in sessionAddedPaths) {
                    StickyNoteImageStore.deleteIfManaged(context, previous)
                    sessionAddedPaths.remove(previous)
                }
                sessionAddedPaths.add(savedPath)
                selectedImagePath = savedPath
            } else {
                imageError = copyFailedMessage
            }
        }
    }

    val launchPicker = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val fieldLabel = if (selectedImagePath != null) {
        stringResource(R.string.sticky_note_caption_optional)
    } else {
        stringResource(R.string.sticky_note_title)
    }

    ImeSafeNoteDialog(
        title = stringResource(R.string.sticky_note_title),
        initialText = initialText,
        label = fieldLabel,
        placeholder = stringResource(R.string.sticky_note_placeholder),
        showDelete = isEditing && onDelete != null,
        allowEmptySave = false,
        extraContentValid = selectedImagePath != null && !isImportingImage,
        deleteContentDescription = stringResource(R.string.delete_note),
        headerContent = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val currentPath = selectedImagePath
                if (currentPath != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF0F172A)),
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = File(currentPath),
                                    contentDescription = stringResource(R.string.sticky_note_image_attached),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Image,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.sticky_note_image_attached),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TextButton(
                                    onClick = launchPicker,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.testTag("sticky_note_change_image")
                                ) {
                                    Text(stringResource(R.string.sticky_note_change_image))
                                }
                            }

                            IconButton(
                                onClick = {
                                    val prev = selectedImagePath
                                    if (prev != null && prev in sessionAddedPaths) {
                                        StickyNoteImageStore.deleteIfManaged(context, prev)
                                        sessionAddedPaths.remove(prev)
                                    }
                                    selectedImagePath = null
                                },
                                modifier = Modifier.testTag("sticky_note_remove_image")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.sticky_note_remove_image),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    FilledTonalButton(
                        onClick = launchPicker,
                        enabled = !isImportingImage,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("sticky_note_add_image")
                    ) {
                        if (isImportingImage) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.sticky_note_add_image),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                imageError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        onSave = { text ->
            val keptPath = selectedImagePath
            cleanupUnsavedCopies(keptPath)
            onSave(text, keptPath)
        },
        onDelete = if (onDelete != null) {
            {
                cleanupUnsavedCopies(null)
                onDelete()
            }
        } else null,
        onDismiss = {
            cleanupUnsavedCopies(null)
            onDismiss()
        }
    )
}

/**
 * Paper viewer for sticky notes: white ruled sheet held by a red pin, with swing-in and
 * typewriter animations. See [ModernStickyNotePaperDialog].
 */
@Composable
fun StickyNotePaperViewerDialog(
    note: StickyNote,
    onEdit: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    ModernStickyNotePaperDialog(note = note, onEdit = onEdit, onDismiss = onDismiss)
}
