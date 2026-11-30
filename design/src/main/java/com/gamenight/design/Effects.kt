package com.gamenight.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import kotlin.random.Random

/** Foco suave de luz dorada detrás de un ganador (aparece en 1,2 s). Sin rayos ni colores que tapen el texto. */
@Composable
fun SoftSpotlight(modifier: Modifier, on: Boolean) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(on) { a.animateTo(if (on) 1f else 0f, tween(1_200)) }
    Canvas(modifier) {
        if (a.value <= 0f) return@Canvas
        drawCircle(
            Brush.radialGradient(listOf(Neon.Champagne.copy(alpha = 0.16f * a.value), Color.Transparent), center = center, radius = size.minDimension * 0.55f),
            radius = size.minDimension * 0.55f,
        )
    }
}

/** Texto dorado al que lo cruza un brillo una sola vez (1,6 s). Cambia [key] para repetir el brillo. */
@Composable
fun ShimmerText(text: String, size: TextUnit, modifier: Modifier = Modifier, key: Any? = text, weight: FontWeight = FontWeight.ExtraBold) {
    val sweep = remember { Animatable(0f) }
    LaunchedEffect(key) { sweep.snapTo(0f); kotlinx.coroutines.delay(100); sweep.animateTo(1f, tween(1_600)) }
    val x = -400f + 2_000f * sweep.value
    val brush = Brush.linearGradient(
        0f to Neon.Champagne, 0.4f to Neon.Champagne, 0.5f to Color(0xFFFFFBE9), 0.6f to Neon.Champagne, 1f to Neon.Champagne,
        start = Offset(x - 260f, 0f), end = Offset(x + 260f, 0f),
    )
    BasicText(text, modifier, maxLines = 1, style = TextStyle(brush = brush, fontSize = size, fontWeight = weight, fontFamily = OutfitFamily))
}

private class Mote(var x: Float, var y: Float, val r: Float, val v: Float, val a: Float)

/** Unas pocas motas doradas que suben despacio (celebración sobria, sin confeti). */
@Composable
fun GoldDust(modifier: Modifier, count: Int = 26) {
    val motes = remember {
        val rnd = Random(11)
        List(count) { Mote(0.3f + rnd.nextFloat() * 0.4f, 0.9f + rnd.nextFloat() * 0.3f, 0.6f + rnd.nextFloat() * 1.6f, 0.0006f + rnd.nextFloat() * 0.0012f, 0.25f + rnd.nextFloat() * 0.5f) }
    }
    var frame by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { while (true) withFrameNanos { frame = it } }
    Canvas(modifier) {
        frame.let { }
        motes.forEach { m ->
            m.y -= m.v; if (m.y < 0.1f) m.y = 1.05f
            val fade = ((m.y - 0.1f) / 0.3f).coerceIn(0f, 1f) * ((1.05f - m.y) / 0.2f).coerceIn(0f, 1f)
            drawCircle(Neon.ChampagneLight.copy(alpha = m.a * fade), radius = m.r * density, center = Offset(m.x * size.width, m.y * size.height))
        }
    }
}
