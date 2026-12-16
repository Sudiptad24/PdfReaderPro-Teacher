package com.rejowan.pdfreaderpro.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Environment
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.rejowan.pdfreaderpro.presentation.screens.reader.ai.AiMcqItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates formatted, paginated PDF documents from Study Assistant outputs
 * (Summary, Bengali Explanation, and MCQ quizzes) using native Android PdfDocument
 * and StaticLayout. Guarantees 100% accurate native complex-script (Bengali) font shaping.
 */
object StudyPdfExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_LEFT = 42f
    private const val MARGIN_RIGHT = 42f
    private const val MARGIN_TOP = 46f
    private const val MARGIN_BOTTOM = 46f
    private const val CONTENT_WIDTH = (PAGE_WIDTH - MARGIN_LEFT - MARGIN_RIGHT).toInt()
    private const val USABLE_HEIGHT = PAGE_HEIGHT - MARGIN_BOTTOM

    private val AccentColor = Color.rgb(139, 92, 246) // #8B5CF6
    private val AccentTeal = Color.rgb(20, 184, 166)  // #14B8A6
    private val TextColorPrimary = Color.rgb(31, 41, 55)   // #1F2937
    private val TextColorSecondary = Color.rgb(107, 114, 128) // #6B7280
    private val CorrectGreen = Color.rgb(16, 185, 129) // #10B981

    suspend fun exportStudyOutputToPdf(
        context: Context,
        title: String,
        documentTitle: String,
        pageRangeLabel: String,
        contentType: String,
        contentMarkdown: String,
        questions: List<AiMcqItem> = emptyList()
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val pdfDocument = PdfDocument()
            var pageNumber = 1
            var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            var page = pdfDocument.startPage(pageInfo)
            var canvas = page.canvas

            // Paint definitions
            val titlePaint = TextPaint().apply {
                color = TextColorPrimary
                textSize = 17f
                isFakeBoldText = true
                isAntiAlias = true
            }

            val subtitlePaint = TextPaint().apply {
                color = TextColorSecondary
                textSize = 9.5f
                isAntiAlias = true
            }

            val categoryPillPaint = Paint().apply {
                color = AccentColor
                style = Paint.Style.FILL
                isAntiAlias = true
            }

            val categoryTextPaint = TextPaint().apply {
                color = Color.WHITE
                textSize = 8.5f
                isFakeBoldText = true
                isAntiAlias = true
            }

            val dividerPaint = Paint().apply {
                color = Color.rgb(229, 231, 235)
                strokeWidth = 1f
                style = Paint.Style.STROKE
            }

            val accentBarPaint = Paint().apply {
                color = AccentColor
                strokeWidth = 3f
                style = Paint.Style.FILL
            }

            val headingPaint = TextPaint().apply {
                color = AccentColor
                textSize = 13.5f
                isFakeBoldText = true
                isAntiAlias = true
            }

            val bodyPaint = TextPaint().apply {
                color = TextColorPrimary
                textSize = 10.5f
                isAntiAlias = true
            }

            val boldBodyPaint = TextPaint().apply {
                color = TextColorPrimary
                textSize = 10.5f
                isFakeBoldText = true
                isAntiAlias = true
            }

            val bulletPaint = Paint().apply {
                color = AccentColor
                style = Paint.Style.FILL
                isAntiAlias = true
            }

            val footerPaint = TextPaint().apply {
                color = TextColorSecondary
                textSize = 8.5f
                isAntiAlias = true
            }

            fun drawHeader(c: Canvas, isFirstPage: Boolean): Float {
                var y = MARGIN_TOP
                if (isFirstPage) {
                    // Category pill
                    val pillText = contentType.uppercase(Locale.US)
                    val pillWidth = categoryTextPaint.measureText(pillText) + 14f
                    c.drawRoundRect(MARGIN_LEFT, y, MARGIN_LEFT + pillWidth, y + 16f, 8f, 8f, categoryPillPaint)
                    c.drawText(pillText, MARGIN_LEFT + 7f, y + 11.5f, categoryTextPaint)

                    val dateStr = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date())
                    c.drawText(dateStr, PAGE_WIDTH - MARGIN_RIGHT - subtitlePaint.measureText(dateStr), y + 12f, subtitlePaint)
                    y += 26f

                    // Document Title
                    val docTitle = title.ifBlank { documentTitle }
                    val titleLayout = StaticLayout.Builder.obtain(docTitle, 0, docTitle.length, titlePaint, CONTENT_WIDTH)
                        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                        .setLineSpacing(0f, 1.15f)
                        .build()
                    c.save()
                    c.translate(MARGIN_LEFT, y)
                    titleLayout.draw(c)
                    c.restore()
                    y += titleLayout.height + 6f

                    // Subtitle / Scope
                    val scopeText = "Source: $documentTitle • $pageRangeLabel"
                    c.drawText(scopeText, MARGIN_LEFT, y + 10f, subtitlePaint)
                    y += 18f

                    // Divider
                    c.drawLine(MARGIN_LEFT, y, PAGE_WIDTH - MARGIN_RIGHT, y, dividerPaint)
                    y += 14f
                } else {
                    // Slim continuation header on subsequent pages
                    c.drawText("$title — $pageRangeLabel", MARGIN_LEFT, y + 10f, subtitlePaint)
                    c.drawLine(MARGIN_LEFT, y + 16f, PAGE_WIDTH - MARGIN_RIGHT, y + 16f, dividerPaint)
                    y += 26f
                }
                return y
            }

            fun drawFooter(c: Canvas, pNum: Int) {
                val footerY = PAGE_HEIGHT - MARGIN_BOTTOM + 20f
                c.drawLine(MARGIN_LEFT, footerY - 8f, PAGE_WIDTH - MARGIN_RIGHT, footerY - 8f, dividerPaint)
                c.drawText("Generated by PdfReaderPro Study Assistant", MARGIN_LEFT, footerY + 5f, footerPaint)
                val pText = "Page $pNum"
                c.drawText(pText, PAGE_WIDTH - MARGIN_RIGHT - footerPaint.measureText(pText), footerY + 5f, footerPaint)
            }

            var currentY = drawHeader(canvas, true)

            fun checkNewPage(neededHeight: Float) {
                if (currentY + neededHeight > USABLE_HEIGHT) {
                    drawFooter(canvas, pageNumber)
                    pdfDocument.finishPage(page)
                    pageNumber++
                    pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                    page = pdfDocument.startPage(pageInfo)
                    canvas = page.canvas
                    currentY = drawHeader(canvas, false)
                }
            }

            // Draw Markdown text / MCQ Content
            if (questions.isNotEmpty()) {
                questions.forEachIndexed { qIdx, q ->
                    val qNum = "${qIdx + 1}. ${q.question}"
                    val qLayout = StaticLayout.Builder.obtain(qNum, 0, qNum.length, boldBodyPaint, CONTENT_WIDTH)
                        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                        .setLineSpacing(0f, 1.25f)
                        .build()

                    checkNewPage(qLayout.height + 120f)

                    cDrawLayout(canvas, qLayout, MARGIN_LEFT, currentY)
                    currentY += qLayout.height + 8f

                    q.options.forEachIndexed { optIdx, optText ->
                        val optLetter = ('A' + optIdx).toString()
                        val isCorrect = optIdx == q.correctIndex
                        val optStr = "($optLetter) $optText"
                        val optPaint = if (isCorrect) boldBodyPaint else bodyPaint
                        val optLayout = StaticLayout.Builder.obtain(optStr, 0, optStr.length, optPaint, CONTENT_WIDTH - 20)
                            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                            .build()

                        checkNewPage(optLayout.height + 6f)
                        if (isCorrect) {
                            canvas.drawCircle(MARGIN_LEFT + 6f, currentY + 7f, 3f, Paint().apply { color = CorrectGreen; isAntiAlias = true })
                        }
                        cDrawLayout(canvas, optLayout, MARGIN_LEFT + 16f, currentY)
                        currentY += optLayout.height + 5f
                    }

                    if (q.explanation.isNotBlank()) {
                        val expText = "Explanation: ${q.explanation}"
                        val expLayout = StaticLayout.Builder.obtain(expText, 0, expText.length, subtitlePaint, CONTENT_WIDTH - 16)
                            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                            .setLineSpacing(0f, 1.15f)
                            .build()
                        checkNewPage(expLayout.height + 12f)
                        cDrawLayout(canvas, expLayout, MARGIN_LEFT + 16f, currentY + 3f)
                        currentY += expLayout.height + 12f
                    } else {
                        currentY += 8f
                    }
                }
            } else {
                // Parse markdown lines
                val lines = contentMarkdown.lines()
                var lineIdx = 0
                while (lineIdx < lines.size) {
                    val rawLine = lines[lineIdx].trim()
                    lineIdx++

                    if (rawLine.isBlank()) {
                        currentY += 6f
                        continue
                    }

                    val isH1 = rawLine.startsWith("# ")
                    val isH2 = rawLine.startsWith("## ")
                    val isH3 = rawLine.startsWith("### ")
                    val isNumberedSection = rawLine.length >= 2 && rawLine[0].isDigit() && rawLine.contains(".")
                    val isBengaliNumbered = rawLine.startsWith("১.") || rawLine.startsWith("২.") || rawLine.startsWith("৩.") ||
                        rawLine.startsWith("৪.") || rawLine.startsWith("৫.") || rawLine.startsWith("৬.")

                    if (isH1 || isH2 || isH3 || isNumberedSection || isBengaliNumbered) {
                        val headingText = rawLine.removePrefix("### ").removePrefix("## ").removePrefix("# ")
                        val hLayout = StaticLayout.Builder.obtain(headingText, 0, headingText.length, headingPaint, CONTENT_WIDTH - 8)
                            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                            .setLineSpacing(0f, 1.2f)
                            .build()

                        checkNewPage(hLayout.height + 18f)
                        currentY += 6f
                        canvas.drawRect(MARGIN_LEFT, currentY, MARGIN_LEFT + 3f, currentY + hLayout.height, accentBarPaint)
                        cDrawLayout(canvas, hLayout, MARGIN_LEFT + 8f, currentY)
                        currentY += hLayout.height + 8f
                        continue
                    }

                    val isBullet = rawLine.startsWith("- ") || rawLine.startsWith("* ") || rawLine.startsWith("• ")
                    if (isBullet) {
                        val bulletText = rawLine.substring(2).trim()
                        val bLayout = StaticLayout.Builder.obtain(bulletText, 0, bulletText.length, bodyPaint, CONTENT_WIDTH - 16)
                            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                            .setLineSpacing(0f, 1.25f)
                            .build()

                        checkNewPage(bLayout.height + 6f)
                        canvas.drawCircle(MARGIN_LEFT + 5f, currentY + 7f, 2.5f, bulletPaint)
                        cDrawLayout(canvas, bLayout, MARGIN_LEFT + 14f, currentY)
                        currentY += bLayout.height + 5f
                        continue
                    }

                    // Standard paragraph
                    val pLayout = StaticLayout.Builder.obtain(rawLine, 0, rawLine.length, bodyPaint, CONTENT_WIDTH)
                        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                        .setLineSpacing(0f, 1.3f)
                        .build()

                    checkNewPage(pLayout.height + 6f)
                    cDrawLayout(canvas, pLayout, MARGIN_LEFT, currentY)
                    currentY += pLayout.height + 6f
                }
            }

            drawFooter(canvas, pageNumber)
            pdfDocument.finishPage(page)

            // Save to File
            val outputDir = getStudyExportDir(context)
            val safeBaseName = documentTitle.replace(Regex("[^a-zA-Z0-9.-]"), "_").take(30).ifBlank { "StudyNote" }
            val timeTag = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val pdfFile = File(outputDir, "Study_${safeBaseName}_$timeTag.pdf")

            FileOutputStream(pdfFile).use { out ->
                pdfDocument.writeTo(out)
            }
            pdfDocument.close()
            pdfFile
        }
    }

    private fun cDrawLayout(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun getStudyExportDir(context: Context): File {
        val publicDocs = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
        val target = File(publicDocs, "PdfReaderPro/StudyNotes")
        if (!target.exists()) {
            target.mkdirs()
        }
        if (target.canWrite()) {
            return target
        }
        val appDocs = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "StudyNotes")
        if (!appDocs.exists()) appDocs.mkdirs()
        return appDocs
    }
}
