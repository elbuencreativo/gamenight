package com.gamenight.shared.tools

import kotlin.random.Random
import kotlinx.serialization.Serializable

@Serializable
enum class TimerMode { FIXED, RANDOM }

@Serializable
enum class TimerPhase { READY, RUNNING, PAUSED, EXPIRED }

const val RANDOM_MIN_MS = 15_000L
const val RANDOM_MAX_MS = 45_000L
const val FIXED_TICK_FROM_MS = 10_000L

/** Turno aleatorio entre 15 y 45 s. */
fun randomTurnMs(random: Random): Long = random.nextLong(RANDOM_MIN_MS, RANDOM_MAX_MS + 1)

/** Tic-tac: un sonido por segundo, alternando "tic" y "toc". */
const val TICK_PERIOD_MS = 1_000L
fun isTock(secondIndex: Int): Boolean = secondIndex % 2 == 1

/** Velocidad del pulso visual: 1000 ms al empezar, 200 ms al final (acelera para meter presión). */
fun tickIntervalMs(fractionElapsed: Float): Long {
    val f = fractionElapsed.coerceIn(0f, 1f)
    return (1_000 - 800 * f * f).toLong().coerceIn(200, 1_000)
}

/** En modo fijo el tic-tac solo suena los últimos 10 s; en aleatorio, todo el turno. */
fun shouldTick(mode: TimerMode, remainingMs: Long, totalMs: Long): Boolean =
    mode == TimerMode.RANDOM || remainingMs <= FIXED_TICK_FROM_MS

/** "1:05" (redondea hacia arriba para no mostrar 0:00 antes de tiempo). */
fun clockLabel(remainingMs: Long): String {
    val s = ((remainingMs.coerceAtLeast(0) + 999) / 1000)
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}
