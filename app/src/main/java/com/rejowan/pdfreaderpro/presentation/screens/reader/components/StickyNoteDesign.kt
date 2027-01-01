package com.rejowan.pdfreaderpro.presentation.screens.reader.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rejowan.pdfreaderpro.R
import com.rejowan.pdfreaderpro.domain.model.StickyNote
import com.rejowan.pdfreaderpro.presentation.theme.resolveFontFamilyForText
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import coil.compose.SubcomposeAsyncImage
import com.rejowan.pdfreaderpro.util.TextToSpeechHelper
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.abs

private val PinRedLight = Color(0xFFFF8A80)
private val PinRed = Color(0xFFE53935)
private val PinRedDark = Color(0xFFB71C1C)
private val PinRedRim = Color(0xFF8E0000)

/**
 * Glossy red push-pin. Pops in with a bouncy spring and (optionally) emits a slow, soft pulse
 * ring so tappable notes are easy to spot on a projected screen without being distracting.
 */
@Composable
fun RedPushPin(
    modifier: Modifier = Modifier,
    pinSize: Dp = 34.dp,
    animateIn: Boolean = true,
    pulse: Boolean = false
) {
    val popScale = remember { Animatable(if (animateIn) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (animateIn) {
            popScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }
    val transition = rememberInfiniteTransition(label = "pin_pulse")
    val ring = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pin_ring"
    )

    Canvas(
        modifier = modifier
            .size(pinSize)
            .graphicsLayer {
                scaleX = popScale.value
                scaleY = popScale.value
            }
    ) {
        val w = size.width
        val c = Offset(w / 2f, size.height / 2f)
        val r = w * 0.34f

        if (pulse) {
            val p = ring.value
            drawCircle(
                color = PinRed.copy(alpha = (1f - p) * 0.32f),
                radius = r + w * 0.16f * p,
                center = c
            )
        }

        for (i in 3 downTo 1) {
            drawCircle(
                color = Color.Black.copy(alpha = 0.07f),
                radius = r + w * 0.025f * i,
                center = Offset(c.x + w * 0.04f, c.y + w * 0.07f)
            )
        }

        drawCircle(color = PinRedRim, radius = r, center = c)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(PinRedLight, PinRed, PinRedDark),
                center = Offset(c.x - r * 0.3f, c.y - r * 0.35f),
                radius = r * 1.4f
            ),
            radius = r * 0.92f,
            center = c
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.55f),
            radius = r * 0.22f,
            center = Offset(c.x - r * 0.35f, c.y - r * 0.38f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = r * 0.92f,
            center = c,
            style = Stroke(width = w * 0.035f)
        )
    }
}

/**
 * Clean white ruled paper held by a red pin. Supports two-finger pan & pinch zoom
 * (plus 1-finger header drag) so teachers can reposition it over any part of the screen.
 */
@Composable
fun ModernStickyNotePaperDialog(
    note: StickyNote,
    onEdit: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    if (note.hasImage) {
        FullScreenImageNoteDialog(
            note = note,
            onEdit = onEdit,
            onDismiss = onDismiss
        )
        return
    }

    val context = LocalContext.current
    val density = LocalDensity.current
    val tts = remember(context) { TextToSpeechHelper(context) }
    DisposableEffect(Unit) { onDispose { tts.shutdown() } }

    val fullText = note.text.trim()
    var displayedChars by remember(note.id, note.text) { mutableIntStateOf(0) }

    var panX by remember(note.id) { mutableFloatStateOf(0f) }
    var panY by remember(note.id) { mutableFloatStateOf(0f) }
    var userScale by remember(note.id) { mutableFloatStateOf(1f) }
    val isMoved = abs(panX) > 4f || abs(panY) > 4f || abs(userScale - 1f) > 0.04f

    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enter.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
        )
    }
    LaunchedEffect(note.id, note.text) {
        displayedChars = 0
        delay(240L)
        for (i in 1..fullText.length) {
            displayedChars = i
            delay(12L)
        }
    }

    val lineStepPx = with(density) { 28.sp.toPx() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(Color.Black.copy(alpha = 0.34f * enter.value.coerceIn(0f, 1f)))
                }
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 24.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .graphicsLayer {
                        val t = enter.value
                        val s = (0.86f + 0.14f * t) * userScale
                        scaleX = s
                        scaleY = s
                        translationX = panX
                        translationY = panY
                        alpha = t.coerceIn(0f, 1f)
                        rotationZ = -4f + 3.4f * t
                    }
                    .pointerInput(note.id) {
                        awaitEachGesture {
                            do {
                                val event = awaitPointerEvent()
                                val pressedCount = event.changes.count { it.pressed }
                                if (pressedCount >= 2) {
                                    val pan = event.calculatePan()
                                    val zoom = event.calculateZoom()
                                    panX = (panX + pan.x).coerceIn(-650f, 650f)
                                    panY = (panY + pan.y).coerceIn(-650f, 650f)
                                    userScale = (userScale * zoom).coerceIn(0.75f, 1.65f)
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { displayedChars = fullText.length }
                    )
                    .testTag("sticky_note_paper_card")
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFFFFFCF5),
                    shadowElevation = 18.dp,
                    border = BorderStroke(1.2.dp, Color(0xFFE7DEC8)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(modifier = Modifier.height(26.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(note.id) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        panX = (panX + dragAmount.x).coerceIn(-650f, 650f)
                                        panY = (panY + dragAmount.y).coerceIn(-650f, 650f)
                                    }
                                }
                                .padding(start = 18.dp, end = 8.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFFFEBEE),
                                modifier = Modifier.padding(end = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.StickyNote2,
                                        contentDescription = null,
                                        tint = Color(0xFFC62828),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    val stickyTitle = stringResource(R.string.sticky_note_title)
                                    Text(
                                        text = stickyTitle,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = resolveFontFamilyForText(stickyTitle)
                                        ),
                                        color = Color(0xFFB71C1C)
                                    )
                                }
                            }

                            Text(
                                text = stringResource(R.string.page_current, note.pageNumber + 1),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = Color(0xFF607D8B),
                                modifier = Modifier.weight(1f)
                            )

                            if (isMoved) {
                                IconButton(
                                    onClick = {
                                        panX = 0f
                                        panY = 0f
                                        userScale = 1f
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = stringResource(R.string.reset),
                                        tint = Color(0xFF607D8B),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            IconButton(
                                onClick = { tts.speak(fullText) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = stringResource(R.string.listen_note),
                                    tint = Color(0xFF0284C7),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            if (note.isEditable && onEdit != null) {
                                IconButton(
                                    onClick = onEdit,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("sticky_note_viewer_edit")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = stringResource(R.string.edit_note),
                                        tint = Color(0xFF37474F),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("sticky_note_viewer_close")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cancel),
                                    tint = Color(0xFF37474F),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = Color(0xFFEDE6D6), thickness = 1.dp)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 160.dp, max = 340.dp)
                                .padding(horizontal = 18.dp, vertical = 14.dp)
                                .drawBehind {
                                    var y = lineStepPx
                                    while (y < size.height) {
                                        drawLine(
                                            color = Color(0xFFE3F2FD),
                                            start = Offset(0f, y),
                                            end = Offset(size.width, y),
                                            strokeWidth = 1.dp.toPx()
                                        )
                                        y += lineStepPx
                                    }
                                    drawLine(
                                        color = Color(0xFFEF9A9A).copy(alpha = 0.8f),
                                        start = Offset(6.dp.toPx(), 0f),
                                        end = Offset(6.dp.toPx(), size.height),
                                        strokeWidth = 1.5.dp.toPx()
                                    )
                                }
                        ) {
                            val revealed = fullText.take(displayedChars)
                            val isTyping = displayedChars < fullText.length
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(start = 16.dp)
                            ) {
                                Text(
                                    text = if (isTyping) "$revealed ▍" else revealed,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 17.sp,
                                        lineHeight = 28.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = resolveFontFamilyForText(fullText)
                                    ),
                                    color = Color(0xFF263238),
                                    modifier = Modifier.testTag("sticky_note_typewriter_text")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenWith,
                                contentDescription = null,
                                tint = Color(0xFF9CA3AF),
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.note_two_finger_move_hint),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = Color(0xFF9CA3AF)
                            )
                        }
                    }
                }

                RedPushPin(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .zIndex(2f)
                        .pointerInput(note.id) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                panX = (panX + dragAmount.x).coerceIn(-650f, 650f)
                                panY = (panY + dragAmount.y).coerceIn(-650f, 650f)
                            }
                        },
                    pinSize = 46.dp,
                    animateIn = true
                )
            }
        }
    }
}

/**
 * Premium gallery-style full-screen image viewer for PDF sticky notes with attached images.
 * Fits the image strictly to its natural aspect ratio inside the safe viewport with zero crop,
 * smooth pinch/double-tap zoom, clamped 1-finger pan when zoomed, and tap-to-toggle glass bars.
 */
@Composable
fun FullScreenImageNoteDialog(
    note: StickyNote,
    onEdit: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tts = remember(context) { TextToSpeechHelper(context) }
    DisposableEffect(Unit) { onDispose { tts.shutdown() } }

    var showChrome by remember(note.id) { mutableStateOf(true) }
    var scale by remember(note.id) { mutableFloatStateOf(1f) }
    var offsetX by remember(note.id) { mutableFloatStateOf(0f) }
    var offsetY by remember(note.id) { mutableFloatStateOf(0f) }
    val currentScale by rememberUpdatedState(scale)
    val currentOffsetX by rememberUpdatedState(offsetX)
    val currentOffsetY by rememberUpdatedState(offsetY)

    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enter.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)
        )
    }

    val imageFile = remember(note.imagePath) {
        note.imagePath?.takeIf { it.isNotBlank() }?.let { File(it) }
    }
    val hasCaption = note.text.isNotBlank()
    val isZoomed = scale > 1.03f

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF06090F).copy(alpha = 0.96f * enter.value.coerceIn(0f, 1f)))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .testTag("sticky_note_fullscreen_image_dialog")
        ) {
            // Interactive full-screen image stage — strictly fits original aspect ratio
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(note.id) {
                        detectTapGestures(
                            onTap = { showChrome = !showChrome },
                            onDoubleTap = {
                                if (currentScale > 1.05f) {
                                    scale = 1f
                                    offsetX = 0f
                                    offsetY = 0f
                                } else {
                                    scale = 2.5f
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                            }
                        )
                    }
                    .pointerInput(note.id) {
                        awaitEachGesture {
                            do {
                                val event = awaitPointerEvent()
                                val pressedCount = event.changes.count { it.pressed }
                                if (pressedCount >= 2) {
                                    val zoomDelta = event.calculateZoom()
                                    val panDelta = event.calculatePan()
                                    val nextScale = (currentScale * zoomDelta).coerceIn(1f, 4f)
                                    scale = nextScale
                                    if (nextScale > 1.02f) {
                                        val maxX = (nextScale - 1f) * size.width * 0.5f
                                        val maxY = (nextScale - 1f) * size.height * 0.5f
                                        offsetX = (currentOffsetX + panDelta.x).coerceIn(-maxX, maxX)
                                        offsetY = (currentOffsetY + panDelta.y).coerceIn(-maxY, maxY)
                                    } else {
                                        offsetX = 0f
                                        offsetY = 0f
                                    }
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                } else if (pressedCount == 1 && currentScale > 1.02f) {
                                    val panDelta = event.calculatePan()
                                    val maxX = (currentScale - 1f) * size.width * 0.5f
                                    val maxY = (currentScale - 1f) * size.height * 0.5f
                                    offsetX = (currentOffsetX + panDelta.x).coerceIn(-maxX, maxX)
                                    offsetY = (currentOffsetY + panDelta.y).coerceIn(-maxY, maxY)
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (imageFile != null && imageFile.exists()) {
                    SubcomposeAsyncImage(
                        model = imageFile,
                        contentDescription = note.text.ifBlank { stringResource(R.string.sticky_note_image_badge) },
                        contentScale = ContentScale.Fit,
                        loading = {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(
                                    color = Color(0xFF38BDF8),
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        },
                        error = {
                            MissingImageNotePlaceholder(message = stringResource(R.string.sticky_note_image_load_failed))
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp, vertical = 10.dp)
                            .graphicsLayer {
                                val t = enter.value
                                val animScale = (0.90f + 0.10f * t) * scale
                                scaleX = animScale
                                scaleY = animScale
                                translationX = offsetX
                                translationY = offsetY
                                alpha = t.coerceIn(0f, 1f)
                            }
                            .testTag("sticky_note_fullscreen_image")
                    )
                } else {
                    MissingImageNotePlaceholder(message = stringResource(R.string.sticky_note_image_load_failed))
                }
            }

            // Sleek floating glass top bar
            AnimatedVisibility(
                visible = showChrome,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xCC0F172A),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0x3338BDF8),
                            border = BorderStroke(0.5.dp, Color(0x6638BDF8))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Image,
                                    contentDescription = null,
                                    tint = Color(0xFF7DD3FC),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(R.string.sticky_note_image_badge),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFE0F2FE)
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.page_current, note.pageNumber + 1),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = Color.White.copy(alpha = 0.78f),
                            modifier = Modifier
                                .padding(start = 6.dp)
                                .weight(1f)
                        )

                        if (isZoomed) {
                            IconButton(
                                onClick = {
                                    scale = 1f
                                    offsetX = 0f
                                    offsetY = 0f
                                },
                                modifier = Modifier.testTag("sticky_note_image_reset_zoom")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.reset),
                                    tint = Color(0xFF7DD3FC),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        if (note.isEditable && onEdit != null) {
                            IconButton(
                                onClick = onEdit,
                                modifier = Modifier.testTag("sticky_note_viewer_edit")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.edit_note),
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("sticky_note_viewer_close")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cancel),
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }

            // Sleek bottom caption & zoom hint overlay
            AnimatedVisibility(
                visible = showChrome,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (hasCaption) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xD90F172A),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            shadowElevation = 10.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 620.dp)
                                .heightIn(max = 150.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    Text(
                                        text = note.text.trim(),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 15.sp,
                                            lineHeight = 23.sp,
                                            fontWeight = FontWeight.Medium,
                                            fontFamily = resolveFontFamilyForText(note.text)
                                        ),
                                        color = Color.White.copy(alpha = 0.94f),
                                        modifier = Modifier.testTag("sticky_note_image_caption")
                                    )
                                }
                                IconButton(
                                    onClick = { tts.speak(note.text.trim()) },
                                    modifier = Modifier.testTag("sticky_note_image_tts")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = stringResource(R.string.listen_note),
                                        tint = Color(0xFF7DD3FC),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0x990F172A),
                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.12f))
                    ) {
                        Text(
                            text = stringResource(R.string.sticky_note_image_tap_hint),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = Color.White.copy(alpha = 0.72f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MissingImageNotePlaceholder(message: String) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF111827),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Color(0x26F87171)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.BrokenImage,
                    contentDescription = null,
                    tint = Color(0xFFFCA5A5),
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
        }
    }
}
