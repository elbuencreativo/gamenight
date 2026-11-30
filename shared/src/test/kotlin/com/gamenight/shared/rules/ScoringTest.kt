package com.gamenight.shared.rules

import com.gamenight.shared.model.WinRule
import kotlin.test.Test
import kotlin.test.assertEquals

class ScoringTest {
    @Test fun placements_highest_sharesTiesWithCompetitionRanking() {
        val p = placements(mapOf("a" to 10, "b" to 10, "c" to 4), WinRule.HIGHEST)
        assertEquals(listOf(1, 1, 3), p.map { it.place })
        assertEquals("c", p.last().playerId)
    }

    @Test fun placements_negativeScores() =
        assertEquals(listOf("b", "a"), placements(mapOf("a" to -5, "b" to 2), WinRule.HIGHEST).map { it.playerId })
}
