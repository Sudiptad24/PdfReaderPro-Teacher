package com.rejowan.pdfreaderpro.presentation.screens.reader.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rejowan.pdfreaderpro.R

private val ChipDraw = Color(0xFFFF8A80)
private val ChipSticky = Color(0xFFFFD54F)
private val ChipNotes = Color(0xFFB39DDB)
private val ChipAi = Color(0xFFCE93D8)
private val ChipFit = Color(0xFF80DEEA)
private val ExitTint = Color(0xFFFF8A80)
private val NavAccent = Color(0xFF80DEEA)
private val IconIdle = Color(0xFFFFFFFF)

private val BarIconSize = 40.dp

/**
 * Teacher Class Mode control bar: a slim, fully transparent floating dock.
 * Icon-only tools keep the height small so the PDF stays in view on phone and TV.
 * The "draw, sticky note, notes, AI, fit, exit" tools all retain their semantic labels
 * for screen readers and tests.
 */
@Composable
fun PremiumClassToolbar(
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
    onPageJumpClick: (() -> Unit)? = null,
    onOpenAiStudy: (() -> Unit)? = null
) {
    var isCollapsed by rememberSaveable { mutableStateOf(false) }

    AnimatedVisibility(
        visible = isVisible,
        modifier = modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        enter = slideInVertically(
            animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
        ) { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut()
    ) {
        // Transparent container: no panel, no border, no shadow.
        Box(modifier = Modifier.animateContentSize()) {
            if (isCollapsed) {
                Row(
                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    BarIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        description = stringResource(R.string.teacher_prev),
                        tint = IconIdle,
                        onClick = onPreviousPage,
                        testTag = "class_prev_mini"
                    )
                    PagePill(
                        currentPage = currentPage,
                        totalPages = totalPages,
                        onClick = onPageJumpClick,
                        compact = true
                    )
                    BarIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowForward,
                        description = stringResource(R.string.teacher_next),
                        tint = IconIdle,
                        onClick = onNextPage,
                        testTag = "class_next_mini"
                    )
                    BarIconButton(
                        icon = Icons.Rounded.Brush,
                        description = stringResource(R.string.teacher_draw),
                        tint = ChipDraw,
                        onClick = onOpenDraw,
                        testTag = "class_draw_mini"
                    )
                    BarIconButton(
                        icon = Icons.Rounded.KeyboardArrowUp,
                        description = stringResource(R.string.toolbar_expand),
                        tint = NavAccent,
                        onClick = { isCollapsed = false },
                        testTag = "class_expand_button"
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BarIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        description = stringResource(R.string.teacher_prev),
                        tint = IconIdle,
                        onClick = onPreviousPage,
                        testTag = "class_prev_button"
                    )
                    PagePill(
                        currentPage = currentPage,
                        totalPages = totalPages,
                        onClick = onPageJumpClick,
                        compact = false
                    )
                    BarIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowForward,
                        description = stringResource(R.string.teacher_next),
                        tint = IconIdle,
                        onClick = onNextPage,
                        testTag = "class_next_button"
                    )

                    BarSeparator()

                    BarIconButton(
                        icon = Icons.Rounded.Brush,
                        description = stringResource(R.string.teacher_draw),
                        tint = ChipDraw,
                        onClick = onOpenDraw,
                        testTag = "class_draw_button"
                    )
                    BarIconButton(
                        icon = Icons.Rounded.NoteAdd,
                        description = stringResource(R.string.add_sticky_note),
                        tint = ChipSticky,
                        onClick = onPlaceStickyNote,
                        testTag = "class_sticky_note_button"
                    )
                    BarIconButton(
                        icon = Icons.Rounded.FormatListBulleted,
                        description = stringResource(R.string.teacher_notes),
                        tint = ChipNotes,
                        onClick = onOpenNotesList,
                        testTag = "class_notes_list_button"
                    )
                    if (onOpenAiStudy != null) {
                        BarIconButton(
                            icon = Icons.Rounded.AutoAwesome,
                            description = stringResource(R.string.ai_short_label),
                            tint = ChipAi,
                            onClick = onOpenAiStudy,
                            testTag = "class_ai_study_button"
                        )
                    }
                    BarIconButton(
                        icon = Icons.Rounded.FitScreen,
                        description = stringResource(R.string.teacher_fit),
                        tint = ChipFit,
                        onClick = onFitPage,
                        testTag = "class_fit_button"
                    )
                    BarIconButton(
                        icon = Icons.AutoMirrored.Rounded.ExitToApp,
                        description = stringResource(R.string.teacher_exit),
                        tint = ExitTint,
                        onClick = onExitClassMode,
                        testTag = "class_exit_button"
                    )
                    BarIconButton(
                        icon = Icons.Rounded.KeyboardArrowDown,
                        description = stringResource(R.string.toolbar_collapse),
                        tint = Color.White.copy(alpha = 0.85f),
                        onClick = { isCollapsed = true },
                        testTag = "class_collapse_button"
                    )
                }
            }
        }
    }
}

/** Press-scale feedback shared by every tappable icon in the bar. */
@Composable
private fun rememberPressScale(interaction: MutableInteractionSource): Float {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "press_scale"
    )
    return scale
}

/**
 * Compact, transparent icon button. Only the icon is drawn; a very soft halo of the icon
 * color appears on press so the touch target is still obvious on a projected screen.
 */
@Composable
private fun BarIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String,
    size: Dp = BarIconSize
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction)
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            // Dark glass backing keeps every icon readable on white PDF pages too
            .background(Color(0xFF1F2430).copy(alpha = if (pressed) 0.72f else 0.58f))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .semantics { contentDescription = description }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(23.dp)
        )
    }
}

@Composable
private fun PagePill(
    currentPage: Int,
    totalPages: Int,
    onClick: (() -> Unit)?,
    compact: Boolean
) {
    val progress = if (totalPages <= 0) 0f else ((currentPage + 1).toFloat() / totalPages).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "page_progress"
    )

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.35f))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = 3.dp)
            .widthIn(min = if (compact) 44.dp else 58.dp)
            .testTag("class_page_jump_pill"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (!compact) {
                Icon(
                    imageVector = Icons.Rounded.SwapVert,
                    contentDescription = stringResource(R.string.jump_to_page),
                    tint = NavAccent,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = "${currentPage + 1}",
                color = Color.White,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = if (compact) 13.sp else 15.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = "/ $totalPages",
                color = Color.White.copy(alpha = 0.65f),
                style = MaterialTheme.typography.labelSmall
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.18f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .height(2.dp)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(NavAccent, Color(0xFF7C9CFF))))
            )
        }
    }
}

@Composable
private fun BarSeparator() {
    Box(
        modifier = Modifier
            .alpha(0.5f)
            .width(1.dp)
            .height(22.dp)
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.45f), Color.Transparent)
                )
            )
    )
}
