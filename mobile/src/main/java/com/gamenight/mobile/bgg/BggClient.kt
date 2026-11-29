package com.gamenight.mobile.bgg

import com.gamenight.shared.bgg.BGG_API
import com.gamenight.shared.bgg.BggGame
import com.gamenight.shared.bgg.BggHit
import com.gamenight.shared.bgg.parseBggSearch
import com.gamenight.shared.bgg.parseBggThing
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

sealed interface BggResult<out T> {
    data class Ok<T>(val value: T) : BggResult<T>
    data class Error(val message: String) : BggResult<Nothing>
}

/** Cliente mínimo de la API XML2 de BoardGameGeek con token de aplicación (Authorization: Bearer). */
class BggClient(private val client: OkHttpClient = OkHttpClient.Builder().callTimeout(15, TimeUnit.SECONDS).build()) {

    suspend fun search(query: String, token: String): BggResult<List<BggHit>> =
        get("$BGG_API/search?type=boardgame&query=${URLEncoder.encode(query.trim(), "UTF-8")}", token) { parseBggSearch(it).take(20) }

    suspend fun game(id: Int, token: String): BggResult<BggGame> =
        get("$BGG_API/thing?id=$id", token) { parseBggThing(it) ?: throw IllegalStateException() }

    private suspend fun <T> get(url: String, token: String, parse: (String) -> T): BggResult<T> = withContext(Dispatchers.IO) {
        runCatching {
            client.newCall(Request.Builder().url(url).header("Authorization", "Bearer $token").build()).execute().use { r ->
                when (r.code) {
                    200 -> BggResult.Ok(parse(r.body?.string().orEmpty()))
                    401, 403 -> BggResult.Error("BGG rechazó el token: revísalo en Ajustes")
                    429 -> BggResult.Error("BGG pide esperar un momento; intenta de nuevo")
                    else -> BggResult.Error("BGG respondió ${r.code}")
                }
            }
        }.getOrElse { BggResult.Error("No se pudo conectar con BGG") }
    }
}
