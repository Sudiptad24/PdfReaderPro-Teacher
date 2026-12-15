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

    data class ExtractedRangeResult(
        val text: String,
        val hasSparsePage: Boolean,
        val sparsePagesCount: Int
    )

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
     * Extracts readable text across an inclusive 0-indexed page range [startPage0]..[endPage0],
     * reporting whether any individual page in the range has sparse (< 40 chars) selectable text.
     */
    suspend fun extractRangeTextDetailed(
        pdfPath: String,
        startPage0: Int,
        endPage0: Int,
        password: String? = null,
        maxChars: Int = 18_000
    ): ExtractedRangeResult = withContext(Dispatchers.IO) {
        if (pdfPath.isBlank() || startPage0 < 0 || endPage0 < startPage0) {
            return@withContext ExtractedRangeResult("", hasSparsePage = true, sparsePagesCount = 0)
        }
        runCatching {
            val props = ReaderProperties()
            if (!password.isNullOrEmpty()) {
                props.setPassword(password.toByteArray())
            }
            PdfReader(pdfPath, props).use { reader ->
                PdfDocument(reader).use { pdfDoc ->
                    val total = pdfDoc.numberOfPages
                    if (total == 0) {
                        return@runCatching ExtractedRangeResult("", hasSparsePage = true, sparsePagesCount = 0)
                    }
                    val start1 = (startPage0 + 1).coerceIn(1, total)
                    val end1 = (endPage0 + 1).coerceIn(start1, total)
                    val includeHeader = end1 > start1

                    val sb = StringBuilder()
                    var sparseCount = 0
                    for (p in start1..end1) {
                        val pageText = extractPageSafe(pdfDoc.getPage(p))
                        if (pageText.length < 40) {
                            sparseCount++
                        }
                        if (pageText.isNotEmpty() && sb.length < maxChars) {
                            if (includeHeader) {
                                sb.append("--- Page ").append(p).append(" ---\n")
                            }
                            sb.append(pageText).append("\n\n")
                        }
                    }
                    ExtractedRangeResult(
                        text = sb.toString().take(maxChars).trim(),
                        hasSparsePage = sparseCount > 0,
                        sparsePagesCount = sparseCount
                    )
                }
            }
        }.getOrElse {
            ExtractedRangeResult("", hasSparsePage = true, sparsePagesCount = endPage0 - startPage0 + 1)
        }
    }

    /**
     * Extracts readable text across an inclusive 0-indexed page range [startPage0]..[endPage0].
     */
    suspend fun extractRangeText(
        pdfPath: String,
        startPage0: Int,
        endPage0: Int,
        password: String? = null,
        maxChars: Int = 18_000
    ): String = extractRangeTextDetailed(
        pdfPath = pdfPath,
        startPage0 = startPage0,
        endPage0 = endPage0,
        password = password,
        maxChars = maxChars
    ).text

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
     * mapped by 0-based page index, isolating any single-page render errors so other pages remain intact.
     */
    suspend fun renderPageRangeBitmapsMap(
        pdfPath: String,
        startPage0: Int,
        endPage0: Int,
        maxPages: Int = 10,
        maxWidthPx: Int = 1100
    ): Map<Int, Bitmap> = withContext(Dispatchers.IO) {
        if (pdfPath.isBlank()) return@withContext emptyMap()
        val file = File(pdfPath)
        if (!file.exists() || !file.canRead()) return@withContext emptyMap()

        val result = linkedMapOf<Int, Bitmap>()
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        try {
            pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)
            val total = renderer.pageCount
            if (total <= 0) return@withContext emptyMap()

            val safeStart = minOf(startPage0, endPage0).coerceIn(0, total - 1)
            val safeEnd = maxOf(startPage0, endPage0).coerceIn(safeStart, total - 1)
                .coerceAtMost(safeStart + maxPages - 1)

            for (pageIdx in safeStart..safeEnd) {
                runCatching {
                    renderer.openPage(pageIdx).use { page ->
                        val pw = page.width.coerceAtLeast(1)
                        val ph = page.height.coerceAtLeast(1)
                        val targetW = minOf(maxWidthPx, maxOf(pw, 960))
                        val scale = targetW.toFloat() / pw.toFloat()
                        val outW = (pw * scale).toInt().coerceIn(320, maxWidthPx)
                        val outH = (ph * scale).toInt().coerceIn(320, (maxWidthPx * 2.2f).toInt())

                        val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        result[pageIdx] = bitmap
                    }
                }
            }
        } catch (_: Throwable) {
            // Preserve any pages already rendered cleanly; per-page fallback handles the rest.
        } finally {
            runCatching { renderer?.close() }
            runCatching { pfd?.close() }
        }
        result
    }

    /**
     * Renders up to [maxPages] PDF pages in [startPage0]..[endPage0] to white-backed RGB Bitmaps
     * suitable for AI Vision analysis when pages are scanned or illustrated.
     */
    suspend fun renderPageRangeBitmaps(
        pdfPath: String,
        startPage0: Int,
        endPage0: Int,
        maxPages: Int = 10,
        maxWidthPx: Int = 1100
    ): List<Bitmap> = renderPageRangeBitmapsMap(
        pdfPath = pdfPath,
        startPage0 = startPage0,
        endPage0 = endPage0,
        maxPages = maxPages,
        maxWidthPx = maxWidthPx
    ).values.toList()
}
