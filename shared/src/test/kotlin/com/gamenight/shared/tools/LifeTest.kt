package com.gamenight.shared.tools

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LifeTest {
    private fun game(n: Int = 4, start: Int = 40) = newLifeGame(List(n) { "" }, List(n) { 0xFF000000 + it }, start)

    @Test fun newGame_defaultNamesStartLifeAndZeroCommanderDamage() {
        val g = newLifeGame(listOf("Fercho", "", "Junes"), listOf(1, 2, 3), 40)
        assertEquals(listOf("Fercho", "Jugador 2", "Junes"), g.players.map { it.name })
        assertEquals(listOf(40, 40, 40), g.players.map { it.life })
        assertEquals(listOf(0, 0, 0), g.players[1].commander)
    }

    @Test fun normalDamageOnlyChangesLife() {
        val g = game().change(0, -7, from = null)
        assertEquals(33, g.players[0].life)
        assertEquals(listOf(0, 0, 0, 0), g.players[0].commander)
    }

    @Test fun commanderDamageAlsoSubtractsLife() {
        val g = game().change(0, 5, from = 1)
        assertEquals(35, g.players[0].life)
        assertEquals(5, g.players[0].commander[1])
    }

    @Test fun undoingCommanderDamageGivesLifeBack_neverBelowZeroDamage() {
        val g = game().change(0, 5, from = 1).change(0, -2, from = 1)
        assertEquals(37, g.players[0].life); assertEquals(3, g.players[0].commander[1])
        val h = g.change(0, -10, from = 1) // solo se puede deshacer lo que hubo
        assertEquals(40, h.players[0].life); assertEquals(0, h.players[0].commander[1])
    }

    @Test fun eliminatedAtZeroLife() {
        val g = game(2, 20).change(1, -20, from = null)
        assertEquals("Sin vida", g.eliminationReason(1))
        assertNull(g.eliminationReason(0))
    }

    @Test fun eliminatedAt21FromOneCommander_notSummedAcrossCommanders() {
        val g = game().change(0, 12, from = 1).change(0, 12, from = 2)
        assertNull(g.eliminationReason(0)) // 12 + 12 de comandantes distintos no elimina
        val h = g.change(0, 9, from = 1)
        assertEquals("21 de comandante de Jugador 2", h.eliminationReason(0))
    }

    @Test fun ownCommanderSlotIgnored() = assertEquals(game().players[0].life, game().change(0, 5, from = 0).players[0].life)
}
