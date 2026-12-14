package com.rejowan.pdfreaderpro.presentation.screens.reader.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rejowan.pdfreaderpro.R
import com.rejowan.pdfreaderpro.domain.model.Highlight
import com.rejowan.pdfreaderpro.presentation.components.pdf.model.SelectionAnchor
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Animated Stationery White Paper Note Popup with 3D Red Push-Pin and connecting arrow.
 * Opens gracefully beside the highlighted text in Teacher Mode or normal reading mode.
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
    val noteText = highlight.note.orEmpty().trim()
    if (noteText.isEmpty()) return

    // Typewriter animation state: reveals characters smoothly
    var displayedCharCount by remember(highlight.id, noteText) { mutableIntStateOf(0) }

    LaunchedEffect(highlight.id, noteText) {
        displayedCharCount = 0
        val totalChars = noteText.length
        val delayPerChar = when {
            totalChars > 150 -> 6L
            totalChars > 60 -> 12L
            else -> 18L
        }
        for (i in 1..totalChars) {
            displayedCharCount = i
            delay(delayPerChar)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current

        // Calculate positioning from highlight anchor coordinates
        val anchorCenterX = if (anchor != null && viewerWidthDp > 0f) {
            ((anchor.x + anchor.w / 2f) / viewerWidthDp).coerceIn(0f, 1f)
        } else 0.5f
        val anchorCenterY = if (anchor != null && viewerHeightDp > 0f) {
            ((anchor.y + anchor.h / 2f) / viewerHeightDp).coerceIn(0f, 1f)
        } else 0.5f

        // Decide whether note card displays on the left, right, top, or bottom
        val placeOnRight = anchorCenterX <= 0.5f
        val placeBelow = anchorCenterY <= 0.45f

        val anchorXFrac = anchorCenterX
        val anchorYFrac = anchorCenterY
        val anchorScreenX = anchorXFrac * maxWidth.value
        val anchorScreenY = anchorYFrac * maxHeight.value

        val cardWidthDp = 292.dp
        val cardOffsetX = if (placeOnRight) {
            (anchorScreenX + 20f).coerceIn(12f, (maxWidth.value - cardWidthDp.value - 12f).coerceAtLeast(12f))
        } else {
            (anchorScreenX - cardWidthDp.value - 20f).coerceIn(12f, (maxWidth.value - cardWidthDp.value - 12f).coerceAtLeast(12f))
        }

        val cardOffsetY = if (placeBelow) {
            (anchorScreenY - 12f).coerceIn(16f, (maxHeight.value - 320f).coerceAtLeast(16f))
        } else {
            (anchorScreenY - 220f).coerceIn(16f, (maxHeight.value - 320f).coerceAtLeast(16f))
        }

        // Invisible touch interceptor outside the note card
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )

        // Connecting curved dashed arrow from highlighted text to the paper note card
        if (anchor != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val startX = anchorScreenX * density.density
                val startY = anchorScreenY * density.density
                val targetX = if (placeOnRight) {
                    (cardOffsetX + 4f) * density.density
                } else {
                    (cardOffsetX + cardWidthDp.value - 4f) * density.density
                }
                val targetY = (cardOffsetY + 62f) * density.density

                val ctrlX = (startX + targetX) / 2f
                val ctrlY = startY - 24f * density.density

                val arrowPath = Path().apply {
                    moveTo(startX, startY)
                    quadraticTo(ctrlX, ctrlY, targetX, targetY)
                }
                drawPath(
                    path = arrowPath,
                    color = Color(0xFFD32F2F).copy(alpha = 0.85f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = 2.4.dp.toPx(),
                        cap = androidx.compose.ui.graphics.StrokeCap.Round,
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                            floatArrayOf(10f, 8f),
                            0f
                        )
                    )
                )

                // Crisp anchor dot on the highlighted text
                drawCircle(
                    color = Color(0xFFD32F2F),
                    radius = 4.dp.toPx(),
                    center = Offset(startX, startY)
                )
                drawCircle(
                    color = Color.White,
                    radius = 1.8.dp.toPx(),
                    center = Offset(startX, startY)
                )

                // Arrowhead pointing into the paper note card
                val angle = kotlin.math.atan2((targetY - ctrlY).toDouble(), (targetX - ctrlX).toDouble()).toFloat()
                val headLen = 8.dp.toPx()
                val wingAngle = 0.52f
                val headPath = Path().apply {
                    moveTo(targetX, targetY)
                    lineTo(
                        targetX - headLen * kotlin.math.cos((angle - wingAngle).toDouble()).toFloat(),
                        targetY - headLen * kotlin.math.sin((angle - wingAngle).toDouble()).toFloat()
                    )
                    moveTo(targetX, targetY)
                    lineTo(
                        targetX - headLen * kotlin.math.cos((angle + wingAngle).toDouble()).toFloat(),
                        targetY - headLen * kotlin.math.sin((angle + wingAngle).toDouble()).toFloat()
                    )
                }
                drawPath(
                    path = headPath,
                    color = Color(0xFFD32F2F),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = 2.4.dp.toPx(),
                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                )
            }
        }

        // The Floating Note Box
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
            modifier = Modifier.offset {
                IntOffset(
                    (cardOffsetX * density.density).roundToInt(),
                    (cardOffsetY * density.density).roundToInt()
                )
            }
        ) {
            Column(
                modifier = Modifier
                    .width(cardWidthDp)
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 3D Red Push-Pin with Realistic Highlight & Shadow
                RedPushPinHeader(
                    modifier = Modifier.offset(y = 12.dp)
                )

                // White Stationery Note Paper Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFFFFDF8),
                    border = BorderStroke(1.2.dp, Color(0xFFE5E7EB)),
                    shadowElevation = 14.dp,
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 16.dp,
                            shape = RoundedCornerShape(16.dp),
                            ambientColor = Color(0x33000000),
                            spotColor = Color(0x40D32F2F)
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(
                            top = 16.dp,
                            bottom = 12.dp,
                            start = 16.dp,
                            end = 16.dp
                        )
                    ) {
                        // Title Bar with Highlight Quote Badge & Actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(highlight.color))
                                )
                                Text(
                                    text = stringResource(R.string.note_pin_title),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = Color(0xFF78350F)
                                )
                            }

                            // Actions: Speak, Edit, Delete, Close
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (onSpeakNote != null) {
                                    IconButton(
                                        onClick = { onSpeakNote(noteText) },
                                        modifier = Modifier.size(28.dp).testTag("note_popup_speak")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = "Read Aloud",
                                            tint = Color(0xFF0284C7),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { onEditNote(highlight) },
                                    modifier = Modifier.size(28.dp).testTag("note_popup_edit")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = stringResource(R.string.edit_note),
                                        tint = Color(0xFF4B5563),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { onDeleteNote(highlight) },
                                    modifier = Modifier.size(28.dp).testTag("note_popup_delete")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.delete_note),
                                        tint = Color(0xFFEF4444),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.size(28.dp).testTag("note_popup_close")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.close),
                                        tint = Color(0xFF9CA3AF),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        // Preview of the highlighted source text if available
                        val previewText = highlight.preview.trim()
                        if (previewText.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(highlight.color).copy(alpha = 0.15f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "“$previewText”",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = Color(0xFF374151),
                                    maxLines = 2,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Typewriter Note Text Container with subtle ruled notebook paper lines
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 180.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val lineSpacing = 21.sp.toPx()
                                var y = lineSpacing
                                while (y < size.height) {
                                    drawLine(
                                        color = Color(0xFFE5E7EB).copy(alpha = 0.65f),
                                        start = Offset(0f, y),
                                        end = Offset(size.width, y),
                                        strokeWidth = 0.8.dp.toPx()
                                    )
                                    y += lineSpacing
                                }
                            }
                            Text(
                                text = noteText.take(displayedCharCount),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 14.sp,
                                    lineHeight = 21.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color(0xFF1F2937)
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("note_popup_text")
                            )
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
            .size(34.dp)
            .shadow(elevation = 6.dp, shape = CircleShape, spotColor = Color(0x66B71C1C)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(32.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.width / 2.4f

            // Pin Needle Drop Shadow
            drawCircle(
                color = Color.Black.copy(alpha = 0.28f),
                radius = radius * 0.95f,
                center = center.copy(y = center.y + 3f)
            )

            // Red Push-Pin Outer Gradient (Crimson red)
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

            // Glossy Metallic Highlight
            drawCircle(
                color = Color.White.copy(alpha = 0.55f),
                radius = radius * 0.32f,
                center = center.copy(x = center.x - radius * 0.35f, y = center.y - radius * 0.35f)
            )

            // Center Pin Emboss
            drawCircle(
                color = Color(0xFFD32F2F),
                radius = radius * 0.45f,
                center = center
            )
        }
    }
}
