package com.gamenight.shared.rules

import com.gamenight.shared.model.Placement
import kotlin.test.Test
import kotlin.test.assertEquals

class StandingsTest {
    private fun p(id: String, place: Int) = Placement(id, place, 0)

    @Test fun orderedByWinsThenPodiums() {
        val s = nightStandings(listOf("ana", "leo", "caro"), listOf(
            listOf(p("ana", 1), p("leo", 2), p("caro", 3)),
            listOf(p("leo", 1), p("ana", 2), p("caro", 3)),
            listOf(p("ana", 1), p("caro", 2), p("leo", 3))))
        assertEquals(listOf("ana", "leo", "caro"), s.map { it.playerId })
        assertEquals(listOf(2, 1, 0), s.map { it.wins })
        assertEquals(listOf("ana"), s.champions())
    }

    @Test fun fullTie_sharesChampion() {
        val s = nightStandings(listOf("a", "b"), listOf(listOf(p("a", 1), p("b", 2)), listOf(p("b", 1), p("a", 2))))
        assertEquals(setOf("a", "b"), s.champions().toSet())
    }

    @Test fun tiedMatchPlaces_bothCountAsWins() {
        val s = nightStandings(listOf("a", "b", "c"), listOf(listOf(p("a", 1), p("b", 1), p("c", 3))))
        assertEquals(1, s.first { it.playerId == "b" }.wins)
    }

    @Test fun playerWithoutMatches_listedWithZeros() {
        val s = nightStandings(listOf("a", "z"), listOf(listOf(p("a", 1))))
        assertEquals(Standing("z", 0, 0, 0, 2), s.last())
    }

    @Test fun noMatches_noChampion() =
        assertEquals(emptyList(), nightStandings(listOf("a", "b"), emptyList()).champions())
}
