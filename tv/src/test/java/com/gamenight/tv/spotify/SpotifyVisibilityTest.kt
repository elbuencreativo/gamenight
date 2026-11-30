package com.gamenight.tv.spotify

import com.gamenight.shared.protocol.TvScreen
import com.gamenight.shared.tools.TimerMode
import com.gamenight.shared.tools.TimerPhase
import com.gamenight.tv.server.TvUiState
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SpotifyVisibilityTest {
    private fun show(s: TvScreen) = TvUiState.Showing(s, true)

    @Test fun counterDiceTimerAndConnectedWaiting_visible() {
        listOf(show(TvScreen.Counter(emptyList())), show(TvScreen.Dice(emptyList(), 0)),
            show(TvScreen.Timer(TimerMode.FIXED, TimerPhase.READY, 1, 1, 0)), TvUiState.Waiting("u", "1234", "Celular conectado"))
            .forEach { assertTrue(spotifyCardVisible(it, true), "$it") }
    }
    @Test fun slotAndPodium_hidden() {
        listOf(show(TvScreen.FirstPlayer(emptyList())), show(TvScreen.Podium("x", emptyList()))).forEach { assertFalse(spotifyCardVisible(it, true)) }
    }
    @Test fun pairingScreen_hidden() = assertFalse(spotifyCardVisible(TvUiState.Waiting("u", "1234"), true))
    @Test fun disabled_hidden() = assertFalse(spotifyCardVisible(show(TvScreen.Counter(emptyList())), false))
}
