package com.rejowan.pdfreaderpro.presentation.screens.reader.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.sp
import com.rejowan.pdfreaderpro.R
import com.rejowan.pdfreaderpro.domain.model.Highlight
import com.rejowan.pdfreaderpro.presentation.theme.resolveFontFamilyForText
import com.rejowan.pdfreaderpro.util.BengaliTextRepairUtil
import kotlinx.coroutines.delay

private val PanelTop = Color(0xFF1A2033)
private val PanelBottom = Color(0xFF0F1320)

/**
 * Premium side panel that shows the note saved on a highlight when the teacher taps that
 * highlight in Teacher Class Mode. It glides in from the right edge, grows an accent bar in the
 * highlight's own colour, reveals the quoted text and then types the note out.
 * Tap outside, press back or use the close button to dismiss it.
 */
@Composable
fun HighlightNoteSidePanel(
    highlight: Highlight,
    onEditNote: (Highlight) -> Unit,
    onDeleteNote: (Highlight) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onSpeakNote: ((String) -> Unit)? = null
) {
    val noteText = BengaliTextRepairUtil.repairBengaliMojibake(highlight.note.orEmpty().trim())
    if (noteText.isEmpty()) return
    val quoteText = BengaliTextRepairUtil.repairBengaliMojibake(highlight.text.trim())
    val accent = Color(highlight.color).copy(alpha = 1f)

    val transition = remember(highlight.id) {
        MutableTransitionState(false).apply { targetState = true }
    }
    var closeAction by remember(highlight.id) { mutableStateOf<(() -> Unit)?>(null) }
    fun close(action: () -> Unit) {
        closeAction = action
        transition.targetState = false
    }
    val finished = transition.isIdle && !transition.currentState
    LaunchedEffect(finished) {
        if (finished) closeAction?.invoke()
    }

    BackHandler(enabled = true) { close(onDismiss) }

    var shownChars by remember(highlight.id, noteText) { mutableIntStateOf(0) }
    LaunchedEffect(highlight.id, noteText) {
        shownChars = 0
        delay(380L)
        val perChar = when {
            noteText.length > 220 -> 4L
            noteText.length > 100 -> 8L
            else -> 14L
        }
        for (i in 1..noteText.length) {
            shownChars = i
            delay(perChar)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        // Tap anywhere outside the panel to close it.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { close(onDismiss) }
        )

        val panelWidth = (maxWidth * 0.42f).coerceIn(280.dp, 400.dp)
        val bodyMaxHeight = (maxHeight - 330.dp).coerceAtLeast(90.dp)

        AnimatedVisibility(
            visibleState = transition,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp, top = 64.dp, bottom = 88.dp),
            enter = slideInHorizontally(
                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
            ) { it } +
                fadeIn(animationSpec = tween(240)) +
                scaleIn(initialScale = 0.96f, transformOrigin = TransformOrigin(1f, 0.5f)),
            exit = slideOutHorizontally(animationSpec = tween(220)) { it } +
                fadeOut(animationSpec = tween(180))
        ) {
            val barProgress = remember { Animatable(0f) }
            LaunchedEffect(Unit) {
                barProgress.animateTo(1f, animationSpec = tween(durationMillis = 700))
            }

            Box(modifier = Modifier.width(panelWidth)) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color.Transparent,
                border = BorderStroke(
                    1.dp,
                    Brush.verticalGradient(listOf(accent.copy(alpha = 0.55f), Color.White.copy(alpha = 0.06f)))
                ),
                shadowElevation = 26.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
                    .testTag("highlight_note_side_panel")
            ) {
                Box(
                    modifier = Modifier
                        .background(Brush.verticalGradient(listOf(PanelTop, PanelBottom)))
                        .drawBehind {
                            // Soft accent glow in the top-right corner.
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(accent.copy(alpha = 0.22f), Color.Transparent),
                                    center = Offset(size.width, 0f),
                                    radius = size.width * 0.85f
                                ),
                                radius = size.width * 0.85f,
                                center = Offset(size.width, 0f)
                            )
                            // Accent bar on the leading edge that grows into place.
                            val barHeight = (size.height - 48.dp.toPx()) * barProgress.value
                            drawRoundRect(
                                color = accent,
                                topLeft = Offset(0f, 24.dp.toPx()),
                                size = Size(4.dp.toPx(), barHeight),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            )
                        }
                        // Swallow taps on the card so they never reach the dismiss layer.
                        .pointerInput(Unit) { detectTapGestures { } }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 22.dp, end = 14.dp, top = 16.dp, bottom = 16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.20f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.StickyNote2,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                val panelTitle = stringResource(R.string.note_panel_title)
                                Text(
                                    text = panelTitle,
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = resolveFontFamilyForText(panelTitle)
                                    )
                                )
                                Text(
                                    text = stringResource(R.string.page_current, highlight.pageNumber + 1),
                                    color = Color.White.copy(alpha = 0.55f),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            if (onSpeakNote != null) {
                                PanelAction(
                                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                    description = stringResource(R.string.listen_note),
                                    tint = Color.White,
                                    onClick = { onSpeakNote(noteText) }
                                )
                            }
                            if (highlight.isEditable) {
                                PanelAction(
                                    icon = Icons.Rounded.Edit,
                                    description = stringResource(R.string.edit_note),
                                    tint = Color.White,
                                    onClick = { close { onEditNote(highlight) } }
                                )
                                PanelAction(
                                    icon = Icons.Rounded.DeleteOutline,
                                    description = stringResource(R.string.delete),
                                    tint = Color(0xFFFF8A80),
                                    onClick = { close { onDeleteNote(highlight) } }
                                )
                            }
                            PanelAction(
                                icon = Icons.Rounded.Close,
                                description = stringResource(R.string.cancel),
                                tint = Color.White,
                                onClick = { close(onDismiss) }
                            )
                        }

                        if (quoteText.isNotEmpty()) {
                            Spacer(Modifier.height(14.dp))
                            Staggered(delayMillis = 150) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(accent.copy(alpha = 0.13f))
                                        .height(IntrinsicSize.Min)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .fillMaxHeight()
                                            .background(accent)
                                    )
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                        Text(
                                            text = stringResource(R.string.note_panel_highlighted),
                                            color = accent,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = "\u201C$quoteText\u201D",
                                            color = Color.White.copy(alpha = 0.88f),
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontStyle = FontStyle.Italic,
                                                fontSize = 14.sp,
                                                lineHeight = 20.sp,
                                                fontFamily = resolveFontFamilyForText(quoteText)
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(accent.copy(alpha = 0.5f), Color.White.copy(alpha = 0.04f))
                                    )
                                )
                        )
                        Spacer(Modifier.height(12.dp))

                        Staggered(delayMillis = 260) {
                            Box(
                                modifier = Modifier
                                    .heightIn(max = bodyMaxHeight)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                val typing = shownChars < noteText.length
                                Text(
                                    text = noteText.take(shownChars) + if (typing) " \u258D" else "",
                                    color = Color.White.copy(alpha = 0.96f),
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 18.sp,
                                        lineHeight = 28.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = resolveFontFamilyForText(noteText)
                                    ),
                                    modifier = Modifier.testTag("highlight_note_side_panel_text")
                                )
                            }
                        }
                    }
                }
            }
                // The pin holds the note and always sits above the card.
                RedPushPin(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .zIndex(2f),
                    pinSize = 40.dp,
                    animateIn = true
                )
            }
        }
    }
}

/** Fades and lifts its content into place after [delayMillis], for a calm staggered reveal. */
@Composable
private fun Staggered(delayMillis: Int, content: @Composable () -> Unit) {
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(delayMillis.toLong())
        show = true
    }
    AnimatedVisibility(
        visible = show,
        enter = fadeIn(animationSpec = tween(320)) +
            slideInVertically(animationSpec = tween(320)) { it / 3 }
    ) {
        content()
    }
}

@Composable
private fun PanelAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint.copy(alpha = 0.9f),
            modifier = Modifier.size(19.dp)
        )
    }
}
