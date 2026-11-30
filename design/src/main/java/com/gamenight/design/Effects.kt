package com.gamenight.design

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate

/** Rayos de luz que giran detrás de un ganador (celebración). */
@Composable
fun LightRays(modifier: Modifier, colors: List<Color> = listOf(Neon.Gold, Neon.Magenta, Neon.Cyan), rays: Int = 14, intensity: Float = 1f) {
    val t = rememberInfiniteTransition(label = "rays")
    val angle by t.animateFloat(0f, 360f, infiniteRepeatable(tween(14_000, easing = LinearEasing)), label = "a")
    val breathe by t.animateFloat(0.55f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "b")
    Canvas(modifier) {
        val r = size.maxDimension * 0.75f
        val sweep = 360f / rays
        rotate(angle) {
            for (i in 0 until rays) {
                val c = colors[i % colors.size]
                drawArc(
                    Brush.radialGradient(listOf(c.copy(alpha = 0.55f * breathe * intensity), Color.Transparent), center = center, radius = r),
                    startAngle = i * sweep, sweepAngle = sweep * 0.45f, useCenter = true,
                    topLeft = Offset(center.x - r, center.y - r), size = androidx.compose.ui.geometry.Size(r * 2, r * 2),
                )
            }
        }
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.18f * breathe * intensity), Color.Transparent), radius = r * 0.45f), radius = r * 0.45f)
    }
}
