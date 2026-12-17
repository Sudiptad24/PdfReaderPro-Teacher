package com.rejowan.pdfreaderpro.presentation.screens.reader.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rejowan.pdfreaderpro.R

private val Scrim = Color(0x73101524)
private val ScrimBorder = Color(0x26FFFFFF)
private val ChipDraw = Color(0xFFFF8A80)
private val ChipSticky = Color(0xFFFFD54F)
private val ChipNotes = Color(0xFFB39DDB)
private val ChipAi = Color(0xFFCE93D8)
private val ChipFit = Color(0xFF80DEEA)
private val ExitTint = Color(0xFFFF8A80)
private val NavAccent = Color(0xFF80DEEA)

private val ButtonSize = 38.dp

/**
 * Teacher Class Mode control strip. Deliberately small and see-through so it hardly covers the
 * lesson when the phone is mirrored to a TV: no bar background, no text labels, just compact
 * round icon buttons (each with its own faint dark scrim so it stays readable on any page).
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
    AnimatedVisibility(
        visible = isVisible,
        modifier = modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        enter = slideInVertically(
            animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
        ) { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut()
    ) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ScrimButton(
                description = stringResource(R.string.teacher_prev),
                onClick = onPreviousPage,
                testTag = "class_prev_button",
                dimmed = currentPage <= 0
            ) { ChevronIcon(forward = false, tint = Color.White, modifier = Modifier.size(20.dp)) }

            PagePill(currentPage = currentPage, totalPages = totalPages, onClick = onPageJumpClick)

            ScrimButton(
                description = stringResource(R.string.teacher_next),
                onClick = onNextPage,
                testTag = "class_next_button",
                dimmed = totalPages > 0 && currentPage >= totalPages - 1
            ) { ChevronIcon(forward = true, tint = Color.White, modifier = Modifier.size(20.dp)) }

            Spacer(6.dp)

            IconToolButton(Icons.Rounded.Brush, stringResource(R.string.teacher_draw), ChipDraw, onOpenDraw, "class_draw_button")
            IconToolButton(Icons.Rounded.NoteAdd, stringResource(R.string.add_sticky_note), ChipSticky, onPlaceStickyNote, "class_sticky_note_button")
            IconToolButton(Icons.Rounded.FormatListBulleted, stringResource(R.string.teacher_notes), ChipNotes, onOpenNotesList, "class_notes_list_button")
            if (onOpenAiStudy != null) {
                IconToolButton(Icons.Rounded.AutoAwesome, stringResource(R.string.ai_study_assistant), ChipAi, onOpenAiStudy, "class_ai_study_button")
            }
            IconToolButton(Icons.Rounded.FitScreen, stringResource(R.string.teacher_fit), ChipFit, onFitPage, "class_fit_button")

            Spacer(6.dp)

            IconToolButton(Icons.AutoMirrored.Rounded.ExitToApp, stringResource(R.string.teacher_exit), ExitTint, onExitClassMode, "class_exit_button")
        }
    }
}

@Composable
private fun Spacer(width: Dp) {
    Box(modifier = Modifier.width(width))
}

/** Chevron arrow drawn with rounded caps so it reads clearly at small sizes. */
@Composable
private fun ChevronIcon(forward: Boolean, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            if (forward) {
                moveTo(w * 0.36f, h * 0.2f)
                lineTo(w * 0.70f, h * 0.5f)
                lineTo(w * 0.36f, h * 0.8f)
            } else {
                moveTo(w * 0.64f, h * 0.2f)
                lineTo(w * 0.30f, h * 0.5f)
                lineTo(w * 0.64f, h * 0.8f)
            }
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = w * 0.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun IconToolButton(
    icon: ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    ScrimButton(description = description, onClick = onClick, testTag = testTag) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

/** Round, faintly dark button with a springy press response; content is centred inside. */
@Composable
private fun ScrimButton(
    description: String,
    onClick: () -> Unit,
    testTag: String,
    dimmed: Boolean = false,
    content: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "press_scale"
    )
    Box(
        modifier = Modifier
            .size(ButtonSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (dimmed) 0.45f else 1f
            }
            .clip(CircleShape)
            .background(Scrim)
            .border(1.dp, ScrimBorder, CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .semantics { contentDescription = description }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun PagePill(
    currentPage: Int,
    totalPages: Int,
    onClick: (() -> Unit)?
) {
    val progress = if (totalPages <= 0) 0f else ((currentPage + 1).toFloat() / totalPages).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "page_progress"
    )
    val shape = RoundedCornerShape(19.dp)
    Column(
        modifier = Modifier
            .height(ButtonSize)
            .clip(shape)
            .background(Scrim)
            .border(1.dp, ScrimBorder, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp)
            .widthIn(min = 44.dp)
            .testTag("class_page_jump_pill"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "${currentPage + 1} / $totalPages",
            color = Color.White,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold)
        )
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .fillMaxWidth()
                .height(2.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.16f))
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
