package com.gamenight.shared.rules

import com.gamenight.shared.model.Placement
import com.gamenight.shared.model.WinRule

/** Ranking de competencia: los empates comparten lugar y el siguiente salta (1, 1, 3). */
fun placements(totals: Map<String, Int>, winRule: WinRule): List<Placement> {
    val ordered = totals.entries.sortedWith(
        compareBy<Map.Entry<String, Int>> { if (winRule == WinRule.HIGHEST) -it.value else it.value }.thenBy { it.key },
    )
    return ordered.map { e -> Placement(e.key, ordered.indexOfFirst { it.value == e.value } + 1, e.value) }
}
