package com.rejowan.pdfreaderpro.presentation.screens.reader.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Adjust
import androidx.compose.material.icons.rounded.AutoFixNormal
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rejowan.pdfreaderpro.R
import com.rejowan.pdfreaderpro.presentation.screens.reader.DrawPoint
import com.rejowan.pdfreaderpro.presentation.screens.reader.DrawStroke
import com.rejowan.pdfreaderpro.presentation.screens.reader.TeacherDrawColors
import com.rejowan.pdfreaderpro.presentation.screens.reader.TeacherDrawTool
import kotlinx.coroutines.delay
import kotlin.math.hypot

private data class LaserTrailPoint(
    val x: Float,
    val y: Float,
    val timestampMs: Long
)

private const val LASER_LIFETIME_MS = 750L
private val STROKE_WIDTH_PRESETS = listOf(3f, 6f, 10f)

/**
 * High-contrast, low-latency Compose drawing & laser pointer overlay for Teacher Class Mode.
 *
 * When [isDrawingMode] is false or [activeTool] is [TeacherDrawTool.HAND], this overlay attaches
 * NO pointer interception so WebView scrolling, zooming, text selection, and highlight taps work natively.
 */
@Composable
fun TeacherDrawingOverlay(
    isDrawingMode: Boolean,
    activeTool: TeacherDrawTool,
    currentPage: Int,
    strokes: List<DrawStroke>,
    drawColor: Int,
    strokeWidthDp: Float,
    onStrokeComplete: (DrawStroke) -> Unit,
    onEraseStroke: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestStrokes by rememberUpdatedState(strokes)
    val latestColor by rememberUpdatedState(drawColor)
    val latestWidthDp by rememberUpdatedState(strokeWidthDp)
    val latestOnStrokeComplete by rememberUpdatedState(onStrokeComplete)
    val latestOnEraseStroke by rememberUpdatedState(onEraseStroke)

    val activePoints = remember(currentPage) { mutableStateListOf<DrawPoint>() }
    val laserTrail = remember { mutableStateListOf<LaserTrailPoint>() }
    var eraserPosition by remember { mutableStateOf<Offset?>(null) }
    var laserTickMs by remember { mutableLongStateOf(0L) }

    // Animate laser point fade-out smoothly without holding permanent marks.
    LaunchedEffect(laserTrail.size) {
        while (laserTrail.isNotEmpty()) {
            val now = System.currentTimeMillis()
            laserTickMs = now
            laserTrail.removeAll { now - it.timestampMs > LASER_LIFETIME_MS }
            delay(16L)
        }
    }

    val density = LocalDensity.current
    val eraserRadiusPx = with(density) { 22.dp.toPx() }
    val shouldInterceptTouches = isDrawingMode && activeTool != TeacherDrawTool.HAND

    val gestureModifier = if (shouldInterceptTouches) {
        Modifier.pointerInput(currentPage, activeTool) {
            val w = size.width.toFloat().coerceAtLeast(1f)
            val h = size.height.toFloat().coerceAtLeast(1f)

            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                down.consume()

                when (activeTool) {
                    TeacherDrawTool.PEN -> {
                        activePoints.clear()
                        activePoints.add(
                            DrawPoint(
                                x = (down.position.x / w).coerceIn(0f, 1f),
                                y = (down.position.y / h).coerceIn(0f, 1f)
                            )
                        )
                        var pointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId }
                                ?: event.changes.firstOrNull()
                                ?: break
                            pointerId = change.id
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            if (change.position != change.previousPosition) {
                                activePoints.add(
                                    DrawPoint(
                                        x = (change.position.x / w).coerceIn(0f, 1f),
                                        y = (change.position.y / h).coerceIn(0f, 1f)
                                    )
                                )
                            }
                            change.consume()
                        }
                        if (activePoints.isNotEmpty()) {
                            val finalized = if (activePoints.size == 1) {
                                listOf(activePoints.first(), activePoints.first())
                            } else {
                                activePoints.toList()
                            }
                            latestOnStrokeComplete(
                                DrawStroke(
                                    id = System.nanoTime(),
                                    points = finalized,
                                    color = latestColor,
                                    strokeWidthDp = latestWidthDp
                                )
                            )
                            activePoints.clear()
                        }
                    }

                    TeacherDrawTool.ERASER -> {
                        fun eraseNear(pos: Offset) {
                            eraserPosition = pos
                            val hit = latestStrokes.firstOrNull { stroke ->
                                isPointNearStroke(
                                    px = pos.x,
                                    py = pos.y,
                                    stroke = stroke,
                                    canvasWidth = w,
                                    canvasHeight = h,
                                    thresholdPx = eraserRadiusPx + with(density) { stroke.strokeWidthDp.dp.toPx() / 2f }
                                )
                            }
                            if (hit != null) {
                                latestOnEraseStroke(hit.id)
                            }
                        }

                        eraseNear(down.position)
                        var pointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId }
                                ?: event.changes.firstOrNull()
                                ?: break
                            pointerId = change.id
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            eraseNear(change.position)
                            change.consume()
                        }
                        eraserPosition = null
                    }

                    TeacherDrawTool.LASER -> {
                        laserTrail.add(
                            LaserTrailPoint(
                                x = (down.position.x / w).coerceIn(0f, 1f),
                                y = (down.position.y / h).coerceIn(0f, 1f),
                                timestampMs = System.currentTimeMillis()
                            )
                        )
                        var pointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId }
                                ?: event.changes.firstOrNull()
                                ?: break
                            pointerId = change.id
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            laserTrail.add(
                                LaserTrailPoint(
                                    x = (change.position.x / w).coerceIn(0f, 1f),
                                    y = (change.position.y / h).coerceIn(0f, 1f),
                                    timestampMs = System.currentTimeMillis()
                                )
                            )
                            change.consume()
                        }
                    }

                    TeacherDrawTool.HAND -> Unit
                }
            }
        }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .then(gestureModifier)
    ) {
        // 1. Committed strokes for the current page
        strokes.forEach { stroke ->
            drawSmoothStroke(
                points = stroke.points,
                color = Color(stroke.color),
                strokeWidthPx = stroke.strokeWidthDp.dp.toPx()
            )
        }

        // 2. Live in-progress pen stroke
        if (activePoints.isNotEmpty()) {
            drawSmoothStroke(
                points = activePoints,
                color = Color(drawColor),
                strokeWidthPx = strokeWidthDp.dp.toPx()
            )
        }

        // 3. Ephemeral laser trail & glowing pointer dot
        if (laserTrail.isNotEmpty()) {
            val now = if (laserTickMs > 0L) laserTickMs else System.currentTimeMillis()
            for (i in 1 until laserTrail.size) {
                val prev = laserTrail[i - 1]
                val curr = laserTrail[i]
                val age = (now - curr.timestampMs).coerceAtLeast(0L)
                val alpha = (1f - age.toFloat() / LASER_LIFETIME_MS).coerceIn(0f, 1f)
                if (alpha > 0f) {
                    drawLine(
                        color = Color(0xFFFF1744).copy(alpha = alpha * 0.7f),
                        start = Offset(prev.x * size.width, prev.y * size.height),
                        end = Offset(curr.x * size.width, curr.y * size.height),
                        strokeWidth = 6.dp.toPx() * (0.4f + 0.6f * alpha),
                        cap = StrokeCap.Round
                    )
                }
            }

            val head = laserTrail.last()
            val headAge = (now - head.timestampMs).coerceAtLeast(0L)
            val headAlpha = (1f - headAge.toFloat() / LASER_LIFETIME_MS).coerceIn(0f, 1f)
            if (headAlpha > 0f) {
                val center = Offset(head.x * size.width, head.y * size.height)
                drawCircle(
                    color = Color(0xFFFF1744).copy(alpha = 0.25f * headAlpha),
                    radius = 18.dp.toPx(),
                    center = center
                )
                drawCircle(
                    color = Color(0xFFFF1744).copy(alpha = 0.65f * headAlpha),
                    radius = 10.dp.toPx(),
                    center = center
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.95f * headAlpha),
                    radius = 4.5.dp.toPx(),
                    center = center
                )
            }
        }

        // 4. Visual eraser ring while dragging in eraser mode
        eraserPosition?.let { pos ->
            drawCircle(
                color = Color.White.copy(alpha = 0.75f),
                radius = eraserRadiusPx,
                center = pos,
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.12f),
                radius = eraserRadiusPx,
                center = pos
            )
        }
    }
}

private fun DrawScope.drawSmoothStroke(
    points: List<DrawPoint>,
    color: Color,
    strokeWidthPx: Float
) {
    if (points.isEmpty()) return
    val path = Path()
    val firstX = points.first().x * size.width
    val firstY = points.first().y * size.height
    path.moveTo(firstX, firstY)

    if (points.size == 1) {
        path.lineTo(firstX + 0.5f, firstY + 0.5f)
    } else {
        for (i in 1 until points.size) {
            val prevX = points[i - 1].x * size.width
            val prevY = points[i - 1].y * size.height
            val currX = points[i].x * size.width
            val currY = points[i].y * size.height
            val midX = (prevX + currX) / 2f
            val midY = (prevY + currY) / 2f
            path.quadraticTo(prevX, prevY, midX, midY)
        }
        val last = points.last()
        path.lineTo(last.x * size.width, last.y * size.height)
    }

    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = strokeWidthPx,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}

private fun isPointNearStroke(
    px: Float,
    py: Float,
    stroke: DrawStroke,
    canvasWidth: Float,
    canvasHeight: Float,
    thresholdPx: Float
): Boolean {
    val pts = stroke.points
    if (pts.isEmpty()) return false
    if (pts.size == 1) {
        val sx = pts[0].x * canvasWidth
        val sy = pts[0].y * canvasHeight
        return hypot(px - sx, py - sy) <= thresholdPx
    }
    for (i in 1 until pts.size) {
        val ax = pts[i - 1].x * canvasWidth
        val ay = pts[i - 1].y * canvasHeight
        val bx = pts[i].x * canvasWidth
        val by = pts[i].y * canvasHeight
        if (distanceToSegment(px, py, ax, ay, bx, by) <= thresholdPx) {
            return true
        }
    }
    return false
}

private fun distanceToSegment(
    px: Float,
    py: Float,
    ax: Float,
    ay: Float,
    bx: Float,
    by: Float
): Float {
    val dx = bx - ax
    val dy = by - ay
    val lenSq = dx * dx + dy * dy
    if (lenSq == 0f) return hypot(px - ax, py - ay)
    val t = (((px - ax) * dx + (py - ay) * dy) / lenSq).coerceIn(0f, 1f)
    val projX = ax + t * dx
    val projY = ay + t * dy
    return hypot(px - projX, py - projY)
}

/**
 * Mirror-friendly compact floating drawing dock for teachers.
 */
@Composable
fun TeacherDrawingDock(
    isVisible: Boolean,
    activeTool: TeacherDrawTool,
    drawColor: Int,
    strokeWidthDp: Float,
    canUndo: Boolean,
    canRedo: Boolean,
    hasStrokes: Boolean,
    onSelectTool: (TeacherDrawTool) -> Unit,
    onSelectColor: (Int) -> Unit,
    onSelectStrokeWidth: (Float) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClearPage: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = isVisible,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        modifier = modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xEB1B1F2B),
            tonalElevation = 8.dp,
            shadowElevation = 12.dp
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Hand / Scroll & Text Selection pass-through
                DockToolButton(
                    icon = Icons.Rounded.PanTool,
                    contentDescription = stringResource(R.string.teacher_hand),
                    isSelected = activeTool == TeacherDrawTool.HAND,
                    activeTint = Color(0xFF80DEEA),
                    onClick = { onSelectTool(TeacherDrawTool.HAND) },
                    testTag = "draw_tool_hand"
                )

                // Pen
                DockToolButton(
                    icon = Icons.Rounded.Brush,
                    contentDescription = stringResource(R.string.teacher_pen),
                    isSelected = activeTool == TeacherDrawTool.PEN,
                    activeTint = Color(drawColor),
                    onClick = { onSelectTool(TeacherDrawTool.PEN) },
                    testTag = "draw_tool_pen"
                )

                // Pen colors: Red, Blue, Green, Yellow
                TeacherDrawColors.ALL.forEach { color ->
                    val isColorSelected = activeTool == TeacherDrawTool.PEN && drawColor == color
                    val desc = when (color) {
                        TeacherDrawColors.RED -> stringResource(R.string.pen_color_red)
                        TeacherDrawColors.BLUE -> stringResource(R.string.pen_color_blue)
                        TeacherDrawColors.GREEN -> stringResource(R.string.pen_color_green)
                        TeacherDrawColors.YELLOW -> stringResource(R.string.pen_color_yellow)
                        else -> stringResource(R.string.teacher_pen)
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { onSelectColor(color) }
                            .semantics {
                                contentDescription = desc
                                selected = isColorSelected
                            }
                            .testTag("draw_color_$color"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isColorSelected) 24.dp else 20.dp)
                                .clip(CircleShape)
                                .background(Color(color))
                                .border(
                                    width = if (isColorSelected) 2.5.dp else 1.dp,
                                    color = if (isColorSelected) Color.White else Color.White.copy(alpha = 0.4f),
                                    shape = CircleShape
                                )
                        )
                    }
                }

                DockDivider()

                // Stroke widths: Fine, Medium, Bold
                STROKE_WIDTH_PRESETS.forEachIndexed { index, width ->
                    val isSelected = strokeWidthDp == width
                    val dotSize = when (index) {
                        0 -> 6.dp
                        1 -> 10.dp
                        else -> 14.dp
                    }
                    val desc = when (index) {
                        0 -> stringResource(R.string.pen_thickness_fine)
                        1 -> stringResource(R.string.pen_thickness_medium)
                        else -> stringResource(R.string.pen_thickness_bold)
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) Color.White.copy(alpha = 0.16f) else Color.Transparent
                            )
                            .clickable { onSelectStrokeWidth(width) }
                            .semantics {
                                contentDescription = desc
                                selected = isSelected
                            }
                            .testTag("draw_width_$index"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(dotSize)
                                .clip(CircleShape)
                                .background(if (isSelected) Color.White else Color.White.copy(alpha = 0.65f))
                        )
                    }
                }

                DockDivider()

                // Laser Pointer
                DockToolButton(
                    icon = Icons.Rounded.Adjust,
                    contentDescription = stringResource(R.string.teacher_laser),
                    isSelected = activeTool == TeacherDrawTool.LASER,
                    activeTint = Color(0xFFFF5252),
                    onClick = { onSelectTool(TeacherDrawTool.LASER) },
                    testTag = "draw_tool_laser"
                )

                // Stroke Eraser
                DockToolButton(
                    icon = Icons.Rounded.AutoFixNormal,
                    contentDescription = stringResource(R.string.teacher_eraser),
                    isSelected = activeTool == TeacherDrawTool.ERASER,
                    activeTint = Color(0xFFFFCC80),
                    onClick = { onSelectTool(TeacherDrawTool.ERASER) },
                    testTag = "draw_tool_eraser"
                )

                DockDivider()

                // Undo
                DockActionIcon(
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = stringResource(R.string.teacher_undo),
                    enabled = canUndo,
                    onClick = onUndo,
                    testTag = "draw_undo"
                )

                // Redo
                DockActionIcon(
                    icon = Icons.AutoMirrored.Rounded.Redo,
                    contentDescription = stringResource(R.string.teacher_redo),
                    enabled = canRedo,
                    onClick = onRedo,
                    testTag = "draw_redo"
                )

                // Clear Page
                DockActionIcon(
                    icon = Icons.Rounded.DeleteSweep,
                    contentDescription = stringResource(R.string.teacher_clear_drawing),
                    enabled = hasStrokes,
                    tint = Color(0xFFFF8A80),
                    onClick = onClearPage,
                    testTag = "draw_clear"
                )

                Spacer(modifier = Modifier.width(2.dp))

                // Done
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF4DB6AC),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onDone)
                        .testTag("draw_done")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color(0xFF0A1F1C),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.teacher_done),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color(0xFF0A1F1C)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DockToolButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    isSelected: Boolean,
    activeTint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(if (isSelected) activeTint.copy(alpha = 0.22f) else Color.Transparent)
            .border(
                width = if (isSelected) 1.5.dp else 0.dp,
                color = if (isSelected) activeTint else Color.Transparent,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isSelected) activeTint else Color.White.copy(alpha = 0.8f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun DockActionIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
    tint: Color = Color.White
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else Color.White.copy(alpha = 0.25f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun DockDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(22.dp)
            .background(Color.White.copy(alpha = 0.18f))
    )
}
