package com.rejowan.pdfreaderpro.presentation.screens.reader.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class BulletItem(val indent: Int, val text: String) : MdBlock
    data class NumberedItem(val marker: String, val text: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class CodeBlock(val code: String) : MdBlock
    data object Divider : MdBlock
}

private val NUMBERED_ITEM_REGEX = Regex("^(\\s*)([0-9০-৯]{1,3}[.)])\\s+(.+)$")
private val BULLET_ITEM_REGEX = Regex("^(\\s*)[-*•‣▪]\\s+(.+)$")
private val HEADING_REGEX = Regex("^(#{1,6})\\s+(.+?)\\s*#*\\s*$")
private val BOLD_HEADING_REGEX = Regex("^\\*\\*([^*]+?)\\*\\*:?$")
private val DIVIDER_REGEX = Regex("^([-*_])\\1{2,}\\s*$")
private val LINK_REGEX = Regex("^\\[([^]]+)]\\(([^)]+)\\)")

@Composable
fun AiFormattedMarkdown(
    markdown: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    isLargeDisplay: Boolean = false
) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }
    val bodySize = if (isLargeDisplay) 16.sp else 15.sp
    val bodyLineHeight = if (isLargeDisplay) 26.sp else 23.sp

    val codeBg = MaterialTheme.colorScheme.surfaceContainerHighest
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    SelectionContainer(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            blocks.forEach { block ->
                when (block) {
                    is MdBlock.Heading -> {
                        val size = when (block.level) {
                            1 -> if (isLargeDisplay) 22.sp else 20.sp
                            2 -> if (isLargeDisplay) 19.sp else 17.5.sp
                            else -> if (isLargeDisplay) 17.sp else 16.sp
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(if (block.level <= 2) 20.dp else 16.dp)
                                    .background(accentColor, RoundedCornerShape(2.dp))
                            )
                            Text(
                                text = parseInlineMarkdown(block.text, accentColor, codeBg),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = size,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = size * 1.3f
                                ),
                                color = onSurface
                            )
                        }
                    }

                    is MdBlock.Paragraph -> {
                        Text(
                            text = parseInlineMarkdown(block.text, accentColor, codeBg),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = bodySize,
                                lineHeight = bodyLineHeight
                            ),
                            color = onSurface
                        )
                    }

                    is MdBlock.BulletItem -> {
                        val extraStart = (block.indent.coerceAtMost(2) * 14).dp
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 4.dp + extraStart),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 8.dp)
                                    .size(6.dp)
                                    .background(accentColor, CircleShape)
                            )
                            Text(
                                text = parseInlineMarkdown(block.text, accentColor, codeBg),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = bodySize,
                                    lineHeight = bodyLineHeight
                                ),
                                color = onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    is MdBlock.NumberedItem -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = block.marker,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = bodySize,
                                    lineHeight = bodyLineHeight,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = accentColor
                            )
                            Text(
                                text = parseInlineMarkdown(block.text, accentColor, codeBg),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = bodySize,
                                    lineHeight = bodyLineHeight
                                ),
                                color = onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    is MdBlock.Quote -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accentColor.copy(alpha = 0.08f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(22.dp)
                                        .background(accentColor, RoundedCornerShape(2.dp))
                                )
                                Text(
                                    text = parseInlineMarkdown(block.text, accentColor, codeBg),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = bodySize,
                                        lineHeight = bodyLineHeight
                                    ),
                                    color = onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    is MdBlock.CodeBlock -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = codeBg,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = block.code,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp
                                ),
                                color = onSurface,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    MdBlock.Divider -> {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun parseMarkdownBlocks(input: String): List<MdBlock> {
    val lines = input.replace("\r\n", "\n").replace("\r", "\n").lines()
    val blocks = mutableListOf<MdBlock>()
    val paraBuffer = StringBuilder()
    val codeBuffer = StringBuilder()
    var inCodeBlock = false

    fun flushParagraph() {
        if (paraBuffer.isNotEmpty()) {
            blocks.add(MdBlock.Paragraph(paraBuffer.toString().trim()))
            paraBuffer.clear()
        }
    }

    for (rawLine in lines) {
        val trimmed = rawLine.trim()

        if (trimmed.startsWith("```")) {
            flushParagraph()
            if (inCodeBlock) {
                blocks.add(MdBlock.CodeBlock(codeBuffer.toString().trimEnd()))
                codeBuffer.clear()
                inCodeBlock = false
            } else {
                inCodeBlock = true
            }
            continue
        }

        if (inCodeBlock) {
            if (codeBuffer.isNotEmpty()) codeBuffer.append('\n')
            codeBuffer.append(rawLine)
            continue
        }

        if (trimmed.isEmpty()) {
            flushParagraph()
            continue
        }

        if (DIVIDER_REGEX.matches(trimmed)) {
            flushParagraph()
            blocks.add(MdBlock.Divider)
            continue
        }

        val headingMatch = HEADING_REGEX.matchEntire(trimmed)
        if (headingMatch != null) {
            flushParagraph()
            blocks.add(
                MdBlock.Heading(
                    level = headingMatch.groupValues[1].length,
                    text = headingMatch.groupValues[2].trim()
                )
            )
            continue
        }

        // AI models often return "**Section Title**" on its own line as a heading.
        val boldHeading = BOLD_HEADING_REGEX.matchEntire(trimmed)
        if (boldHeading != null && trimmed.length <= 90) {
            flushParagraph()
            blocks.add(MdBlock.Heading(level = 3, text = boldHeading.groupValues[1].trim()))
            continue
        }

        if (trimmed.startsWith(">")) {
            flushParagraph()
            blocks.add(MdBlock.Quote(trimmed.removePrefix(">").trim()))
            continue
        }

        val bulletMatch = BULLET_ITEM_REGEX.matchEntire(rawLine)
        if (bulletMatch != null) {
            flushParagraph()
            val indentSpaces = bulletMatch.groupValues[1].length / 2
            blocks.add(
                MdBlock.BulletItem(
                    indent = indentSpaces,
                    text = bulletMatch.groupValues[2].trim()
                )
            )
            continue
        }

        val numberedMatch = NUMBERED_ITEM_REGEX.matchEntire(trimmed)
        if (numberedMatch != null) {
            flushParagraph()
            blocks.add(
                MdBlock.NumberedItem(
                    marker = numberedMatch.groupValues[2].trim(),
                    text = numberedMatch.groupValues[3].trim()
                )
            )
            continue
        }

        if (paraBuffer.isNotEmpty()) paraBuffer.append(' ')
        paraBuffer.append(trimmed)
    }

    if (inCodeBlock && codeBuffer.isNotEmpty()) {
        blocks.add(MdBlock.CodeBlock(codeBuffer.toString().trimEnd()))
    }
    flushParagraph()
    return blocks
}

/**
 * Converts inline Markdown (bold, italic, bold-italic, bold-underline, inline code, links,
 * strikethrough) into styled text. Stray/unpaired markers are dropped instead of being
 * shown as raw `*` characters, so AI output never displays leftover asterisks.
 */
private fun parseInlineMarkdown(
    text: String,
    accentColor: Color,
    codeBg: Color
): AnnotatedString = buildAnnotatedString {
    appendInline(this, text, accentColor, codeBg, baseWeight = null, baseItalic = false)
}

private fun appendInline(
    out: AnnotatedString.Builder,
    text: String,
    accentColor: Color,
    codeBg: Color,
    baseWeight: FontWeight?,
    baseItalic: Boolean
) {
    var i = 0
    val len = text.length
    while (i < len) {
        val ch = text[i]
        when {
            ch == '\\' && i + 1 < len && text[i + 1] in "*_`[]()#-~" -> {
                out.append(text[i + 1])
                i += 2
            }

            text.startsWith("**", i) || text.startsWith("__", i) -> {
                val marker = text.substring(i, i + 2)
                val triple = i + 2 < len && text.startsWith(marker[0].toString(), i + 2)
                if (triple) {
                    // ***bold italic***
                    val close = text.indexOf("$marker${marker[0]}", i + 3)
                    if (close > i + 3) {
                        out.pushStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic))
                        appendInline(out, text.substring(i + 3, close), accentColor, codeBg, FontWeight.Bold, true)
                        out.pop()
                        i = close + 3
                        continue
                    }
                }
                val close = text.indexOf(marker, i + 2)
                if (close > i + 2) {
                    out.pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                    appendInline(out, text.substring(i + 2, close), accentColor, codeBg, FontWeight.Bold, baseItalic)
                    out.pop()
                    i = close + 2
                } else {
                    // Unpaired bold marker: drop it instead of showing raw **
                    i += 2
                }
            }

            text.startsWith("~~", i) -> {
                val close = text.indexOf("~~", i + 2)
                if (close > i + 2) {
                    out.pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough))
                    appendInline(out, text.substring(i + 2, close), accentColor, codeBg, baseWeight, baseItalic)
                    out.pop()
                    i = close + 2
                } else {
                    i += 2
                }
            }

            ch == '`' -> {
                val close = text.indexOf('`', i + 1)
                if (close > i + 1) {
                    out.pushStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = codeBg,
                            color = accentColor,
                            fontWeight = FontWeight.Medium
                        )
                    )
                    out.append(text.substring(i + 1, close))
                    out.pop()
                    i = close + 1
                } else {
                    i++
                }
            }

            ch == '[' -> {
                val link = LINK_REGEX.find(text.substring(i))
                if (link != null) {
                    val label = link.groupValues[1]
                    val url = link.groupValues[2]
                    out.pushStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Medium))
                    appendInline(out, label, accentColor, codeBg, baseWeight, baseItalic)
                    out.pop()
                    if (url.isNotBlank() && url != label) {
                        out.append(" ($url)")
                    }
                    i += link.value.length
                } else {
                    out.append(ch)
                    i++
                }
            }

            ch == '*' || ch == '_' -> {
                val prev = if (i > 0) text[i - 1] else ' '
                val next = if (i + 1 < len) text[i + 1] else ' '
                val intraword = ch == '_' && prev.isLetterOrDigit() && next.isLetterOrDigit()
                if (intraword) {
                    out.append(ch)
                    i++
                    continue
                }
                val canOpen = next != ' ' && next != '\n'
                var close = -1
                if (canOpen) {
                    var search = i + 1
                    while (search < len) {
                        val found = text.indexOf(ch, search)
                        if (found < 0) break
                        val before = text[found - 1]
                        val after = if (found + 1 < len) text[found + 1] else ' '
                        // Skip markers that are part of a bold pair or multiplication
                        if (before != ' ' && after != ' ' && !(found + 1 < len && text[found + 1] == ch)) {
                            close = found
                            break
                        }
                        if (before != ' ') {
                            close = found
                            break
                        }
                        search = found + 1
                    }
                }
                if (close > i + 1) {
                    out.pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    appendInline(out, text.substring(i + 1, close), accentColor, codeBg, baseWeight, true)
                    out.pop()
                    i = close + 1
                } else if (ch == '*' && prev == ' ' && next == ' ') {
                    // Standalone asterisk between words is multiplication, not formatting
                    out.append('×')
                    i++
                } else if (ch == '*' && ((next.isDigit() && prev.isDigit()) || (next.isLetter() && prev.isDigit()) || (next.isDigit() && prev.isLetterOrDigit()))) {
                    // Multiplication like 2*3
                    out.append('×')
                    i++
                } else if (prev == ' ' || prev == '(' || prev == '[' || prev == '—' || i == 0) {
                    // Stray bullet-style marker: drop it
                    i++
                } else {
                    // Drop unpaired formatting marker
                    i++
                }
            }

            else -> {
                out.append(ch)
                i++
            }
        }
    }
}
