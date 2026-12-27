package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.RaniDeepSurface
import com.example.ui.theme.RaniElectricCyan
import com.example.ui.theme.RaniNeonPink
import com.example.ui.theme.RaniTextPrimary
import com.example.ui.theme.RaniTextSecondary

private sealed class MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock()
    data class Bullet(val text: String) : MdBlock()
    data class Numbered(val index: String, val text: String) : MdBlock()
    data class CodeFence(val language: String, val code: String) : MdBlock()
    data class Paragraph(val text: String) : MdBlock()
}

/**
 * Lightweight, lag-free Jetpack Compose Markdown renderer for ChatGPT-style responses.
 * Renders headings, **bold**, *italic*, `inline code`, bullets, numbered items, and fenced code blocks.
 */
@Composable
fun MarkdownMessageText(
    markdown: String,
    modifier: Modifier = Modifier
) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Heading -> {
                    val size = when (block.level) {
                        1 -> 18.sp
                        2 -> 16.sp
                        else -> 15.sp
                    }
                    Text(
                        text = buildInlineMarkdown(block.text),
                        fontSize = size,
                        fontWeight = FontWeight.Bold,
                        color = RaniElectricCyan,
                        lineHeight = (size.value + 6).sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                is MdBlock.Bullet -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "•",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = RaniNeonPink,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = buildInlineMarkdown(block.text),
                            fontSize = 14.sp,
                            color = RaniTextPrimary,
                            lineHeight = 21.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MdBlock.Numbered -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "${block.index}.",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = RaniElectricCyan,
                            modifier = Modifier.width(24.dp)
                        )
                        Text(
                            text = buildInlineMarkdown(block.text),
                            fontSize = 14.sp,
                            color = RaniTextPrimary,
                            lineHeight = 21.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MdBlock.CodeFence -> {
                    Spacer(modifier = Modifier.height(2.dp))
                    CodeBlockView(
                        code = block.code,
                        language = block.language.ifBlank { "code" }
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }

                is MdBlock.Paragraph -> {
                    Text(
                        text = buildInlineMarkdown(block.text),
                        fontSize = 14.sp,
                        color = RaniTextPrimary,
                        lineHeight = 21.sp
                    )
                }
            }
        }
    }
}

private fun parseMarkdownBlocks(input: String): List<MdBlock> {
    val result = mutableListOf<MdBlock>()
    val lines = input.replace("\r\n", "\n").split("\n")
    var i = 0
    while (i < lines.size) {
        val raw = lines[i]
        val trimmed = raw.trim()

        if (trimmed.startsWith("```")) {
            val lang = trimmed.removePrefix("```").trim()
            val codeBuf = StringBuilder()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                codeBuf.appendLine(lines[i])
                i++
            }
            result.add(MdBlock.CodeFence(lang, codeBuf.toString().trimEnd()))
            i++
            continue
        }

        if (trimmed.isEmpty()) {
            i++
            continue
        }

        val headingMatch = Regex("""^(#{1,3})\s+(.*)""").find(trimmed)
        if (headingMatch != null) {
            result.add(MdBlock.Heading(headingMatch.groupValues[1].length, headingMatch.groupValues[2]))
            i++
            continue
        }

        val bulletMatch = Regex("""^[-*•]\s+(.*)""").find(trimmed)
        if (bulletMatch != null) {
            result.add(MdBlock.Bullet(bulletMatch.groupValues[1]))
            i++
            continue
        }

        val numMatch = Regex("""^(\d+)[.)]\s+(.*)""").find(trimmed)
        if (numMatch != null) {
            result.add(MdBlock.Numbered(numMatch.groupValues[1], numMatch.groupValues[2]))
            i++
            continue
        }

        val paraLines = mutableListOf(trimmed)
        i++
        while (i < lines.size) {
            val next = lines[i].trim()
            if (next.isEmpty() || next.startsWith("```") || next.startsWith("#") ||
                Regex("""^[-*•]\s+""").containsMatchIn(next) ||
                Regex("""^\d+[.)]\s+""").containsMatchIn(next)
            ) {
                break
            }
            paraLines.add(next)
            i++
        }
        result.add(MdBlock.Paragraph(paraLines.joinToString("\n")))
    }
    return result
}

private fun buildInlineMarkdown(text: String): AnnotatedString {
    return buildAnnotatedString {
        var idx = 0
        while (idx < text.length) {
            when {
                text.startsWith("**", idx) -> {
                    val end = text.indexOf("**", idx + 2)
                    if (end != -1) {
                        val content = text.substring(idx + 2, end)
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = RaniTextPrimary))
                        append(content)
                        pop()
                        idx = end + 2
                    } else {
                        append(text[idx])
                        idx++
                    }
                }
                text.startsWith("`", idx) -> {
                    val end = text.indexOf('`', idx + 1)
                    if (end != -1) {
                        val content = text.substring(idx + 1, end)
                        pushStyle(
                            SpanStyle(
                                fontFamily = FontFamily.Monospace,
                                color = RaniElectricCyan,
                                background = RaniDeepSurface
                            )
                        )
                        append(" $content ")
                        pop()
                        idx = end + 1
                    } else {
                        append(text[idx])
                        idx++
                    }
                }
                text.startsWith("*", idx) -> {
                    val end = text.indexOf('*', idx + 1)
                    if (end != -1 && end > idx + 1) {
                        val content = text.substring(idx + 1, end)
                        pushStyle(SpanStyle(fontStyle = FontStyle.Italic, color = RaniTextSecondary))
                        append(content)
                        pop()
                        idx = end + 1
                    } else {
                        append(text[idx])
                        idx++
                    }
                }
                else -> {
                    append(text[idx])
                    idx++
                }
            }
        }
    }
}
