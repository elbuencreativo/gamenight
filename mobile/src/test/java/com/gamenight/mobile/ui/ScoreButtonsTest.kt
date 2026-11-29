package com.gamenight.mobile.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class GameLabelsTest {
    @Test fun playersLabel_variants() {
        assertEquals("3–4 jugadores", playersLabel(3, 4))
        assertEquals("2 jugadores", playersLabel(2, 2))
        assertEquals(null, playersLabel(null, null))
    }
}

class IpInputTest {
    @Test fun validIp() = kotlin.test.assertTrue(isIpv4("192.168.1.20"))
    @Test fun incompleteOrOutOfRange() {
        kotlin.test.assertFalse(isIpv4("192.168.1"))
        kotlin.test.assertFalse(isIpv4("300.1.1.1"))
        kotlin.test.assertFalse(isIpv4("1..1.1"))
        kotlin.test.assertFalse(isIpv4(""))
    }
}

class FitsTest {
    private val t = com.gamenight.shared.model.GameTemplate("t", "Juego", "🎲", minPlayers = 3, maxPlayers = 5)
    @Test fun inRange() = kotlin.test.assertTrue(fits(t, 4))
    @Test fun outOfRange() { kotlin.test.assertFalse(fits(t, 2)); kotlin.test.assertFalse(fits(t, 6)) }
    @Test fun noData_alwaysFits() = kotlin.test.assertTrue(fits(com.gamenight.shared.model.GameTemplate("u", "x", "🎲"), 9))
}
