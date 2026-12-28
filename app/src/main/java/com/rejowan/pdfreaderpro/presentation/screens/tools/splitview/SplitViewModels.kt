package com.rejowan.pdfreaderpro.presentation.screens.tools.splitview

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.io.File
import java.util.concurrent.ConcurrentHashMap

enum class SplitLayoutMode {
    AUTO,
    SIDE_BY_SIDE,
    TOP_BOTTOM
}

data class SplitPaneState(
    val filePath: String? = null,
    val displayName: String = "",
    val pageCount: Int = 0,
    val currentPage: Int = 0,
    val zoom: Float = 1f,
    val error: String? = null
)

/**
 * Thread-safe wrapper around Android's native [PdfRenderer] with a bounded LRU bitmap cache.
 * Renders crisp white-backed pages for dual-PDF split reading without launching two heavy WebViews.
 */
class SplitPdfDocument private constructor(
    val filePath: String,
    private val pfd: ParcelFileDescriptor,
    private val renderer: PdfRenderer
) : Closeable {

    val pageCount: Int = renderer.pageCount
    private val renderMutex = Mutex()
    private val aspectCache = ConcurrentHashMap<Int, Float>()
    @Volatile
    private var isClosed = false

    // Cap cache around ~24 MB per pane so two simultaneous PDFs remain smooth on mid-range devices.
    private val bitmapCache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    suspend fun getPageAspectRatio(pageIndex: Int): Float = withContext(Dispatchers.IO) {
        if (isClosed) return@withContext 0.707f
        aspectCache[pageIndex]?.let { return@withContext it }
        renderMutex.withLock {
            if (isClosed) return@withLock 0.707f
            aspectCache[pageIndex]?.let { return@withLock it }
            if (pageIndex !in 0 until pageCount) return@withLock 0.707f
            try {
                renderer.openPage(pageIndex).use { page ->
                    val ratio = (page.width.toFloat() / page.height.coerceAtLeast(1).toFloat())
                        .coerceIn(0.35f, 3.0f)
                    aspectCache[pageIndex] = ratio
                    ratio
                }
            } catch (_: Throwable) {
                0.707f
            }
        }
    }

    suspend fun renderPage(pageIndex: Int, targetWidthPx: Int): Bitmap? = withContext(Dispatchers.IO) {
        if (isClosed || pageIndex !in 0 until pageCount) return@withContext null
        val safeWidth = targetWidthPx.coerceIn(320, 1800)
        // Quantize width to 64px buckets so tiny layout fluctuations reuse cached bitmaps.
        val bucketWidth = ((safeWidth + 32) / 64) * 64
        val cacheKey = "${pageIndex}_$bucketWidth"
        bitmapCache.get(cacheKey)?.takeIf { !it.isRecycled }?.let { return@withContext it }

        renderMutex.withLock {
            if (isClosed) return@withLock null
            bitmapCache.get(cacheKey)?.takeIf { !it.isRecycled }?.let { return@withLock it }
            try {
                renderer.openPage(pageIndex).use { page ->
                    val ratio = page.height.toFloat() / page.width.coerceAtLeast(1).toFloat()
                    val bmpW = bucketWidth
                    val bmpH = (bucketWidth * ratio).toInt().coerceIn(200, 2600)
                    val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)
                    canvas.drawColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    aspectCache[pageIndex] = (page.width.toFloat() / page.height.coerceAtLeast(1).toFloat())
                        .coerceIn(0.35f, 3.0f)
                    bitmapCache.put(cacheKey, bitmap)
                    bitmap
                }
            } catch (_: Throwable) {
                null
            }
        }
    }

    override fun close() {
        isClosed = true
        try {
            bitmapCache.evictAll()
        } catch (_: Throwable) {}
        synchronized(this) {
            try {
                renderer.close()
            } catch (_: Throwable) {}
            try {
                pfd.close()
            } catch (_: Throwable) {}
        }
    }

    companion object {
        suspend fun open(path: String): Result<SplitPdfDocument> = withContext(Dispatchers.IO) {
            runCatching {
                val file = File(path)
                require(file.exists() && file.canRead()) { "File not found or unreadable" }
                val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                try {
                    val renderer = PdfRenderer(pfd)
                    SplitPdfDocument(path, pfd, renderer)
                } catch (e: Throwable) {
                    pfd.close()
                    throw e
                }
            }
        }
    }
}
