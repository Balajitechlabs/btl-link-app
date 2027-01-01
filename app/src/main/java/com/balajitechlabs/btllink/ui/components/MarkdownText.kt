package com.balajitechlabs.btllink.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

sealed class MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock()
    data class Bullet(val marker: String, val text: String) : MarkdownBlock()
    data class Paragraph(val text: String) : MarkdownBlock()
    data object Divider : MarkdownBlock()
}

private val NUMBERED_ITEM_REGEX = Regex("^(\\d+\\.)\\s+(.*)$")
private val INLINE_TOKEN_REGEX = Regex(
    """\*\*(.+?)\*\*|`([^`]+)`|\[([^\]]+)\]\((https?://[^)\s]+)\)|\*([^*]+)\*""",
)

/**
 * Splits GitHub-flavored release notes into simple structural blocks without external libraries.
 */
fun parseMarkdownBlocks(raw: String): List<MarkdownBlock> {
    val blocks = mutableListOf<MarkdownBlock>()
    val paragraphLines = mutableListOf<String>()

    fun flushParagraph() {
        if (paragraphLines.isNotEmpty()) {
            blocks.add(MarkdownBlock.Paragraph(paragraphLines.joinToString(" ")))
            paragraphLines.clear()
        }
    }

    for (rawLine in raw.replace("\r\n", "\n").lines()) {
        val line = rawLine.trim()
        when {
            line.isEmpty() -> flushParagraph()
            line == "---" || line == "***" || line == "___" -> {
                flushParagraph()
                blocks.add(MarkdownBlock.Divider)
            }
            line.startsWith("### ") -> {
                flushParagraph()
                blocks.add(MarkdownBlock.Heading(3, line.removePrefix("### ").trim()))
            }
            line.startsWith("## ") -> {
                flushParagraph()
                blocks.add(MarkdownBlock.Heading(2, line.removePrefix("## ").trim()))
            }
            line.startsWith("# ") -> {
                flushParagraph()
                blocks.add(MarkdownBlock.Heading(1, line.removePrefix("# ").trim()))
            }
            line.startsWith("- ") || line.startsWith("* ") || line.startsWith("• ") -> {
                flushParagraph()
                blocks.add(MarkdownBlock.Bullet("•", line.drop(2).trim()))
            }
            else -> {
                val numbered = NUMBERED_ITEM_REGEX.matchEntire(line)
                if (numbered != null) {
                    flushParagraph()
                    blocks.add(MarkdownBlock.Bullet(numbered.groupValues[1], numbered.groupValues[2].trim()))
                } else {
                    paragraphLines.add(line)
                }
            }
        }
    }
    flushParagraph()
    return blocks
}

private fun buildInlineMarkdown(
    text: String,
    codeBg: Color,
    codeFg: Color,
    linkColor: Color,
): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    for (match in INLINE_TOKEN_REGEX.findAll(text)) {
        if (match.range.first > cursor) {
            append(text.substring(cursor, match.range.first))
        }
        val bold = match.groups[1]?.value
        val code = match.groups[2]?.value
        val linkText = match.groups[3]?.value
        val linkUrl = match.groups[4]?.value
        val italic = match.groups[5]?.value

        when {
            bold != null -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                append(bold)
            }
            code != null -> withStyle(
                SpanStyle(
                    fontFamily = FontFamily.Monospace,
                    background = codeBg,
                    color = codeFg,
                ),
            ) {
                append(" $code ")
            }
            linkText != null && linkUrl != null -> {
                val start = length
                append(linkText)
                addLink(
                    url = LinkAnnotation.Url(
                        url = linkUrl,
                        styles = TextLinkStyles(
                            style = SpanStyle(
                                color = linkColor,
                                textDecoration = TextDecoration.Underline,
                                fontWeight = FontWeight.Medium,
                            ),
                        ),
                    ),
                    start = start,
                    end = length,
                )
            }
            italic != null -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                append(italic)
            }
            else -> append(match.value)
        }
        cursor = match.range.last + 1
    }
    if (cursor < text.length) {
        append(text.substring(cursor))
    }
}

/**
 * Lightweight native Compose Markdown renderer for GitHub release notes and changelogs.
 */
@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }
    val codeBg = MaterialTheme.colorScheme.surfaceContainerHigh
    val codeFg = MaterialTheme.colorScheme.onSurface
    val linkColor = MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlock.Heading -> {
                    val style = when (block.level) {
                        1 -> MaterialTheme.typography.titleMedium
                        2 -> MaterialTheme.typography.titleSmall
                        else -> MaterialTheme.typography.labelLarge
                    }
                    Text(
                        text = buildInlineMarkdown(block.text, codeBg, codeFg, linkColor),
                        style = style,
                        fontWeight = FontWeight.Bold,
                        color = if (block.level <= 2) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.padding(top = if (block.level == 1) 4.dp else 2.dp),
                    )
                }
                is MarkdownBlock.Bullet -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = block.marker,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = buildInlineMarkdown(block.text, codeBg, codeFg, linkColor),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                is MarkdownBlock.Paragraph -> {
                    Text(
                        text = buildInlineMarkdown(block.text, codeBg, codeFg, linkColor),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                MarkdownBlock.Divider -> {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
            }
        }
    }
}
