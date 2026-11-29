package com.gamenight.tv.ui

import androidx.compose.ui.unit.IntOffset

/** Columnas del marcador: los tamaños no cambian, cambia el reparto (la Onn trabaja a 960×540 dp). */
fun columnsFor(playerCount: Int): Int = when {
    playerCount <= 4 -> 1
    playerCount <= 8 -> 2
    else -> 3
}

private val Offsets = listOf(
    IntOffset(0, 0), IntOffset(3, 1), IntOffset(4, -2), IntOffset(1, -4),
    IntOffset(-2, -3), IntOffset(-4, 0), IntOffset(-3, 3), IntOffset(-1, 4),
)

/** Desplazamiento anti-marcado (OLED): 8 posiciones dentro de ±4 px; [step] avanza cada [BURN_IN_STEP_MS]. */
fun burnInOffset(step: Int): IntOffset = Offsets[Math.floorMod(step, Offsets.size)]

const val BURN_IN_STEP_MS = 3 * 60_000L
const val DIM_AFTER_MS = 10 * 60_000L

/** "A N puntos de ganar" para el líder; solo con meta y cuando gana el más alto. */
fun pointsToWin(total: Int, target: Int?, highest: Boolean): Int? =
    if (target == null || !highest || total >= target) null else target - total
