package com.rejowan.pdfreaderpro.presentation.screens.reader.book

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.rejowan.pdfreaderpro.R
import com.rejowan.pdfreaderpro.domain.model.Highlight
import com.rejowan.pdfreaderpro.domain.model.StickyNote
import com.rejowan.pdfreaderpro.presentation.components.pdf.model.SelectionAnchor
import com.rejowan.pdfreaderpro.presentation.screens.reader.ReadingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Thread-safe native PdfRenderer holder with LRU bitmap cache and page pre-fetching
 * for silky 60fps realistic 3D book page turns.
 */
private class BookPdfPageEngine(private val file: File, private val password: String?) {
    private val mutex = Mutex()
    private var pfd: ParcelFileDescriptor? = null
    private var renderer: PdfRenderer? = null
    private var isClosed = false
    private val pageCache = object : LruCache<String, Bitmap>(18 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    var pageCount: Int = 0
        private set
    var firstPageAspect: Float = 0.707f
        private set

    suspend fun open(): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (isClosed) return@withLock false
            if (renderer != null) return@withLock true
            if (!file.exists() || !file.canRead()) return@withLock false
            return@withLock runCatching {
                val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                val r = PdfRenderer(descriptor)
                pfd = descriptor
                renderer = r
                pageCount = r.pageCount
                if (pageCount > 0) {
                    r.openPage(0).use { p ->
                        if (p.height > 0) firstPageAspect = (p.width.toFloat() / p.height.toFloat()).coerceIn(0.45f, 1.8f)
                    }
                }
                true
            }.getOrDefault(false)
        }
    }

    suspend fun renderPage(pageIndex: Int, targetWidthPx: Int): Bitmap? = withContext(Dispatchers.IO) {
        if (targetWidthPx <= 0) return@withContext null
        val clampedWidth = targetWidthPx.coerceIn(360, 1650)
        val cacheKey = "${pageIndex}_${clampedWidth}"
        synchronized(pageCache) {
            pageCache.get(cacheKey)?.takeIf { !it.isRecycled }?.let { return@withContext it }
        }
        mutex.withLock {
            if (isClosed) return@withLock null
            val r = renderer ?: return@withLock null
            if (pageIndex < 0 || pageIndex >= r.pageCount) return@withLock null
            synchronized(pageCache) {
                pageCache.get(cacheKey)?.takeIf { !it.isRecycled }?.let { return@withLock it }
            }
            return@withLock runCatching {
                r.openPage(pageIndex).use { page ->
                    val ratio = page.height.toFloat() / page.width.coerceAtLeast(1).toFloat()
                    val w = clampedWidth
                    val h = (w * ratio).roundToInt().coerceIn(240, 2600)
                    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(AndroidColor.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    synchronized(pageCache) { pageCache.put(cacheKey, bitmap) }
                    bitmap
                }
            }.getOrNull()
        }
    }

    fun getAspectFallback(): Float = firstPageAspect

    suspend fun close() = withContext(Dispatchers.IO) {
        mutex.withLock {
            isClosed = true
            runCatching { renderer?.close() }
            runCatching { pfd?.close() }
            renderer = null
            pfd = null
            synchronized(pageCache) { pageCache.evictAll() }
        }
    }
}

/**
 * Luxury 3D Physical Book Reader overlay:
 * - Page 1 is presented as a realistic closed hardcover book resting on a tactile desk
 *   (embossed spine hinge, multi-layer paper block edges, laminate sheen, contact shadow).
 * - Inner pages show dynamic left/right paper thickness stacks reflecting reading progress.
 * - Dragging or tapping flips pages around the left spine hinge with 3D perspective curl,
 *   projected cast shadow, glossy fold sheen, translucent paper underside, and synchronized
 *   paper rustle audio.
 */
@Composable
fun RealisticBookViewer(
    pdfPath: String,
    password: String?,
    currentPage: Int,
    totalPages: Int,
    readingTheme: ReadingTheme,
    isBookmarked: Boolean,
    soundEnabled: Boolean,
    tapToTurnEnabled: Boolean,
    highlights: List<Highlight>,
    stickyNotes: List<StickyNote>,
    onPageChanged: (Int) -> Unit,
    onCenterTap: () -> Unit,
    onHighlightTap: (Highlight, SelectionAnchor) -> Unit,
    onStickyNoteTap: (StickyNote) -> Unit,
    onFallbackToWebView: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val engine = remember(pdfPath, password) { BookPdfPageEngine(File(pdfPath), password) }
    val soundPlayer = remember(context) { PageTurnSoundPlayer(context) }

    var isReady by remember { mutableStateOf(false) }
    var enginePageCount by remember { mutableIntStateOf(totalPages) }
    var renderWidthPx by remember { mutableIntStateOf(1080) }
    val pageBitmaps = remember { mutableStateMapOf<Int, Bitmap>() }
    var showCoverHint by remember { mutableStateOf(currentPage == 0) }

    // 3D Flip Animation state:
    // flipDirection = +1 (turning forward: currentPage flips left to reveal currentPage+1)
    // flipDirection = -1 (turning backward: currentPage-1 flips back in from left to cover currentPage)
    var flipDirection by remember { mutableIntStateOf(0) }
    val flipProgress = remember { Animatable(0f) } // 0f = flat, 1f = fully turned (180 deg)
    var isAnimating by remember { mutableStateOf(false) }
    var dragAccumulator by remember { mutableFloatStateOf(0f) }

    // Smooth pinch-zoom / pan on the active page
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    // Open engine & sound player safely
    LaunchedEffect(engine) {
        val opened = engine.open()
        if (!opened) {
            onFallbackToWebView()
            return@LaunchedEffect
        }
        enginePageCount = engine.pageCount.coerceAtLeast(totalPages)
        isReady = true
    }

    LaunchedEffect(soundEnabled, soundPlayer) {
        if (soundEnabled) soundPlayer.prepare()
    }

    DisposableEffect(engine, soundPlayer) {
        onDispose {
            soundPlayer.release()
            scope.launch { engine.close() }
        }
    }

    // Reset zoom when changing pages
    LaunchedEffect(currentPage) {
        zoomScale = 1f
        panOffset = Offset.Zero
        if (currentPage > 0) showCoverHint = false
    }

    // Pre-fetch current, next, and previous pages for zero-flash turning
    val effectiveTotal = enginePageCount.coerceAtLeast(totalPages).coerceAtLeast(1)
    LaunchedEffect(isReady, currentPage, renderWidthPx) {
        if (!isReady) return@LaunchedEffect
        val targets = listOf(currentPage, currentPage + 1, currentPage - 1, currentPage + 2)
            .filter { it in 0 until effectiveTotal }
            .distinct()
        targets.forEach { idx ->
            if (pageBitmaps[idx] == null) {
                engine.renderPage(idx, renderWidthPx)?.let { bmp ->
                    pageBitmaps[idx] = bmp
                }
            }
        }
        // Keep map trim so memory stays tight
        if (pageBitmaps.size > 8) {
            val keep = ((currentPage - 2)..(currentPage + 3)).toSet()
            pageBitmaps.keys.filter { it !in keep }.forEach { pageBitmaps.remove(it) }
        }
    }

    fun playTurnSound(forward: Boolean, fromCover: Boolean) {
        if (!soundEnabled) return
        if (forward) soundPlayer.playForward(isCoverOpen = fromCover)
        else soundPlayer.playBackward()
    }

    fun commitFlipForward() {
        if (isAnimating || currentPage >= effectiveTotal - 1) return
        val fromCover = currentPage == 0
        isAnimating = true
        flipDirection = 1
        playTurnSound(forward = true, fromCover = fromCover)
        scope.launch {
            flipProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = if (fromCover) 640 else 500,
                    easing = FastOutSlowInEasing
                )
            )
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onPageChanged(currentPage + 1)
            flipProgress.snapTo(0f)
            flipDirection = 0
            isAnimating = false
        }
    }

    fun commitFlipBackward() {
        if (isAnimating || currentPage <= 0) return
        isAnimating = true
        flipDirection = -1
        playTurnSound(forward = false, fromCover = false)
        scope.launch {
            if (flipProgress.value <= 0.01f) flipProgress.snapTo(1f)
            flipProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
            )
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onPageChanged(currentPage - 1)
            flipProgress.snapTo(0f)
            flipDirection = 0
            isAnimating = false
        }
    }

    fun cancelDragFlip() {
        val dir = flipDirection
        if (dir == 0) return
        isAnimating = true
        scope.launch {
            val target = if (dir == 1) 0f else 1f
            flipProgress.animateTo(
                targetValue = target,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium)
            )
            flipProgress.snapTo(0f)
            flipDirection = 0
            isAnimating = false
        }
    }

    // Luxury desk surface palette matched to the active reading theme
    val deskBrush = when (readingTheme) {
        ReadingTheme.LIGHT -> Brush.radialGradient(
            colors = listOf(Color(0xFFF3EEE6), Color(0xFFE3DBCE), Color(0xFFD2C7B7))
        )
        ReadingTheme.SEPIA -> Brush.radialGradient(
            colors = listOf(Color(0xFFE8D8C2), Color(0xFFD4BE9E), Color(0xFFBA9E79))
        )
        ReadingTheme.DARK -> Brush.radialGradient(
            colors = listOf(Color(0xFF23262E), Color(0xFF171920), Color(0xFF0E0F14))
        )
        ReadingTheme.BLACK -> Brush.radialGradient(
            colors = listOf(Color(0xFF14151A), Color(0xFF08090C), Color(0xFF000000))
        )
    }

    val paperTintMatrix = remember(readingTheme) {
        when (readingTheme) {
            ReadingTheme.LIGHT -> null
            ReadingTheme.SEPIA -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        0.96f, 0f, 0f, 0f, 10f,
                        0f, 0.90f, 0f, 0f, 4f,
                        0f, 0f, 0.76f, 0f, -8f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            ReadingTheme.DARK, ReadingTheme.BLACK -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        -0.88f, 0f, 0f, 0f, 232f,
                        0f, -0.88f, 0f, 0f, 232f,
                        0f, 0f, -0.88f, 0f, 232f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
    }

    val paperBaseColor = when (readingTheme) {
        ReadingTheme.LIGHT -> Color(0xFFFFFDF9)
        ReadingTheme.SEPIA -> Color(0xFFF6ECDB)
        ReadingTheme.DARK -> Color(0xFF1F2229)
        ReadingTheme.BLACK -> Color(0xFF121318)
    }

    val spineLeatherStart = when (readingTheme) {
        ReadingTheme.LIGHT -> Color(0xFF3E2C23)
        ReadingTheme.SEPIA -> Color(0xFF4A2E1E)
        ReadingTheme.DARK -> Color(0xFF1A1D24)
        ReadingTheme.BLACK -> Color(0xFF101216)
    }

    val isCoverPage = currentPage == 0 && flipDirection != -1
    val readingFraction = if (effectiveTotal > 1) currentPage.toFloat() / (effectiveTotal - 1).toFloat() else 0f
    val rightStackLayers = ((1f - readingFraction) * 9f).roundToInt().coerceIn(if (currentPage < effectiveTotal - 1) 2 else 0, 10)
    val leftStackLayers = (readingFraction * 8f).roundToInt().coerceIn(if (currentPage > 0) 2 else 0, 9)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(deskBrush)
            .clipToBounds()
            .pointerInput(currentPage, effectiveTotal, isAnimating, tapToTurnEnabled, zoomScale) {
                detectTapGestures(
                    onDoubleTap = { tapOffset ->
                        if (isAnimating) return@detectTapGestures
                        if (zoomScale > 1.05f) {
                            zoomScale = 1f
                            panOffset = Offset.Zero
                        } else {
                            zoomScale = 2.05f
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            panOffset = Offset(
                                (cx - tapOffset.x) * 0.55f,
                                (cy - tapOffset.y) * 0.55f
                            )
                        }
                    },
                    onTap = { tapOffset ->
                        if (isAnimating) return@detectTapGestures
                        if (zoomScale > 1.05f) {
                            onCenterTap()
                            return@detectTapGestures
                        }
                        val fracX = tapOffset.x / size.width.coerceAtLeast(1)
                        val shouldEdgeTurn = tapToTurnEnabled || currentPage == 0
                        when {
                            shouldEdgeTurn && fracX > 0.72f && currentPage < effectiveTotal - 1 -> commitFlipForward()
                            shouldEdgeTurn && fracX < 0.24f && currentPage > 0 -> commitFlipBackward()
                            else -> onCenterTap()
                        }
                    }
                )
            }
            .pointerInput(currentPage, effectiveTotal, isAnimating, zoomScale) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.count { it.pressed }
                        if (pressed >= 2 && !isAnimating) {
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val nextZoom = (zoomScale * zoomChange).coerceIn(1f, 3.6f)
                            zoomScale = nextZoom
                            if (nextZoom > 1.02f) {
                                val maxPanX = size.width * (nextZoom - 1f) * 0.5f
                                val maxPanY = size.height * (nextZoom - 1f) * 0.5f
                                panOffset = Offset(
                                    (panOffset.x + panChange.x).coerceIn(-maxPanX, maxPanX),
                                    (panOffset.y + panChange.y).coerceIn(-maxPanY, maxPanY)
                                )
                            } else {
                                panOffset = Offset.Zero
                            }
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .pointerInput(currentPage, effectiveTotal, isAnimating, zoomScale) {
                if (zoomScale > 1.05f) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = {
                        dragAccumulator = 0f
                        showCoverHint = false
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        if (isAnimating) return@detectHorizontalDragGestures
                        change.consume()
                        dragAccumulator += dragAmount
                        val dragWidth = size.width.toFloat().coerceAtLeast(320f) * 0.85f
                        if (flipDirection == 0) {
                            if (dragAccumulator < -10f && currentPage < effectiveTotal - 1) {
                                flipDirection = 1
                                scope.launch { flipProgress.snapTo(0f) }
                            } else if (dragAccumulator > 10f && currentPage > 0) {
                                flipDirection = -1
                                scope.launch { flipProgress.snapTo(1f) }
                            }
                        }
                        if (flipDirection == 1) {
                            val p = (-dragAccumulator / dragWidth).coerceIn(0f, 0.98f)
                            scope.launch { flipProgress.snapTo(p) }
                        } else if (flipDirection == -1) {
                            val p = (1f - (dragAccumulator / dragWidth)).coerceIn(0.02f, 1f)
                            scope.launch { flipProgress.snapTo(p) }
                        }
                    },
                    onDragEnd = {
                        if (isAnimating || flipDirection == 0) return@detectHorizontalDragGestures
                        val p = flipProgress.value
                        when (flipDirection) {
                            1 -> if (p > 0.22f || dragAccumulator < -140f) commitFlipForward() else cancelDragFlip()
                            -1 -> if (p < 0.78f || dragAccumulator > 140f) commitFlipBackward() else cancelDragFlip()
                        }
                    },
                    onDragCancel = {
                        if (!isAnimating) cancelDragFlip()
                    }
                )
            }
            .testTag("realistic_book_viewer")
    ) {
        val availW = maxWidth
        val availH = maxHeight
        val isWide = availW >= 600.dp
        val horizMargin = if (isWide) 44.dp else 18.dp
        val vertMargin = if (isWide) 28.dp else 22.dp

        val currentBmp = pageBitmaps[currentPage]
        val aspect = when {
            currentBmp != null && currentBmp.height > 0 -> currentBmp.width.toFloat() / currentBmp.height.toFloat()
            else -> engine.getAspectFallback()
        }.coerceIn(0.48f, 1.65f)

        val maxBookW = (availW - horizMargin * 2 - 14.dp).coerceAtLeast(200.dp)
        val maxBookH = (availH - vertMargin * 2 - 14.dp).coerceAtLeast(240.dp)
        val bookW = minOf(maxBookW, maxBookH * aspect)
        val bookH = (bookW / aspect).coerceAtMost(maxBookH)

        LaunchedEffect(bookW, density.density) {
            val px = (bookW.value * density.density * 1.45f).roundToInt().coerceIn(720, 1550)
            if (abs(px - renderWidthPx) > 120) renderWidthPx = px
        }

        // Underlying page revealed beneath the turning leaf
        val underPageIndex = when (flipDirection) {
            1 -> (currentPage + 1).coerceAtMost(effectiveTotal - 1)
            else -> currentPage
        }
        // Turning leaf rendered on top rotating around the left spine hinge
        val turningPageIndex = when (flipDirection) {
            1 -> currentPage
            -1 -> (currentPage - 1).coerceAtLeast(0)
            else -> -1
        }
        val turningProgress = flipProgress.value.coerceIn(0f, 1f)

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                    scaleX = zoomScale
                    scaleY = zoomScale
                    translationX = panOffset.x
                    translationY = panOffset.y
                }
        ) {
            // 1. Multi-layer tabletop contact shadow & physical paper thickness block
            val coverExtraDepth = if (isCoverPage) 6.dp else 0.dp
            Box(
                modifier = Modifier
                    .size(width = bookW + 10.dp + coverExtraDepth, height = bookH + 8.dp + coverExtraDepth)
                    .align(Alignment.Center)
                    .drawBehind {
                        drawBookStageShadowsAndEdges(
                            bookW = bookW.toPx(),
                            bookH = bookH.toPx(),
                            isCover = isCoverPage,
                            leftLayers = if (isCoverPage) 0 else leftStackLayers,
                            rightLayers = rightStackLayers,
                            readingTheme = readingTheme
                        )
                    }
            )

            // 2. Main physical book frame
            Box(
                modifier = Modifier
                    .size(width = bookW, height = bookH)
                    .align(Alignment.Center)
            ) {
                // Static base page (shows underPage when flipping forward, or currentPage normally)
                val baseIsCover = underPageIndex == 0
                PhysicalBookPageSurface(
                    pageIndex = underPageIndex,
                    bitmap = pageBitmaps[underPageIndex],
                    paperBaseColor = paperBaseColor,
                    colorFilter = paperTintMatrix,
                    isCover = baseIsCover,
                    spineColor = spineLeatherStart,
                    isBookmarked = isBookmarked && underPageIndex == currentPage,
                    highlights = highlights.filter { it.pageNumber == underPageIndex },
                    stickyNotes = stickyNotes.filter { it.pageNumber == underPageIndex },
                    onHighlightTap = { hl, relAnchor ->
                        val bookLeft = (availW.value - bookW.value) / 2f
                        val bookTop = (availH.value - bookH.value) / 2f
                        val cx = availW.value / 2f
                        val cy = availH.value / 2f
                        val rawX = bookLeft + relAnchor.x * bookW.value
                        val rawY = bookTop + relAnchor.y * bookH.value
                        val panXDp = panOffset.x / density.density
                        val panYDp = panOffset.y / density.density
                        val mapped = SelectionAnchor(
                            x = cx + (rawX - cx) * zoomScale + panXDp,
                            y = cy + (rawY - cy) * zoomScale + panYDp,
                            w = relAnchor.w * bookW.value * zoomScale,
                            h = relAnchor.h * bookH.value * zoomScale
                        )
                        onHighlightTap(hl, mapped)
                    },
                    onStickyNoteTap = onStickyNoteTap,
                    castShadowStrength = if (flipDirection != 0) (1f - turningProgress) * 0.55f else 0f,
                    modifier = Modifier.fillMaxSize()
                )

                // 3. Turning 3D Leaf rotating realistically around the left book spine hinge
                if (flipDirection != 0 && turningPageIndex >= 0) {
                    val angleDeg = -turningProgress * 180f
                    val isBackSideVisible = turningProgress > 0.5f
                    val turnShadow = sin(turningProgress * Math.PI).toFloat().coerceIn(0f, 1f)
                    val turningIsCover = turningPageIndex == 0

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(8f)
                            .graphicsLayer {
                                transformOrigin = TransformOrigin(0f, 0.5f)
                                cameraDistance = 22f * density.density
                                rotationY = angleDeg
                                // Slight subtle arch scale gives convincing paper curl lift
                                val curlLift = 1f + turnShadow * 0.025f
                                scaleY = curlLift
                                shadowElevation = (turnShadow * 26f)
                            }
                    ) {
                        if (!isBackSideVisible) {
                            PhysicalBookPageSurface(
                                pageIndex = turningPageIndex,
                                bitmap = pageBitmaps[turningPageIndex],
                                paperBaseColor = paperBaseColor,
                                colorFilter = paperTintMatrix,
                                isCover = turningIsCover,
                                spineColor = spineLeatherStart,
                                isBookmarked = isBookmarked && turningPageIndex == currentPage,
                                highlights = highlights.filter { it.pageNumber == turningPageIndex },
                                stickyNotes = stickyNotes.filter { it.pageNumber == turningPageIndex },
                                onHighlightTap = { _, _ -> },
                                onStickyNoteTap = {},
                                castShadowStrength = 0f,
                                modifier = Modifier.fillMaxSize()
                            )
                            // Moving glossy curved-paper sheen & crease shading across turning leaf
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        0f to Color.Black.copy(alpha = 0.08f + turnShadow * 0.16f),
                                        0.38f to Color.White.copy(alpha = turnShadow * 0.22f),
                                        0.72f to Color.Black.copy(alpha = turnShadow * 0.10f),
                                        1f to Color.Black.copy(alpha = 0.14f + turnShadow * 0.28f)
                                    )
                                )
                            }
                        } else {
                            // Back side of paper sheet (warm cream/darkened reverse with subtle ghost print)
                            val backColor = when (readingTheme) {
                                ReadingTheme.LIGHT -> Color(0xFFF4EDE0)
                                ReadingTheme.SEPIA -> Color(0xFFE7DAC2)
                                ReadingTheme.DARK -> Color(0xFF1A1D24)
                                ReadingTheme.BLACK -> Color(0xFF0E1015)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(backColor)
                            ) {
                                pageBitmaps[turningPageIndex]?.let { bmp ->
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = null,
                                        contentScale = ContentScale.FillBounds,
                                        colorFilter = paperTintMatrix,
                                        alpha = if (turningIsCover) 0.04f else 0.10f,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer { scaleX = -1f }
                                    )
                                }
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawRect(
                                        brush = Brush.horizontalGradient(
                                            0f to Color.Black.copy(alpha = 0.22f * turnShadow),
                                            0.5f to Color.Transparent,
                                            1f to Color.Black.copy(alpha = 0.32f * turnShadow)
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Loading indicator while opening native PdfRenderer
        if (!isReady) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFF9575CD))
            }
        }

        // Subtle physical book hint badge on Cover Page (Page 1) inviting users to open the book
        AnimatedVisibility(
            visible = isReady && currentPage == 0 && showCoverHint && flipDirection == 0 && effectiveTotal > 1,
            enter = fadeIn(tween(450)),
            exit = fadeOut(tween(260)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 86.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xFF1F1B18).copy(alpha = 0.84f),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { commitFlipForward() }
                    .testTag("book_cover_open_hint")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        tint = Color(0xFFF6C453),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.book_cover_open_hint),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFFFF8EC)
                    )
                }
            }
        }
    }
}

@Composable
private fun PhysicalBookPageSurface(
    pageIndex: Int,
    bitmap: Bitmap?,
    paperBaseColor: Color,
    colorFilter: ColorFilter?,
    isCover: Boolean,
    spineColor: Color,
    isBookmarked: Boolean,
    highlights: List<Highlight>,
    stickyNotes: List<StickyNote>,
    onHighlightTap: (Highlight, SelectionAnchor) -> Unit,
    onStickyNoteTap: (StickyNote) -> Unit,
    castShadowStrength: Float,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(
        topStart = if (isCover) 5.dp else 2.dp,
        bottomStart = if (isCover) 5.dp else 2.dp,
        topEnd = if (isCover) 10.dp else 6.dp,
        bottomEnd = if (isCover) 10.dp else 6.dp
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(paperBaseColor)
    ) {
        if (bitmap != null && !bitmap.isRecycled) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = stringResource(R.string.page_current, pageIndex + 1),
                contentScale = ContentScale.FillBounds,
                colorFilter = colorFilter,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 2.5.dp,
                    color = Color(0xFF9575CD).copy(alpha = 0.7f)
                )
            }
        }

        // Saved Highlights rendered seamlessly over the book page
        if (highlights.isNotEmpty()) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val pw = maxWidth
                val ph = maxHeight
                Canvas(modifier = Modifier.fillMaxSize()) {
                    highlights.forEach { hl ->
                        val c = Color(hl.color).copy(alpha = 0.36f)
                        hl.quads.forEach { q ->
                            drawRoundRect(
                                color = c,
                                topLeft = Offset(q.x * size.width, q.y * size.height),
                                size = Size(q.w * size.width, q.h * size.height),
                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                                blendMode = BlendMode.Multiply
                            )
                        }
                    }
                }
                // Tappable hit zones for highlights carrying notes
                highlights.filter { !it.note.isNullOrBlank() && it.quads.isNotEmpty() }.forEach { hl ->
                    val minX = hl.quads.minOf { it.x }
                    val minY = hl.quads.minOf { it.y }
                    val maxX = hl.quads.maxOf { it.x + it.w }
                    val maxY = hl.quads.maxOf { it.y + it.h }
                    Box(
                        modifier = Modifier
                            .padding(start = pw * minX, top = ph * minY)
                            .size(
                                width = (pw * (maxX - minX)).coerceAtLeast(28.dp),
                                height = (ph * (maxY - minY)).coerceAtLeast(24.dp)
                            )
                            .clickable {
                                onHighlightTap(
                                    hl,
                                    SelectionAnchor(minX, minY, (maxX - minX).coerceAtLeast(0.05f), (maxY - minY).coerceAtLeast(0.03f))
                                )
                            }
                    )
                }
            }
        }

        // Saved Sticky Notes rendered as premium zoom-locked squircle badges right on the book page
        if (stickyNotes.isNotEmpty()) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val pw = maxWidth
                val ph = maxHeight
                stickyNotes.forEach { note ->
                    val isImage = note.hasImage
                    val badgeSize = (pw * 0.052f).coerceIn(18.dp, 28.dp)
                    Box(
                        modifier = Modifier
                            .padding(
                                start = (pw * note.x - badgeSize / 2).coerceAtLeast(2.dp),
                                top = (ph * note.y - badgeSize / 2).coerceAtLeast(2.dp)
                            )
                            .size(badgeSize)
                            .shadow(4.dp, RoundedCornerShape(8.dp))
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                Brush.linearGradient(
                                    if (isImage) listOf(Color(0xFF38BDF8), Color(0xFF0284C7))
                                    else listOf(Color(0xFFFCD34D), Color(0xFFD97706))
                                )
                            )
                            .clickable { onStickyNoteTap(note) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isImage) Icons.Rounded.Image else Icons.Rounded.Description,
                            contentDescription = stringResource(R.string.note_pin_title),
                            tint = Color.White,
                            modifier = Modifier.size(badgeSize * 0.6f)
                        )
                    }
                }
            }
        }

        // Authentic physical spine crease, cover laminate sheen, and gutter shadows
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (isCover) {
                // Hardcover left leather/cloth spine strip
                val spineW = (size.width * 0.044f).coerceIn(12.dp.toPx(), 24.dp.toPx())
                drawRect(
                    brush = Brush.horizontalGradient(
                        0f to spineColor,
                        0.45f to spineColor.copy(alpha = 0.92f),
                        0.72f to Color.White.copy(alpha = 0.20f),
                        0.84f to Color.Black.copy(alpha = 0.34f),
                        1f to Color.Transparent
                    ),
                    size = Size(spineW * 1.45f, size.height)
                )
                // Embossed vertical hinge groove (signature hardcover detail)
                val hingeX = spineW * 1.05f
                drawLine(
                    color = Color.Black.copy(alpha = 0.42f),
                    start = Offset(hingeX, 0f),
                    end = Offset(hingeX, size.height),
                    strokeWidth = 1.6.dp.toPx()
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.28f),
                    start = Offset(hingeX + 1.8.dp.toPx(), 0f),
                    end = Offset(hingeX + 1.8.dp.toPx(), size.height),
                    strokeWidth = 1.1.dp.toPx()
                )
                // Soft diagonal matte cover laminate sheen
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.14f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.06f)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    )
                )
                // Fine hardcover edge rim highlight
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.22f),
                    style = Stroke(width = 1.dp.toPx()),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
                // Subtle golden corner accent ticks for unmistakable luxury hardcover look
                drawCoverCornerFlourish(size)
            } else {
                // Inner open-book curved spine gutter shading on left edge
                val gutterW = (size.width * 0.095f).coerceIn(22.dp.toPx(), 54.dp.toPx())
                drawRect(
                    brush = Brush.horizontalGradient(
                        0f to Color.Black.copy(alpha = 0.24f),
                        0.32f to Color.Black.copy(alpha = 0.10f),
                        0.68f to Color.White.copy(alpha = 0.04f),
                        1f to Color.Transparent
                    ),
                    size = Size(gutterW, size.height)
                )
                // Delicate right-edge paper rim light
                drawLine(
                    color = Color.White.copy(alpha = 0.45f),
                    start = Offset(size.width - 1f, 0f),
                    end = Offset(size.width - 1f, size.height),
                    strokeWidth = 1.5f
                )
            }

            // Dynamic shadow cast by the turning leaf onto the page underneath
            if (castShadowStrength > 0.01f) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        0f to Color.Black.copy(alpha = castShadowStrength * 0.7f),
                        0.35f to Color.Black.copy(alpha = castShadowStrength * 0.28f),
                        0.75f to Color.Transparent
                    )
                )
            }
        }

        // Elegant silk ribbon bookmark peeking at the top-right when bookmarked
        if (isBookmarked) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 16.dp)
                    .shadow(4.dp, RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
                    .clip(RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
                    .background(Color(0xFFC62828))
                    .padding(horizontal = 6.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bookmark,
                    contentDescription = null,
                    tint = Color(0xFFFFE082),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private fun DrawScope.drawCoverCornerFlourish(size: Size) {
    val inset = 9.dp.toPx()
    val len = 14.dp.toPx()
    val gold = Color(0xFFD4AF37).copy(alpha = 0.42f)
    val stroke = 1.2.dp.toPx()

    // Top-right gold foil corner bracket
    drawLine(gold, Offset(size.width - inset - len, inset), Offset(size.width - inset, inset), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(gold, Offset(size.width - inset, inset), Offset(size.width - inset, inset + len), strokeWidth = stroke, cap = StrokeCap.Round)

    // Bottom-right gold foil corner bracket
    drawLine(gold, Offset(size.width - inset - len, size.height - inset), Offset(size.width - inset, size.height - inset), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(gold, Offset(size.width - inset, size.height - inset - len), Offset(size.width - inset, size.height - inset), strokeWidth = stroke, cap = StrokeCap.Round)
}

/**
 * Draws the realistic tabletop drop shadow and stacked paper edge thickness along the
 * right, bottom, and (for inner pages) left edges of the physical book.
 */
private fun DrawScope.drawBookStageShadowsAndEdges(
    bookW: Float,
    bookH: Float,
    isCover: Boolean,
    leftLayers: Int,
    rightLayers: Int,
    readingTheme: ReadingTheme
) {
    val startX = (size.width - bookW) / 2f
    val startY = (size.height - bookH) / 2f
    val stackThickness = if (isCover) 11.dp.toPx() else (rightLayers * 1.15f).dp.toPx()
    val leftThickness = if (isCover) 0f else (leftLayers * 1.0f).dp.toPx()

    // Soft multi-pass tabletop shadow underneath the book
    val shadowAlpha = when (readingTheme) {
        ReadingTheme.LIGHT, ReadingTheme.SEPIA -> 0.28f
        ReadingTheme.DARK, ReadingTheme.BLACK -> 0.62f
    }
    drawRoundRect(
        color = Color.Black.copy(alpha = shadowAlpha * 0.45f),
        topLeft = Offset(startX - leftThickness - 3.dp.toPx(), startY + 12.dp.toPx()),
        size = Size(bookW + leftThickness + stackThickness + 12.dp.toPx(), bookH + 10.dp.toPx()),
        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
    )
    drawRoundRect(
        color = Color.Black.copy(alpha = shadowAlpha * 0.72f),
        topLeft = Offset(startX - leftThickness + 2.dp.toPx(), startY + 6.dp.toPx()),
        size = Size(bookW + leftThickness + stackThickness + 4.dp.toPx(), bookH + 6.dp.toPx()),
        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
    )

    val paperEdgeLight = when (readingTheme) {
        ReadingTheme.LIGHT -> Color(0xFFF6F1E7)
        ReadingTheme.SEPIA -> Color(0xFFE7D8BF)
        ReadingTheme.DARK -> Color(0xFF343843)
        ReadingTheme.BLACK -> Color(0xFF23262E)
    }
    val paperEdgeLine = when (readingTheme) {
        ReadingTheme.LIGHT -> Color(0xFFCBBFA9)
        ReadingTheme.SEPIA -> Color(0xFFB59F7E)
        ReadingTheme.DARK -> Color(0xFF1F222B)
        ReadingTheme.BLACK -> Color(0xFF14161B)
    }

    // Left paper stack (grows as user reads deeper into the book)
    if (leftLayers > 0 && leftThickness > 0.5f) {
        drawRoundRect(
            color = paperEdgeLight,
            topLeft = Offset(startX - leftThickness, startY + 2.dp.toPx()),
            size = Size(leftThickness + 4.dp.toPx(), bookH - 1.dp.toPx()),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        for (i in 1..leftLayers) {
            val x = startX - (i.toFloat() / leftLayers) * leftThickness
            drawLine(
                color = paperEdgeLine.copy(alpha = 0.7f),
                start = Offset(x, startY + 3.dp.toPx()),
                end = Offset(x, startY + bookH - 2.dp.toPx()),
                strokeWidth = 0.8f
            )
        }
    }

    // Right stacked paper page block
    val layers = if (isCover) 10 else rightLayers
    if (layers > 0 && stackThickness > 0.5f) {
        val rightBaseX = startX + bookW - 2.dp.toPx()
        // Backing hardcover bottom board overhang for page 1
        if (isCover) {
            drawRoundRect(
                color = Color(0xFF2E211B),
                topLeft = Offset(startX + 1.dp.toPx(), startY + 3.dp.toPx()),
                size = Size(bookW + stackThickness + 3.dp.toPx(), bookH + 7.dp.toPx()),
                cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx())
            )
        }
        drawRoundRect(
            color = paperEdgeLight,
            topLeft = Offset(rightBaseX, startY + 2.dp.toPx()),
            size = Size(stackThickness + 2.dp.toPx(), bookH - if (isCover) 1.dp.toPx() else 0.dp.toPx()),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )
        for (i in 1..layers) {
            val x = rightBaseX + (i.toFloat() / layers) * stackThickness
            drawLine(
                color = paperEdgeLine.copy(alpha = if (i % 2 == 0) 0.85f else 0.45f),
                start = Offset(x, startY + 3.dp.toPx()),
                end = Offset(x, startY + bookH - 2.dp.toPx()),
                strokeWidth = 0.9f
            )
        }
        // Bottom cream paper thickness visible under the cover page
        if (isCover) {
            val bottomH = 5.5.dp.toPx()
            drawRoundRect(
                color = paperEdgeLight,
                topLeft = Offset(startX + 4.dp.toPx(), startY + bookH - 1.dp.toPx()),
                size = Size(bookW + stackThickness - 4.dp.toPx(), bottomH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            for (i in 1..4) {
                val y = startY + bookH + (i.toFloat() / 4f) * (bottomH - 1.dp.toPx())
                drawLine(
                    color = paperEdgeLine.copy(alpha = 0.72f),
                    start = Offset(startX + 5.dp.toPx(), y),
                    end = Offset(startX + bookW + stackThickness - 2.dp.toPx(), y),
                    strokeWidth = 0.8f
                )
            }
        }
    }
}
