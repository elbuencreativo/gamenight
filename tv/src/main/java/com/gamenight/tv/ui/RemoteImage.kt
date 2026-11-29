package com.gamenight.tv.ui

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Imágenes remotas pequeñas (carátulas de Spotify, portadas de BGG) con caché en memoria. */
object RemoteImages {
    private val cache = LruCache<String, ImageBitmap>(16)

    suspend fun load(url: String): ImageBitmap? = cache.get(url) ?: withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply { connectTimeout = 8_000; readTimeout = 8_000 }
            try { conn.inputStream.use { BitmapFactory.decodeStream(it) }?.asImageBitmap() } finally { conn.disconnect() }
        }.getOrNull()?.also { cache.put(url, it) }
    }
}
