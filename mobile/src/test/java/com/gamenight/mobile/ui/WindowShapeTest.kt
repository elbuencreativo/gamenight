package com.gamenight.mobile.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class WindowShapeTest {
    private fun kind(w: Int, h: Int, smallest: Int = minOf(w, h)) = WindowShape(w, h, smallest).let { it.tablet to it.twoPane }

    @Test fun phonesKeepThePhoneLayout_evenSideways() {
        assertEquals(false to false, kind(411, 914))
        assertEquals(false to false, kind(914, 411))
    }

    @Test fun tablets_useTwoPanesOnlySideways() {
        assertEquals(true to true, kind(1280, 800))
        assertEquals(true to false, kind(800, 1280))
        assertEquals(true to true, kind(960, 552, smallest = 600)) // 8 pulgadas, sin contar las barras del sistema
        assertEquals(true to false, kind(600, 960))
        assertEquals(false to false, kind(640, 480)) // media pantalla en multiventana
    }
}
