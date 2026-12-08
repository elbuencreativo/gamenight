package com.gamenight.shared.rulesai

/** Trozo de texto con o sin negrita. */
data class Span(val text: String, val bold: Boolean = false)

/** Bloque de una respuesta de reglas: párrafo o viñeta (con "•" o su número). */
sealed interface RulesBlock {
    val spans: List<Span>
    data class Paragraph(override val spans: List<Span>) : RulesBlock
    data class Bullet(override val spans: List<Span>, val marker: String = "•") : RulesBlock
}

private val BULLET = Regex("""^\s*[-*•]\s+(.*)$""")
private val NUMBERED = Regex("""^\s*(\d{1,2})[.)]\s+(.*)$""")
private val HEADING = Regex("""^\s*#{1,6}\s+(.*)$""")

/** Interpreta el markdown sencillo que devuelven las IAs: párrafos, viñetas, listas numeradas, títulos y **negrita**. */
fun parseRulesText(text: String): List<RulesBlock> {
    val blocks = mutableListOf<RulesBlock>()
    val para = mutableListOf<String>()
    fun flush() {
        if (para.isNotEmpty()) blocks += RulesBlock.Paragraph(parseSpans(para.joinToString(" "))); para.clear()
    }
    for (raw in text.lines()) {
        val line = raw.trim()
        when {
            line.isEmpty() -> flush()
            HEADING.matches(line) -> { flush(); blocks += RulesBlock.Paragraph(listOf(Span(cleanStars(HEADING.find(line)!!.groupValues[1]), bold = true))) }
            BULLET.matches(line) && !line.startsWith("**") -> { flush(); blocks += RulesBlock.Bullet(parseSpans(BULLET.find(line)!!.groupValues[1])) }
            NUMBERED.matches(line) -> { flush(); val m = NUMBERED.find(line)!!; blocks += RulesBlock.Bullet(parseSpans(m.groupValues[2]), "${m.groupValues[1]}.") }
            else -> para += line
        }
    }
    flush()
    return blocks
}

private fun cleanStars(s: String) = s.replace("*", "").replace("__", "").trim()

/** Parte el texto en trozos normales y en **negrita**; asteriscos sueltos se descartan. */
internal fun parseSpans(s: String): List<Span> {
    val out = mutableListOf<Span>()
    val parts = s.split("**")
    // Con un número par de "**" el último trozo quedó sin cerrar: se trata como texto normal.
    val closed = parts.size % 2 == 1
    parts.forEachIndexed { i, part ->
        val bold = i % 2 == 1 && (closed || i < parts.size - 1)
        val clean = part.replace("*", "")
        if (clean.isEmpty()) return@forEachIndexed
        val last = out.lastOrNull()
        if (last != null && last.bold == bold) out[out.size - 1] = last.copy(text = last.text + clean) else out += Span(clean, bold)
    }
    return out
}
