package com.rejowan.pdfreaderpro.presentation.screens.reader.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.HighlightAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rejowan.pdfreaderpro.R
import com.rejowan.pdfreaderpro.presentation.screens.reader.HIGHLIGHT_FILL_ALPHA
import com.rejowan.pdfreaderpro.presentation.screens.reader.HighlightColors
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Drag-box highlight overlay for scanned, image-only, or broken-font PDFs where standard
 * text selection does not work. Maps the drawn box straight to normalized PDF coordinates
 * so it persists as a normal editable Room highlight and exports to JSON / baked PDF.
 */
@Composable
fun AreaHighlightOverlay(
    selectedColor: Int,
    openNoteAfterHighlight: Boolean,
    onSelectColor: (Int) -> Unit,
    onToggleOpenNote: () -> Unit,
    onBoxComplete: (leftFrac: Float, topFrac: Float, rightFrac: Float, bottomFrac: Float) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragEnd by remember { mutableStateOf<Offset?>(null) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val minW = with(density) { 14.dp.toPx() }
        val minH = with(density) { 10.dp.toPx() }
        val previewColor = Color(selectedColor)

        // Full-screen drag canvas
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.08f))
                .pointerInput(widthPx, heightPx, selectedColor, openNoteAfterHighlight) {
                    detectDragGestures(
                        onDragStart = { start ->
                            dragStart = start
                            dragEnd = start
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            dragEnd = Offset(
                                change.position.x.coerceIn(0f, widthPx),
                                change.position.y.coerceIn(0f, heightPx)
                            )
                        },
                        onDragEnd = {
                            val s = dragStart
                            val e = dragEnd
                            dragStart = null
                            dragEnd = null
                            if (s != null && e != null) {
                                val l = min(s.x, e.x)
                                val r = max(s.x, e.x)
                                val t = min(s.y, e.y)
                                val b = max(s.y, e.y)
                                if ((r - l) >= minW && (b - t) >= minH) {
                                    onBoxComplete(
                                        (l / widthPx).coerceIn(0f, 1f),
                                        (t / heightPx).coerceIn(0f, 1f),
                                        (r / widthPx).coerceIn(0f, 1f),
                                        (b / heightPx).coerceIn(0f, 1f)
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            dragStart = null
                            dragEnd = null
                        }
                    )
                }
                .testTag("area_highlight_drag_surface")
        ) {
            val s = dragStart
            val e = dragEnd
            if (s != null && e != null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val left = min(s.x, e.x)
                    val top = min(s.y, e.y)
                    val w = abs(e.x - s.x)
                    val h = abs(e.y - s.y)
                    drawRoundRect(
                        color = previewColor.copy(alpha = HIGHLIGHT_FILL_ALPHA),
                        topLeft = Offset(left, top),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    drawRoundRect(
                        color = previewColor,
                        topLeft = Offset(left, top),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        )
                    )
                }
            }
        }

        // Compact floating control pill at top
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xF0151A26),
            border = BorderStroke(1.dp, previewColor.copy(alpha = 0.5f)),
            shadowElevation = 10.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 10.dp, start = 12.dp, end = 12.dp)
                .testTag("area_highlight_toolbar")
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.HighlightAlt,
                    contentDescription = null,
                    tint = previewColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.area_highlight_hint),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    modifier = Modifier.padding(start = 6.dp, end = 6.dp)
                )

                // 5 Highlight colors matching HighlightColors.ALL
                HighlightColors.ALL.forEach { colorInt ->
                    val isSelected = colorInt == selectedColor
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { onSelectColor(colorInt) }
                            .testTag("area_highlight_color_${colorInt.toUInt().toString(16)}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isSelected) 24.dp else 20.dp)
                                .clip(CircleShape)
                                .background(Color(colorInt))
                                .then(
                                    if (isSelected) {
                                        Modifier.border(2.dp, Color.White, CircleShape)
                                    } else {
                                        Modifier.border(1.dp, Color.Black.copy(alpha = 0.35f), CircleShape)
                                    }
                                )
                        )
                    }
                }

                // Toggle: immediately open note editor after drawing box
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (openNoteAfterHighlight) previewColor.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(
                        1.dp,
                        if (openNoteAfterHighlight) previewColor else Color.White.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onToggleOpenNote)
                        .testTag("area_highlight_note_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EditNote,
                            contentDescription = null,
                            tint = if (openNoteAfterHighlight) Color.White else Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.area_highlight_note_chip),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (openNoteAfterHighlight) Color.White else Color.White.copy(alpha = 0.78f)
                        )
                    }
                }

                IconButton(
                    onClick = onCancel,
                    modifier = Modifier.testTag("area_highlight_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cancel),
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
