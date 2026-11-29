package com.gamenight.mobile.domain

import com.gamenight.shared.model.Match
import com.gamenight.shared.model.MatchRules
import com.gamenight.shared.model.MatchStatus
import com.gamenight.shared.model.Night
import com.gamenight.shared.model.Placement
import com.gamenight.shared.model.Player
import com.gamenight.shared.model.ScoreEvent
import com.gamenight.shared.model.WinRule
import com.gamenight.shared.protocol.TvScreen
import com.gamenight.shared.rules.RouletteDraw
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class TvScreenMapperTest {
    private val players = listOf(Player("a", "Ana", 1, "🦊"), Player("b", "Leo", 2, "🐻")).associateBy { it.id }
    private val night = Night("n", "Sábado", startedAt = 0, playerIds = listOf("a", "b"))
    private fun match(status: MatchStatus, rule: WinRule = WinRule.HIGHEST) =
        Match("m", "n", "t", "Catan", "🏝️", MatchRules(listOf(1, 5, 10), rule, 10, false), listOf("a", "b"), "a", 0, status = status)
    private val base = AppState(night = night, players = players)

    @Test fun noNight_null() = assertNull(toTvScreen(AppState(players = players)))

    @Test fun openNightNoMatch_nightIdle() {
        val s = assertIs<TvScreen.NightIdle>(toTvScreen(base))
        assertEquals("Sábado", s.title); assertEquals(2, s.standings.size); assertNull(s.lastMatch)
    }

    @Test fun setupWithDraw_roulette_withExcluded() {
        val m = match(MatchStatus.SETUP)
        val s = assertIs<TvScreen.Roulette>(toTvScreen(base.copy(matches = listOf(m), current = m, draw = RouletteDraw(listOf("b"), listOf("a")))))
        assertEquals(listOf("a"), s.excluded); assertEquals(2, s.players.size)
        assertNull(s.winnerId)
    }

    @Test fun roulette_carriesPendingWinner() {
        val m = match(MatchStatus.SETUP)
        val s = assertIs<TvScreen.Roulette>(toTvScreen(base.copy(matches = listOf(m), current = m,
            draw = RouletteDraw(listOf("b"), listOf("a")), pendingStarterId = "b")))
        assertEquals("b", s.winnerId)
    }

    @Test fun roulette_carriesGameImage() {
        val m = match(MatchStatus.SETUP).copy(gameImageUrl = "https://img/x.jpg")
        val s = assertIs<TvScreen.Roulette>(toTvScreen(base.copy(matches = listOf(m), current = m, draw = RouletteDraw(listOf("a", "b"), emptyList()))))
        assertEquals("https://img/x.jpg", s.gameImage)
    }

    @Test fun playing_scoreboard_rowsOrderedByPlace_lowestRule() {
        val m = match(MatchStatus.PLAYING, WinRule.LOWEST)
        val ev = listOf(ScoreEvent("1", "m", "a", 7, 0), ScoreEvent("2", "m", "b", 2, 1))
        val s = assertIs<TvScreen.Scoreboard>(toTvScreen(base.copy(matches = listOf(m), current = m, events = ev)))
        assertEquals(listOf("b", "a"), s.rows.map { it.player.id })
        assertEquals(WinRule.LOWEST, s.winRule); assertEquals(10, s.target)
    }

    @Test fun lastPodium_takesPrecedenceOverIdle() {
        val m = match(MatchStatus.FINISHED)
        val podium = listOf(Placement("a", 1, 10), Placement("b", 2, 4))
        val s = assertIs<TvScreen.Podium>(toTvScreen(base.copy(matches = listOf(m), results = mapOf("m" to podium), lastPodium = podium)))
        assertEquals("Catan", s.gameName); assertEquals("a", s.placements.first().player.id)
    }

    @Test fun showChampion_takesPrecedence_andComputesDuration() {
        val m = match(MatchStatus.FINISHED)
        val ended = night.copy(endedAt = 130 * 60_000L)
        val s = assertIs<TvScreen.Champion>(toTvScreen(base.copy(night = ended, matches = listOf(m),
            results = mapOf("m" to listOf(Placement("a", 1, 10), Placement("b", 2, 4))), showChampion = true)))
        assertEquals(130, s.durationMinutes); assertEquals(1, s.matchCount)
        assertEquals("a", s.standings.first().player.id)
    }
}
