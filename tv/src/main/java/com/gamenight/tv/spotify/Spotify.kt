package com.gamenight.tv.spotify

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Lo que muestra la tarjeta de Spotify. */
data class SpotifyInfo(
    val title: String,
    /** Artistas (canción) o nombre del programa (podcast). */
    val subtitle: String,
    val coverUrl: String?,
    /** Dispositivo donde suena (esta TV, un parlante, el celular…). */
    val device: String?,
    val playing: Boolean,
)

/** De la lista de imágenes de Spotify (de mayor a menor) elige la más pequeña que aún se ve bien en ~52 dp. */
fun pickCover(images: JSONArray?): String? {
    if (images == null || images.length() == 0) return null
    var best: JSONObject? = null
    for (i in 0 until images.length()) {
        val img = images.optJSONObject(i) ?: continue
        val w = img.optInt("width", 0)
        if (best == null) { best = img; continue }
        if (w >= MIN_COVER_PX && (best.optInt("width", 0) < MIN_COVER_PX || w < best.optInt("width", 0))) best = img
    }
    return best?.optString("url")?.ifEmpty { null }
}

private const val MIN_COVER_PX = 150

/** Respuesta de `GET /v1/me/player`. Sin canción (anuncio, nada activo) → null. */
fun parsePlayback(json: JSONObject): SpotifyInfo? {
    val item = json.optJSONObject("item") ?: return null
    val title = item.optString("name").ifEmpty { return null }
    val episode = item.optString("type") == "episode"
    val subtitle = if (episode) {
        item.optJSONObject("show")?.optString("name").orEmpty()
    } else {
        item.optJSONArray("artists")?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it)?.optString("name") }.joinToString(", ") }.orEmpty()
    }
    val images = if (episode) item.optJSONArray("images") else item.optJSONObject("album")?.optJSONArray("images")
    return SpotifyInfo(
        title, subtitle, pickCover(images),
        json.optJSONObject("device")?.optString("name")?.ifEmpty { null },
        json.optBoolean("is_playing"),
    )
}

/**
 * Qué suena en tu cuenta de Spotify, en cualquier dispositivo (Web API, `GET /v1/me/player`).
 *
 * Portado de Vesper. La autorización se hace una vez en la Mac (tools/spotify_auth.py) y se envía por ADB a la carpeta privada de la app
 * (`/sdcard/Android/data/<app>/files/spotify.json` con client_id y refresh_token). La app lo guarda en su almacenamiento
 * interno y borra el archivo; nada de esto va en el APK. Sin autorización válida devuelve null y la tarjeta no se muestra.
 */
class SpotifyRepository(private val context: Context) {
    private val tokensFile = File(context.filesDir, "spotify_tokens.json")
    private val seedFile: File? get() = context.getExternalFilesDir(null)?.let { File(it, "spotify.json") }
    @Volatile private var blockedUntil = 0L

    suspend fun nowPlaying(): SpotifyInfo? {
        if (System.currentTimeMillis() < blockedUntil) return null
        return withContext(Dispatchers.IO) { runCatching { fetch() }.getOrNull() }
    }

    private fun fetch(): SpotifyInfo? {
        importSeed()
        val token = accessToken() ?: return null
        val conn = (URL("$API/me/player?additional_types=episode").openConnection() as HttpURLConnection).apply {
            connectTimeout = TIMEOUT_MS; readTimeout = TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer $token")
        }
        return try {
            when (conn.responseCode) {
                200 -> parsePlayback(JSONObject(conn.inputStream.bufferedReader().use { it.readText() }))
                401 -> { saveTokens(read()?.put("accessExp", 0L)); null }
                429 -> { blockedUntil = System.currentTimeMillis() + (conn.getHeaderField("Retry-After")?.toLongOrNull() ?: 30L) * 1000; null }
                else -> null // 204: nada activo
            }
        } finally { conn.disconnect() }
    }

    // --- Sesión ---

    private fun read(): JSONObject? = runCatching { JSONObject(tokensFile.readText()) }.getOrNull()
    private fun saveTokens(t: JSONObject?) { if (t != null) tokensFile.writeText(t.toString()) }

    /** Una autorización recién enviada por ADB sustituye a la guardada. */
    private fun importSeed() {
        val f = seedFile?.takeIf { it.exists() } ?: return
        val seed = runCatching { JSONObject(f.readText()) }.getOrNull()
        f.delete()
        val id = seed?.optString("client_id").orEmpty()
        val refresh = seed?.optString("refresh_token").orEmpty()
        if (id.isNotEmpty() && refresh.isNotEmpty()) {
            saveTokens(JSONObject().put("clientId", id).put("refresh", refresh).put("access", "").put("accessExp", 0L))
        }
    }

    private fun accessToken(): String? {
        val t = read() ?: return null
        val now = System.currentTimeMillis()
        if (t.optLong("accessExp") > now + 60_000 && t.optString("access").isNotEmpty()) return t.optString("access")
        val body = "grant_type=refresh_token&refresh_token=${enc(t.optString("refresh"))}&client_id=${enc(t.optString("clientId"))}"
        val conn = (URL("https://accounts.spotify.com/api/token").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; doOutput = true
            connectTimeout = TIMEOUT_MS; readTimeout = TIMEOUT_MS
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        }
        return try {
            conn.outputStream.use { it.write(body.toByteArray()) }
            when (conn.responseCode) {
                200 -> {
                    val r = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                    t.put("access", r.getString("access_token"))
                    t.put("accessExp", now + r.optLong("expires_in", 3600) * 1000)
                    r.optString("refresh_token").takeIf { it.isNotEmpty() }?.let { t.put("refresh", it) }
                    saveTokens(t)
                    t.getString("access")
                }
                400, 401 -> { tokensFile.delete(); null } // autorización revocada: hay que repetirla
                else -> null
            }
        } finally { conn.disconnect() }
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private companion object {
        const val API = "https://api.spotify.com/v1"
        const val TIMEOUT_MS = 10_000
    }
}

