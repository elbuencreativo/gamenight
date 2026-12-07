package com.gamenight.shared.tools

import kotlin.random.Random
import kotlinx.serialization.Serializable

@Serializable
enum class TimerMode { FIXED, RANDOM }

@Serializable
enum class TimerPhase { READY, RUNNING, PAUSED, EXPIRED }

const val RANDOM_MIN_MS = 15_000L
const val RANDOM_MAX_MS = 45_000L

/** Turno aleatorio entre 15 y 45 s. */
fun randomTurnMs(random: Random): Long = random.nextLong(RANDOM_MIN_MS, RANDOM_MAX_MS + 1)

/** Tic-tac: alterna "tic" y "toc". */
fun isTock(index: Int): Boolean = index % 2 == 1

/**
 * Intervalo del tic-tac según lo que queda: 1 por segundo en la primera mitad del turno, se acelera en la segunda
 * mitad hasta 4 por segundo y, en los últimos 10 s, va aún más rápido (más drama). Igual en modo fijo y aleatorio.
 */
fun tickIntervalAt(remainingMs: Long, totalMs: Long): Long {
    val frac = if (totalMs > 0) (remainingMs.toFloat() / totalMs).coerceIn(0f, 1f) else 0f
    val byFraction = if (frac >= 0.5f) 1_000f else { val t = 1f - frac / 0.5f; 1_000f - 750f * t * t }
    val bySeconds = when { remainingMs <= 5_000 -> 250f; remainingMs <= 10_000 -> 500f; else -> 1_000f }
    return minOf(byFraction, bySeconds).toLong().coerceIn(250, 1_000)
}

/** Velocidad del pulso visual: 1000 ms al empezar, 200 ms al final (acelera para meter presión). */
fun tickIntervalMs(fractionElapsed: Float): Long {
    val f = fractionElapsed.coerceIn(0f, 1f)
    return (1_000 - 800 * f * f).toLong().coerceIn(200, 1_000)
}

/** "1:05" (redondea hacia arriba para no mostrar 0:00 antes de tiempo). */
fun clockLabel(remainingMs: Long): String {
    val s = ((remainingMs.coerceAtLeast(0) + 999) / 1000)
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}
