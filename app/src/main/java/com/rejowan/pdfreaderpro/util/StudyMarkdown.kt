package com.rejowan.pdfreaderpro.util

/**
 * Small, dependency-free Markdown parser shared by the on-screen AI renderer and the PDF
 * exporter, so both always show the same formatting.
 *
 * Handles headings, paragraphs, bullet and numbered lists, quotes, fenced code, tables and
 * dividers, plus inline **bold**, *italic* (including bold nested in italic and vice versa),
 * ***bold italic*** and `code`. Markers that have no partner are dropped instead of being shown
 * as stray asterisks.
 */
object StudyMarkdown {

    enum class InlineStyle { BOLD, ITALIC, CODE }

    data class InlineSpan(val start: Int, val end: Int, val style: InlineStyle)

    data class Inline(val text: String, val spans: List<InlineSpan>)

    sealed interface Block {
        data class Heading(val level: Int, val text: String) : Block
        data class Paragraph(val text: String) : Block
        data class Bullet(val indent: Int, val text: String) : Block
        data class Numbered(val marker: String, val text: String) : Block
        data class Quote(val text: String) : Block
        data class Code(val code: String) : Block
        data class Table(val header: List<String>, val rows: List<List<String>>) : Block
        data object Divider : Block
    }

    private val NUMBERED_REGEX = Regex("^([0-9\u09E6-\u09EF]{1,3}[.)])\\s+(.+)$")
    private val BULLET_REGEX = Regex("^(\\s*)[-*\u2022]\\s+(.+)$")
    private val HEADING_REGEX = Regex("^(#{1,6})\\s+(.+)$")
    private val DIVIDER_REGEX = Regex("^([-*_])\\1{2,}\\s*$")

    // ---- Blocks ---------------------------------------------------------------------------

    fun parseBlocks(input: String): List<Block> {
        val lines = input.replace("\r\n", "\n").lines()
        val blocks = mutableListOf<Block>()
        val paragraph = StringBuilder()
        val code = StringBuilder()
        var inCode = false

        fun flushParagraph() {
            if (paragraph.isNotEmpty()) {
                blocks.add(Block.Paragraph(paragraph.toString().trim()))
                paragraph.clear()
            }
        }

        var index = 0
        while (index < lines.size) {
            val raw = lines[index]
            val trimmed = raw.trim()
            index++

            if (trimmed.startsWith("```")) {
                flushParagraph()
                if (inCode) {
                    blocks.add(Block.Code(code.toString().trimEnd()))
                    code.clear()
                    inCode = false
                } else {
                    inCode = true
                }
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

            // Table: a header row followed by a |---|---| separator row.
            if (trimmed.contains('|')) {
                val next = lines.getOrNull(index)?.trim()
                if (next != null && isTableSeparator(next)) {
                    flushParagraph()
                    val header = splitRow(trimmed)
                    val rows = mutableListOf<List<String>>()
                    index++ // skip the separator row
                    while (index < lines.size) {
                        val rowLine = lines[index].trim()
                        if (rowLine.isEmpty() || !rowLine.contains('|')) break
                        rows.add(splitRow(rowLine))
                        index++
                    }
                    blocks.add(Block.Table(header, rows))
                    continue
                }
            }

            if (DIVIDER_REGEX.matches(trimmed)) {
                flushParagraph()
                blocks.add(Block.Divider)
                continue
            }

            val heading = HEADING_REGEX.matchEntire(trimmed)
            if (heading != null) {
                flushParagraph()
                blocks.add(Block.Heading(heading.groupValues[1].length, heading.groupValues[2].trim()))
                continue
            }

            if (trimmed.startsWith(">")) {
                flushParagraph()
                blocks.add(Block.Quote(trimmed.removePrefix(">").trim()))
                continue
            }

            val numbered = NUMBERED_REGEX.matchEntire(trimmed)
            if (numbered != null) {
                flushParagraph()
                blocks.add(Block.Numbered(numbered.groupValues[1], numbered.groupValues[2].trim()))
                continue
            }

            val bullet = BULLET_REGEX.matchEntire(raw)
            if (bullet != null) {
                flushParagraph()
                blocks.add(Block.Bullet(bullet.groupValues[1].length / 2, bullet.groupValues[2].trim()))
                continue
            }

            if (paragraph.isNotEmpty()) paragraph.append(' ')
            paragraph.append(trimmed)
        }

        if (inCode && code.isNotEmpty()) blocks.add(Block.Code(code.toString().trimEnd()))
        flushParagraph()
        return blocks
    }

    private fun isTableSeparator(line: String): Boolean =
        line.contains('-') && line.contains('|') &&
            line.all { it == '|' || it == '-' || it == ':' || it.isWhitespace() }

    private fun splitRow(line: String): List<String> =
        line.trim().removePrefix("|").removeSuffix("|").split("|").map { it.trim() }

    // ---- Inline ---------------------------------------------------------------------------

    fun parseInline(raw: String): Inline {
        val out = StringBuilder()
        val spans = mutableListOf<InlineSpan>()
        parseInto(raw, out, spans)
        return Inline(out.toString(), spans)
    }

    /** Plain text with all inline markers removed (useful for search, TTS and titles). */
    fun stripInline(raw: String): String = parseInline(raw).text

    private fun parseInto(src: String, out: StringBuilder, spans: MutableList<InlineSpan>) {
        var i = 0
        val n = src.length
        while (i < n) {
            when {
                src.startsWith("***", i) -> {
                    val close = src.indexOf("***", i + 3)
                    if (close > i + 3) {
                        val start = out.length
                        parseInto(src.substring(i + 3, close), out, spans)
                        spans.add(InlineSpan(start, out.length, InlineStyle.BOLD))
                        spans.add(InlineSpan(start, out.length, InlineStyle.ITALIC))
                        i = close + 3
                    } else {
                        i += 3
                    }
                }

                src.startsWith("**", i) || src.startsWith("__", i) -> {
                    val marker = src.substring(i, i + 2)
                    val close = src.indexOf(marker, i + 2)
                    if (close > i + 2) {
                        val start = out.length
                        parseInto(src.substring(i + 2, close), out, spans)
                        spans.add(InlineSpan(start, out.length, InlineStyle.BOLD))
                        i = close + 2
                    } else {
                        if (isSpaced(src, i, 2)) out.append(marker)
                        i += 2
                    }
                }

                src[i] == '`' -> {
                    val close = src.indexOf('`', i + 1)
                    if (close > i + 1) {
                        val start = out.length
                        out.append(src, i + 1, close)
                        spans.add(InlineSpan(start, out.length, InlineStyle.CODE))
                        i = close + 1
                    } else {
                        i += 1
                    }
                }

                src[i] == '*' -> {
                    val opensItalic = i + 1 < n && !src[i + 1].isWhitespace()
                    val close = if (opensItalic) findItalicClose(src, i + 1) else -1
                    if (close > i + 1) {
                        val start = out.length
                        parseInto(src.substring(i + 1, close), out, spans)
                        spans.add(InlineSpan(start, out.length, InlineStyle.ITALIC))
                        i = close + 1
                    } else {
                        // Lone '*' between spaces (like "5 * 3") stays; stray markers are dropped.
                        if (isSpaced(src, i, 1)) out.append('*')
                        i += 1
                    }
                }

                else -> {
                    out.append(src[i])
                    i++
                }
            }
        }
    }

    /** Finds the single '*' that closes an italic run, skipping over balanced `**bold**` pairs. */
    private fun findItalicClose(src: String, from: Int): Int {
        var j = from
        while (j < src.length) {
            if (src.startsWith("**", j)) {
                val pairEnd = src.indexOf("**", j + 2)
                j = if (pairEnd >= 0) pairEnd + 2 else j + 2
                continue
            }
            if (src[j] == '*') return j
            j++
        }
        return -1
    }

    private fun isSpaced(src: String, index: Int, length: Int): Boolean {
        val before = index == 0 || src[index - 1].isWhitespace()
        val afterIndex = index + length
        val after = afterIndex >= src.length || src[afterIndex].isWhitespace()
        return before && after
    }
}
