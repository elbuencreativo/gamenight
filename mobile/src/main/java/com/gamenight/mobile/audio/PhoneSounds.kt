package com.gamenight.mobile.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.gamenight.mobile.R

/** Sonidos en el celular, para usar GameNight sin TV (con la TV conectada suenan en la TV). */
class PhoneSounds(context: Context) {
    private val pool = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
    ).build()
    private val tick = pool.load(context, R.raw.tick, 1)
    private val tock = pool.load(context, R.raw.tock, 1)
    private val buzzer = pool.load(context, R.raw.buzzer, 1)
    private val spin = pool.load(context, R.raw.spin, 1)
    private val podium = pool.load(context, R.raw.podium, 1)

    fun tick(isTock: Boolean = false) { pool.play(if (isTock) tock else tick, 1f, 1f, 1, 0, 1f) }
    fun buzzer() { pool.play(buzzer, 0.55f, 0.55f, 2, 0, 1f) }
    fun spin() { pool.play(spin, 0.8f, 0.8f, 1, 0, 1f) }
    fun podium() { pool.play(podium, 0.8f, 0.8f, 1, 0, 1f) }
}
