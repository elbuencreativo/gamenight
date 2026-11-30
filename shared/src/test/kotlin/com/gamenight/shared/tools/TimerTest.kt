package com.gamenight.shared.tools

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TimerTest {
    @Test fun randomTurn_between15And45Seconds() {
        repeat(500) { seed -> assertTrue(randomTurnMs(Random(seed)) in 15_000L..45_000L) }
    }

    @Test fun tickInterval_speedsUpAsTimeRunsOut() {
        assertEquals(1_000L, tickIntervalMs(0f))
        assertEquals(200L, tickIntervalMs(1f))
        assertTrue(tickIntervalMs(0.5f) in 201L..999L)
        assertTrue(tickIntervalMs(0.8f) < tickIntervalMs(0.3f))
    }

    @Test fun fixedMode_ticksOnlyLast10Seconds() {
        assertEquals(false, shouldTick(TimerMode.FIXED, remainingMs = 30_000, totalMs = 60_000))
        assertEquals(true, shouldTick(TimerMode.FIXED, remainingMs = 9_000, totalMs = 60_000))
        assertEquals(true, shouldTick(TimerMode.RANDOM, remainingMs = 30_000, totalMs = 40_000))
    }

    @Test fun tickTock_everySecond_alternating() {
        assertEquals(1_000L, TICK_PERIOD_MS)
        assertEquals(false, isTock(0)); assertEquals(true, isTock(1)); assertEquals(false, isTock(2))
    }

    @Test fun clockLabel() {
        assertEquals("1:05", clockLabel(65_000)); assertEquals("0:09", clockLabel(8_100)); assertEquals("0:00", clockLabel(0))
    }
}
