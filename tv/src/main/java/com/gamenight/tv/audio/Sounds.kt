package com.gamenight.tv.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import com.gamenight.tv.R

enum class Clip(val res: Int, val ms: Long) {
    SPIN(R.raw.spin, 1_250), PODIUM(R.raw.podium, 1_200), CHAMPION(R.raw.champion, 1_400), TICK(R.raw.tick, 90), TOCK(R.raw.tock, 90), BUZZER(R.raw.buzzer, 950)
}

/**
 * Sonidos opcionales. Apagados no hacen nada (ni piden foco de audio). Encendidos piden foco transitorio con
 * "duck": Spotify baja el volumen un instante y vuelve solo.
 */
class Sounds(context: Context) {
    private val attrs = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val pool = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(attrs).build()
    private val ids = Clip.entries.associateWith { pool.load(context, it.res, 1) }
    private val handler = Handler(Looper.getMainLooper())

    fun play(clip: Clip, enabled: Boolean) {
        if (!enabled) return
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attrs).setOnAudioFocusChangeListener { }.build()
        if (audio.requestAudioFocus(req) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return
        pool.play(ids.getValue(clip), if (clip == Clip.BUZZER) 0.55f else 0.8f, if (clip == Clip.BUZZER) 0.55f else 0.8f, 1, 0, 1f)
        handler.postDelayed({ audio.abandonAudioFocusRequest(req) }, clip.ms + 150)
    }

    /** Tic-tac del reloj: suena sobre la música sin pedir foco de audio (no la baja). */
    fun tick(tock: Boolean = false) { pool.play(ids.getValue(if (tock) Clip.TOCK else Clip.TICK), 1f, 1f, 2, 0, 1f) }

    fun release() = pool.release()
}
