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

fun buildGroqRequest(game: String, question: String, model: String): String = buildJsonObject {
    put("model", model)
    put("temperature", 0.2)
    putJsonArray("messages") {
        add(buildJsonObject { put("role", "system"); put("content", INSTRUCTION + GROQ_NOTE) })
        add(buildJsonObject { put("role", "user"); put("content", "Juego: ${game.trim()}\nPregunta: ${question.trim()}") })
    }
}.toString()

/** Texto de choices[0].message.content; sin fuentes. Null si viene vacía o rota. */
fun parseGroqAnswer(json: String): RulesAnswer? = runCatching {
    val msg = Json.parseToJsonElement(json).jsonObject["choices"]?.jsonArray?.firstOrNull()?.jsonObject
        ?.get("message") as? JsonObject ?: return null
    val text = msg["content"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
    if (text.isEmpty()) null else RulesAnswer(text, emptyList(), RulesProvider.GROQ)
}.getOrNull()
