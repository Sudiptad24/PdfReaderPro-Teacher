package com.rejowan.pdfreaderpro.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Environment
import android.text.Layout
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import com.rejowan.pdfreaderpro.presentation.screens.reader.ai.AiMcqItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Builds clean, professional, paginated PDFs from Study Assistant output (summaries,
 * explanations, MCQ quizzes and saved Study Notes) using the native PdfDocument and
 * StaticLayout, so Bengali and other complex scripts are shaped correctly.
 *
 * The same [StudyMarkdown] parser that drives the on-screen renderer is used here, so bold,
 * italic, lists, quotes, code and tables come out formatted instead of showing raw markdown.
 */
object StudyPdfExporter {

    /** Footer credit used when the user has not set one. */
    const val DEFAULT_CREDIT = "Created with PdfReaderPro Study Assistant"

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 44f
    private const val CONTENT_WIDTH = PAGE_WIDTH - 2 * MARGIN_X
    private const val HERO_HEIGHT = 132f
    private const val FIRST_PAGE_TOP = HERO_HEIGHT + 26f
    private const val NEXT_PAGE_TOP = 64f
    private const val BOTTOM_LIMIT = PAGE_HEIGHT - 62f

    private val Accent = Color.rgb(124, 77, 255)
    private val AccentDeep = Color.rgb(69, 39, 160)
    private val AccentSoft = Color.argb(34, 124, 77, 255)
    private val TextPrimary = Color.rgb(30, 36, 50)
    private val TextSecondary = Color.rgb(98, 108, 125)
    private val RuleGray = Color.rgb(222, 226, 233)
    private val CodeBg = Color.rgb(241, 243, 247)
    private val CorrectGreen = Color.rgb(22, 163, 74)
    private val CorrectSoft = Color.argb(30, 22, 163, 74)

    suspend fun exportStudyOutputToPdf(
        context: Context,
        title: String,
        documentTitle: String,
        pageRangeLabel: String,
        contentType: String,
        contentMarkdown: String,
        questions: List<AiMcqItem> = emptyList(),
        credit: String = DEFAULT_CREDIT
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val composer = Composer()
            val dateLabel = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date())
            val subtitle = listOf(documentTitle, pageRangeLabel)
                .filter { it.isNotBlank() }
                .joinToString("  \u2022  ")

            composer.drawHero(title, subtitle, contentType, dateLabel)

            if (contentMarkdown.isNotBlank()) {
                StudyMarkdown.parseBlocks(contentMarkdown).forEach { composer.block(it) }
            }
            if (questions.isNotEmpty()) composer.quiz(questions)

            val pdf = PdfDocument()
            val total = composer.pages.size
            composer.pages.forEachIndexed { index, pageOps ->
                val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, index + 1).create()
                val page = pdf.startPage(info)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)
                pageOps.forEach { draw -> draw(canvas) }
                drawChrome(canvas, index, total, title, credit.ifBlank { DEFAULT_CREDIT })
                pdf.finishPage(page)
            }

            val outputDir = getStudyExportDir(context)
            val safeBaseName = documentTitle.replace(Regex("[^a-zA-Z0-9.-]"), "_").take(30).ifBlank { "StudyNote" }
            val timeTag = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val pdfFile = File(outputDir, "Study_${safeBaseName}_$timeTag.pdf")
            FileOutputStream(pdfFile).use { out -> pdf.writeTo(out) }
            pdf.close()
            pdfFile
        }
    }

    // ---- Page chrome ----------------------------------------------------------------------

    private fun drawChrome(canvas: Canvas, index: Int, total: Int, title: String, credit: String) {
        if (index > 0) {
            val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = TextSecondary
                textSize = 8.5f
            }
            val shortTitle = TextUtils.ellipsize(
                title, headerPaint, CONTENT_WIDTH - 20f, TextUtils.TruncateAt.END
            ).toString()
            canvas.drawRoundRect(RectF(MARGIN_X, 30f, MARGIN_X + 3.5f, 42f), 2f, 2f, fill(Accent))
            canvas.drawText(shortTitle, MARGIN_X + 10f, 40f, headerPaint)
            canvas.drawLine(MARGIN_X, 50f, PAGE_WIDTH - MARGIN_X, 50f, stroke(RuleGray, 0.8f))
        }

        val footerY = PAGE_HEIGHT - 30f
        canvas.drawLine(MARGIN_X, footerY - 14f, PAGE_WIDTH - MARGIN_X, footerY - 14f, stroke(RuleGray, 0.8f))
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TextSecondary
            textSize = 8.5f
        }
        val pageLabel = "Page ${index + 1} of $total"
        val labelWidth = footerPaint.measureText(pageLabel)
        val creditText = TextUtils.ellipsize(
            credit, footerPaint, CONTENT_WIDTH - labelWidth - 24f, TextUtils.TruncateAt.END
        ).toString()
        canvas.drawText(creditText, MARGIN_X, footerY, footerPaint)
        canvas.drawText(pageLabel, PAGE_WIDTH - MARGIN_X - labelWidth, footerY, footerPaint)
    }

    // ---- Layout engine --------------------------------------------------------------------

    private class PageOps : ArrayList<(Canvas) -> Unit>()

    private class Composer {
        val pages = mutableListOf(PageOps())
        var y = FIRST_PAGE_TOP

        fun op(draw: (Canvas) -> Unit) {
            pages.last().add(draw)
        }

        fun pageBreak() {
            pages.add(PageOps())
            y = NEXT_PAGE_TOP
        }

        fun ensure(height: Float) {
            if (y + height > BOTTOM_LIMIT && y > NEXT_PAGE_TOP + 1f) pageBreak()
        }

        /** Draws a layout at [x], splitting it by lines across pages when it is too tall. */
        fun text(layout: StaticLayout, x: Float, gapAfter: Float) {
            var line = 0
            val total = layout.lineCount
            while (line < total) {
                val top = layout.getLineTop(line)
                val available = BOTTOM_LIMIT - y
                var end = line
                while (end < total && layout.getLineBottom(end) - top <= available) end++
                if (end == line) {
                    if (y > NEXT_PAGE_TOP + 1f) {
                        pageBreak()
                        continue
                    }
                    end = line + 1
                }
                val segmentHeight = (layout.getLineBottom(end - 1) - top).toFloat()
                val drawY = y
                val topPx = top.toFloat()
                op { canvas ->
                    canvas.save()
                    canvas.clipRect(x, drawY, x + layout.width, drawY + segmentHeight)
                    canvas.translate(x, drawY - topPx)
                    layout.draw(canvas)
                    canvas.restore()
                }
                y += segmentHeight
                line = end
                if (line < total) pageBreak()
            }
            y += gapAfter
        }

        fun drawHero(title: String, subtitle: String, typeLabel: String, dateLabel: String) {
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 22f
                typeface = Typeface.DEFAULT_BOLD
            }
            val titleLayout = StaticLayout.Builder
                .obtain(title, 0, title.length, titlePaint, (CONTENT_WIDTH - 8f).toInt())
                .setMaxLines(2)
                .setEllipsize(TextUtils.TruncateAt.END)
                .setLineSpacing(0f, 1.1f)
                .setIncludePad(false)
                .build()
            val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(215, 255, 255, 255)
                textSize = 10f
            }
            val pillPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 8.5f
                typeface = Typeface.DEFAULT_BOLD
                letterSpacing = 0.08f
            }
            val pillText = typeLabel.uppercase(Locale.US)
            val subtitleText = TextUtils.ellipsize(
                subtitle, subtitlePaint, CONTENT_WIDTH - 90f, TextUtils.TruncateAt.END
            ).toString()
            val heroTitleHeight = titleLayout.height.toFloat()

            op { canvas ->
                val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, PAGE_WIDTH.toFloat(), HERO_HEIGHT,
                        Accent, AccentDeep, Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), HERO_HEIGHT, bg)
                val glow = fill(Color.argb(28, 255, 255, 255))
                canvas.drawCircle(PAGE_WIDTH - 40f, 18f, 92f, glow)
                canvas.drawCircle(PAGE_WIDTH - 150f, HERO_HEIGHT + 20f, 70f, glow)

                val pillWidth = pillPaint.measureText(pillText) + 22f
                canvas.drawRoundRect(
                    RectF(MARGIN_X, 26f, MARGIN_X + pillWidth, 44f), 9f, 9f,
                    fill(Color.argb(60, 255, 255, 255))
                )
                canvas.drawText(pillText, MARGIN_X + 11f, 38.2f, pillPaint)

                canvas.save()
                canvas.translate(MARGIN_X, 56f)
                titleLayout.draw(canvas)
                canvas.restore()

                val subtitleY = 56f + heroTitleHeight + 18f
                canvas.drawText(subtitleText, MARGIN_X, subtitleY, subtitlePaint)
                val dateWidth = subtitlePaint.measureText(dateLabel)
                canvas.drawText(dateLabel, PAGE_WIDTH - MARGIN_X - dateWidth, subtitleY, subtitlePaint)
            }
        }

        // ---- Blocks ----

        fun block(block: StudyMarkdown.Block) {
            when (block) {
                is StudyMarkdown.Block.Heading -> heading(block)
                is StudyMarkdown.Block.Paragraph -> {
                    val layout = layout(styled(block.text), bodyPaint(), CONTENT_WIDTH.toInt(), 1.32f)
                    text(layout, MARGIN_X, 8f)
                }
                is StudyMarkdown.Block.Bullet -> bullet(block)
                is StudyMarkdown.Block.Numbered -> numbered(block)
                is StudyMarkdown.Block.Quote -> quote(block)
                is StudyMarkdown.Block.Code -> code(block)
                is StudyMarkdown.Block.Table -> table(block)
                StudyMarkdown.Block.Divider -> {
                    ensure(14f)
                    val lineY = y + 6f
                    op { canvas -> canvas.drawLine(MARGIN_X, lineY, PAGE_WIDTH - MARGIN_X, lineY, stroke(RuleGray, 1f)) }
                    y += 14f
                }
            }
        }

        private fun heading(block: StudyMarkdown.Block.Heading) {
            val (size, color, gapBefore) = when (block.level) {
                1 -> Triple(17f, TextPrimary, 12f)
                2 -> Triple(14f, TextPrimary, 10f)
                else -> Triple(12f, Accent, 8f)
            }
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                textSize = size
                typeface = Typeface.DEFAULT_BOLD
            }
            val layout = layout(styled(block.text), paint, (CONTENT_WIDTH - 12f).toInt(), 1.15f)
            y += gapBefore
            ensure(layout.height + 30f)
            val top = y
            val barHeight = layout.height.toFloat()
            op { canvas -> canvas.drawRoundRect(RectF(MARGIN_X, top, MARGIN_X + 3.5f, top + barHeight), 2f, 2f, fill(Accent)) }
            text(layout, MARGIN_X + 11f, if (block.level == 1) 4f else 5f)
            if (block.level == 1) {
                val ruleY = y
                op { canvas -> canvas.drawLine(MARGIN_X, ruleY, PAGE_WIDTH - MARGIN_X, ruleY, stroke(RuleGray, 1f)) }
                y += 8f
            }
        }

        private fun bullet(block: StudyMarkdown.Block.Bullet) {
            val indent = block.indent.coerceAtMost(3)
            val dotX = MARGIN_X + 7f + indent * 16f
            val textX = dotX + 11f
            val paint = bodyPaint()
            val layout = layout(styled(block.text), paint, (PAGE_WIDTH - MARGIN_X - textX).toInt(), 1.3f)
            ensure(layout.getLineBottom(0).toFloat() + 2f)
            val top = y
            val firstLine = layout.getLineBottom(0).toFloat()
            op { canvas ->
                canvas.drawCircle(dotX, top + firstLine * 0.52f, if (indent == 0) 2.6f else 2.1f, fill(if (indent == 0) Accent else TextSecondary))
            }
            text(layout, textX, 4f)
        }

        private fun numbered(block: StudyMarkdown.Block.Numbered) {
            val textX = MARGIN_X + 34f
            val layout = layout(styled(block.text), bodyPaint(), (PAGE_WIDTH - MARGIN_X - textX).toInt(), 1.3f)
            ensure(layout.getLineBottom(0).toFloat() + 2f)
            val top = y
            val markerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Accent
                textSize = 8.6f
                typeface = Typeface.DEFAULT_BOLD
            }
            val markerWidth = markerPaint.measureText(block.marker)
            op { canvas ->
                canvas.drawRoundRect(RectF(MARGIN_X, top - 0.5f, MARGIN_X + 26f, top + 14f), 6f, 6f, fill(AccentSoft))
                canvas.drawText(block.marker, MARGIN_X + (26f - markerWidth) / 2f, top + 10.6f, markerPaint)
            }
            text(layout, textX, 5f)
        }

        private fun quote(block: StudyMarkdown.Block.Quote) {
            val paint = bodyPaint().apply {
                color = TextSecondary
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            }
            val layout = layout(styled(block.text), paint, (CONTENT_WIDTH - 30f).toInt(), 1.3f)
            val boxHeight = layout.height + 16f
            ensure(boxHeight)
            val top = y
            op { canvas ->
                canvas.drawRoundRect(RectF(MARGIN_X, top, PAGE_WIDTH - MARGIN_X, top + boxHeight), 8f, 8f, fill(AccentSoft))
                canvas.drawRoundRect(RectF(MARGIN_X, top, MARGIN_X + 3.5f, top + boxHeight), 2f, 2f, fill(Accent))
            }
            y += 8f
            text(layout, MARGIN_X + 16f, 8f + 8f)
        }

        private fun code(block: StudyMarkdown.Block.Code) {
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = TextPrimary
                textSize = 9f
                typeface = Typeface.MONOSPACE
            }
            val layout = layout(block.code, paint, (CONTENT_WIDTH - 20f).toInt(), 1.25f)
            val boxHeight = layout.height + 16f
            ensure(minOf(boxHeight, 220f))
            val top = y
            op { canvas ->
                canvas.drawRoundRect(RectF(MARGIN_X, top, PAGE_WIDTH - MARGIN_X, top + boxHeight), 8f, 8f, fill(CodeBg))
            }
            y += 8f
            text(layout, MARGIN_X + 10f, 8f + 8f)
        }

        private fun table(block: StudyMarkdown.Block.Table) {
            val columns = maxOf(block.header.size, block.rows.maxOfOrNull { it.size } ?: 0).coerceAtLeast(1)
            val columnWidth = CONTENT_WIDTH / columns
            val cellWidth = (columnWidth - 12f).toInt().coerceAtLeast(20)

            fun row(cells: List<String>, header: Boolean, zebra: Boolean) {
                val paint = bodyPaint().apply {
                    textSize = 9.6f
                    if (header) {
                        typeface = Typeface.DEFAULT_BOLD
                        color = AccentDeep
                    }
                }
                val layouts = (0 until columns).map { c ->
                    layout(styled(cells.getOrElse(c) { "" }), paint, cellWidth, 1.25f)
                }
                val rowHeight = (layouts.maxOf { it.height }) + 12f
                ensure(rowHeight)
                val top = y
                op { canvas ->
                    val bg = when {
                        header -> AccentSoft
                        zebra -> Color.argb(14, 0, 0, 0)
                        else -> Color.TRANSPARENT
                    }
                    if (bg != Color.TRANSPARENT) {
                        canvas.drawRect(MARGIN_X, top, PAGE_WIDTH - MARGIN_X, top + rowHeight, fill(bg))
                    }
                    val grid = stroke(RuleGray, 0.8f)
                    canvas.drawLine(MARGIN_X, top + rowHeight, PAGE_WIDTH - MARGIN_X, top + rowHeight, grid)
                    if (header) canvas.drawLine(MARGIN_X, top, PAGE_WIDTH - MARGIN_X, top, grid)
                    for (c in 0..columns) {
                        val x = MARGIN_X + c * columnWidth
                        canvas.drawLine(x, top, x, top + rowHeight, grid)
                    }
                    layouts.forEachIndexed { c, l ->
                        canvas.save()
                        canvas.translate(MARGIN_X + c * columnWidth + 6f, top + 6f)
                        l.draw(canvas)
                        canvas.restore()
                    }
                }
                y += rowHeight
            }

            y += 2f
            row(block.header, header = true, zebra = false)
            block.rows.forEachIndexed { index, cells -> row(cells, header = false, zebra = index % 2 == 1) }
            y += 10f
        }

        // ---- Quiz ----

        fun quiz(questions: List<AiMcqItem>) {
            heading(StudyMarkdown.Block.Heading(1, "Questions"))
            val letters = listOf("A", "B", "C", "D", "E", "F")
            questions.forEachIndexed { index, q ->
                val questionPaint = bodyPaint().apply { typeface = Typeface.DEFAULT_BOLD }
                val questionLayout = layout(styled("${index + 1}. ${q.question}"), questionPaint, CONTENT_WIDTH.toInt(), 1.3f)
                val optionLayouts = q.options.mapIndexed { i, option ->
                    val correct = i == q.correctIndex
                    val paint = bodyPaint().apply {
                        textSize = 10f
                        if (correct) {
                            color = CorrectGreen
                            typeface = Typeface.DEFAULT_BOLD
                        }
                    }
                    val label = "${letters.getOrElse(i) { "-" }})  ${StudyMarkdown.stripInline(option)}" + if (correct) "   \u2713" else ""
                    layout(label, paint, (CONTENT_WIDTH - 26f).toInt(), 1.25f)
                }
                val firstOptionHeight = optionLayouts.firstOrNull()?.height?.toFloat() ?: 0f
                ensure(questionLayout.height + 10f + firstOptionHeight + 12f)
                text(questionLayout, MARGIN_X, 5f)

                optionLayouts.forEachIndexed { i, optionLayout ->
                    val boxHeight = optionLayout.height + 8f
                    ensure(boxHeight)
                    val top = y
                    val correct = i == q.correctIndex
                    op { canvas ->
                        canvas.drawRoundRect(
                            RectF(MARGIN_X + 10f, top, PAGE_WIDTH - MARGIN_X, top + boxHeight), 7f, 7f,
                            fill(if (correct) CorrectSoft else Color.argb(10, 0, 0, 0))
                        )
                    }
                    y += 4f
                    text(optionLayout, MARGIN_X + 20f, 4f + 3f)
                }

                if (q.explanation.isNotBlank()) {
                    val explanationPaint = bodyPaint().apply {
                        textSize = 9.4f
                        color = TextSecondary
                    }
                    val explanation = layout(
                        styled("Explanation: ${q.explanation}"), explanationPaint, (CONTENT_WIDTH - 20f).toInt(), 1.25f
                    )
                    ensure(explanation.height + 4f)
                    text(explanation, MARGIN_X + 10f, 6f)
                }
                y += 8f
            }

            // Compact answer key.
            val key = questions.mapIndexed { i, q ->
                "${i + 1}-${letters.getOrElse(q.correctIndex) { "?" }}"
            }.joinToString("   ")
            val keyPaint = bodyPaint().apply { typeface = Typeface.DEFAULT_BOLD }
            val keyLayout = layout("Answer key:  $key", keyPaint, (CONTENT_WIDTH - 20f).toInt(), 1.35f)
            val boxHeight = keyLayout.height + 16f
            ensure(boxHeight)
            val top = y
            op { canvas ->
                canvas.drawRoundRect(RectF(MARGIN_X, top, PAGE_WIDTH - MARGIN_X, top + boxHeight), 8f, 8f, fill(AccentSoft))
            }
            y += 8f
            text(keyLayout, MARGIN_X + 10f, 8f + 8f)
        }
    }

    // ---- Helpers --------------------------------------------------------------------------

    private fun bodyPaint(): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = TextPrimary
        textSize = 10.6f
    }

    private fun fill(color: Int): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }

    private fun stroke(color: Int, width: Float): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = width
    }

    private fun layout(text: CharSequence, paint: TextPaint, width: Int, spacing: Float): StaticLayout =
        StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width.coerceAtLeast(20))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, spacing)
            .setIncludePad(false)
            .build()

    /** Inline markdown (bold, italic, code) as an Android spannable. */
    private fun styled(raw: String): SpannableStringBuilder {
        val inline = StudyMarkdown.parseInline(raw)
        val builder = SpannableStringBuilder(inline.text)
        inline.spans.forEach { span ->
            if (span.start >= span.end || span.end > builder.length) return@forEach
            when (span.style) {
                StudyMarkdown.InlineStyle.BOLD ->
                    builder.setSpan(StyleSpan(Typeface.BOLD), span.start, span.end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                StudyMarkdown.InlineStyle.ITALIC ->
                    builder.setSpan(StyleSpan(Typeface.ITALIC), span.start, span.end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                StudyMarkdown.InlineStyle.CODE -> {
                    builder.setSpan(TypefaceSpan("monospace"), span.start, span.end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                    builder.setSpan(BackgroundColorSpan(CodeBg), span.start, span.end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                    builder.setSpan(ForegroundColorSpan(AccentDeep), span.start, span.end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
        }
        return builder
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
