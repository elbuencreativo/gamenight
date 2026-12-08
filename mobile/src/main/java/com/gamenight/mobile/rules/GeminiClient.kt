package com.gamenight.mobile.rules

import com.gamenight.shared.rulesai.GEMINI_API
import com.gamenight.shared.rulesai.GEMINI_MODELS
import com.gamenight.shared.rulesai.RulesAnswer
import com.gamenight.shared.rulesai.buildRulesRequest
import com.gamenight.shared.rulesai.parseRulesAnswer
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

sealed interface RulesResult {
    data class Ok(val answer: RulesAnswer) : RulesResult
    /** [canFallBack]: falla pasajera (cuota, servidor caído) en la que conviene probar el respaldo. */
    data class Error(val message: String, val canFallBack: Boolean = false) : RulesResult
}

/** Pregunta a Gemini con la clave del usuario (header x-goog-api-key, por HTTPS); prueba modelos si uno ya no existe. */
class GeminiClient(private val client: OkHttpClient = OkHttpClient.Builder().callTimeout(45, TimeUnit.SECONDS).build()) {
    suspend fun ask(key: String, game: String, question: String): RulesResult = withContext(Dispatchers.IO) {
        val body = buildRulesRequest(game, question).toRequestBody("application/json".toMediaType())
        for (model in GEMINI_MODELS) {
            val result = runCatching {
                client.newCall(Request.Builder().url("$GEMINI_API/$model:generateContent").header("x-goog-api-key", key.trim()).post(body).build())
                    .execute().use { r ->
                        val text = r.body?.string().orEmpty()
                        when (r.code) {
                            200 -> parseRulesAnswer(text)?.let { RulesResult.Ok(it) } ?: RulesResult.Error("Gemini no dio una respuesta; reformula la pregunta")
                            404 -> null // modelo retirado: probar el siguiente
                            400 -> if ("API key" in text) RulesResult.Error("La clave de Gemini no es válida; revísala en Ajustes")
                                   else RulesResult.Error("Gemini no pudo buscar con el plan gratuito", canFallBack = true)
                            401, 403 -> RulesResult.Error("La clave de Gemini no tiene permiso; revísala en Ajustes")
                            429 -> RulesResult.Error("Se alcanzó el límite gratuito de Gemini; intenta en un rato", canFallBack = true)
                            else -> RulesResult.Error("Gemini respondió ${r.code}; intenta de nuevo", canFallBack = r.code >= 500)
                        }
                    }
            }.getOrElse { RulesResult.Error("No se pudo conectar con Gemini", canFallBack = true) }
            if (result != null) return@withContext result
        }
        RulesResult.Error("Ningún modelo de Gemini disponible", canFallBack = true)
    }
}
