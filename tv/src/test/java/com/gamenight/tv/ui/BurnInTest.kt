package com.gamenight.tv.ui

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BurnInTest {
    @Test fun columns() { assertEquals(1, columnsFor(4)); assertEquals(2, columnsFor(5)); assertEquals(2, columnsFor(8)); assertEquals(3, columnsFor(9)) }

    @Test fun offsetsStayWithin4px_andCycle() {
        (0 until 16).map(::burnInOffset).forEach { assertTrue(abs(it.x) <= 4 && abs(it.y) <= 4) }
        assertEquals(burnInOffset(0), burnInOffset(8))
        assertEquals(8, (0 until 8).map(::burnInOffset).toSet().size)
    }

    @Test fun pointsToWin_onlyForHighestWithTarget() {
        assertEquals(3, pointsToWin(7, 10, highest = true))
        assertEquals(null, pointsToWin(7, null, highest = true))
        assertEquals(null, pointsToWin(7, 10, highest = false))
        assertEquals(null, pointsToWin(12, 10, highest = true))
    }
}
