package com.gamenight.design

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NeonTokensTest {
    @Test fun deltaColor_gainOrLoss() {
        assertEquals(Neon.Gain, deltaColor(5))
        assertEquals(Neon.Gain, deltaColor(0))
        assertEquals(Neon.Loss, deltaColor(-1))
    }

    @Test fun motionDurations_shortToLong_withinSpec() {
        assertTrue(NeonMotion.SHORT < NeonMotion.MEDIUM && NeonMotion.MEDIUM < NeonMotion.LONG)
        assertTrue(NeonMotion.SHORT >= 250 && NeonMotion.LONG <= 600)
    }

    @Test fun palette_matchesApprovedSpec() {
        assertEquals(0xFFFF4FD8.toInt(), Neon.Magenta.toArgbInt())
        assertEquals(0xFF3EE0FF.toInt(), Neon.Cyan.toArgbInt())
        assertEquals(0xFFFFD166.toInt(), Neon.Gold.toArgbInt())
    }
}
