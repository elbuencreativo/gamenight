package com.gamenight.mobile.rules

import com.gamenight.shared.rulesai.TAVILY_API
import com.gamenight.shared.rulesai.WebResult
import com.gamenight.shared.rulesai.buildTavilyRequest
import com.gamenight.shared.rulesai.parseTavilyResults
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/** Busca en la web con Tavily (clave del usuario). Si falla, devuelve lista vacía y Groq responde de memoria. */
class TavilyClient(private val client: OkHttpClient = OkHttpClient.Builder().callTimeout(20, TimeUnit.SECONDS).build()) {
    suspend fun search(key: String, query: String): List<WebResult> = withContext(Dispatchers.IO) {
        runCatching {
            val body = buildTavilyRequest(query).toRequestBody("application/json".toMediaType())
            client.newCall(Request.Builder().url(TAVILY_API).header("Authorization", "Bearer ${key.trim()}").post(body).build())
                .execute().use { r -> if (r.code == 200) parseTavilyResults(r.body?.string().orEmpty()) else emptyList() }
        }.getOrDefault(emptyList())
    }
}
