package com.gamenight.mobile.rules

import com.gamenight.shared.rulesai.GROQ_API
import com.gamenight.shared.rulesai.GROQ_MODELS
import com.gamenight.shared.rulesai.WebResult
import com.gamenight.shared.rulesai.buildGroqRequest
import com.gamenight.shared.rulesai.parseGroqAnswer
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/** Pregunta a Groq con la clave del usuario (Authorization: Bearer, por HTTPS); con resultados de Tavily si los hay. */
class GroqClient(private val client: OkHttpClient = OkHttpClient.Builder().callTimeout(45, TimeUnit.SECONDS).build()) {
    suspend fun ask(key: String, game: String, question: String, results: List<WebResult> = emptyList()): RulesResult = withContext(Dispatchers.IO) {
        for (model in GROQ_MODELS) {
            val body = buildGroqRequest(game, question, model, results).toRequestBody("application/json".toMediaType())
            val result = runCatching {
                client.newCall(Request.Builder().url(GROQ_API).header("Authorization", "Bearer ${key.trim()}").post(body).build())
                    .execute().use { r ->
                        val text = r.body?.string().orEmpty()
                        when {
                            r.code == 200 -> parseGroqAnswer(text, results)?.let { RulesResult.Ok(it) } ?: RulesResult.Error("Groq no dio una respuesta; reformula la pregunta")
                            r.code == 404 || "decommissioned" in text || "model_not_found" in text -> null // modelo retirado
                            r.code == 401 || r.code == 403 -> RulesResult.Error("La clave de Groq no es válida; revísala en Ajustes")
                            r.code == 429 || r.code == 413 -> RulesResult.Error("Groq llegó a su límite gratuito por minuto; espera un momento y vuelve a preguntar")
                            else -> RulesResult.Error("Groq respondió ${r.code}; intenta de nuevo")
                        }
                    }
            }.getOrElse { RulesResult.Error("No se pudo conectar con Groq") }
            if (result != null) return@withContext result
        }
        RulesResult.Error("Ningún modelo de Groq disponible")
    }
}
