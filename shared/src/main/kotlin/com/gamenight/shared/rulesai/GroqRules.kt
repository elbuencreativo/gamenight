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
    " You have no internet access: answer from what you know of the official rules and, if in doubt, recommend checking the rulebook."

/** Con [results] (búsqueda web) Groq responde apoyado en ellos; sin resultados, de memoria. */
fun buildGroqRequest(game: String, question: String, model: String, results: List<WebResult> = emptyList()): String = buildJsonObject {
    put("model", model)
    put("temperature", 0.2)
    // En pruebas, "high" corrigió reglas que el modelo inventaba; el margen de tokens evita respuestas vacías.
    put("reasoning_effort", "high")
    put("max_completion_tokens", 6000)
    putJsonArray("messages") {
        add(buildJsonObject { put("role", "system"); put("content", INSTRUCTION + if (results.isEmpty()) GROQ_NOTE else WEB_NOTE) })
        add(buildJsonObject { put("role", "user"); put("content", userPrompt(game, question, results)) })
    }
}.toString()

/** Texto de choices[0].message.content; las fuentes son los resultados web usados (si hubo). Null si viene vacía o rota. */
fun parseGroqAnswer(json: String, results: List<WebResult> = emptyList()): RulesAnswer? = runCatching {
    val msg = Json.parseToJsonElement(json).jsonObject["choices"]?.jsonArray?.firstOrNull()?.jsonObject
        ?.get("message") as? JsonObject ?: return null
    val text = msg["content"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
    if (text.isEmpty()) null else RulesAnswer(text, results.map { RuleSource(it.title, it.url) }, RulesProvider.GROQ)
}.getOrNull()
