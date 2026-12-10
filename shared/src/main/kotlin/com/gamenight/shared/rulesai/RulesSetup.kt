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
            "Para revisar reglas necesitas al menos una clave de Gemini o de Groq. Son gratis y quedan guardadas solo en este celular.", missing, canAsk = false)
        !gemini -> RulesSetup("Falta conectar Gemini",
            "Responderá Groq, sin la búsqueda de Google" + if (tavily) "." else " y de memoria (sin fuentes), porque también falta Tavily.", missing, canAsk = true)
        !groq -> RulesSetup("Falta el respaldo de Groq",
            "Si Gemini se queda sin cuota o está saturado, no habrá respuesta.", missing, canAsk = true)
        else -> RulesSetup("Falta conectar Tavily",
            "Cuando Gemini no esté disponible, Groq responderá de memoria y sin fuentes, y puede equivocarse.", missing, canAsk = true)
    }
}
