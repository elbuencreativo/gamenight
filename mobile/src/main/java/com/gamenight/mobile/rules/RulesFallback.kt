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
