package com.gamenight.shared.rules

import com.gamenight.shared.model.ScoreEvent
import com.gamenight.shared.model.WinRule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ScoringTest {
    @Test fun clampedDelta_allowsNegativeWhenEnabled() = assertEquals(-5, clampedDelta(3, -5, allowNegative = true))
    @Test fun clampedDelta_stopsAtZeroWhenDisabled() = assertEquals(-3, clampedDelta(3, -5, allowNegative = false))
    @Test fun clampedDelta_atZeroSubtract_isZero() = assertEquals(0, clampedDelta(0, -1, allowNegative = false))
    @Test fun clampedDelta_positiveUnchanged() = assertEquals(10, clampedDelta(0, 10, allowNegative = false))

    @Test fun totals_sumsEventsAndIncludesPlayersWithoutEvents() {
        val ev = listOf(ScoreEvent("1", "m", "a", 5, 0), ScoreEvent("2", "m", "a", 1, 1), ScoreEvent("3", "m", "b", -2, 2))
        assertEquals(mapOf("a" to 6, "b" to -2, "c" to 0), totals(listOf("a", "b", "c"), ev))
    }

    @Test fun placements_highest_sharesTiesWithCompetitionRanking() {
        val p = placements(mapOf("a" to 10, "b" to 10, "c" to 4), WinRule.HIGHEST)
        assertEquals(listOf(1, 1, 3), p.map { it.place })
        assertEquals("c", p.last().playerId)
    }

    @Test fun placements_lowest_lowestWins() =
        assertEquals("c", placements(mapOf("a" to 10, "b" to 7, "c" to 2), WinRule.LOWEST).first().playerId)

    @Test fun targetReached_nullTarget_false() = assertFalse(targetReached(mapOf("a" to 999), null))
    @Test fun targetReached_atOrAbove_true() = assertTrue(targetReached(mapOf("a" to 9, "b" to 10), 10))
}
