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
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rejowan.pdfreaderpro.R

private val BarSurface = Color(0xF0101524)
private val ChipDraw = Color(0xFFFF8A80)
private val ChipSticky = Color(0xFFFFD54F)
private val ChipNotes = Color(0xFFB39DDB)
private val ChipAi = Color(0xFFCE93D8)
private val ChipFit = Color(0xFF80DEEA)
private val ExitTint = Color(0xFFFF8A80)
private val NavAccent = Color(0xFF80DEEA)

/**
 * Teacher Class Mode control bar: a floating glass dock built for projector / mirrored use.
 * Big touch targets, icon-over-label tools with a press-scale response, a reading-progress
 * page pill, and a one-tap collapse into a slim mini dock.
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
            .padding(horizontal = 10.dp, vertical = 8.dp),
        enter = slideInVertically(
            animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
        ) { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut()
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = BarSurface,
            border = BorderStroke(
                1.dp,
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.06f)))
            ),
            shadowElevation = 22.dp,
            modifier = Modifier.animateContentSize()
        ) {
            if (isCollapsed) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RoundIconButton(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        description = stringResource(R.string.teacher_prev),
                        tint = Color.White,
                        size = 40.dp,
                        onClick = onPreviousPage,
                        testTag = "class_prev_mini"
                    )
                    PagePill(
                        currentPage = currentPage,
                        totalPages = totalPages,
                        onClick = onPageJumpClick,
                        compact = true
                    )
                    RoundIconButton(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        description = stringResource(R.string.teacher_next),
                        tint = Color.White,
                        size = 40.dp,
                        onClick = onNextPage,
                        testTag = "class_next_mini"
                    )
                    BarSeparator()
                    RoundIconButton(
                        icon = Icons.Rounded.Brush,
                        description = stringResource(R.string.teacher_draw),
                        tint = ChipDraw,
                        size = 40.dp,
                        onClick = onOpenDraw,
                        testTag = "class_draw_mini"
                    )
                    RoundIconButton(
                        icon = Icons.Rounded.KeyboardArrowUp,
                        description = stringResource(R.string.toolbar_expand),
                        tint = NavAccent,
                        size = 40.dp,
                        onClick = { isCollapsed = false },
                        testTag = "class_expand_button"
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Navigation capsule
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(26.dp))
                            .background(Color.White.copy(alpha = 0.07f))
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        RoundIconButton(
                            icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            description = stringResource(R.string.teacher_prev),
                            tint = Color.White,
                            size = 46.dp,
                            onClick = onPreviousPage,
                            testTag = "class_prev_button"
                        )
                        PagePill(
                            currentPage = currentPage,
                            totalPages = totalPages,
                            onClick = onPageJumpClick,
                            compact = false
                        )
                        RoundIconButton(
                            icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            description = stringResource(R.string.teacher_next),
                            tint = Color.White,
                            size = 46.dp,
                            onClick = onNextPage,
                            testTag = "class_next_button"
                        )
                    }

                    BarSeparator()

                    ToolChip(
                        icon = Icons.Rounded.Brush,
                        label = stringResource(R.string.teacher_draw),
                        tint = ChipDraw,
                        onClick = onOpenDraw,
                        testTag = "class_draw_button"
                    )
                    ToolChip(
                        icon = Icons.Rounded.NoteAdd,
                        label = stringResource(R.string.add_sticky_note),
                        tint = ChipSticky,
                        onClick = onPlaceStickyNote,
                        testTag = "class_sticky_note_button"
                    )
                    ToolChip(
                        icon = Icons.Rounded.FormatListBulleted,
                        label = stringResource(R.string.teacher_notes),
                        tint = ChipNotes,
                        onClick = onOpenNotesList,
                        testTag = "class_notes_list_button"
                    )
                    if (onOpenAiStudy != null) {
                        ToolChip(
                            icon = Icons.Rounded.AutoAwesome,
                            label = stringResource(R.string.ai_short_label),
                            tint = ChipAi,
                            onClick = onOpenAiStudy,
                            testTag = "class_ai_study_button"
                        )
                    }

                    BarSeparator()

                    ToolChip(
                        icon = Icons.Rounded.FitScreen,
                        label = stringResource(R.string.teacher_fit),
                        tint = ChipFit,
                        onClick = onFitPage,
                        testTag = "class_fit_button"
                    )

                    ExitButton(onClick = onExitClassMode)

                    RoundIconButton(
                        icon = Icons.Rounded.KeyboardArrowDown,
                        description = stringResource(R.string.toolbar_collapse),
                        tint = Color.White.copy(alpha = 0.75f),
                        size = 40.dp,
                        onClick = { isCollapsed = true },
                        testTag = "class_collapse_button"
                    )
                }
            }
        }
    }
}

/** Press-scale feedback shared by every tappable piece of the bar. */
@Composable
private fun rememberPressScale(interaction: MutableInteractionSource): Float {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "press_scale"
    )
    return scale
}

@Composable
private fun RoundIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    tint: Color,
    size: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    testTag: String
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction)
    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .semantics { contentDescription = description }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size * 0.5f)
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
            .clip(RoundedCornerShape(18.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = if (compact) 8.dp else 12.dp, vertical = if (compact) 4.dp else 5.dp)
            .widthIn(min = if (compact) 46.dp else 64.dp)
            .testTag("class_page_jump_pill"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (!compact) {
                Icon(
                    imageVector = Icons.Rounded.SwapVert,
                    contentDescription = stringResource(R.string.jump_to_page),
                    tint = NavAccent,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = "${currentPage + 1}",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = if (compact) 14.sp else 17.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = "/ $totalPages",
                color = Color.White.copy(alpha = 0.55f),
                style = MaterialTheme.typography.labelMedium
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(NavAccent, Color(0xFF7C9CFF))))
            )
        }
    }
}

@Composable
private fun ToolChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction)
    Column(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(18.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .widthIn(min = 62.dp)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(tint.copy(alpha = 0.26f), tint.copy(alpha = 0.10f)))),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = tint,
            maxLines = 1,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
        )
    }
}

@Composable
private fun ExitButton(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction)
    Row(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = 46.dp)
            .clip(RoundedCornerShape(23.dp))
            .background(Color(0xFFFF5252).copy(alpha = 0.16f))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp)
            .testTag("class_exit_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
            contentDescription = null,
            tint = ExitTint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = stringResource(R.string.teacher_exit),
            color = ExitTint,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
private fun BarSeparator() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(34.dp)
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.22f), Color.Transparent)
                )
            )
    )
}
