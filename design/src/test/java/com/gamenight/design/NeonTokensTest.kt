package com.gamenight.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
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
        assertEquals(0xFF0F0C1D.toInt(), Neon.Bg0.toArgbInt())
    }

    /** Todo texto del sistema llega a 4,5:1 sobre las tres superficies, y el del botón sobre el acento. */
    @Test fun text_hasEnoughContrast() {
        fun ratio(a: Color, b: Color): Float {
            val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
            return (hi + 0.05f) / (lo + 0.05f)
        }
        for (bg in listOf(Neon.Bg0, Neon.Bg1, Neon.Bg2)) for (t in listOf(Neon.Text, Neon.Muted, Neon.Magenta, Neon.Gain, Neon.Loss))
            assertTrue(ratio(t, bg) >= 4.5f, "$t sobre $bg: ${ratio(t, bg)}")
        assertTrue(ratio(Neon.OnMagenta, Neon.Magenta) >= 4.5f)
        for (c in listOf(0xFFFF4FD8, 0xFF3EE0FF, 0xFF3DFFA8, 0xFFFFD166, 0xFF7C5CFF, 0xFFFF4F6A, 0xFFF76B15, 0xFF0090FF, 0xFF46A758, 0xFFD6409F))
            assertTrue(ratio(onColor(Color(c)), Color(c)) >= 3f, "número sobre ${c.toString(16)}")
    }
}
