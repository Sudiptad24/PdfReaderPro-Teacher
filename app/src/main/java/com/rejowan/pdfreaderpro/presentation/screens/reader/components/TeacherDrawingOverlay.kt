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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.AlertDialog
import com.rejowan.pdfreaderpro.R
import com.rejowan.pdfreaderpro.presentation.components.pdf.model.ScreenInkPoint
import com.rejowan.pdfreaderpro.presentation.screens.reader.PointerShapeType
import com.rejowan.pdfreaderpro.presentation.screens.reader.TeacherDrawColors
import com.rejowan.pdfreaderpro.presentation.screens.reader.TeacherDrawTool
import com.rejowan.pdfreaderpro.presentation.screens.reader.TeacherPointerShape
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private data class LaserTrailPoint(
    val x: Float,
    val y: Float,
    val timestampMs: Long
)

private data class PendingInkRender(
    val points: List<ScreenInkPoint>,
    val color: Int,
    val strokeWidthDp: Float
)

private const val LASER_LIFETIME_MS = 750L
private val STROKE_WIDTH_PRESETS = listOf(3f, 6f, 10f)

private const val DRAW_COLOR_WHITE: Int = 0xFFFFFFFF.toInt()
private const val DRAW_COLOR_BLACK: Int = 0xFF212121.toInt()
private const val DRAW_COLOR_ORANGE: Int = 0xFFFF9100.toInt()
private const val DRAW_COLOR_PURPLE: Int = 0xFFAA00FF.toInt()

/** Pen palette shown in the drawing dock: the four classics plus colours that read well on dark pages. */
private val DOCK_PEN_COLORS: List<Int> = TeacherDrawColors.ALL +
    listOf(DRAW_COLOR_WHITE, DRAW_COLOR_BLACK, DRAW_COLOR_ORANGE, DRAW_COLOR_PURPLE)

/**
 * Full-screen drawing and laser pointer canvas for teacher presentations.
 *
 * Freehand strokes are persisted to the database and re-rendered permanently as SVG
 * inside PDF.js on each page. While a stroke is actively being drawn under the finger
 * (and for a tiny handoff window after finger release), this canvas renders it smoothly at 60fps.
 *
 * Supports interactive movable pointer shapes (Arrow, Rectangle, Circle) that can be
 * drawn and pressed-and-dragged across the screen to highlight text.
 *
 * When [isDrawingMode] is false or [activeTool] is [TeacherDrawTool.HAND], zero pointer
 * interception happens so native 2-finger pinch-zoom, text selection, and sticky notes work.
 */
/** Pending text-annotation edit: a new note at a tap position, or an existing one being edited. */
private data class TextDialogState(
    val editingId: Long?,
    val xFrac: Float,
    val yFrac: Float,
    val initialText: String
)

@Composable
fun TeacherDrawingOverlay(
    isDrawingMode: Boolean,
    activeTool: TeacherDrawTool,
    currentPage: Int,
    committedStrokeCount: Int,
    drawColor: Int,
    strokeWidthDp: Float,
    pointerShapes: List<TeacherPointerShape> = emptyList(),
    onUpdatePointerShapes: ((List<TeacherPointerShape>) -> Unit)? = null,
    onScreenStrokeComplete: (points: List<ScreenInkPoint>, color: Int, strokeWidthDp: Float) -> Unit,
    onEraseAtScreen: (xFrac: Float, yFrac: Float, radiusCssPx: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestColor by rememberUpdatedState(drawColor)
    val latestWidthDp by rememberUpdatedState(strokeWidthDp)
    val latestOnStrokeComplete by rememberUpdatedState(onScreenStrokeComplete)
    val latestOnEraseAtScreen by rememberUpdatedState(onEraseAtScreen)
    val latestPointerShapes by rememberUpdatedState(pointerShapes)

    val activePoints = remember(currentPage) { mutableStateListOf<ScreenInkPoint>() }
    var pendingHold by remember(currentPage) { mutableStateOf<PendingInkRender?>(null) }
    var inProgressShape by remember { mutableStateOf<TeacherPointerShape?>(null) }
    val laserTrail = remember { mutableStateListOf<LaserTrailPoint>() }
    var eraserPosition by remember { mutableStateOf<Offset?>(null) }
    var laserTickMs by remember { mutableLongStateOf(0L) }

    // Clear the brief handoff preview once Room emits the committed stroke or after fallback timeout.
    LaunchedEffect(committedStrokeCount) {
        pendingHold = null
    }
    LaunchedEffect(pendingHold) {
        if (pendingHold != null) {
            delay(180L)
            pendingHold = null
        }
    }

    // Animate laser point fade-out smoothly without holding permanent marks.
    LaunchedEffect(laserTrail.size) {
        while (laserTrail.isNotEmpty()) {
            val now = System.currentTimeMillis()
            laserTickMs = now
            laserTrail.removeAll { now - it.timestampMs > LASER_LIFETIME_MS }
            delay(16L)
        }
    }

    var textDialog by remember { mutableStateOf<TextDialogState?>(null) }
    val textMeasurer = rememberTextMeasurer()

    textDialog?.let { state ->
        TeacherTextAnnotationDialog(
            state = state,
            onSave = { clean ->
                val editingId = state.editingId
                val updated = if (editingId != null) {
                    latestPointerShapes.map { if (it.id == editingId) it.copy(text = clean) else it }
                } else {
                    latestPointerShapes + TeacherPointerShape(
                        pageNumber = currentPage,
                        type = PointerShapeType.TEXT,
                        startX = state.xFrac,
                        startY = state.yFrac,
                        endX = state.xFrac,
                        endY = state.yFrac,
                        color = latestColor,
                        strokeWidthDp = latestWidthDp,
                        text = clean
                    )
                }
                onUpdatePointerShapes?.invoke(updated)
                textDialog = null
            },
            onDelete = state.editingId?.let { editingId ->
                {
                    onUpdatePointerShapes?.invoke(latestPointerShapes.filterNot { it.id == editingId })
                    textDialog = null
                }
            },
            onDismiss = { textDialog = null }
        )
    }

    val density = LocalDensity.current
    val eraserRadiusDp = 24f
    val eraserRadiusPx = with(density) { eraserRadiusDp.dp.toPx() }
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
                            ScreenInkPoint(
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
                                    ScreenInkPoint(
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
                            pendingHold = PendingInkRender(finalized, latestColor, latestWidthDp)
                            activePoints.clear()
                            latestOnStrokeComplete(finalized, latestColor, latestWidthDp)
                        }
                    }

                    TeacherDrawTool.ARROW, TeacherDrawTool.RECTANGLE, TeacherDrawTool.CIRCLE, TeacherDrawTool.LINE -> {
                        val shapeType = when (activeTool) {
                            TeacherDrawTool.LINE -> PointerShapeType.LINE
                            TeacherDrawTool.ARROW -> PointerShapeType.ARROW
                            TeacherDrawTool.RECTANGLE -> PointerShapeType.RECTANGLE
                            TeacherDrawTool.CIRCLE -> PointerShapeType.CIRCLE
                            else -> PointerShapeType.ARROW
                        }
                        val downX = down.position.x
                        val downY = down.position.y
                        val downFracX = (downX / w).coerceIn(0f, 1f)
                        val downFracY = (downY / h).coerceIn(0f, 1f)

                        val pageShapes = latestPointerShapes.filter { it.pageNumber == currentPage }
                        val hitIndex = pageShapes.indexOfLast { shape ->
                            isPointNearShape(downX, downY, shape, w, h, 36f, density.density)
                        }

                        if (hitIndex >= 0) {
                            // PRESS-AND-DRAG TO MOVE EXISTING SHAPE
                            var targetShape = pageShapes[hitIndex]
                            var pointerId = down.id
                            var lastX = downX
                            var lastY = downY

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
                                val dx = (change.position.x - lastX) / w
                                val dy = (change.position.y - lastY) / h
                                lastX = change.position.x
                                lastY = change.position.y

                                targetShape = targetShape.copy(
                                    startX = (targetShape.startX + dx).coerceIn(0.01f, 0.99f),
                                    startY = (targetShape.startY + dy).coerceIn(0.01f, 0.99f),
                                    endX = (targetShape.endX + dx).coerceIn(0.01f, 0.99f),
                                    endY = (targetShape.endY + dy).coerceIn(0.01f, 0.99f)
                                )
                                val nextList = latestPointerShapes.map { if (it.id == targetShape.id) targetShape else it }
                                onUpdatePointerShapes?.invoke(nextList)
                                change.consume()
                            }
                        } else {
                            // CREATE / DRAG TO SIZE NEW SHAPE
                            var liveShape = TeacherPointerShape(
                                pageNumber = currentPage,
                                type = shapeType,
                                startX = downFracX,
                                startY = downFracY,
                                endX = downFracX,
                                endY = downFracY,
                                color = latestColor,
                                strokeWidthDp = latestWidthDp
                            )
                            inProgressShape = liveShape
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
                                val rawEndX = (change.position.x / w).coerceIn(0f, 1f)
                                val rawEndY = (change.position.y / h).coerceIn(0f, 1f)
                                val (endFx, endFy) = if (shapeType == PointerShapeType.LINE) {
                                    snapLineEnd(liveShape.startX, liveShape.startY, rawEndX, rawEndY, w, h)
                                } else {
                                    rawEndX to rawEndY
                                }
                                liveShape = liveShape.copy(endX = endFx, endY = endFy)
                                inProgressShape = liveShape
                                change.consume()
                            }

                            inProgressShape = null
                            val dragDist = hypot(liveShape.endX - liveShape.startX, liveShape.endY - liveShape.startY)
                            val finalShape = if (dragDist < 0.02f) {
                                when (shapeType) {
                                    PointerShapeType.ARROW -> liveShape.copy(
                                        endX = (liveShape.startX + 0.16f).coerceIn(0.02f, 0.98f),
                                        endY = (liveShape.startY - 0.07f).coerceIn(0.02f, 0.98f)
                                    )
                                    PointerShapeType.LINE -> liveShape.copy(
                                        endX = (liveShape.startX + 0.18f).coerceIn(0.02f, 0.98f),
                                        endY = liveShape.startY
                                    )
                                    PointerShapeType.TEXT -> liveShape
                                    PointerShapeType.RECTANGLE, PointerShapeType.CIRCLE -> liveShape.copy(
                                        startX = (liveShape.startX - 0.08f).coerceIn(0.02f, 0.98f),
                                        startY = (liveShape.startY - 0.06f).coerceIn(0.02f, 0.98f),
                                        endX = (liveShape.startX + 0.08f).coerceIn(0.02f, 0.98f),
                                        endY = (liveShape.startY + 0.06f).coerceIn(0.02f, 0.98f)
                                    )
                                }
                            } else {
                                liveShape
                            }
                            onUpdatePointerShapes?.invoke(latestPointerShapes + finalShape)
                        }
                    }

                    TeacherDrawTool.TEXT -> {
                        val downX = down.position.x
                        val downY = down.position.y
                        val textShapes = latestPointerShapes.filter {
                            it.pageNumber == currentPage && it.type == PointerShapeType.TEXT
                        }
                        val hitIndex = textShapes.indexOfLast { shape ->
                            isPointNearShape(downX, downY, shape, w, h, 24f, density.density)
                        }
                        var pointerId = down.id
                        var lastX = downX
                        var lastY = downY
                        var moved = false

                        if (hitIndex >= 0) {
                            // Drag to move an existing note; a plain tap edits it.
                            var target = textShapes[hitIndex]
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
                                if (!moved && hypot(change.position.x - downX, change.position.y - downY) > 12f) {
                                    moved = true
                                }
                                if (moved) {
                                    val dx = (change.position.x - lastX) / w
                                    val dy = (change.position.y - lastY) / h
                                    target = target.copy(
                                        startX = (target.startX + dx).coerceIn(0.01f, 0.99f),
                                        startY = (target.startY + dy).coerceIn(0.01f, 0.99f),
                                        endX = (target.endX + dx).coerceIn(0.01f, 0.99f),
                                        endY = (target.endY + dy).coerceIn(0.01f, 0.99f)
                                    )
                                    val moving = target
                                    onUpdatePointerShapes?.invoke(
                                        latestPointerShapes.map { if (it.id == moving.id) moving else it }
                                    )
                                }
                                lastX = change.position.x
                                lastY = change.position.y
                                change.consume()
                            }
                            if (!moved) {
                                textDialog = TextDialogState(
                                    editingId = target.id,
                                    xFrac = target.startX,
                                    yFrac = target.startY,
                                    initialText = target.text
                                )
                            }
                        } else {
                            // Tap on empty space: place a new note there.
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
                                if (hypot(change.position.x - downX, change.position.y - downY) > 24f) {
                                    moved = true
                                }
                                change.consume()
                            }
                            if (!moved) {
                                textDialog = TextDialogState(
                                    editingId = null,
                                    xFrac = (downX / w).coerceIn(0.01f, 0.95f),
                                    yFrac = (downY / h).coerceIn(0.01f, 0.95f),
                                    initialText = ""
                                )
                            }
                        }
                    }

                    TeacherDrawTool.ERASER -> {
                        var lastHitCheckPos: Offset? = null
                        fun eraseNear(pos: Offset, force: Boolean = false) {
                            eraserPosition = pos
                            val prev = lastHitCheckPos
                            if (!force && prev != null && hypot(pos.x - prev.x, pos.y - prev.y) < 12f) {
                                return
                            }
                            lastHitCheckPos = pos
                            latestOnEraseAtScreen(
                                (pos.x / w).coerceIn(0f, 1f),
                                (pos.y / h).coerceIn(0f, 1f),
                                eraserRadiusDp
                            )

                            // Also erase pointer shapes if touched
                            val remainingShapes = latestPointerShapes.filterNot { s ->
                                s.pageNumber == currentPage && isPointNearShape(pos.x, pos.y, s, w, h, eraserRadiusPx, density.density)
                            }
                            if (remainingShapes.size != latestPointerShapes.size) {
                                onUpdatePointerShapes?.invoke(remainingShapes)
                            }
                        }

                        eraseNear(down.position, force = true)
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
        // 1. Brief handoff render while stroke coordinates map to PDF.js SVG
        pendingHold?.let { hold ->
            drawSmoothScreenStroke(
                points = hold.points,
                color = Color(hold.color),
                strokeWidthPx = hold.strokeWidthDp.dp.toPx()
            )
        }

        // 2. Live in-progress pen stroke
        if (activePoints.isNotEmpty()) {
            drawSmoothScreenStroke(
                points = activePoints,
                color = Color(drawColor),
                strokeWidthPx = strokeWidthDp.dp.toPx()
            )
        }

        // 3. Render page-anchored pointer shapes (Arrow, Rectangle, Circle)
        pointerShapes.filter { it.pageNumber == currentPage }.forEach { shape ->
            drawTeacherShape(shape, textMeasurer)
        }
        inProgressShape?.let { shape ->
            drawTeacherShape(shape, textMeasurer)
        }

        // 4. Ephemeral laser trail & glowing pointer dot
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

        // 5. Visual eraser ring while dragging in eraser mode
        eraserPosition?.let { pos ->
            drawCircle(
                color = Color.White.copy(alpha = 0.8f),
                radius = eraserRadiusPx,
                center = pos,
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.14f),
                radius = eraserRadiusPx,
                center = pos
            )
        }
    }
}

private fun isPointNearShape(
    px: Float,
    py: Float,
    shape: TeacherPointerShape,
    w: Float,
    h: Float,
    thresholdPx: Float,
    densityScale: Float = 3f
): Boolean {
    val x1 = shape.startX * w
    val y1 = shape.startY * h
    val x2 = shape.endX * w
    val y2 = shape.endY * h

    return when (shape.type) {
        PointerShapeType.ARROW, PointerShapeType.LINE -> {
            distToSegment(px, py, x1, y1, x2, y2) <= thresholdPx + shape.strokeWidthDp * 2.5f
        }
        PointerShapeType.TEXT -> {
            val fontPx = (14f + shape.strokeWidthDp * 3f) * densityScale
            val lines = shape.text.split('\n')
            val longest = (lines.maxOfOrNull { it.length } ?: 1).coerceAtLeast(1)
            val boxW = min(longest * fontPx * 0.55f, w * 0.8f)
            val boxH = lines.size * fontPx * 1.3f
            px in (x1 - thresholdPx)..(x1 + boxW + thresholdPx) &&
                py in (y1 - thresholdPx)..(y1 + boxH + thresholdPx)
        }
        PointerShapeType.RECTANGLE -> {
            val minX = min(x1, x2) - thresholdPx
            val maxX = max(x1, x2) + thresholdPx
            val minY = min(y1, y2) - thresholdPx
            val maxY = max(y1, y2) + thresholdPx
            px in minX..maxX && py in minY..maxY
        }
        PointerShapeType.CIRCLE -> {
            val cx = (x1 + x2) / 2f
            val cy = (y1 + y2) / 2f
            val rx = (abs(x2 - x1) / 2f).coerceAtLeast(thresholdPx) + thresholdPx
            val ry = (abs(y2 - y1) / 2f).coerceAtLeast(thresholdPx) + thresholdPx
            val normX = (px - cx) / rx
            val normY = (py - cy) / ry
            (normX * normX + normY * normY) <= 1.35f
        }
    }
}

/** Snaps a dragged line end to the nearest 45° axis when it is within a few degrees of it. */
private fun snapLineEnd(
    sx: Float,
    sy: Float,
    ex: Float,
    ey: Float,
    w: Float,
    h: Float
): Pair<Float, Float> {
    val dxPx = (ex - sx) * w
    val dyPx = (ey - sy) * h
    val len = hypot(dxPx, dyPx)
    if (len < 24f) return ex to ey
    val angle = Math.toDegrees(atan2(dyPx.toDouble(), dxPx.toDouble()))
    val nearest = Math.round(angle / 45.0) * 45.0
    if (abs(angle - nearest) > 4.0) return ex to ey
    val rad = Math.toRadians(nearest)
    val nx = sx + (len * cos(rad) / w).toFloat()
    val ny = sy + (len * sin(rad) / h).toFloat()
    return nx.coerceIn(0f, 1f) to ny.coerceIn(0f, 1f)
}

private fun distToSegment(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
    val dx = x2 - x1
    val dy = y2 - y1
    val lenSq = dx * dx + dy * dy
    if (lenSq == 0f) return hypot(px - x1, py - y1)
    val t = ((px - x1) * dx + (py - y1) * dy) / lenSq
    val clampedT = t.coerceIn(0f, 1f)
    val projX = x1 + clampedT * dx
    val projY = y1 + clampedT * dy
    return hypot(px - projX, py - projY)
}

private fun DrawScope.drawTeacherShape(shape: TeacherPointerShape, textMeasurer: TextMeasurer) {
    val x1 = shape.startX * size.width
    val y1 = shape.startY * size.height
    val x2 = shape.endX * size.width
    val y2 = shape.endY * size.height
    val color = Color(shape.color)
    val strokeWidth = shape.strokeWidthDp.dp.toPx()

    when (shape.type) {
        PointerShapeType.LINE -> {
            drawLine(
                color = color,
                start = Offset(x1, y1),
                end = Offset(x2, y2),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        }

        PointerShapeType.TEXT -> {
            if (shape.text.isNotBlank()) {
                val fontSize = (14f + shape.strokeWidthDp * 3f).sp
                val layout = textMeasurer.measure(
                    text = shape.text,
                    style = TextStyle(color = color, fontSize = fontSize, fontWeight = FontWeight.SemiBold),
                    constraints = Constraints(maxWidth = (size.width * 0.8f).toInt().coerceAtLeast(1))
                )
                val left = x1.coerceIn(0f, (size.width - layout.size.width).coerceAtLeast(0f))
                val top = y1.coerceIn(0f, (size.height - layout.size.height).coerceAtLeast(0f))
                val padX = 8.dp.toPx()
                val padY = 4.dp.toPx()
                val lightText = color.luminance() > 0.6f
                drawRoundRect(
                    color = if (lightText) Color.Black.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.86f),
                    topLeft = Offset(left - padX, top - padY),
                    size = Size(layout.size.width + padX * 2f, layout.size.height + padY * 2f),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                )
                drawText(textLayoutResult = layout, topLeft = Offset(left, top))
            }
        }

        PointerShapeType.ARROW -> {
            drawLine(
                color = color,
                start = Offset(x1, y1),
                end = Offset(x2, y2),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
            val angle = atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())
            val headLen = (strokeWidth * 3.8f).coerceIn(16f, 32f)
            val headAngle = Math.toRadians(28.0)

            val p1 = Offset(
                (x2 - headLen * cos(angle - headAngle)).toFloat(),
                (y2 - headLen * sin(angle - headAngle)).toFloat()
            )
            val p2 = Offset(
                (x2 - headLen * cos(angle + headAngle)).toFloat(),
                (y2 - headLen * sin(angle + headAngle)).toFloat()
            )

            val arrowPath = Path().apply {
                moveTo(x2, y2)
                lineTo(p1.x, p1.y)
                lineTo(p2.x, p2.y)
                close()
            }
            drawPath(path = arrowPath, color = color)
        }

        PointerShapeType.RECTANGLE -> {
            val minX = min(x1, x2)
            val minY = min(y1, y2)
            val rectW = abs(x2 - x1).coerceAtLeast(8f)
            val rectH = abs(y2 - y1).coerceAtLeast(8f)
            val corner = CornerRadius(10.dp.toPx(), 10.dp.toPx())

            drawRoundRect(
                color = color.copy(alpha = 0.16f),
                topLeft = Offset(minX, minY),
                size = Size(rectW, rectH),
                cornerRadius = corner
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(minX, minY),
                size = Size(rectW, rectH),
                cornerRadius = corner,
                style = Stroke(width = strokeWidth)
            )
        }

        PointerShapeType.CIRCLE -> {
            val minX = min(x1, x2)
            val minY = min(y1, y2)
            val ovalW = abs(x2 - x1).coerceAtLeast(8f)
            val ovalH = abs(y2 - y1).coerceAtLeast(8f)

            drawOval(
                color = color.copy(alpha = 0.16f),
                topLeft = Offset(minX, minY),
                size = Size(ovalW, ovalH)
            )
            drawOval(
                color = color,
                topLeft = Offset(minX, minY),
                size = Size(ovalW, ovalH),
                style = Stroke(width = strokeWidth)
            )
        }
    }
}

private fun DrawScope.drawSmoothScreenStroke(
    points: List<ScreenInkPoint>,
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
    hasAnyAnnotations: Boolean,
    onSelectTool: (TeacherDrawTool) -> Unit,
    onSelectColor: (Int) -> Unit,
    onSelectStrokeWidth: (Float) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClearPage: () -> Unit,
    onSaveToPdf: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    // The dock can be minimised to a small pill and dragged anywhere on screen so it never
    // covers the lesson content while the phone is mirrored to a TV.
    var collapsed by rememberSaveable { mutableStateOf(false) }
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val maxDragX = with(density) { configuration.screenWidthDp.dp.toPx() / 2f }
    val maxDragUp = with(density) {
        (configuration.screenHeightDp.dp.toPx() - 160.dp.toPx()).coerceAtLeast(0f)
    }

    LaunchedEffect(isVisible) {
        if (isVisible) collapsed = false
    }

    AnimatedVisibility(
        visible = isVisible,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        modifier = modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 14.dp)
    ) {
        if (collapsed) {
            Surface(
                shape = CircleShape,
                color = Color(0xEB1B1F2B),
                tonalElevation = 8.dp,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .offset { IntOffset(dragX.roundToInt(), dragY.roundToInt()) }
                    .size(52.dp)
                    .pointerInput(maxDragX, maxDragUp) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            dragX = (dragX + dragAmount.x).coerceIn(-maxDragX, maxDragX)
                            dragY = (dragY + dragAmount.y).coerceIn(-maxDragUp, 0f)
                        }
                    }
                    .clip(CircleShape)
                    .clickable { collapsed = false }
                    .testTag("draw_dock_expand")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Brush,
                        contentDescription = stringResource(R.string.dock_expand),
                        tint = Color(drawColor),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            return@AnimatedVisibility
        }

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xEB1B1F2B),
            tonalElevation = 8.dp,
            shadowElevation = 12.dp,
            modifier = Modifier.offset { IntOffset(dragX.roundToInt(), dragY.roundToInt()) }
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Drag handle: move the dock out of the way.
                Icon(
                    imageVector = Icons.Rounded.DragIndicator,
                    contentDescription = stringResource(R.string.dock_move),
                    tint = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier
                        .size(32.dp)
                        .pointerInput(maxDragX, maxDragUp) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                dragX = (dragX + dragAmount.x).coerceIn(-maxDragX, maxDragX)
                                dragY = (dragY + dragAmount.y).coerceIn(-maxDragUp, 0f)
                            }
                        }
                        .testTag("draw_dock_move")
                )

                // Minimise to a small floating pill.
                DockActionIcon(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.dock_minimize),
                    enabled = true,
                    onClick = { collapsed = true },
                    testTag = "draw_dock_minimize"
                )

                DockDivider()

                // Hand / Zoom & Text Selection pass-through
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

                // Pen colours: classic four plus white, black, orange, purple
                DOCK_PEN_COLORS.forEach { color ->
                    val isColorSelected = activeTool == TeacherDrawTool.PEN && drawColor == color
                    val desc = when (color) {
                        TeacherDrawColors.RED -> stringResource(R.string.pen_color_red)
                        TeacherDrawColors.BLUE -> stringResource(R.string.pen_color_blue)
                        TeacherDrawColors.GREEN -> stringResource(R.string.pen_color_green)
                        TeacherDrawColors.YELLOW -> stringResource(R.string.pen_color_yellow)
                        DRAW_COLOR_WHITE -> stringResource(R.string.pen_color_white)
                        DRAW_COLOR_BLACK -> stringResource(R.string.pen_color_black)
                        DRAW_COLOR_ORANGE -> stringResource(R.string.pen_color_orange)
                        DRAW_COLOR_PURPLE -> stringResource(R.string.pen_color_purple)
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

                // Arrow Pointer Tool (তীর চিহ্ন)
                DockToolButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = stringResource(R.string.teacher_arrow),
                    isSelected = activeTool == TeacherDrawTool.ARROW,
                    activeTint = Color(drawColor),
                    onClick = { onSelectTool(TeacherDrawTool.ARROW) },
                    testTag = "draw_tool_arrow"
                )

                // Straight Line Tool - snaps to horizontal / vertical / 45 degrees
                DockToolButton(
                    contentDescription = stringResource(R.string.teacher_line),
                    isSelected = activeTool == TeacherDrawTool.LINE,
                    activeTint = Color(drawColor),
                    onClick = { onSelectTool(TeacherDrawTool.LINE) },
                    testTag = "draw_tool_line",
                    customIcon = {
                        Canvas(modifier = Modifier.size(18.dp)) {
                            drawLine(
                                color = if (activeTool == TeacherDrawTool.LINE) Color(drawColor) else Color.White.copy(alpha = 0.8f),
                                start = Offset(2.dp.toPx(), size.height - 2.dp.toPx()),
                                end = Offset(size.width - 2.dp.toPx(), 2.dp.toPx()),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                )

                // Rectangle Pointer Tool (আয়তক্ষেত্র)
                DockToolButton(
                    contentDescription = stringResource(R.string.teacher_rectangle),
                    isSelected = activeTool == TeacherDrawTool.RECTANGLE,
                    activeTint = Color(drawColor),
                    onClick = { onSelectTool(TeacherDrawTool.RECTANGLE) },
                    testTag = "draw_tool_rectangle",
                    customIcon = {
                        Canvas(modifier = Modifier.size(18.dp)) {
                            drawRoundRect(
                                color = if (activeTool == TeacherDrawTool.RECTANGLE) Color(drawColor) else Color.White.copy(alpha = 0.8f),
                                style = Stroke(width = 2.dp.toPx()),
                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                            )
                        }
                    }
                )

                // Circle Pointer Tool (বৃত্ত)
                DockToolButton(
                    icon = Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = stringResource(R.string.teacher_circle),
                    isSelected = activeTool == TeacherDrawTool.CIRCLE,
                    activeTint = Color(drawColor),
                    onClick = { onSelectTool(TeacherDrawTool.CIRCLE) },
                    testTag = "draw_tool_circle"
                )

                // Text Tool
                DockToolButton(
                    icon = Icons.Rounded.TextFields,
                    contentDescription = stringResource(R.string.teacher_text),
                    isSelected = activeTool == TeacherDrawTool.TEXT,
                    activeTint = Color(drawColor),
                    onClick = { onSelectTool(TeacherDrawTool.TEXT) },
                    testTag = "draw_tool_text"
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

                // Laser Pointer (optional 4th pointer tool)
                DockToolButton(
                    icon = Icons.Rounded.Adjust,
                    contentDescription = stringResource(R.string.teacher_laser),
                    isSelected = activeTool == TeacherDrawTool.LASER,
                    activeTint = Color(0xFFFF5252),
                    onClick = { onSelectTool(TeacherDrawTool.LASER) },
                    testTag = "draw_tool_laser"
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

                // Save / Export to PDF
                DockActionIcon(
                    icon = Icons.Rounded.SaveAlt,
                    contentDescription = stringResource(R.string.save_to_pdf),
                    enabled = hasAnyAnnotations,
                    tint = Color(0xFF80CBC4),
                    onClick = onSaveToPdf,
                    testTag = "draw_save_pdf"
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
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    contentDescription: String,
    isSelected: Boolean,
    activeTint: Color,
    onClick: () -> Unit,
    testTag: String,
    customIcon: (@Composable () -> Unit)? = null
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
        if (customIcon != null) {
            customIcon()
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (isSelected) activeTint else Color.White.copy(alpha = 0.8f),
                modifier = Modifier.size(20.dp)
            )
        }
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

/**
 * Keyboard-safe text annotation dialog.
 *
 * - The Save/Add button lives in a pinned header row, so the soft keyboard can never cover it.
 * - In landscape / split-screen the dialog splits into two halves: the text editor sits on the
 *   left side and the right side is left free for the keyboard.
 * - `decorFitsSystemWindows = false` + `imePadding()` keeps the whole card above the IME.
 */
@Composable
private fun TeacherTextAnnotationDialog(
    state: TextDialogState,
    onSave: (String) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    var value by remember(state) { mutableStateOf(state.initialText) }
    val canSave = value.isNotBlank()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            val isSplit = maxWidth > maxHeight && maxWidth >= 480.dp
            val cardModifier = if (isSplit) {
                Modifier
                    .align(Alignment.TopStart)
                    .widthIn(max = (maxWidth * 0.5f).coerceAtLeast(260.dp))
            } else {
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                shadowElevation = 12.dp,
                modifier = cardModifier
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Pinned action header: always visible above the keyboard
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.teacher_text_dialog_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.weight(1f),
                            maxLines = 1
                        )
                        if (onDelete != null) {
                            TextButton(onClick = onDelete) {
                                Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                            }
                        }
                        TextButton(onClick = onDismiss) {
                            Text(stringResource(R.string.cancel))
                        }
                        TextButton(enabled = canSave, onClick = { onSave(value.trim().take(300)) }) {
                            Text(
                                stringResource(
                                    if (state.editingId != null) R.string.teacher_text_update else R.string.teacher_text_add
                                ),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    OutlinedTextField(
                        value = value,
                        onValueChange = { value = it.take(300) },
                        placeholder = { Text(stringResource(R.string.teacher_text_hint)) },
                        minLines = 2,
                        maxLines = 5,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("teacher_text_input")
                    )
                }
            }
        }
    }
}
