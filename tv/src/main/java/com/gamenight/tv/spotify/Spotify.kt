package com.gamenight.tv.spotify

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import java.io.File

/** Lo que muestra la tarjeta de Spotify. */
data class SpotifyInfo(
    val title: String,
    /** Artistas (canción) o nombre del programa (podcast). */
    val subtitle: String,
    val cover: Bitmap?,
    val playing: Boolean,
)

/** Las apps de Spotify que se escuchan: la de TV y la normal. */
val SPOTIFY_PACKAGES = setOf("com.spotify.tv.android", "com.spotify.music")

/**
 * ¿Tiene GameNight el acceso a notificaciones? [enabled] es Settings.Secure "enabled_notification_listeners"
 * (componentes separados por ':'). Es el permiso que Android exige para leer las sesiones de medios.
 */
fun isNowPlayingAccessEnabled(enabled: String?, packageName: String): Boolean =
    !enabled.isNullOrBlank() && enabled.split(':').any { it.startsWith("$packageName/") }

/** Estado de reproducción → true sonando, false en pausa, null no mostrar (detenido o sin estado). */
fun playingFor(state: Int?): Boolean? = when (state) {
    PlaybackState.STATE_PLAYING, PlaybackState.STATE_BUFFERING, PlaybackState.STATE_CONNECTING -> true
    PlaybackState.STATE_PAUSED -> false
    else -> null
}

/**
 * Qué suena en el Spotify de ESTA TV, sea la cuenta que sea. Lee la sesión de medios que Spotify publica en Android
 * (título, artista, carátula): sin internet, sin cuenta y sin claves de Spotify. Necesita el acceso a notificaciones
 * de GameNight (solo para ver las sesiones de medios; no lee ninguna notificación).
 */
class SpotifyRepository(private val context: Context) {
    private val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
    private val listener = ComponentName(context, NowPlayingListener::class.java)

    init {
        // Restos de la autorización por Web API (ya no se usa).
        runCatching { File(context.filesDir, "spotify_tokens.json").delete() }
    }

    val accessGranted: Boolean
        get() = runCatching {
            isNowPlayingAccessEnabled(Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners"), context.packageName)
        }.getOrDefault(false)

    fun nowPlaying(): SpotifyInfo? = runCatching {
        val sessions = manager.getActiveSessions(listener).filter { it.packageName in SPOTIFY_PACKAGES }
        // Si hubiera dos, manda la que está sonando.
        val c = sessions.firstOrNull { playingFor(it.playbackState?.state) == true } ?: sessions.firstOrNull() ?: return null
        val playing = playingFor(c.playbackState?.state) ?: return null
        val md = c.metadata ?: return null
        val title = md.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() } ?: return null
        val subtitle = md.getString(MediaMetadata.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }
            ?: md.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.takeIf { it.isNotBlank() }
            ?: md.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty()
        val cover = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: md.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: md.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        SpotifyInfo(title, subtitle, cover, playing)
    }.getOrNull() // sin permiso (SecurityException) o sin sesión: no hay tarjeta
}
