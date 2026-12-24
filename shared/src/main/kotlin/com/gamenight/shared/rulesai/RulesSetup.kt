package com.gamenight.shared.rulesai

/** Las tres APIs del buscador de reglas, con dónde crear cada clave gratis. */
enum class RulesApi(val label: String, val role: String, val signupUrl: String) {
    GEMINI("Gemini", "Busca en Google y muestra fuentes", "https://aistudio.google.com/apikey"),
    GROQ("Groq", "Respaldo cuando Gemini se queda sin cuota", "https://console.groq.com/keys"),
    TAVILY("Tavily", "Búsqueda web cuando Google no está disponible", "https://app.tavily.com"),
}

/** Aviso de configuración: qué falta, si igual se puede preguntar y qué se pierde. */
data class RulesSetup(val title: String, val detail: String, val missing: List<RulesApi>, val canAsk: Boolean)

/** Null cuando las tres claves están puestas (no hace falta aviso). */
fun rulesSetup(gemini: Boolean, groq: Boolean, tavily: Boolean): RulesSetup? {
    val missing = listOfNotNull(RulesApi.GEMINI.takeIf { !gemini }, RulesApi.GROQ.takeIf { !groq }, RulesApi.TAVILY.takeIf { !tavily })
    if (missing.isEmpty()) return null
    return when {
        !gemini && !groq -> RulesSetup("No se han conectado las APIs necesarias",
            "Para que la app responda (y lo muestre en la TV) necesitas una clave gratis de Gemini o de Groq; queda guardada solo en este dispositivo. Mientras tanto puedes preguntar en Google IA.", missing, canAsk = false)
        !gemini -> RulesSetup("Falta conectar Gemini",
            "Responderá Groq, sin la búsqueda de Google" + if (tavily) "." else " y de memoria (sin fuentes), porque también falta Tavily.", missing, canAsk = true)
        !groq -> RulesSetup("Falta el respaldo de Groq",
            "Si Gemini se queda sin cuota o está saturado, no habrá respuesta.", missing, canAsk = true)
        else -> RulesSetup("Falta conectar Tavily",
            "Cuando Gemini no esté disponible, Groq responderá de memoria y sin fuentes, y puede equivocarse.", missing, canAsk = true)
    }
}

/**
 * Enlace al Modo IA de Google con el juego y la pregunta: se abre en el navegador (o la app de Google) de cada
 * persona, con su cuenta, sin claves ni cuotas. udm=50 abre el Modo IA; si Google lo cambia, queda una búsqueda normal.
 */
fun googleAiUrl(game: String, question: String): String {
    val q = "Reglas oficiales del juego de mesa \"${game.trim()}\": ${question.trim()}"
    return "https://www.google.com/search?udm=50&q=" + java.net.URLEncoder.encode(q, "UTF-8")
}
