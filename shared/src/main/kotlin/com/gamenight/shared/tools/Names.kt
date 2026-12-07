package com.gamenight.shared.tools

private val DefaultName = Regex("^Jugador \\d+$", RegexOption.IGNORE_CASE)
const val MAX_RECENT_NAMES = 24

/**
 * Nombres recientes: los recién usados primero, luego los guardados; sin vacíos ni "Jugador N", sin repetir
 * (ignorando mayúsculas y espacios) y como máximo [max]. Solo nombres: no se guardan jugadores ni puntos.
 */
fun mergeRecentNames(saved: List<String>, used: List<String>, max: Int = MAX_RECENT_NAMES): List<String> {
    val seen = HashSet<String>()
    return (used + saved).map { it.trim() }
        .filter { it.isNotEmpty() && !DefaultName.matches(it) && seen.add(it.lowercase()) }
        .take(max)
}

/** Sugerencias para un campo: primero los que empiezan por lo escrito, luego los que lo contienen; sin los ya usados. */
fun suggestNames(saved: List<String>, typed: String, inUse: List<String>, max: Int = 6): List<String> {
    val t = typed.trim().lowercase()
    val used = inUse.map { it.trim().lowercase() }.toSet()
    val pool = saved.filter { it.lowercase() !in used && it.lowercase() != t }
    if (t.isEmpty()) return pool.take(max)
    return (pool.filter { it.lowercase().startsWith(t) } + pool.filter { !it.lowercase().startsWith(t) && it.lowercase().contains(t) }).take(max)
}

/** Primera letra en mayúscula (saltando espacios y signos como ¿ ¡); el resto queda como se escribió. */
fun capitalizeFirst(text: String): String {
    val i = text.indexOfFirst { it.isLetter() }
    if (i < 0 || !text[i].isLowerCase()) return text
    return text.substring(0, i) + text[i].titlecase() + text.substring(i + 1)
}
