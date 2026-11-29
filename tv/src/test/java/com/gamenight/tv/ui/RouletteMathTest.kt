package com.gamenight.tv.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RouletteMathTest {
    @Test fun lands_onWinnerSectorCenter() {
        // 90° por sector, sector 0 empieza arriba y avanza en sentido horario; la rueda gira en sentido horario.
        // Centro de "c" = 2*90+45 = 225°, así que la rueda debe quedar girada 360-225 = 135°.
        val ps = listOf("a", "b", "c", "d")
        val angle = rouletteTargetAngle(ps, "c", turns = 5)
        assertEquals(135f, ((angle % 360f) + 360f) % 360f, 0.01f)
        assertTrue(angle >= 5 * 360f)
    }

    @Test fun twoPlayers_firstSector() {
        val angle = rouletteTargetAngle(listOf("a", "b"), "a", turns = 4)
        assertEquals(270f, ((angle % 360f) + 360f) % 360f, 0.01f)
    }
}

class SectorUnderPointerTest {
    @Test fun atRestFirstSectorIsUnderPointer() = kotlin.test.assertEquals(0, sectorUnderPointer(0f, 4))
    @Test fun targetAngleLandsOnWinner() {
        val ps = listOf("a", "b", "c", "d", "e")
        ps.forEachIndexed { i, id -> kotlin.test.assertEquals(i, sectorUnderPointer(rouletteTargetAngle(ps, id, turns = 6), ps.size)) }
    }
}
