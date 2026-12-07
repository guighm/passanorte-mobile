package br.edu.uea.passanorte.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Renderiza a resposta do assistente (markdown gerado pela LLM) num subconjunto
 * legível em bolha estreita: **negrito**, *itálico*, `código`, títulos, listas
 * e tabelas (empilhadas por linha, pois a coluna não comporta grade).
 */

private val inlineEmphasis = Regex("""\*\*(.+?)\*\*|__(.+?)__|\*(.+?)\*|`([^`]+)`""")

private fun mdInline(text: String, base: Color): AnnotatedString = buildAnnotatedString {
    // LLMs às vezes escapam literais como \* e \_ — normaliza antes de renderizar
    val source = text.replace(Regex("""\\([*_`])"""), "$1")
    var last = 0
    for (match in inlineEmphasis.findAll(source)) {
        append(source.substring(last, match.range.first))
        val g = match.groupValues
        when {
            g[1].isNotEmpty() -> withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(g[1]) }
            g[2].isNotEmpty() -> withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(g[2]) }
            g[3].isNotEmpty() -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(g[3]) }
            else -> withStyle(
                SpanStyle(fontFamily = FontFamily.Monospace, background = base.copy(alpha = 0.08f)),
            ) { append(g[4]) }
        }
        last = match.range.last + 1
    }
    if (last < source.length) append(source.substring(last))
}

private sealed interface MdBlock {
    data class Heading(val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class ListItems(val items: List<String>) : MdBlock
    data class Table(val header: List<String>, val rows: List<List<String>>) : MdBlock
}

private fun parseBlocks(text: String): List<MdBlock> {
    val blocks = mutableListOf<MdBlock>()
    val paragraph = mutableListOf<String>()
    val list = mutableListOf<String>()

    fun flush() {
        if (paragraph.isNotEmpty()) {
            blocks += MdBlock.Paragraph(paragraph.joinToString("\n"))
            paragraph.clear()
        }
        if (list.isNotEmpty()) {
            blocks += MdBlock.ListItems(list.toList())
            list.clear()
        }
    }

    val lines = text.split("\n")
    var i = 0
    while (i < lines.size) {
        val line = lines[i].trimEnd()
        val trimmed = line.trimStart()
        when {
            trimmed.startsWith("|") && trimmed.endsWith("|") -> {
                flush()
                val rows = mutableListOf<List<String>>()
                while (i < lines.size && lines[i].trimStart().startsWith("|")) {
                    val cells = lines[i].trim().trim('|').split("|").map { it.trim() }
                    // linha separadora |---|---| é descartada
                    if (cells.any { it.isNotEmpty() && !it.all { c -> c in "-: " } }) {
                        rows += cells
                    }
                    i++
                }
                if (rows.isNotEmpty()) {
                    blocks += MdBlock.Table(header = rows.first(), rows = rows.drop(1))
                }
                continue
            }
            Regex("^#{1,3}\\s+").containsMatchIn(trimmed) -> {
                flush()
                blocks += MdBlock.Heading(trimmed.replaceFirst(Regex("^#{1,3}\\s+"), ""))
                i++
            }
            Regex("^[-*]\\s+").containsMatchIn(trimmed) -> {
                if (paragraph.isNotEmpty()) {
                    blocks += MdBlock.Paragraph(paragraph.joinToString("\n"))
                    paragraph.clear()
                }
                list += trimmed.replaceFirst(Regex("^[-*]\\s+"), "")
                i++
            }
            Regex("^\\d+\\.\\s+").containsMatchIn(trimmed) -> {
                if (paragraph.isNotEmpty()) {
                    blocks += MdBlock.Paragraph(paragraph.joinToString("\n"))
                    paragraph.clear()
                }
                list += trimmed
                i++
            }
            trimmed.isEmpty() -> {
                flush()
                i++
            }
            else -> {
                if (list.isNotEmpty()) {
                    list[list.size - 1] += " ${trimmed}"
                } else {
                    paragraph += trimmed
                }
                i++
            }
        }
    }
    flush()
    return blocks
}

@Composable
fun MarkdownText(text: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (block in parseBlocks(text)) {
            when (block) {
                is MdBlock.Heading -> Text(
                    text = mdInline(block.text, color),
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = color,
                )
                is MdBlock.Paragraph -> Text(
                    text = mdInline(block.text, color),
                    color = color,
                )
                is MdBlock.ListItems -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (item in block.items) {
                        Row {
                            Text(
                                text = "•",
                                color = color,
                                modifier = Modifier.width(14.dp),
                            )
                            Text(
                                text = mdInline(item, color),
                                color = color,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                is MdBlock.Table -> {
                    TableRows(block, color)
                }
            }
        }
    }
}

@Composable
private fun TableRows(block: MdBlock.Table, color: Color) {
    val muted = color.copy(alpha = 0.55f)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (block.header.any { it.isNotBlank() }) {
            Text(
                text = mdInline(block.header.filter { it.isNotBlank() }.joinToString(" · "), color),
                fontSize = 10.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp,
                color = muted,
            )
        }
        for (row in block.rows) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = color.copy(alpha = 0.18f),
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = mdInline(row.first(), color),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = color,
            )
            if (row.size > 1) {
                val rest = row.drop(1).filter { it.isNotBlank() }.joinToString(" · ")
                if (rest.isNotEmpty()) {
                    Text(
                        text = mdInline(rest, color),
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = color.copy(alpha = 0.8f),
                    )
                }
            }
        }
    }
}
