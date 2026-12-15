package com.rejowan.pdfreaderpro.util

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfPage
import com.itextpdf.kernel.pdf.PdfReader
import com.itextpdf.kernel.pdf.ReaderProperties
import com.itextpdf.kernel.pdf.canvas.parser.PdfTextExtractor
import com.itextpdf.kernel.pdf.canvas.parser.listener.LocationTextExtractionStrategy
import com.itextpdf.kernel.pdf.canvas.parser.listener.SimpleTextExtractionStrategy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object PdfTextExtractorUtil {

    private fun extractPageSafe(page: PdfPage): String {
        val locationText = runCatching {
            PdfTextExtractor.getTextFromPage(page, LocationTextExtractionStrategy()).trim()
        }.getOrDefault("")
        if (locationText.isNotBlank()) return locationText

        return runCatching {
            PdfTextExtractor.getTextFromPage(page, SimpleTextExtractionStrategy()).trim()
        }.getOrDefault("")
    }

    /**
     * Extracts text from a 0-indexed [pageIndex] of the PDF at [pdfPath].
     */
    suspend fun extractPageText(
        pdfPath: String,
        pageIndex: Int,
        password: String? = null,
        maxChars: Int = 14_000
    ): String = extractRangeText(
        pdfPath = pdfPath,
        startPage0 = pageIndex,
        endPage0 = pageIndex,
        password = password,
        maxChars = maxChars
    )

    /**
     * Extracts readable text across an inclusive 0-indexed page range [startPage0]..[endPage0].
     */
    suspend fun extractRangeText(
        pdfPath: String,
        startPage0: Int,
        endPage0: Int,
        password: String? = null,
        maxChars: Int = 18_000
    ): String = withContext(Dispatchers.IO) {
        if (pdfPath.isBlank() || startPage0 < 0 || endPage0 < startPage0) return@withContext ""
        runCatching {
            val props = ReaderProperties()
            if (!password.isNullOrEmpty()) {
                props.setPassword(password.toByteArray())
            }
            PdfReader(pdfPath, props).use { reader ->
                PdfDocument(reader).use { pdfDoc ->
                    val total = pdfDoc.numberOfPages
                    if (total == 0) return@runCatching ""
                    val start1 = (startPage0 + 1).coerceIn(1, total)
                    val end1 = (endPage0 + 1).coerceIn(start1, total)
                    val includeHeader = end1 > start1

                    val sb = StringBuilder()
                    for (p in start1..end1) {
                        val pageText = extractPageSafe(pdfDoc.getPage(p))
                        if (pageText.isNotEmpty()) {
                            if (includeHeader) {
                                sb.append("--- Page ").append(p).append(" ---\n")
                            }
                            sb.append(pageText).append("\n\n")
                        }
                        if (sb.length >= maxChars) break
                    }
                    sb.toString().take(maxChars).trim()
                }
            }
        }.getOrDefault("")
    }

    /**
     * Extracts text around [centerPageIndex] (up to [maxPages] pages, capped at [maxChars])
     * so AI study features have clean surrounding context without blowing token limits.
     */
    suspend fun extractContextText(
        pdfPath: String,
        centerPageIndex: Int,
        maxPages: Int = 3,
        maxChars: Int = 12_000,
        password: String? = null
    ): String = extractRangeText(
        pdfPath = pdfPath,
        startPage0 = centerPageIndex,
        endPage0 = centerPageIndex + maxPages - 1,
        password = password,
        maxChars = maxChars
    )

    /**
     * Renders up to [maxPages] PDF pages in [startPage0]..[endPage0] to white-backed RGB Bitmaps
     * suitable for AI Vision analysis when pages are scanned or illustrated.
     */
    suspend fun renderPageRangeBitmaps(
        pdfPath: String,
        startPage0: Int,
        endPage0: Int,
        maxPages: Int = 5,
        maxWidthPx: Int = 1280
    ): List<Bitmap> = withContext(Dispatchers.IO) {
        if (pdfPath.isBlank()) return@withContext emptyList()
        val file = File(pdfPath)
        if (!file.exists() || !file.canRead()) return@withContext emptyList()

        val result = mutableListOf<Bitmap>()
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        try {
            pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)
            val total = renderer.pageCount
            if (total <= 0) return@withContext emptyList()

            val safeStart = startPage0.coerceIn(0, total - 1)
            val safeEnd = endPage0.coerceIn(safeStart, total - 1).coerceAtMost(safeStart + maxPages - 1)

            for (pageIdx in safeStart..safeEnd) {
                renderer.openPage(pageIdx).use { page ->
                    val pw = page.width.coerceAtLeast(1)
                    val ph = page.height.coerceAtLeast(1)
                    val targetW = minOf(maxWidthPx, maxOf(pw, 1080))
                    val scale = targetW.toFloat() / pw.toFloat()
                    val outW = (pw * scale).toInt().coerceIn(320, maxWidthPx)
                    val outH = (ph * scale).toInt().coerceIn(320, (maxWidthPx * 2.2f).toInt())

                    val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    result.add(bitmap)
                }
            }
        } catch (_: Throwable) {
            result.forEach { if (!it.isRecycled) it.recycle() }
            result.clear()
        } finally {
            runCatching { renderer?.close() }
            runCatching { pfd?.close() }
        }
        result
    }
}
