package com.gamenight.shared.rulesai

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/** API de Gemini (Google AI Studio). La clave la pega el usuario en Ajustes; nunca va en el APK. */
const val GEMINI_API = "https://generativelanguage.googleapis.com/v1beta/models"

/** Modelos en orden: 2.5 primero porque su búsqueda de Google entra en el plan gratuito (la de 3.x no). Si uno ya no existe (404), se prueba el siguiente. */
val GEMINI_MODELS = listOf("gemini-2.5-flash", "gemini-2.5-flash-lite", "gemini-flash-latest")

internal const val INSTRUCTION =
    "Eres un árbitro de reglas de juegos de mesa. Responde siempre en español, breve y claro. " +
        "Formato: empieza con la respuesta directa en una frase y pon en **negrita** la conclusión (por ejemplo **Sí** o **No**). " +
        "Si hace falta detallar, sigue con hasta 4 viñetas cortas que empiecen con \"- \", y usa **negrita** solo para términos clave. " +
        "Separa las ideas con una línea en blanco. No uses títulos, tablas ni enlaces. " +
        "Basa la respuesta en el reglamento oficial y en fuentes confiables; si hay variantes o reglas de la casa comunes, " +
        "menciónalo en una viñeta. Si no estás seguro o el reglamento no lo cubre, dilo en vez de inventar."

data class RuleSource(val title: String, val uri: String)

/** Quién respondió: Gemini busca en Google (con fuentes); Groq responde de memoria (sin fuentes). */
enum class RulesProvider { GEMINI, GROQ }

data class RulesAnswer(val text: String, val sources: List<RuleSource>, val provider: RulesProvider = RulesProvider.GEMINI)

/** Cuerpo de generateContent con búsqueda de Google activada para respaldar la respuesta. */
fun buildRulesRequest(game: String, question: String): String = buildJsonObject {
    putJsonObject("system_instruction") { putJsonArray("parts") { add(buildJsonObject { put("text", INSTRUCTION) }) } }
    putJsonArray("contents") {
        add(buildJsonObject {
            put("role", "user")
            putJsonArray("parts") { add(buildJsonObject { put("text", "Juego: ${game.trim()}\nPregunta: ${question.trim()}") }) }
        })
    }
    putJsonArray("tools") { add(buildJsonObject { putJsonObject("google_search") {} }) }
}.toString()

/** Texto de la respuesta y fuentes web (sin repetir); null si viene bloqueada o rota. */
fun parseRulesAnswer(json: String): RulesAnswer? = runCatching {
    val cand = Json.parseToJsonElement(json).jsonObject["candidates"]?.jsonArray?.firstOrNull()?.jsonObject ?: return null
    val text = cand["content"]?.jsonObject?.get("parts")?.jsonArray
        ?.mapNotNull { (it as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull }?.joinToString("")?.trim().orEmpty()
    if (text.isEmpty()) return null
    val chunks = (cand["groundingMetadata"] as? JsonObject)?.get("groundingChunks") as? JsonArray
    val sources = chunks.orEmpty().mapNotNull { c ->
        val web = (c as? JsonObject)?.get("web") as? JsonObject ?: return@mapNotNull null
        val uri = web["uri"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
        RuleSource(web["title"]?.jsonPrimitive?.contentOrNull ?: uri, uri)
    }.distinctBy { it.uri }.take(5)
    RulesAnswer(text, sources)
}.getOrNull()
