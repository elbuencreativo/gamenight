package com.gamenight.design

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SlotMathTest {
    private val ps = listOf("a", "b", "c", "d")

    @Test fun stopRow_landsOnWinnerAfterLoops() {
        val row = slotStopRow(ps, "c", loops = 6)
        assertEquals(6 * 4 + 2, row)
        assertEquals("c", ps[row % ps.size])
    }

    @Test fun reelIsLongEnoughToStop() = assertTrue(slotReel(ps, loops = 6).size > slotStopRow(ps, "d", 6) + 1)

    @Test fun easeOutCubic_endsAtOne_andSlowsDown() {
        assertEquals(1f, slotEase(1f), 0.0001f)
        assertTrue(slotEase(0.5f) > 0.5f)
    }
}
