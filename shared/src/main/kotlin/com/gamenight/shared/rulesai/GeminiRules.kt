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

/** Modelos en orden. La búsqueda de Google no entra en el plan gratuito: sin ella, cada modelo se usa sin buscar. Si uno no existe o está saturado, se prueba el siguiente. */
val GEMINI_MODELS = listOf("gemini-3.6-flash", "gemini-flash-latest", "gemini-3.5-flash-lite")

internal const val INSTRUCTION =
    "Eres un árbitro de reglas de juegos de mesa. Responde siempre en español, breve y claro. " +
        "Formato: empieza con la respuesta directa en una frase y pon en **negrita** la conclusión (por ejemplo **Sí** o **No**). " +
        "Si hace falta detallar, sigue con hasta 4 viñetas cortas que empiecen con \"- \", y usa **negrita** solo para términos clave. " +
        "Separa las ideas con una línea en blanco. No uses títulos, tablas ni enlaces. " +
        "Basa la respuesta solo en el reglamento oficial. No menciones reglas de la casa ni variantes salvo que te lo pregunten. " +
        "Si no estás seguro de un dato o el reglamento no lo cubre, dilo claramente en vez de inventar."

data class RuleSource(val title: String, val uri: String)

/** Quién respondió (para la nota "sin fuentes"). */
enum class RulesProvider { GEMINI, GROQ }

data class RulesAnswer(val text: String, val sources: List<RuleSource>, val provider: RulesProvider = RulesProvider.GEMINI)

internal const val WEB_NOTE =
    " Te paso resultados de búsqueda web: básate en ellos, prefiere el reglamento oficial sobre foros y, si se contradicen o no " +
        "responden la pregunta, dilo. No inventes reglas que no aparezcan."

/** Pregunta del usuario más los resultados web (si hay), numerados. */
internal fun userPrompt(game: String, question: String, results: List<WebResult>): String {
    val context = if (results.isEmpty()) "" else "\n\nResultados de búsqueda:\n" +
        results.mapIndexed { i, r -> "[${i + 1}] ${r.title} (${r.url})\n${r.content}" }.joinToString("\n\n")
    return "Juego: ${game.trim()}\nPregunta: ${question.trim()}$context"
}

/** Cuerpo de generateContent: con [search] usa la búsqueda de Google; sin ella, se apoya en [results] (Tavily) o en lo que sabe. */
fun buildRulesRequest(game: String, question: String, search: Boolean = true, results: List<WebResult> = emptyList()): String = buildJsonObject {
    val instruction = INSTRUCTION + if (results.isNotEmpty()) WEB_NOTE else ""
    putJsonObject("system_instruction") { putJsonArray("parts") { add(buildJsonObject { put("text", instruction) }) } }
    putJsonArray("contents") {
        add(buildJsonObject {
            put("role", "user")
            putJsonArray("parts") { add(buildJsonObject { put("text", userPrompt(game, question, results)) }) }
        })
    }
    if (search) putJsonArray("tools") { add(buildJsonObject { putJsonObject("google_search") {} }) }
}.toString()

/** Texto de la respuesta y fuentes web (las de Google o, si no hubo, los [results] usados); null si viene bloqueada o rota. */
fun parseRulesAnswer(json: String, results: List<WebResult> = emptyList()): RulesAnswer? = runCatching {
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
    RulesAnswer(text, sources.ifEmpty { results.map { RuleSource(it.title, it.url) } })
}.getOrNull()
