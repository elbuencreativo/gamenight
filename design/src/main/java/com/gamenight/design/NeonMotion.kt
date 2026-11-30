package com.gamenight.design

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring

/** Movimiento fluido: 250–600 ms y resortes suaves (sin rebotes de caricatura). */
object NeonMotion {
    const val SHORT = 250
    const val MEDIUM = 400
    const val LONG = 600
    fun <T> soft(): SpringSpec<T> = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow)
}
