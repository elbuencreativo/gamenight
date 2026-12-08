package com.gamenight.shared.rulesai

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/** API de Groq (compatible con OpenAI). Respaldo cuando Gemini agota su cuota gratuita. */
const val GROQ_API = "https://api.groq.com/openai/v1/chat/completions"

/** Modelos en orden de preferencia: si uno ya no existe, se prueba el siguiente. */
val GROQ_MODELS = listOf("openai/gpt-oss-120b", "openai/gpt-oss-20b")

private const val GROQ_NOTE =
    " No tienes acceso a internet: responde con lo que sabes del reglamento y, si dudas, recomienda revisar el manual."

private const val GROQ_SEARCH_NOTE =
    " Te paso resultados de búsqueda web: básate en ellos, prefiere el reglamento oficial sobre foros y, si se contradicen o no " +
        "responden la pregunta, dilo. No inventes reglas que no aparezcan."

/** Con [results] (búsqueda web) Groq responde apoyado en ellos; sin resultados, de memoria. */
fun buildGroqRequest(game: String, question: String, model: String, results: List<WebResult> = emptyList()): String = buildJsonObject {
    put("model", model)
    put("temperature", 0.2)
    putJsonArray("messages") {
        add(buildJsonObject { put("role", "system"); put("content", INSTRUCTION + if (results.isEmpty()) GROQ_NOTE else GROQ_SEARCH_NOTE) })
        val context = if (results.isEmpty()) "" else "\n\nResultados de búsqueda:\n" +
            results.mapIndexed { i, r -> "[${i + 1}] ${r.title} (${r.url})\n${r.content}" }.joinToString("\n\n")
        add(buildJsonObject { put("role", "user"); put("content", "Juego: ${game.trim()}\nPregunta: ${question.trim()}$context") })
    }
}.toString()

/** Texto de choices[0].message.content; las fuentes son los resultados web usados (si hubo). Null si viene vacía o rota. */
fun parseGroqAnswer(json: String, results: List<WebResult> = emptyList()): RulesAnswer? = runCatching {
    val msg = Json.parseToJsonElement(json).jsonObject["choices"]?.jsonArray?.firstOrNull()?.jsonObject
        ?.get("message") as? JsonObject ?: return null
    val text = msg["content"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
    if (text.isEmpty()) null else RulesAnswer(text, results.map { RuleSource(it.title, it.url) }, RulesProvider.GROQ)
}.getOrNull()
