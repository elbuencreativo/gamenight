package com.gamenight.shared.protocol

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PairingTest {
    @Test fun pairUri_roundTrip() {
        val i = PairInfo("192.168.1.20", 47800, "abc_-123")
        assertEquals("gamenight://pair?host=192.168.1.20&port=47800&token=abc_-123", buildPairUri(i))
        assertEquals(i, parsePairUri(buildPairUri(i)))
    }

    @Test fun parsePairUri_rejectsOtherSchemesAndMissingParts() {
        assertNull(parsePairUri("https://pair?host=x&port=1&token=t"))
        assertNull(parsePairUri("gamenight://pair?host=%&port=1&token=t"))
        assertNull(parsePairUri("gamenight://pair?host=x&token=t"))
        assertNull(parsePairUri("gamenight://pair?host=x&port=abc&token=t"))
    }

    @Test fun backoff_doublesAndCapsAt10s() =
        assertEquals(listOf(1000L, 2000L, 4000L, 8000L, 10000L, 10000L), (0..5).map(::backoffDelayMs))
}
