package com.gamenight.tv.spotify

import com.gamenight.shared.protocol.TvScreen
import com.gamenight.tv.server.TvUiState
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SpotifyVisibilityTest {
    private val idle = TvUiState.Showing(TvScreen.NightIdle("S", emptyList(), null), connected = true)

    @Test fun idleAndScoreboard_visible() {
        assertTrue(spotifyCardVisible(idle, showSpotify = true))
        val board = TvUiState.Showing(TvScreen.Scoreboard("C", "🎲", emptyList(), null, com.gamenight.shared.model.WinRule.HIGHEST), true)
        assertTrue(spotifyCardVisible(board, showSpotify = true))
    }

    @Test fun disabled_hidden() = assertFalse(spotifyCardVisible(idle, showSpotify = false))

    @Test fun roulettePodiumChampion_hidden() {
        listOf(TvScreen.Roulette("U", "🃏", emptyList(), emptyList()), TvScreen.Podium("U", emptyList()), TvScreen.Champion("S", emptyList(), 1, 1))
            .forEach { assertFalse(spotifyCardVisible(TvUiState.Showing(it, true), true)) }
    }

    @Test fun waiting_hidden() = assertFalse(spotifyCardVisible(TvUiState.Waiting("u", "1234"), true))
}
