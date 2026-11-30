package com.gamenight.design

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/** Tokens del sistema "Neón" (spec 2026-11-29). Un solo lugar para el look de la TV y el celular. */
object Neon {
    val Bg0 = Color(0xFF07071A)
    val Bg1 = Color(0xFF140A33)
    val Bg2 = Color(0xFF021B2B)
    val Glass = Color(0x12FFFFFF)      // blanco al 7 %
    val GlassLine = Color(0x24FFFFFF)  // blanco al 14 %
    val Text = Color(0xFFF4F0FF)
    val Muted = Color(0xFFA9A3C9)
    val Magenta = Color(0xFFFF4FD8)
    val Cyan = Color(0xFF3EE0FF)
    val Violet = Color(0xFF7C5CFF)
    val Gain = Color(0xFF3DFFA8)
    val Loss = Color(0xFFFF4F6A)
    val Gold = Color(0xFFFFD166)
    /** Dorado champán de las revelaciones premium (un solo acento). */
    val Champagne = Color(0xFFE8C987)
    val ChampagneLight = Color(0xFFF7E3B0)

    /** Fondo radial morado → azul noche → petróleo. */
    val BackgroundBrush: Brush = Brush.radialGradient(
        0f to Bg1, 0.55f to Bg0, 1f to Bg2,
        center = androidx.compose.ui.geometry.Offset.Zero, radius = 2600f,
    )
    val TitleGradient: Brush = Brush.horizontalGradient(listOf(Magenta, Cyan))
    val PrimaryGradient: Brush = Brush.horizontalGradient(listOf(Magenta, Violet))
    val PodiumGradient: Brush = Brush.verticalGradient(listOf(Gold, Magenta))
}

/** Verde para sumas (y cero), rojo para restas. */
fun deltaColor(delta: Int): Color = if (delta >= 0) Neon.Gain else Neon.Loss

fun Color.toArgbInt(): Int = toArgb()
