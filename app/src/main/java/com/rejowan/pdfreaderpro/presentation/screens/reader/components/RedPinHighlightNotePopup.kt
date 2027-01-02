package com.rejowan.pdfreaderpro.presentation.screens.reader.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.rejowan.pdfreaderpro.R
import com.rejowan.pdfreaderpro.domain.model.Highlight
import com.rejowan.pdfreaderpro.presentation.components.pdf.model.SelectionAnchor
import com.rejowan.pdfreaderpro.presentation.components.pdf.model.TrackedHighlightAnchor
import com.rejowan.pdfreaderpro.presentation.theme.resolveFontFamilyForText
import com.rejowan.pdfreaderpro.util.BengaliTextRepairUtil
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Animated Stationery Note Card anchored to the highlighted word/phrase via a crisp
 * translucent box around the highlight and an animated red silk thread connecting its
 * perimeter to the card. Multiple cards can stay open simultaneously because taps outside
 * pass directly through to the PDF.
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
    liveAnchor: TrackedHighlightAnchor? = null,
    onSpeakNote: ((String) -> Unit)? = null,
    staggerIndex: Int = 0,
    modifier: Modifier = Modifier
) {
    val noteText = BengaliTextRepairUtil.repairBengaliMojibake(highlight.note.orEmpty().trim())
    if (noteText.isEmpty()) return

    var displayedCharCount by remember(highlight.id, noteText) { mutableIntStateOf(0) }
    val threadProgress = remember(highlight.id) { Animatable(0f) }

    val pulseTransition = rememberInfiniteTransition(label = "anchor_pulse")
    val pulseRing by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "anchor_ring"
    )

    LaunchedEffect(highlight.id) {
        threadProgress.snapTo(0f)
        threadProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing)
        )
    }

    LaunchedEffect(highlight.id, noteText) {
        displayedCharCount = 0
        val totalChars = noteText.length
        val delayPerChar = when {
            totalChars > 150 -> 4L
            totalChars > 60 -> 8L
            else -> 12L
        }
        delay(110L)
        for (i in 1..totalChars) {
            displayedCharCount = i
            delay(delayPerChar)
        }
    }

    // Two-finger pan + pinch-zoom (and 1-finger header/pin drag) state in dp & scale
    var userOffsetXDp by remember(highlight.id) { mutableFloatStateOf(0f) }
    var userOffsetYDp by remember(highlight.id) { mutableFloatStateOf(0f) }
    var userScale by remember(highlight.id) { mutableFloatStateOf(1f) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val maxW = maxWidth.value
        val maxH = maxHeight.value

        // Use initial anchor for calm, steady note card placement so the card never jumps
        // erratically off-screen during scroll, while the red frame + thread follow liveAnchor.
        val hasInitialAnchor = anchor != null && viewerWidthDp > 0f && viewerHeightDp > 0f
        val initLeftDp = if (hasInitialAnchor) {
            ((anchor!!.x / viewerWidthDp) * maxW - 5f).coerceIn(2f, (maxW - 24f).coerceAtLeast(2f))
        } else maxW * 0.4f
        val initTopDp = if (hasInitialAnchor) {
            ((anchor!!.y / viewerHeightDp) * maxH - 3f).coerceIn(2f, (maxH - 20f).coerceAtLeast(2f))
        } else maxH * 0.4f
        val initWidthDp = if (hasInitialAnchor) {
            ((anchor!!.w / viewerWidthDp) * maxW + 10f).coerceIn(24f, (maxW - initLeftDp - 2f).coerceAtLeast(24f))
        } else 64f
        val initHeightDp = if (hasInitialAnchor) {
            ((anchor!!.h / viewerHeightDp) * maxH + 6f).coerceIn(18f, (maxH - initTopDp - 2f).coerceAtLeast(18f))
        } else 22f

        val initCenterXDp = initLeftDp + initWidthDp / 2f
        val initCenterYDp = initTopDp + initHeightDp / 2f

        val placeOnRight = initCenterXDp <= maxW * 0.52f
        val placeBelow = initCenterYDp <= maxH * 0.46f

        val cardWidthDp = if (maxW >= 600f) 304.dp else 264.dp
        val cascadeOffsetX = (staggerIndex % 3) * 14f * if (placeOnRight) -1f else 1f
        val cascadeOffsetY = (staggerIndex % 4) * 20f

        val baseOffsetX = if (placeOnRight) {
            (initLeftDp + initWidthDp + 20f + cascadeOffsetX).coerceIn(10f, (maxW - cardWidthDp.value - 10f).coerceAtLeast(10f))
        } else {
            (initLeftDp - cardWidthDp.value - 20f + cascadeOffsetX).coerceIn(10f, (maxW - cardWidthDp.value - 10f).coerceAtLeast(10f))
        }

        val baseOffsetY = if (placeBelow) {
            (initTopDp - 6f + cascadeOffsetY).coerceIn(12f, (maxH - 220f).coerceAtLeast(12f))
        } else {
            (initTopDp - 145f - cascadeOffsetY).coerceIn(12f, (maxH - 220f).coerceAtLeast(12f))
        }

        val effectiveX = (baseOffsetX + userOffsetXDp).coerceIn(8f, (maxW - cardWidthDp.value - 8f).coerceAtLeast(8f))
        val effectiveY = (baseOffsetY + userOffsetYDp).coerceIn(8f, (maxH - 150f).coerceAtLeast(8f))
        val isMoved = abs(userOffsetXDp) > 2f || abs(userOffsetYDp) > 2f || abs(userScale - 1f) > 0.04f

        // Live anchor geometry for the red highlight box & silk thread (NO edge clamping so it
        // rides smoothly on the exact word as the page scrolls, zooms, pans, or rotates).
        val effectiveRefW = if (liveAnchor != null && liveAnchor.vw > 0f) liveAnchor.vw else viewerWidthDp
        val effectiveRefH = if (liveAnchor != null && liveAnchor.vh > 0f) liveAnchor.vh else viewerHeightDp
        val hasTrackedAnchor = (liveAnchor != null || anchor != null) && effectiveRefW > 0f && effectiveRefH > 0f
        val isTrackedVisible = liveAnchor?.visible ?: hasInitialAnchor
        val connectorAlpha by animateFloatAsState(
            targetValue = if (hasTrackedAnchor && isTrackedVisible) 1f else 0f,
            animationSpec = tween(durationMillis = 150),
            label = "connector_visibility"
        )

        val rawAnchor = liveAnchor?.anchor ?: anchor
        val rawLeftDp = if (rawAnchor != null && effectiveRefW > 0f) (rawAnchor.x / effectiveRefW) * maxW else initLeftDp
        val rawTopDp = if (rawAnchor != null && effectiveRefH > 0f) (rawAnchor.y / effectiveRefH) * maxH else initTopDp
        val rawWidthDp = if (rawAnchor != null && effectiveRefW > 0f) (rawAnchor.w / effectiveRefW) * maxW else initWidthDp
        val rawHeightDp = if (rawAnchor != null && effectiveRefH > 0f) (rawAnchor.h / effectiveRefH) * maxH else initHeightDp
        val liveCenterXDp = rawLeftDp + rawWidthDp / 2f
        val liveCenterYDp = rawTopDp + rawHeightDp / 2f
        val liveWidthDp = (rawWidthDp + 8f).coerceAtLeast(20f)
        val liveHeightDp = (rawHeightDp + 5f).coerceAtLeast(16f)
        val liveLeftDp = liveCenterXDp - liveWidthDp / 2f
        val liveTopDp = liveCenterYDp - liveHeightDp / 2f

        // Non-obscuring rounded focus frame around the highlighted word + animated red silk thread
        if (hasTrackedAnchor && connectorAlpha > 0.01f) {
            val threadMeasure = remember { PathMeasure() }
            val fullPath = remember { Path() }
            val animatedPath = remember { Path() }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .graphicsLayer { alpha = connectorAlpha }
            ) {
                val pxPerDp = density.density
                val boxLeft = liveLeftDp * pxPerDp
                val boxTop = liveTopDp * pxPerDp
                val boxW = liveWidthDp * pxPerDp
                val boxH = liveHeightDp * pxPerDp
                val boxRight = boxLeft + boxW
                val boxCenterX = boxLeft + boxW / 2f
                val boxCenterY = boxTop + boxH / 2f
                val cornerPx = minOf(boxH * 0.42f, 10.dp.toPx())

                val threadColor = Color(0xFFE53935)

                // Expanding subtle outer halo ring around the highlighted box (never covers word inside!)
                val expandPx = pulseRing * 5.dp.toPx()
                drawRoundRect(
                    color = threadColor.copy(alpha = (1f - pulseRing) * 0.34f),
                    topLeft = Offset(boxLeft - expandPx, boxTop - expandPx),
                    size = Size(boxW + expandPx * 2f, boxH + expandPx * 2f),
                    cornerRadius = CornerRadius(cornerPx + expandPx, cornerPx + expandPx),
                    style = Stroke(width = 1.6.dp.toPx())
                )

                // Faint warm outer glow behind border
                drawRoundRect(
                    color = threadColor.copy(alpha = 0.16f),
                    topLeft = Offset(boxLeft, boxTop),
                    size = Size(boxW, boxH),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = 4.2.dp.toPx())
                )

                // Crisp border frame leaving interior clear so highlighted text stays 100% legible
                drawRoundRect(
                    color = threadColor.copy(alpha = 0.92f),
                    topLeft = Offset(boxLeft, boxTop),
                    size = Size(boxW, boxH),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = 1.9.dp.toPx())
                )

                // Compute thread anchor point strictly on the perimeter of the highlight frame
                val cardLeftPx = effectiveX * pxPerDp
                val cardRightPx = (effectiveX + cardWidthDp.value) * pxPerDp
                val cardCenterX = (cardLeftPx + cardRightPx) / 2f
                val targetX = if (cardCenterX >= boxCenterX) {
                    cardLeftPx + 3.dp.toPx()
                } else {
                    cardRightPx - 3.dp.toPx()
                }
                val targetY = (effectiveY + 34f) * pxPerDp

                val (startX, startY) = when {
                    cardLeftPx > boxRight - 6.dp.toPx() -> boxRight to boxCenterY
                    cardRightPx < boxLeft + 6.dp.toPx() -> boxLeft to boxCenterY
                    else -> boxCenterX to if (targetY >= boxCenterY) boxTop + boxH else boxTop
                }

                // Organic gentle S-curve silk thread between highlight box edge & note card
                val dx = targetX - startX
                val ctrl1X = startX + dx * 0.35f
                val ctrl1Y = startY - 26f * pxPerDp
                val ctrl2X = startX + dx * 0.70f
                val ctrl2Y = targetY + 14f * pxPerDp

                fullPath.reset()
                fullPath.moveTo(startX, startY)
                fullPath.cubicTo(ctrl1X, ctrl1Y, ctrl2X, ctrl2Y, targetX, targetY)

                threadMeasure.setPath(fullPath, false)
                val segEnd = threadMeasure.length * threadProgress.value.coerceIn(0f, 1f)
                animatedPath.reset()
                threadMeasure.getSegment(0f, segEnd, animatedPath, true)

                // Tiny knot bead right on the perimeter border (outside the word)
                drawCircle(
                    color = threadColor,
                    radius = 3.2.dp.toPx(),
                    center = Offset(startX, startY)
                )
                drawCircle(
                    color = Color.White,
                    radius = 1.2.dp.toPx(),
                    center = Offset(startX, startY)
                )

                // Soft thread halo + crisp fine red silk thread
                drawPath(
                    path = animatedPath,
                    color = threadColor.copy(alpha = 0.22f),
                    style = Stroke(width = 4.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = animatedPath,
                    color = threadColor.copy(alpha = 0.92f),
                    style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Arrowhead fades & scales in smoothly at the end of the thread
                val p = threadProgress.value
                if (p > 0.72f) {
                    val headAlpha = ((p - 0.72f) / 0.28f).coerceIn(0f, 1f)
                    val angle = atan2((targetY - ctrl2Y).toDouble(), (targetX - ctrl2X).toDouble()).toFloat()
                    val headLen = 7.dp.toPx() * (0.6f + 0.4f * headAlpha)
                    val wingAngle = 0.48f
                    val headPath = Path().apply {
                        moveTo(targetX, targetY)
                        lineTo(
                            targetX - headLen * cos((angle - wingAngle).toDouble()).toFloat(),
                            targetY - headLen * sin((angle - wingAngle).toDouble()).toFloat()
                        )
                        moveTo(targetX, targetY)
                        lineTo(
                            targetX - headLen * cos((angle + wingAngle).toDouble()).toFloat(),
                            targetY - headLen * sin((angle + wingAngle).toDouble()).toFloat()
                        )
                    }
                    drawPath(
                        path = headPath,
                        color = threadColor.copy(alpha = headAlpha),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }

        // Clean Floating Stationery Note Card (Pin layered ON TOP of card via Box + zIndex)
        AnimatedVisibility(
            visible = true,
            enter = scaleIn(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                initialScale = 0.84f
            ) + fadeIn(tween(220)),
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
            Box(
                modifier = Modifier
                    .width(cardWidthDp)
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
                                    userOffsetXDp = (userOffsetXDp + dxDp).coerceIn(
                                        8f - baseOffsetX,
                                        (maxW - cardWidthDp.value - 8f) - baseOffsetX
                                    )
                                    userOffsetYDp = (userOffsetYDp + dyDp).coerceIn(
                                        8f - baseOffsetY,
                                        (maxH - 150f) - baseOffsetY
                                    )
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
                    )
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFFFFCF5),
                    border = BorderStroke(1.dp, Color(0xFFE7DEC8)),
                    shadowElevation = 14.dp,
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 13.dp)
                        .shadow(
                            elevation = 14.dp,
                            shape = RoundedCornerShape(16.dp),
                            ambientColor = Color(0x28000000),
                            spotColor = Color(0x38D32F2F)
                        )
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Slim 3.dp color accent bar matching the highlight color
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            highlightTint.copy(alpha = 0.92f),
                                            highlightTint.copy(alpha = 0.45f)
                                        )
                                    )
                                )
                        )

                        // Compact Box so action strip overlaps gently & text starts right under the pin rim
                        Box(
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
                                            (maxH - 150f) - baseOffsetY
                                        )
                                    }
                                }
                        ) {
                            // Subtle color dot in top-left corner
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(start = 11.dp, top = 10.dp)
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(highlightTint)
                            )

                            // Micro action controls pinned in top-right (preserving accessible IconButton targets)
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(end = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isMoved) {
                                    IconButton(
                                        onClick = {
                                            userOffsetXDp = 0f
                                            userOffsetYDp = 0f
                                            userScale = 1f
                                        },
                                        modifier = Modifier.testTag("note_popup_reset_pos")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = stringResource(R.string.reset),
                                            tint = Color(0xFF6B7280),
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }

                                if (onSpeakNote != null) {
                                    IconButton(
                                        onClick = { onSpeakNote(noteText) },
                                        modifier = Modifier.testTag("note_popup_speak")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = stringResource(R.string.listen_note),
                                            tint = Color(0xFF0284C7),
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }

                                if (highlight.isEditable) {
                                    IconButton(
                                        onClick = { onEditNote(highlight) },
                                        modifier = Modifier.testTag("note_popup_edit")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = stringResource(R.string.edit_note),
                                            tint = Color(0xFF4B5563),
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = { onDeleteNote(highlight) },
                                        modifier = Modifier.testTag("note_popup_delete")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = stringResource(R.string.delete_note),
                                            tint = Color(0xFFEF4444),
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.testTag("note_popup_close")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.close),
                                        tint = Color(0xFF6B7280),
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }

                            // Ruled notebook body starting neatly right below the compact top bar
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, end = 10.dp, top = 34.dp, bottom = 10.dp)
                                    .heightIn(min = 36.dp, max = 200.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    val lineSpacing = 22.sp.toPx()
                                    var y = lineSpacing
                                    while (y < size.height) {
                                        drawLine(
                                            color = Color(0xFFBFDBFE).copy(alpha = 0.5f),
                                            start = Offset(0f, y),
                                            end = Offset(size.width, y),
                                            strokeWidth = 0.85.dp.toPx()
                                        )
                                        y += lineSpacing
                                    }
                                    drawLine(
                                        color = Color(0xFFFCA5A5).copy(alpha = 0.65f),
                                        start = Offset(2.dp.toPx(), 0f),
                                        end = Offset(2.dp.toPx(), size.height),
                                        strokeWidth = 1.2.dp.toPx()
                                    )
                                }
                                Text(
                                    text = noteText.take(displayedCharCount),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 15.sp,
                                        lineHeight = 22.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = Color(0xFF1F2937),
                                        fontFamily = resolveFontFamilyForText(noteText)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 2.dp, bottom = 2.dp)
                                        .testTag("note_popup_text")
                                )
                            }
                        }
                    }
                }

                // 3D Red Push-Pin always rendered ON TOP of the card edge via Box layering + zIndex
                RedPushPinHeader(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .zIndex(4f)
                        .pointerInput(highlight.id, density.density, maxW, maxH) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                userOffsetXDp = (userOffsetXDp + dragAmount.x / density.density).coerceIn(
                                    8f - baseOffsetX,
                                    (maxW - cardWidthDp.value - 8f) - baseOffsetX
                                )
                                userOffsetYDp = (userOffsetYDp + dragAmount.y / density.density).coerceIn(
                                    8f - baseOffsetY,
                                    (maxH - 150f) - baseOffsetY
                                )
                            }
                        }
                )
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
            .size(28.dp)
            .shadow(elevation = 6.dp, shape = CircleShape, spotColor = Color(0x66B71C1C)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(26.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.width / 2.3f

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
                    center = center.copy(x = center.x - 2.5f, y = center.y - 2.5f),
                    radius = radius
                ),
                radius = radius,
                center = center
            )

            drawCircle(
                color = Color.White.copy(alpha = 0.55f),
                radius = radius * 0.30f,
                center = center.copy(x = center.x - radius * 0.34f, y = center.y - radius * 0.34f)
            )

            drawCircle(
                color = Color(0xFFD32F2F),
                radius = radius * 0.44f,
                center = center
            )
        }
    }
}
