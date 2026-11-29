package com.gamenight.shared.rules

import com.gamenight.shared.model.Placement
import com.gamenight.shared.model.ScoreEvent
import com.gamenight.shared.model.WinRule

/** El cambio que de verdad se aplica: sin negativos, el total no baja de 0. */
fun clampedDelta(current: Int, delta: Int, allowNegative: Boolean): Int =
    if (!allowNegative && current + delta < 0) -current else delta

fun totals(playerIds: List<String>, events: List<ScoreEvent>): Map<String, Int> {
    val sums = events.groupBy { it.playerId }.mapValues { (_, e) -> e.sumOf { it.delta } }
    return playerIds.associateWith { sums[it] ?: 0 }
}

/** Ranking de competencia: los empates comparten lugar y el siguiente salta (1, 1, 3). */
fun placements(totals: Map<String, Int>, winRule: WinRule): List<Placement> {
    val ordered = totals.entries.sortedWith(
        compareBy<Map.Entry<String, Int>> { if (winRule == WinRule.HIGHEST) -it.value else it.value }.thenBy { it.key },
    )
    return ordered.map { e ->
        val place = ordered.indexOfFirst { it.value == e.value } + 1
        Placement(e.key, place, e.value)
    }
}

fun targetReached(totals: Map<String, Int>, target: Int?): Boolean =
    target != null && totals.values.any { it >= target }
