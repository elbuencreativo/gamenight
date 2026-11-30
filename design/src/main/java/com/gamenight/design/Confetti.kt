package com.gamenight.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.random.Random

private class Piece(val x: Float, val speed: Float, val drift: Float, val spin: Float, val color: Color, val delay: Float)

/** Confeti en Canvas: como máximo 120 piezas, por rendimiento en la Onn. */
@Composable
fun Confetti(colors: List<Color>, count: Int = 120, modifier: Modifier = Modifier.fillMaxSize()) {
    val pieces = remember {
        val rnd = Random(7)
        List(count.coerceAtMost(120)) {
            Piece(rnd.nextFloat(), 0.12f + rnd.nextFloat() * 0.18f, rnd.nextFloat() * 2f - 1f, rnd.nextFloat() * 360f,
                colors[it % colors.size], rnd.nextFloat() * 1.5f)
        }
    }
    var t by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { t = it - start }
    }
    Canvas(modifier) {
        val secs = t / 1e9f
        pieces.forEach { p ->
            val life = secs - p.delay
            if (life < 0) return@forEach
            val y = -0.05f + life * p.speed
            if (y > 1.1f) return@forEach
            val x = p.x + kotlin.math.sin(life * 2f + p.drift * 3f) * 0.03f
            val pos = Offset(x * size.width, y * size.height)
            rotate(p.spin + life * 180f * p.drift, pos) {
                drawRect(p.color, topLeft = pos - Offset(6f, 3f), size = Size(12f, 6f))
            }
        }
    }
}
