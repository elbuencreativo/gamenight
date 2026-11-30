package com.gamenight.shared.tools

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DiceTest {
    @Test fun eachDieRollsWithinItsSides() {
        val pool = DieKind.entries.toList()
        repeat(200) { seed ->
            val roll = rollDice(pool, 0, Random(seed))!!
            roll.results.forEach { assertTrue(it.value in 1..it.kind.sides, "${it.kind} -> ${it.value}") }
        }
    }

    @Test fun totalAddsModifier() {
        val roll = rollDice(listOf(DieKind.D6, DieKind.D6), -2, Random(1))!!
        assertEquals(roll.results.sumOf { it.value } - 2, roll.total)
        assertEquals(-2, roll.modifier)
    }

    @Test fun emptyPool_cannotRoll() = assertNull(rollDice(emptyList(), 3, Random(0)))

    @Test fun sidesAreStandard() = assertEquals(listOf(4, 6, 8, 10, 12, 20), DieKind.entries.map { it.sides })
}
