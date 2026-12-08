package com.gamenight.mobile.rules

/**
 * Primero Gemini (busca en Google y trae fuentes). Si no hay clave de Gemini, o falla por cuota o caída,
 * y hay clave de Groq, responde Groq (de memoria, sin fuentes).
 */
suspend fun askWithFallback(
    geminiKey: String?,
    groqKey: String?,
    gemini: suspend (String) -> RulesResult,
    groq: suspend (String) -> RulesResult,
): RulesResult {
    if (geminiKey.isNullOrBlank()) {
        return if (groqKey.isNullOrBlank()) RulesResult.Error("Falta una clave de Gemini o Groq en Ajustes") else groq(groqKey)
    }
    val first = gemini(geminiKey)
    return if (first is RulesResult.Error && first.canFallBack && !groqKey.isNullOrBlank()) groq(groqKey) else first
}

/** Valor que se calcula una sola vez aunque lo pidan Gemini y luego Groq (así la búsqueda en Tavily gasta un solo crédito). */
class OnceSuspend<T>(private val compute: suspend () -> T) {
    private var value: Any? = UNSET
    @Suppress("UNCHECKED_CAST")
    suspend fun get(): T = (if (value === UNSET) compute().also { value = it } else value) as T
    private object UNSET
}
