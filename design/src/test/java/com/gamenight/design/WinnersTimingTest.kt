package com.gamenight.design

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WinnersTimingTest {
    @Test fun lastPlaceFirst_winnerLast() {
        val t = rankRevealTimes(4) // índice 0 = ganador
        assertEquals(400L, t[3]); assertTrue(t[3] < t[2] && t[2] < t[1] && t[1] < t[0])
        assertEquals(400L + 3 * 650 + 700, t[0])
    }
    @Test fun manyPlayers_fitInPodiumTime() = assertTrue(rankRevealTimes(12)[0] <= 6_000L)
    @Test fun dice_revealTimeGrowsWithDice() = assertTrue(diceRevealMs(4) > diceRevealMs(1))
}
