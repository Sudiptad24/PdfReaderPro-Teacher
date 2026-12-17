package com.rejowan.pdfreaderpro.presentation.screens.reader.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.sp
import com.rejowan.pdfreaderpro.R
import com.rejowan.pdfreaderpro.domain.model.Highlight
import com.rejowan.pdfreaderpro.presentation.components.pdf.model.SelectionAnchor
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Animated Stationery Paper Note Popup with 3D Red Push-Pin and connecting dashed arrow.
 * Supports smooth two-finger drag & pinch-zoom anywhere on the note (or 1-finger drag from the
 * pin/header grip) so teachers can reposition it away from covered text during presentation.
 */
@Composable
fun RedPinHighlightNotePopup(
    highlight: Highlight,
    anchor: SelectionAnchor?,
    viewerWidthDp: Float,
    viewerHeightDp: Float,
    onEditNote: (Highlight) -> Unit,
    onDeleteNote: (Highlight) -> Unit,
    onDismiss: () -> Unit,
    onSpeakNote: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val noteText = com.rejowan.pdfreaderpro.util.BengaliTextRepairUtil.repairBengaliMojibake(highlight.note.orEmpty().trim())
    if (noteText.isEmpty()) return

    var displayedCharCount by remember(highlight.id, noteText) { mutableIntStateOf(0) }

    LaunchedEffect(highlight.id, noteText) {
        displayedCharCount = 0
        val totalChars = noteText.length
        val delayPerChar = when {
            totalChars > 150 -> 5L
            totalChars > 60 -> 10L
            else -> 15L
        }
        for (i in 1..totalChars) {
            displayedCharCount = i
            delay(delayPerChar)
        }
    }

    // Two-finger pan + pinch-zoom (and 1-finger header drag) state in dp & scale
    var userOffsetXDp by remember(highlight.id) { mutableFloatStateOf(0f) }
    var userOffsetYDp by remember(highlight.id) { mutableFloatStateOf(0f) }
    var userScale by remember(highlight.id) { mutableFloatStateOf(1f) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val maxW = maxWidth.value
        val maxH = maxHeight.value

        val anchorCenterX = if (anchor != null && viewerWidthDp > 0f) {
            ((anchor.x + anchor.w / 2f) / viewerWidthDp).coerceIn(0f, 1f)
        } else 0.5f
        val anchorCenterY = if (anchor != null && viewerHeightDp > 0f) {
            ((anchor.y + anchor.h / 2f) / viewerHeightDp).coerceIn(0f, 1f)
        } else 0.5f

        val placeOnRight = anchorCenterX <= 0.5f
        val placeBelow = anchorCenterY <= 0.45f

        val anchorScreenX = anchorCenterX * maxW
        val anchorScreenY = anchorCenterY * maxH

        val cardWidthDp = if (maxW >= 600f) 328.dp else 304.dp
        val baseOffsetX = if (placeOnRight) {
            (anchorScreenX + 20f).coerceIn(12f, (maxW - cardWidthDp.value - 12f).coerceAtLeast(12f))
        } else {
            (anchorScreenX - cardWidthDp.value - 20f).coerceIn(12f, (maxW - cardWidthDp.value - 12f).coerceAtLeast(12f))
        }

        val baseOffsetY = if (placeBelow) {
            (anchorScreenY - 14f).coerceIn(16f, (maxH - 340f).coerceAtLeast(16f))
        } else {
            (anchorScreenY - 230f).coerceIn(16f, (maxH - 340f).coerceAtLeast(16f))
        }

        val effectiveX = (baseOffsetX + userOffsetXDp).coerceIn(8f, (maxW - cardWidthDp.value - 8f).coerceAtLeast(8f))
        val effectiveY = (baseOffsetY + userOffsetYDp).coerceIn(8f, (maxH - 220f).coerceAtLeast(8f))
        val isMoved = abs(userOffsetXDp) > 2f || abs(userOffsetYDp) > 2f || abs(userScale - 1f) > 0.04f

        // Outside tap dismisses the note card
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )

        // Connecting curved dashed arrow dynamically follows the note as it moves
        if (anchor != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val startX = anchorScreenX * density.density
                val startY = anchorScreenY * density.density
                val cardCenterX = (effectiveX + cardWidthDp.value / 2f) * density.density
                val targetX = if (cardCenterX >= startX) {
                    (effectiveX + 4f) * density.density
                } else {
                    (effectiveX + cardWidthDp.value - 4f) * density.density
                }
                val targetY = (effectiveY + 66f) * density.density

                val ctrlX = (startX + targetX) / 2f
                val ctrlY = startY - 24f * density.density

                // Smooth S-curve from the highlight to the note edge
                val endX = targetX
                val endY = targetY
                val pull = (endY - startY).coerceAtLeast(24f * density.density) * 0.55f
                val c1X = startX
                val c1Y = startY + pull
                val c2X = endX
                val c2Y = endY - pull
                val arrowPath = Path().apply {
                    moveTo(startX, startY)
                    cubicTo(c1X, c1Y, c2X, c2Y, endX, endY)
                }
                // Soft white halo keeps the connector readable over dark PDF pages
                drawPath(
                    path = arrowPath,
                    color = Color.White.copy(alpha = 0.75f),
                    style = Stroke(width = 4.6.dp.toPx(), cap = StrokeCap.Round)
                )
                drawPath(
                    path = arrowPath,
                    color = Color(0xFFD32F2F),
                    style = Stroke(
                        width = 2.4.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                            floatArrayOf(9f, 7f),
                            0f
                        )
                    )
                )

                // Anchor dot with white ring
                drawCircle(color = Color.White, radius = 6.5.dp.toPx(), center = Offset(startX, startY))
                drawCircle(
                    color = Color(0xFFD32F2F),
                    radius = 4.5.dp.toPx(),
                    center = Offset(startX, startY)
                )
                drawCircle(
                    color = Color.White,
                    radius = 1.8.dp.toPx(),
                    center = Offset(startX, startY)
                )

                // Clean filled arrowhead pointing along the curve into the note
                val angle = atan2((endY - c2Y).toDouble(), (endX - c2X).toDouble()).toFloat()
                val headLen = 11.dp.toPx()
                val wingAngle = 0.48f
                val headPath = Path().apply {
                    moveTo(endX, endY)
                    lineTo(
                        endX - headLen * cos((angle - wingAngle).toDouble()).toFloat(),
                        endY - headLen * sin((angle - wingAngle).toDouble()).toFloat()
                    )
                    lineTo(
                        endX - headLen * 0.72f * cos(angle.toDouble()).toFloat(),
                        endY - headLen * 0.72f * sin(angle.toDouble()).toFloat()
                    )
                    lineTo(
                        endX - headLen * cos((angle + wingAngle).toDouble()).toFloat(),
                        endY - headLen * sin((angle + wingAngle).toDouble()).toFloat()
                    )
                    close()
                }
                drawPath(path = headPath, color = Color.White, style = Stroke(width = 3.4.dp.toPx(), join = androidx.compose.ui.graphics.StrokeJoin.Round))
                drawPath(path = headPath, color = Color(0xFFD32F2F))
            }
        }

        // Floating Stationery Note Box
        AnimatedVisibility(
            visible = true,
            enter = scaleIn(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                ),
                initialScale = 0.85f
            ) + fadeIn(),
            exit = scaleOut(targetScale = 0.9f) + fadeOut(),
            modifier = Modifier
                .offset {
                    IntOffset(
                        (effectiveX * density.density).roundToInt(),
                        (effectiveY * density.density).roundToInt()
                    )
                }
                .graphicsLayer {
                    scaleX = userScale
                    scaleY = userScale
                }
        ) {
            val highlightTint = Color(highlight.color)
            Column(
                modifier = Modifier
                    .width(cardWidthDp)
                    // Two-finger drag & pinch-zoom anywhere on the note card
                    .pointerInput(highlight.id, density.density, maxW, maxH) {
                        awaitEachGesture {
                            do {
                                val event = awaitPointerEvent()
                                val pressedCount = event.changes.count { it.pressed }
                                if (pressedCount >= 2) {
                                    val pan = event.calculatePan()
                                    val zoom = event.calculateZoom()
                                    val dxDp = pan.x / density.density
                                    val dyDp = pan.y / density.density
                                    val nextX = (userOffsetXDp + dxDp).coerceIn(
                                        8f - baseOffsetX,
                                        (maxW - cardWidthDp.value - 8f) - baseOffsetX
                                    )
                                    val nextY = (userOffsetYDp + dyDp).coerceIn(
                                        8f - baseOffsetY,
                                        (maxH - 220f) - baseOffsetY
                                    )
                                    userOffsetXDp = nextX
                                    userOffsetYDp = nextY
                                    userScale = (userScale * zoom).coerceIn(0.8f, 1.55f)
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { displayedCharCount = noteText.length }
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 3D Red Push-Pin also works as a quick 1-finger drag handle
                RedPushPinHeader(
                    modifier = Modifier
                        .zIndex(2f)
                        .offset(y = 14.dp)
                        .pointerInput(highlight.id, density.density, maxW, maxH) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                userOffsetXDp = (userOffsetXDp + dragAmount.x / density.density).coerceIn(
                                    8f - baseOffsetX,
                                    (maxW - cardWidthDp.value - 8f) - baseOffsetX
                                )
                                userOffsetYDp = (userOffsetYDp + dragAmount.y / density.density).coerceIn(
                                    8f - baseOffsetY,
                                    (maxH - 220f) - baseOffsetY
                                )
                            }
                        }
                )

                // Premium Stationery Note Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFFFFFCF5),
                    border = BorderStroke(1.2.dp, Color(0xFFE7DEC8)),
                    shadowElevation = 16.dp,
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .zIndex(1f)
                        .fillMaxWidth()
                        .shadow(
                            elevation = 18.dp,
                            shape = RoundedCornerShape(18.dp),
                            ambientColor = Color(0x33000000),
                            spotColor = Color(0x44D32F2F)
                        )
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Color-matched accent ribbon matching the highlight color
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            highlightTint.copy(alpha = 0.9f),
                                            highlightTint.copy(alpha = 0.55f)
                                        )
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier.padding(
                                top = 12.dp,
                                bottom = 12.dp,
                                start = 14.dp,
                                end = 10.dp
                            )
                        ) {
                            // Draggable Header Bar with Pin Badge & Action Icons
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pointerInput(highlight.id, density.density, maxW, maxH) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            userOffsetXDp = (userOffsetXDp + dragAmount.x / density.density).coerceIn(
                                                8f - baseOffsetX,
                                                (maxW - cardWidthDp.value - 8f) - baseOffsetX
                                            )
                                            userOffsetYDp = (userOffsetYDp + dragAmount.y / density.density).coerceIn(
                                                8f - baseOffsetY,
                                                (maxH - 220f) - baseOffsetY
                                            )
                                        }
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFFEF3C7),
                                    border = BorderStroke(1.dp, Color(0xFFFDE68A))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(highlightTint)
                                        )
                                        Text(
                                            text = stringResource(R.string.note_pin_title),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.3.sp
                                            ),
                                            color = Color(0xFF78350F)
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                                ) {
                                    if (isMoved) {
                                        IconButton(
                                            onClick = {
                                                userOffsetXDp = 0f
                                                userOffsetYDp = 0f
                                                userScale = 1f
                                            },
                                            modifier = Modifier.size(38.dp).testTag("note_popup_reset_pos")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = stringResource(R.string.reset),
                                                tint = Color(0xFF6B7280),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    if (onSpeakNote != null) {
                                        IconButton(
                                            onClick = { onSpeakNote(noteText) },
                                            modifier = Modifier.size(38.dp).testTag("note_popup_speak")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                                contentDescription = stringResource(R.string.listen_note),
                                                tint = Color(0xFF0284C7),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    if (highlight.isEditable) {
                                        IconButton(
                                            onClick = { onEditNote(highlight) },
                                            modifier = Modifier.size(38.dp).testTag("note_popup_edit")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = stringResource(R.string.edit_note),
                                                tint = Color(0xFF4B5563),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = { onDeleteNote(highlight) },
                                            modifier = Modifier.size(38.dp).testTag("note_popup_delete")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = stringResource(R.string.delete_note),
                                                tint = Color(0xFFEF4444),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = onDismiss,
                                        modifier = Modifier.size(38.dp).testTag("note_popup_close")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.close),
                                            tint = Color(0xFF6B7280),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            // Show only the saved note. No highlighted-text preview here,
                            // so the card stays compact and focused on the note itself.
                            Spacer(modifier = Modifier.height(6.dp))
                            HorizontalDivider(color = Color(0xFFEDE6D6), thickness = 1.dp)
                            Spacer(modifier = Modifier.height(8.dp))

                            // Ruled notebook paper body with crimson left margin rule
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp, max = 190.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    val lineSpacing = 22.sp.toPx()
                                    var y = lineSpacing
                                    while (y < size.height) {
                                        drawLine(
                                            color = Color(0xFFBFDBFE).copy(alpha = 0.55f),
                                            start = Offset(0f, y),
                                            end = Offset(size.width, y),
                                            strokeWidth = 0.9.dp.toPx()
                                        )
                                        y += lineSpacing
                                    }
                                    drawLine(
                                        color = Color(0xFFFCA5A5).copy(alpha = 0.7f),
                                        start = Offset(3.dp.toPx(), 0f),
                                        end = Offset(3.dp.toPx(), size.height),
                                        strokeWidth = 1.2.dp.toPx()
                                    )
                                }
                                Text(
                                    text = noteText.take(displayedCharCount),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 14.5.sp,
                                        lineHeight = 22.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = Color(0xFF1F2937)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 4.dp)
                                        .testTag("note_popup_text")
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Subtle two-finger move & pinch hint pill
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenWith,
                                    contentDescription = null,
                                    tint = Color(0xFF9CA3AF),
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.note_two_finger_move_hint),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = Color(0xFF9CA3AF)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Realistic 3D Red Push-Pin with metallic head highlight and shadow.
 */
@Composable
private fun RedPushPinHeader(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(36.dp)
            .shadow(elevation = 6.dp, shape = CircleShape, spotColor = Color(0x66B71C1C)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(34.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.width / 2.4f

            drawCircle(
                color = Color.Black.copy(alpha = 0.28f),
                radius = radius * 0.95f,
                center = center.copy(y = center.y + 3f)
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFF5252),
                        Color(0xFFE53935),
                        Color(0xFFC62828),
                        Color(0xFF8E0000)
                    ),
                    center = center.copy(x = center.x - 3f, y = center.y - 3f),
                    radius = radius
                ),
                radius = radius,
                center = center
            )

            drawCircle(
                color = Color.White.copy(alpha = 0.55f),
                radius = radius * 0.32f,
                center = center.copy(x = center.x - radius * 0.35f, y = center.y - radius * 0.35f)
            )

            drawCircle(
                color = Color(0xFFD32F2F),
                radius = radius * 0.45f,
                center = center
            )
        }
    }
}
