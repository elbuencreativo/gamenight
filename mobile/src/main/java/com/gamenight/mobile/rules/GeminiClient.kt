package com.gamenight.mobile.rules

import com.gamenight.shared.rulesai.GEMINI_API
import com.gamenight.shared.rulesai.GEMINI_MODELS
import com.gamenight.shared.rulesai.RulesAnswer
import com.gamenight.shared.rulesai.WebResult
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

/** Resultado de un intento contra un modelo de Gemini. */
sealed interface GeminiOutcome {
    data class Ok(val answer: RulesAnswer) : GeminiOutcome
    /** La búsqueda de Google no está permitida (plan gratuito): probar sin buscar. */
    data object NoSearch : GeminiOutcome
    /** Sin cuota incluso sin buscar. */
    data object Quota : GeminiOutcome
    /** Modelo inexistente, saturado o sin red: probar el siguiente. */
    data object Unavailable : GeminiOutcome
    data class Fatal(val message: String) : GeminiOutcome
}

/**
 * Por modelo: primero con búsqueda de Google (si no se sabe ya que está bloqueada); si no se permite, el mismo modelo sin
 * buscar, con los resultados de Tavily (se piden una sola vez y solo si hacen falta).
 */
internal suspend fun runGeminiAttempts(
    models: List<String>,
    searchAllowed: Boolean,
    onSearchBlocked: () -> Unit,
    fetchWeb: suspend () -> List<WebResult>,
    call: suspend (model: String, search: Boolean, results: List<WebResult>) -> GeminiOutcome,
): RulesResult {
    var search = searchAllowed
    var web: List<WebResult>? = null
    var quota = false
    for (model in models) {
        if (search) {
            when (val o = call(model, true, emptyList())) {
                is GeminiOutcome.Ok -> return RulesResult.Ok(o.answer)
                is GeminiOutcome.Fatal -> return RulesResult.Error(o.message)
                GeminiOutcome.NoSearch, GeminiOutcome.Quota -> { search = false; onSearchBlocked() }
                GeminiOutcome.Unavailable -> Unit
            }
        }
        val results = web ?: fetchWeb().also { web = it }
        when (val o = call(model, false, results)) {
            is GeminiOutcome.Ok -> return RulesResult.Ok(o.answer)
            is GeminiOutcome.Fatal -> return RulesResult.Error(o.message)
            // Cada modelo tiene su propia cuota gratuita: sin cuota o saturado, se prueba el siguiente.
            GeminiOutcome.NoSearch, GeminiOutcome.Quota -> quota = true
            GeminiOutcome.Unavailable -> Unit
        }
    }
    return RulesResult.Error(
        if (quota) "Se alcanzó el límite gratuito de Gemini; intenta en un rato" else "Gemini no está disponible ahora; intenta en un rato",
        canFallBack = true,
    )
}

/** Pregunta a Gemini con la clave del usuario (header x-goog-api-key, por HTTPS). */
class GeminiClient(private val client: OkHttpClient = OkHttpClient.Builder().callTimeout(45, TimeUnit.SECONDS).build()) {
    /** Si la búsqueda de Google respondió que no está permitida, no se vuelve a intentar por un rato (ahorra una llamada). */
    @Volatile private var searchBlockedUntil = 0L

    suspend fun ask(key: String, game: String, question: String, fetchWeb: suspend () -> List<WebResult>): RulesResult =
        runGeminiAttempts(
            GEMINI_MODELS,
            searchAllowed = System.currentTimeMillis() >= searchBlockedUntil,
            onSearchBlocked = { searchBlockedUntil = System.currentTimeMillis() + SEARCH_RETRY_MS },
            fetchWeb = fetchWeb,
        ) { model, search, results -> call(key, model, buildRulesRequest(game, question, search, results), search, results) }

    private suspend fun call(key: String, model: String, json: String, search: Boolean, results: List<WebResult>): GeminiOutcome =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = json.toRequestBody("application/json".toMediaType())
                client.newCall(Request.Builder().url("$GEMINI_API/$model:generateContent").header("x-goog-api-key", key.trim()).post(body).build())
                    .execute().use { r ->
                        val text = r.body?.string().orEmpty()
                        when {
                            r.code == 200 -> parseRulesAnswer(text, results)?.let { GeminiOutcome.Ok(it) }
                                ?: GeminiOutcome.Fatal("Gemini no dio una respuesta; reformula la pregunta")
                            r.code == 400 && "API key" in text -> GeminiOutcome.Fatal("La clave de Gemini no es válida; revísala en Ajustes")
                            r.code == 401 || r.code == 403 -> GeminiOutcome.Fatal("La clave de Gemini no tiene permiso; revísala en Ajustes")
                            r.code == 429 || r.code == 400 -> if (search) GeminiOutcome.NoSearch else GeminiOutcome.Quota
                            else -> GeminiOutcome.Unavailable // 404 retirado, 5xx saturado
                        }
                    }
            }.getOrElse { GeminiOutcome.Unavailable }
        }

    private companion object { const val SEARCH_RETRY_MS = 6 * 60 * 60 * 1000L }
}
