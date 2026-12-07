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

    @Test fun tickTock_alternates() {
        assertEquals(false, isTock(0)); assertEquals(true, isTock(1)); assertEquals(false, isTock(2))
    }

    @Test fun tickSpeedsUpTowardTheEnd() {
        assertEquals(1_000L, tickIntervalAt(remainingMs = 60_000, totalMs = 60_000)) // empieza a 1 por segundo
        assertEquals(1_000L, tickIntervalAt(30_000, 60_000))                         // primera mitad, igual
        assertTrue(tickIntervalAt(20_000, 60_000) in 251L..999L)                     // segunda mitad, acelera
        assertTrue(tickIntervalAt(8_000, 60_000) <= 500L)                            // últimos 10 s, rápido
        assertEquals(250L, tickIntervalAt(1_000, 60_000))                            // al final, 4 por segundo
        assertTrue(tickIntervalAt(15_000, 60_000) < tickIntervalAt(25_000, 60_000))
    }

    @Test fun shortRandomTurn_alsoAccelerates() {
        assertTrue(tickIntervalAt(4_000, 20_000) <= 500L)
        assertEquals(1_000L, tickIntervalAt(20_000, 20_000))
    }

    @Test fun clockLabel() {
        assertEquals("1:05", clockLabel(65_000)); assertEquals("0:09", clockLabel(8_100)); assertEquals("0:00", clockLabel(0))
    }
}
