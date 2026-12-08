package com.gamenight.shared.rulesai

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/** Buscador web Tavily (plan gratuito: 1.000 búsquedas al mes). Le da a Groq resultados reales para responder. */
const val TAVILY_API = "https://api.tavily.com/search"

/** Largo máximo de cada extracto: 5 resultados caben de sobra en el límite por minuto de Groq. */
const val WEB_SNIPPET_MAX = 700

data class WebResult(val title: String, val url: String, val content: String)

fun tavilyQuery(game: String, question: String) = "\"${game.trim()}\" board game rules: ${question.trim()}"

fun buildTavilyRequest(query: String): String = buildJsonObject {
    put("query", query)
    put("search_depth", "basic")
    put("max_results", 5)
}.toString()

fun parseTavilyResults(json: String): List<WebResult> = runCatching {
    val results = Json.parseToJsonElement(json).jsonObject["results"] as? JsonArray ?: return emptyList()
    results.mapNotNull { r ->
        val o = r as? JsonObject ?: return@mapNotNull null
        val url = o["url"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
        val content = o["content"]?.jsonPrimitive?.contentOrNull.orEmpty().trim().take(WEB_SNIPPET_MAX)
        WebResult(o["title"]?.jsonPrimitive?.contentOrNull?.ifBlank { null } ?: url, url, content)
    }.distinctBy { it.url }
}.getOrDefault(emptyList())
