package com.rejowan.pdfreaderpro.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Environment
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import com.rejowan.pdfreaderpro.presentation.screens.reader.ai.AiMcqItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates clean, paginated, professional-looking PDF documents from Study Assistant
 * outputs (Summary, Explanation, MCQ quizzes and Custom Prompt answers) using the native
 * Android PdfDocument + StaticLayout pipeline. This keeps complex-script (Bengali)
 * shaping and font rendering 100% accurate.
 */
object StudyPdfExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_LEFT = 46f
    private const val MARGIN_RIGHT = 46f
    private const val MARGIN_TOP = 58f
    private const val MARGIN_BOTTOM = 54f
    private const val CONTENT_WIDTH = (PAGE_WIDTH - MARGIN_LEFT - MARGIN_RIGHT)
    private const val USABLE_BOTTOM = PAGE_HEIGHT - MARGIN_BOTTOM

    // Refined academic palette
    private val Ink = Color.rgb(24, 32, 48)              // #182030
    private val BodyInk = Color.rgb(45, 55, 72)          // #2D3748
    private val Muted = Color.rgb(100, 116, 139)         // #64748B
    private val Accent = Color.rgb(79, 70, 229)          // #4F46E5 indigo
    private val AccentDeep = Color.rgb(55, 48, 163)      // #3730A3
    private val AccentSoft = Color.rgb(238, 242, 255)    // #EEF2FF
    private val Border = Color.rgb(226, 232, 240)        // #E2E8F0
    private val SoftBg = Color.rgb(248, 250, 252)        // #F8FAFC
    private val Success = Color.rgb(5, 150, 105)         // #059669
    private val SuccessSoft = Color.rgb(236, 253, 245)   // #ECFDF5

    private sealed interface Block {
        data class Heading(val level: Int, val text: String) : Block
        data class Paragraph(val text: String) : Block
        data class Bullet(val text: String, val indent: Int) : Block
        data class Numbered(val marker: String, val text: String) : Block
        data class Quote(val text: String) : Block
        data class Code(val text: String) : Block
        data object Divider : Block
    }

    suspend fun exportStudyOutputToPdf(
        context: Context,
        title: String,
        documentTitle: String,
        pageRangeLabel: String,
        contentType: String,
        contentMarkdown: String,
        questions: List<AiMcqItem> = emptyList(),
        credit: String = ""
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val pdfDocument = PdfDocument()
            var pageNumber = 1
            var page = pdfDocument.startPage(
                PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            )
            var canvas: Canvas = page.canvas

            val displayTitle = title.ifBlank { documentTitle.ifBlank { "Study Notes" } }
            val docName = documentTitle.ifBlank { "Study Material" }
            val dateText = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date())

            // Paint kit
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Ink
                textSize = 20f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            val headingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AccentDeep
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = BodyInk
                textSize = 10.5f
            }
            val boldBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Ink
                textSize = 10.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val smallPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Muted
                textSize = 8.5f
            }
            val tinyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Muted
                textSize = 8f
            }
            val pillTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AccentDeep
                textSize = 8f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                letterSpacing = 0.06f
            }
            val codePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Ink
                textSize = 9.2f
                typeface = Typeface.MONOSPACE
            }
            val fillAccent = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Accent; style = Paint.Style.FILL }
            val fillAccentSoft = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AccentSoft; style = Paint.Style.FILL }
            val fillSoft = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SoftBg; style = Paint.Style.FILL }
            val fillSuccessSoft = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SuccessSoft; style = Paint.Style.FILL }
            val fillWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.FILL }
            val fillSuccess = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Success; style = Paint.Style.FILL }
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Border
                strokeWidth = 0.8f
                style = Paint.Style.STROKE
            }
            val accentLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Accent
                strokeWidth = 1.6f
                style = Paint.Style.STROKE
            }
            val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Border
                strokeWidth = 0.7f
                style = Paint.Style.STROKE
            }
            val whiteBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

            fun drawText(c: Canvas, text: String, x: Float, y: Float, paint: TextPaint) {
                c.drawText(text, x, y, paint)
            }

            fun drawLayout(c: Canvas, layout: StaticLayout, x: Float, y: Float) {
                c.save()
                c.translate(x, y)
                layout.draw(c)
                c.restore()
            }

            fun buildLayout(
                text: CharSequence,
                paint: TextPaint,
                width: Float,
                spacingMult: Float = 1.0f,
                spacingAdd: Float = 2.4f,
                align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
            ): StaticLayout = StaticLayout.Builder
                .obtain(text, 0, text.length, paint, width.toInt().coerceAtLeast(1))
                .setAlignment(align)
                .setLineSpacing(spacingAdd, spacingMult)
                .setIncludePad(false)
                .build()

            fun drawHeader(c: Canvas, isFirst: Boolean): Float {
                if (isFirst) {
                    // Top accent band
                    c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 6f, fillAccent)
                    var y = MARGIN_TOP

                    // Type pill
                    val pill = contentType.uppercase(Locale.US)
                    val pillW = pillTextPaint.measureText(pill) + 20f
                    val pillRect = RectF(MARGIN_LEFT, y, MARGIN_LEFT + pillW, y + 18f)
                    c.drawRoundRect(pillRect, 9f, 9f, fillAccentSoft)
                    drawText(c, pill, MARGIN_LEFT + 10f, y + 12.2f, pillTextPaint)

                    // Date right aligned
                    drawText(c, dateText, PAGE_WIDTH - MARGIN_RIGHT - smallPaint.measureText(dateText), y + 12.5f, smallPaint)
                    y += 30f

                    // Title
                    val titleLayout = buildLayout(displayTitle, titlePaint, CONTENT_WIDTH, spacingAdd = 2f)
                    drawLayout(c, titleLayout, MARGIN_LEFT, y)
                    y += titleLayout.height + 8f

                    // Meta line: source + page range
                    val meta = buildString {
                        append("Source: $docName")
                        if (pageRangeLabel.isNotBlank()) append("  •  $pageRangeLabel")
                    }
                    val metaLayout = buildLayout(meta, smallPaint, CONTENT_WIDTH, spacingAdd = 1.5f)
                    drawLayout(c, metaLayout, MARGIN_LEFT, y)
                    y += metaLayout.height + 4f

                    // Optional credit line
                    if (credit.isNotBlank()) {
                        val creditSpannable = SpannableStringBuilder().apply {
                            append("Credit: ")
                            val start = length
                            append(credit.trim())
                            setSpan(StyleSpan(Typeface.BOLD), start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                            setSpan(ForegroundColorSpan(Accent), start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        }
                        val creditLayout = buildLayout(creditSpannable, smallPaint, CONTENT_WIDTH, 1.2f, 1.5f)
                        drawLayout(c, creditLayout, MARGIN_LEFT, y)
                        y += creditLayout.height + 4f
                    }

                    y += 6f
                    c.drawLine(MARGIN_LEFT, y, PAGE_WIDTH - MARGIN_RIGHT, y, linePaint)
                    // Small accent tick under the divider
                    c.drawLine(MARGIN_LEFT, y, MARGIN_LEFT + 46f, y, accentLinePaint)
                    y += 16f
                    return y
                }

                // Continuation header
                drawText(c, displayTitle.take(64), MARGIN_LEFT, MARGIN_TOP - 12f, tinyPaint)
                val rightLabel = pageRangeLabel.take(32)
                drawText(c, rightLabel, PAGE_WIDTH - MARGIN_RIGHT - tinyPaint.measureText(rightLabel), MARGIN_TOP - 12f, tinyPaint)
                c.drawLine(MARGIN_LEFT, MARGIN_TOP - 4f, PAGE_WIDTH - MARGIN_RIGHT, MARGIN_TOP - 4f, linePaint)
                return MARGIN_TOP + 12f
            }

            fun drawFooter(c: Canvas, pNum: Int) {
                val lineY = PAGE_HEIGHT - MARGIN_BOTTOM + 6f
                c.drawLine(MARGIN_LEFT, lineY, PAGE_WIDTH - MARGIN_RIGHT, lineY, linePaint)
                val left = if (credit.isNotBlank()) "Credit: ${credit.trim().take(48)}" else "Generated by PDF Reader Pro · Study Notes"
                drawText(c, left, MARGIN_LEFT, lineY + 15f, tinyPaint)
                val pText = "Page $pNum"
                drawText(c, pText, PAGE_WIDTH - MARGIN_RIGHT - tinyPaint.measureText(pText), lineY + 15f, tinyPaint)
            }

            var currentY = drawHeader(canvas, true)

            fun newPage() {
                drawFooter(canvas, pageNumber)
                pdfDocument.finishPage(page)
                pageNumber++
                page = pdfDocument.startPage(
                    PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                )
                canvas = page.canvas
                currentY = drawHeader(canvas, false)
            }

            fun ensureSpace(height: Float) {
                if (currentY + height > USABLE_BOTTOM) newPage()
            }

            val blocks = if (questions.isEmpty()) parseBlocks(contentMarkdown) else emptyList()

            if (questions.isNotEmpty()) {
                questions.forEachIndexed { qIdx, q ->
                    val qSpannable = SpannableStringBuilder()
                    val qLayout = buildLayout(qSpannable.append(q.question.trim()), boldBodyPaint, CONTENT_WIDTH - 40f, 1.05f, 2.2f)
                    val optionsHeight = q.options.sumOf { opt ->
                        (buildLayout(opt, bodyPaint, CONTENT_WIDTH - 58f, 1.0f, 2f).height + 5f).toDouble()
                    }.toFloat()
                    val expLayout = if (q.explanation.isNotBlank()) {
                        val expSpan = buildLayout(styledText(q.explanation.trim()), smallPaint, CONTENT_WIDTH - 46f, 1.0f, 2f)
                        expSpan
                    } else null
                    val cardHeight = 18f + qLayout.height + 10f + optionsHeight + (if (expLayout != null) expLayout.height + 22f else 6f) + 12f

                    if (currentY + cardHeight > USABLE_BOTTOM && currentY > MARGIN_TOP + 30f) {
                        newPage()
                    }

                    val cardTop = currentY
                    val cardRect = RectF(MARGIN_LEFT, cardTop, PAGE_WIDTH - MARGIN_RIGHT, cardTop + cardHeight)
                    canvas.drawRoundRect(cardRect, 10f, 10f, fillSoft)
                    canvas.drawRoundRect(cardRect, 10f, 10f, cardStroke)
                    // left accent strip
                    val strip = RectF(MARGIN_LEFT, cardTop + 8f, MARGIN_LEFT + 3f, cardTop + cardHeight - 8f)
                    canvas.drawRoundRect(strip, 1.5f, 1.5f, fillAccent)

                    val padLeft = MARGIN_LEFT + 16f
                    var y = cardTop + 12f

                    // Question number badge
                    canvas.drawCircle(padLeft + 9f, y + 9f, 9f, fillAccent)
                    val num = "${qIdx + 1}"
                    drawText(canvas, num, padLeft + 9f - whiteBoldPaint.measureText(num) / 2f, y + 12.3f, whiteBoldPaint)
                    drawLayout(canvas, qLayout, padLeft + 26f, y)
                    y += qLayout.height + 10f

                    q.options.forEachIndexed { optIdx, optText ->
                        val isCorrect = optIdx == q.correctIndex
                        val letter = ('A' + optIdx).toString()
                        val optX = padLeft + 10f
                        if (isCorrect) {
                            val optLayout = buildLayout(optText, bodyPaint, CONTENT_WIDTH - 62f, 1.0f, 2f)
                            val box = RectF(optX - 4f, y - 3f, PAGE_WIDTH - MARGIN_RIGHT - 14f, y + optLayout.height + 4f)
                            canvas.drawRoundRect(box, 6f, 6f, fillSuccessSoft)
                        }
                        val optLayout = buildLayout(optText, if (isCorrect) boldBodyPaint else bodyPaint, CONTENT_WIDTH - 62f, 1.0f, 2f)
                        // Option letter circle
                        canvas.drawCircle(optX + 7f, y + 8f, 7.5f, if (isCorrect) fillSuccess else fillAccentSoft)
                        val letterPaint = if (isCorrect) {
                            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = Color.WHITE
                                textSize = 8.5f
                                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                            }
                        } else {
                            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = AccentDeep
                                textSize = 8.5f
                                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                            }
                        }
                        drawText(canvas, letter, optX + 7f - letterPaint.measureText(letter) / 2f, y + 11f, letterPaint)
                        drawLayout(canvas, optLayout, optX + 20f, y)
                        if (isCorrect) {
                            val tick = "✓"
                            val tickPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = Success
                                textSize = 9f
                                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                            }
                            drawText(canvas, tick, PAGE_WIDTH - MARGIN_RIGHT - 24f, y + 10f, tickPaint)
                        }
                        y += optLayout.height + 5f
                    }

                    if (expLayout != null && q.explanation.isNotBlank()) {
                        y += 2f
                        val expBox = RectF(padLeft, y, PAGE_WIDTH - MARGIN_RIGHT - 14f, y + expLayout.height + 12f)
                        canvas.drawRoundRect(expBox, 6f, 6f, fillSoft)
                        val expLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Accent
                            textSize = 8.5f
                            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        }
                        drawText(canvas, "EXPLANATION", padLeft + 8f, y + 13f, expLabelPaint)
                        drawLayout(canvas, expLayout, padLeft + 8f, y + 17f)
                    }
                    currentY = cardTop + cardHeight + 12f
                }
            } else {
                blocks.forEach { block ->
                    when (block) {
                        is Block.Heading -> {
                            val level = block.level
                            val paint = headingPaint.apply {
                                textSize = when (level) { 1 -> 15.5f; 2 -> 13.2f; else -> 12f }
                            }
                            val headingLayout = buildLayout(styledText(block.text), paint, CONTENT_WIDTH - 14f, 1.05f, 2.4f)
                            ensureSpace(headingLayout.height + 20f)
                            currentY += 8f
                            // soft heading band with accent bar
                            val band = RectF(MARGIN_LEFT, currentY - 3f, PAGE_WIDTH - MARGIN_RIGHT, currentY + headingLayout.height + 5f)
                            canvas.drawRoundRect(band, 6f, 6f, fillAccentSoft)
                            val bar = RectF(MARGIN_LEFT, currentY - 3f, MARGIN_LEFT + 3.5f, currentY + headingLayout.height + 5f)
                            canvas.drawRoundRect(bar, 1.7f, 1.7f, fillAccent)
                            drawLayout(canvas, headingLayout, MARGIN_LEFT + 12f, currentY)
                            currentY += headingLayout.height + 11f
                        }

                        is Block.Paragraph -> {
                            val paraLayout = buildLayout(styledText(block.text), bodyPaint, CONTENT_WIDTH, 1.08f, 3f)
                            ensureSpace(paraLayout.height + 8f)
                            drawLayout(canvas, paraLayout, MARGIN_LEFT, currentY)
                            currentY += paraLayout.height + 8f
                        }

                        is Block.Bullet -> {
                            val indent = (block.indent.coerceAtMost(2) * 14f)
                            val x = MARGIN_LEFT + 10f + indent
                            val bulletLayout = buildLayout(styledText(block.text), bodyPaint, CONTENT_WIDTH - 34f - indent, 1.05f, 2.2f)
                            ensureSpace(bulletLayout.height + 6f)
                            canvas.drawCircle(x, currentY + 7f, 2.6f, fillAccent)
                            drawLayout(canvas, bulletLayout, x + 12f, currentY)
                            currentY += bulletLayout.height + 6f
                        }

                        is Block.Numbered -> {
                            val markerLayout = buildLayout(
                                styledText(block.marker),
                                TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                                    color = AccentDeep
                                    textSize = 10.5f
                                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                                },
                                34f
                            )
                            val markerW = (markerLayout.getLineWidth(0).coerceAtLeast(14f) + 6f)
                            val itemLayout = buildLayout(styledText(block.text), bodyPaint, CONTENT_WIDTH - markerW - 8f, 1.05f, 2.2f)
                            ensureSpace(maxOf(itemLayout.height, markerLayout.height) + 6f)
                            drawLayout(canvas, markerLayout, MARGIN_LEFT + 4f, currentY)
                            drawLayout(canvas, itemLayout, MARGIN_LEFT + 4f + markerW + 2f, currentY)
                            currentY += maxOf(itemLayout.height, markerLayout.height) + 6f
                        }

                        is Block.Quote -> {
                            val quoteLayout = buildLayout(styledText(block.text), bodyPaint.apply { color = Muted }, CONTENT_WIDTH - 26f, 1.05f, 2.2f)
                            ensureSpace(quoteLayout.height + 16f)
                            val box = RectF(MARGIN_LEFT, currentY, PAGE_WIDTH - MARGIN_RIGHT, currentY + quoteLayout.height + 12f)
                            canvas.drawRoundRect(box, 6f, 6f, fillSoft)
                            val bar = RectF(MARGIN_LEFT, currentY, MARGIN_LEFT + 3f, currentY + quoteLayout.height + 12f)
                            canvas.drawRoundRect(bar, 1.5f, 1.5f, fillAccent)
                            drawLayout(canvas, quoteLayout, MARGIN_LEFT + 14f, currentY + 6f)
                            currentY += quoteLayout.height + 18f
                            bodyPaint.color = BodyInk
                        }

                        is Block.Code -> {
                            val codeLayout = buildLayout(block.text, codePaint, CONTENT_WIDTH - 22f, 1.0f, 2f)
                            ensureSpace(codeLayout.height + 16f)
                            val box = RectF(MARGIN_LEFT, currentY, PAGE_WIDTH - MARGIN_RIGHT, currentY + codeLayout.height + 12f)
                            canvas.drawRoundRect(box, 6f, 6f, fillSoft)
                            canvas.drawRoundRect(box, 6f, 6f, cardStroke)
                            drawLayout(canvas, codeLayout, MARGIN_LEFT + 11f, currentY + 6f)
                            currentY += codeLayout.height + 16f
                        }

                        Block.Divider -> {
                            ensureSpace(14f)
                            currentY += 4f
                            canvas.drawLine(MARGIN_LEFT, currentY, PAGE_WIDTH - MARGIN_RIGHT, currentY, linePaint)
                            currentY += 10f
                        }
                    }
                }
            }

            drawFooter(canvas, pageNumber)
            pdfDocument.finishPage(page)

            val outputDir = getStudyExportDir(context)
            val safeBaseName = documentTitle.replace(Regex("[^a-zA-Z0-9.-]"), "_").take(30).ifBlank { "StudyNote" }
            val timeTag = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val pdfFile = File(outputDir, "Study_${safeBaseName}_$timeTag.pdf")
            FileOutputStream(pdfFile).use { out -> pdfDocument.writeTo(out) }
            pdfDocument.close()
            pdfFile
        }
    }

    private fun parseBlocks(markdown: String): List<Block> {
        val lines = markdown.replace("\r\n", "\n").replace("\r", "\n").lines()
        val blocks = mutableListOf<Block>()
        val para = StringBuilder()
        val code = StringBuilder()
        var inCode = false
        val headingRegex = Regex("^(#{1,6})\\s+(.+?)\\s*#*\\s*$")
        val boldHeadingRegex = Regex("^\\*\\*([^*]+)\\*\\*:?$")
        val bulletRegex = Regex("^(\\s*)[-*•‣▪]\\s+(.+)$")
        val numberedRegex = Regex("^(\\s*)([0-9০-৯]{1,3}[.)])\\s+(.+)$")
        val dividerRegex = Regex("^([-*_])\\1{2,}\\s*$")

        fun flushParagraph() {
            if (para.isNotEmpty()) {
                blocks.add(Block.Paragraph(para.toString().trim()))
                para.clear()
            }
        }

        for (raw in lines) {
            val trimmed = raw.trim()
            if (trimmed.startsWith("```")) {
                flushParagraph()
                if (inCode) {
                    blocks.add(Block.Code(code.toString().trimEnd()))
                    code.clear()
                    inCode = false
                } else inCode = true
                continue
            }
            if (inCode) {
                if (code.isNotEmpty()) code.append('\n')
                code.append(raw)
                continue
            }
            if (trimmed.isEmpty()) {
                flushParagraph()
                continue
            }
            if (dividerRegex.matches(trimmed)) {
                flushParagraph()
                blocks.add(Block.Divider)
                continue
            }
            val headingMatch = headingRegex.matchEntire(trimmed)
            if (headingMatch != null) {
                flushParagraph()
                blocks.add(Block.Heading(headingMatch.groupValues[1].length, headingMatch.groupValues[2].trim()))
                continue
            }
            val boldHeading = boldHeadingRegex.matchEntire(trimmed)
            if (boldHeading != null && trimmed.length <= 90) {
                flushParagraph()
                blocks.add(Block.Heading(3, boldHeading.groupValues[1].trim()))
                continue
            }
            if (trimmed.startsWith(">")) {
                flushParagraph()
                blocks.add(Block.Quote(trimmed.removePrefix(">").trim()))
                continue
            }
            val bullet = bulletRegex.matchEntire(raw)
            if (bullet != null) {
                flushParagraph()
                blocks.add(Block.Bullet(bullet.groupValues[2].trim(), bullet.groupValues[1].length / 2))
                continue
            }
            val numbered = numberedRegex.matchEntire(trimmed)
            if (numbered != null) {
                flushParagraph()
                blocks.add(Block.Numbered(numbered.groupValues[2].trim(), numbered.groupValues[3].trim()))
                continue
            }
            if (para.isNotEmpty()) para.append(' ')
            para.append(trimmed)
        }
        if (inCode && code.isNotEmpty()) blocks.add(Block.Code(code.toString().trimEnd()))
        flushParagraph()
        return blocks
    }

    /**
     * Strips inline Markdown markers and applies real text styles (bold, italic,
     * monospace/code, link) so the exported PDF looks clean with no raw `*`.
     */
    private fun styledText(raw: String): CharSequence {
        val out = SpannableStringBuilder()
        appendStyled(out, raw, bold = false, italic = false, code = false)
        return out
    }

    private fun appendStyled(
        out: SpannableStringBuilder,
        text: String,
        bold: Boolean,
        italic: Boolean,
        code: Boolean
    ) {
        fun emit(chunk: CharSequence) {
            if (chunk.isEmpty()) return
            val start = out.length
            out.append(chunk)
            val end = out.length
            if (bold || italic) {
                val style = when {
                    bold && italic -> Typeface.BOLD_ITALIC
                    bold -> Typeface.BOLD
                    else -> Typeface.ITALIC
                }
                out.setSpan(StyleSpan(style), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            if (code) {
                out.setSpan(ForegroundColorSpan(AccentDeep), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                out.setSpan(BackgroundColorSpan(AccentSoft), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }

        var i = 0
        val len = text.length
        while (i < len) {
            val ch = text[i]
            when {
                ch == '\\' && i + 1 < len && text[i + 1] in "*_`[]()#-~" -> {
                    emit(text[i + 1].toString()); i += 2
                }
                text.startsWith("***", i) -> {
                    val close = text.indexOf("***", i + 3)
                    if (close > i + 3) {
                        appendStyled(out, text.substring(i + 3, close), true, true, code); i = close + 3
                    } else i += 3
                }
                text.startsWith("**", i) || text.startsWith("__", i) -> {
                    val marker = text.substring(i, i + 2)
                    val close = text.indexOf(marker, i + 2)
                    if (close > i + 2) {
                        appendStyled(out, text.substring(i + 2, close), true, italic, code); i = close + 2
                    } else i += 2
                }
                text.startsWith("~~", i) -> {
                    val close = text.indexOf("~~", i + 2)
                    if (close > i + 2) {
                        appendStyled(out, text.substring(i + 2, close), bold, italic, code); i = close + 2
                    } else i += 2
                }
                ch == '`' -> {
                    val close = text.indexOf('`', i + 1)
                    if (close > i + 1) {
                        appendStyled(out, text.substring(i + 1, close), bold, italic, true); i = close + 1
                    } else i++
                }
                ch == '[' -> {
                    val linkRegex = Regex("^\\[([^]]+)]\\(([^)]+)\\)")
                    val m = linkRegex.find(text.substring(i))
                    if (m != null) {
                        emit(m.groupValues[1]); i += m.value.length
                    } else { emit(ch.toString()); i++ }
                }
                ch == '*' || ch == '_' -> {
                    val prev = if (i > 0) text[i - 1] else ' '
                    val next = if (i + 1 < len) text[i + 1] else ' '
                    val intraword = ch == '_' && prev.isLetterOrDigit() && next.isLetterOrDigit()
                    if (intraword) { emit(ch.toString()); i++; continue }
                    val canOpen = next != ' ' && next != '\n'
                    val close = if (canOpen) {
                        val found = text.indexOf(ch, i + 1)
                        if (found > i + 1) found else -1
                    } else -1
                    if (close > i + 1) {
                        appendStyled(out, text.substring(i + 1, close), bold, true, code); i = close + 1
                    } else if (ch == '*' && prev == ' ' && next == ' ') {
                        emit("×"); i++
                    } else i++
                }
                else -> { emit(ch.toString()); i++ }
            }
        }
    }

    private fun getStudyExportDir(context: Context): File {
        val publicDocs = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
        val target = File(publicDocs, "PdfReaderPro/StudyNotes")
        if (!target.exists()) target.mkdirs()
        if (target.canWrite()) return target
        val appDocs = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "StudyNotes")
        if (!appDocs.exists()) appDocs.mkdirs()
        return appDocs
    }
}
