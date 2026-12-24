package com.gamenight.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb

/** Tokens del sistema "Neón" (spec 2026-11-29). Un solo lugar para el look de la TV y el celular. */
object Neon {
    /** Superficies: fondo, tarjeta y elemento elevado. La profundidad sale de estos pasos, sin degradados ni halos. */
    val Bg0 = Color(0xFF0F0C1D)
    val Bg1 = Color(0xFF181430)
    val Bg2 = Color(0xFF241E42)
    val GlassLine = Color(0x1AFFFFFF)  // blanco al 10 %
    val Text = Color(0xFFF1EEFA)
    val Muted = Color(0xFFA7A1C2)
    /** Único acento: acción principal, selección y ganador. El texto encima va en [OnMagenta]. */
    val Magenta = Color(0xFFFF4FD8)
    val OnMagenta = Color(0xFF26061F)
    val Gain = Color(0xFF4CC38A)
    val Loss = Color(0xFFF2666F)
}

/** Texto legible sobre un color de jugador: oscuro en los claros, blanco en los oscuros. */
fun onColor(c: Color): Color = if (c.luminance() > 0.25f) Neon.Bg0 else Color.White

/** Verde para sumas (y cero), rojo para restas. */
fun deltaColor(delta: Int): Color = if (delta >= 0) Neon.Gain else Neon.Loss

fun Color.toArgbInt(): Int = toArgb()
