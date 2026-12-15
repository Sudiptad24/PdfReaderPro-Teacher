package com.rejowan.pdfreaderpro.util

import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfPage
import com.itextpdf.kernel.pdf.PdfReader
import com.itextpdf.kernel.pdf.ReaderProperties
import com.itextpdf.kernel.pdf.canvas.parser.PdfTextExtractor
import com.itextpdf.kernel.pdf.canvas.parser.listener.LocationTextExtractionStrategy
import com.itextpdf.kernel.pdf.canvas.parser.listener.SimpleTextExtractionStrategy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
    ): String = withContext(Dispatchers.IO) {
        if (pdfPath.isBlank() || pageIndex < 0) return@withContext ""
        runCatching {
            val props = ReaderProperties()
            if (!password.isNullOrEmpty()) {
                props.setPassword(password.toByteArray())
            }
            PdfReader(pdfPath, props).use { reader ->
                PdfDocument(reader).use { pdfDoc ->
                    val targetPage = pageIndex + 1
                    if (targetPage in 1..pdfDoc.numberOfPages) {
                        extractPageSafe(pdfDoc.getPage(targetPage)).take(maxChars).trim()
                    } else {
                        ""
                    }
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
    ): String = withContext(Dispatchers.IO) {
        if (pdfPath.isBlank()) return@withContext ""
        runCatching {
            val props = ReaderProperties()
            if (!password.isNullOrEmpty()) {
                props.setPassword(password.toByteArray())
            }
            PdfReader(pdfPath, props).use { reader ->
                PdfDocument(reader).use { pdfDoc ->
                    val total = pdfDoc.numberOfPages
                    if (total == 0) return@runCatching ""
                    val startPage = (centerPageIndex + 1).coerceIn(1, total)
                    val endPage = (startPage + maxPages - 1).coerceAtMost(total)

                    val sb = StringBuilder()
                    for (p in startPage..endPage) {
                        val pageText = extractPageSafe(pdfDoc.getPage(p))
                        if (pageText.isNotEmpty()) {
                            sb.append("--- Page ").append(p).append(" ---\n")
                            sb.append(pageText).append("\n\n")
                        }
                        if (sb.length >= maxChars) break
                    }
                    sb.toString().take(maxChars).trim()
                }
            }
        }.getOrDefault("")
    }
}
