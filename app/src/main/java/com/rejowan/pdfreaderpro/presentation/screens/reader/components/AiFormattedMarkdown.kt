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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rejowan.pdfreaderpro.util.StudyMarkdown

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class BulletItem(val indent: Int, val text: String) : MdBlock
    data class NumberedItem(val marker: String, val text: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class CodeBlock(val code: String) : MdBlock
    data class Table(val header: List<String>, val rows: List<List<String>>) : MdBlock
    data object Divider : MdBlock
}

private val NUMBERED_ITEM_REGEX = Regex("^([0-9০-৯]{1,3}[.)])\\s+(.+)$")
private val BULLET_ITEM_REGEX = Regex("^(\\s*)[-*•]\\s+(.+)$")
private val HEADING_REGEX = Regex("^(#{1,4})\\s+(.+)$")
private val DIVIDER_REGEX = Regex("^([-*_])\\1{2,}\\s*$")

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
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = accentColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = block.marker,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = if (isLargeDisplay) 13.sp else 12.sp
                                    ),
                                    color = accentColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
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
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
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

                    is MdBlock.Table -> {
                        val columns = maxOf(block.header.size, block.rows.maxOfOrNull { it.size } ?: 0)
                            .coerceAtLeast(1)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                MdTableRow(
                                    cells = block.header,
                                    columns = columns,
                                    isHeader = true,
                                    background = accentColor.copy(alpha = 0.14f),
                                    accentColor = accentColor,
                                    codeBg = codeBg,
                                    textColor = onSurface,
                                    fontSize = bodySize
                                )
                                block.rows.forEachIndexed { rowIndex, row ->
                                    MdTableRow(
                                        cells = row,
                                        columns = columns,
                                        isHeader = false,
                                        background = if (rowIndex % 2 == 0) Color.Transparent else onSurface.copy(alpha = 0.045f),
                                        accentColor = accentColor,
                                        codeBg = codeBg,
                                        textColor = onSurface,
                                        fontSize = bodySize
                                    )
                                }
                            }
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

private fun parseMarkdownBlocks(input: String): List<MdBlock> =
    StudyMarkdown.parseBlocks(input).map { block ->
        when (block) {
            is StudyMarkdown.Block.Heading -> MdBlock.Heading(block.level, block.text)
            is StudyMarkdown.Block.Paragraph -> MdBlock.Paragraph(block.text)
            is StudyMarkdown.Block.Bullet -> MdBlock.BulletItem(block.indent, block.text)
            is StudyMarkdown.Block.Numbered -> MdBlock.NumberedItem(block.marker, block.text)
            is StudyMarkdown.Block.Quote -> MdBlock.Quote(block.text)
            is StudyMarkdown.Block.Code -> MdBlock.CodeBlock(block.code)
            is StudyMarkdown.Block.Table -> MdBlock.Table(block.header, block.rows)
            StudyMarkdown.Block.Divider -> MdBlock.Divider
        }
    }

private fun parseInlineMarkdown(
    text: String,
    accentColor: Color,
    codeBg: Color
): AnnotatedString {
    val inline = StudyMarkdown.parseInline(text)
    return buildAnnotatedString {
        append(inline.text)
        inline.spans.forEach { span ->
            val style = when (span.style) {
                StudyMarkdown.InlineStyle.BOLD -> SpanStyle(fontWeight = FontWeight.Bold)
                StudyMarkdown.InlineStyle.ITALIC -> SpanStyle(fontStyle = FontStyle.Italic)
                StudyMarkdown.InlineStyle.CODE -> SpanStyle(
                    fontFamily = FontFamily.Monospace,
                    background = codeBg,
                    color = accentColor,
                    fontWeight = FontWeight.Medium
                )
            }
            addStyle(style, span.start, span.end)
        }
    }
}

@Composable
private fun MdTableRow(
    cells: List<String>,
    columns: Int,
    isHeader: Boolean,
    background: Color,
    accentColor: Color,
    codeBg: Color,
    textColor: Color,
    fontSize: androidx.compose.ui.unit.TextUnit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(background)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(columns) { column ->
            Text(
                text = parseInlineMarkdown(cells.getOrElse(column) { "" }, accentColor, codeBg),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = fontSize,
                    lineHeight = fontSize * 1.4f,
                    fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal
                ),
                color = if (isHeader) accentColor else textColor,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
