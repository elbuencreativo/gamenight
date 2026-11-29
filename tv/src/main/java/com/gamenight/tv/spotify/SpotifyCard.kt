package com.gamenight.tv.spotify

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.shared.protocol.TvScreen
import com.gamenight.tv.R
import com.gamenight.tv.server.TvUiState
import com.gamenight.tv.ui.Palette
import com.gamenight.tv.ui.TvText
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val POLL_MS = 5_000L

/** La tarjeta solo se ve en el reposo de la noche y el marcador; nunca en la ruleta, el podio ni el campeón. */
fun spotifyCardVisible(ui: TvUiState, showSpotify: Boolean): Boolean {
    if (!showSpotify) return false
    val screen = (ui as? TvUiState.Showing)?.screen ?: return false
    return screen is TvScreen.NightIdle || screen is TvScreen.Scoreboard
}

/** Carátulas pequeñas en memoria (8 entradas). */
private object Covers {
    private val cache = LruCache<String, ImageBitmap>(8)
    suspend fun load(url: String): ImageBitmap? = cache.get(url) ?: withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply { connectTimeout = 8_000; readTimeout = 8_000 }
            try { conn.inputStream.use { BitmapFactory.decodeStream(it) }?.asImageBitmap() } finally { conn.disconnect() }
        }.getOrNull()?.also { cache.put(url, it) }
    }
}

/**
 * Lo que suena en la cuenta de Spotify (cualquier dispositivo). Solo informa: la TV no se maneja con el control.
 * Sin autorización, sin red o sin nada sonando no dibuja nada.
 */
@Composable
fun SpotifyCard(repo: SpotifyRepository, visible: Boolean, modifier: Modifier = Modifier) {
    val info by produceState<SpotifyInfo?>(null, visible) {
        while (visible) { value = repo.nowPlaying(); delay(POLL_MS) }
    }
    AnimatedVisibility(visible && info != null, modifier, enter = fadeIn(tween(400)), exit = fadeOut(tween(400))) {
        val i = info ?: return@AnimatedVisibility
        val cover by produceState<ImageBitmap?>(null, i.coverUrl) { value = i.coverUrl?.let { Covers.load(it) } }
        Row(
            Modifier.width(300.dp).height(52.dp).clip(RoundedCornerShape(10.dp)).background(Palette.Surface.copy(alpha = 0.7f)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(52.dp).background(Palette.SurfaceHigh)) {
                cover?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.Center) {
                TvText(i.title, 12.sp, Palette.Text, FontWeight.Medium)
                if (i.subtitle.isNotEmpty()) TvText(i.subtitle, 10.sp, Palette.TextMuted)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(R.drawable.ic_spotify), "Spotify", Modifier.size(10.dp))
                    Spacer(Modifier.width(4.dp))
                    val where = listOfNotNull(if (i.playing) null else "En pausa", i.device).joinToString(" · ")
                        .ifEmpty { if (i.playing) "Sonando" else "En pausa" }
                    TvText(where, 9.sp, Palette.Accent.copy(alpha = 0.85f))
                }
            }
        }
    }
}
