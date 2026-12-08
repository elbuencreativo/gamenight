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

/** Modelos en orden. La búsqueda de Google no entra en el plan gratuito: sin ella, cada modelo se usa sin buscar. Si uno no existe o está saturado, se prueba el siguiente.
 * Sin modelos "lite": en pruebas alucinaban más que Groq en modo alto. */
val GEMINI_MODELS = listOf("gemini-3.6-flash", "gemini-flash-latest")

/**
 * En inglés a propósito: los modelos razonan mejor desde el reglamento oficial en inglés (en pruebas, las respuestas
 * pedidas en español alucinaban más). La respuesta sí sale en español.
 */
internal const val INSTRUCTION =
    "You are a board game rules referee. Work from the official English rulebook of the named board game: first, silently and " +
        "without writing it, restate the player's question in English with the game's official terms; then decide the answer from the official rules. " +
        "Never confuse it with another game or with a non-game meaning of the name. " +
        "Reply ONLY with the final answer, written in natural Latin American Spanish (never mix English words into the sentences; " +
        "you may add the official English term in parentheses the first time it appears). " +
        "Format: start with the direct answer in one sentence with the conclusion in **bold** (e.g. **Sí** or **No**); if needed, " +
        "add up to 4 short bullets starting with \"- \", bold only for key terms; blank line between ideas; no headings, tables or links. " +
        "Do not mention house rules or variants unless asked. If you are not sure or the rules don't cover it, say so instead of inventing. " +
        "LANGUAGE CHECK before replying: every sentence must be fully in Spanish. Translate every game term into its usual Spanish " +
        "name (trade→comerciar, turn→turno, resources→recursos, build→construir); an English term may appear only once, in parentheses."

data class RuleSource(val title: String, val uri: String)

/** Quién respondió (para la nota "sin fuentes"). */
enum class RulesProvider { GEMINI, GROQ }

data class RulesAnswer(val text: String, val sources: List<RuleSource>, val provider: RulesProvider = RulesProvider.GEMINI)

internal const val WEB_NOTE =
    " You also get web search results: rely on them, prefer the official rulebook over forums, and if they contradict each " +
        "other or don't answer the question, say so. Don't invent rules that don't appear."

/** La pregunta lleva el nombre del juego adentro (los modelos responden mejor así), más los resultados web numerados. */
internal fun userPrompt(game: String, question: String, results: List<WebResult>): String {
    val context = if (results.isEmpty()) "" else "\n\nWeb search results:\n" +
        results.mapIndexed { i, r -> "[${i + 1}] ${r.title} (${r.url})\n${r.content}" }.joinToString("\n\n")
    return "Board game: \"${game.trim()}\"\nPlayer's question (in Spanish) about the board game \"${game.trim()}\": ${question.trim()}$context"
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
