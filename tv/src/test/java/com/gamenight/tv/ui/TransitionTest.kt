package com.gamenight.tv.ui

import com.gamenight.shared.model.WinRule
import com.gamenight.shared.protocol.TvScreen
import com.gamenight.tv.server.TvUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class TransitionTest {
    private fun board(total: Int) = TvUiState.Showing(TvScreen.Scoreboard("C", "🎲", emptyList(), total, WinRule.HIGHEST), true)

    @Test fun sameScreenWithNewScores_sameKey() = assertEquals(screenKey(board(1)), screenKey(board(9)))
    @Test fun disconnectDoesNotRetransition() = assertEquals(screenKey(board(1)), screenKey(board(1).copy(connected = false)))
    @Test fun rouletteAndScoreboard_differ() =
        assertNotEquals(screenKey(TvUiState.Showing(TvScreen.Roulette("C", "🎲", emptyList(), emptyList()), true)), screenKey(board(1)))
    @Test fun waitingAndConfirming_differ() =
        assertNotEquals(screenKey(TvUiState.Waiting("u", "1234")), screenKey(TvUiState.Confirming("Pixel")))
    @Test fun waitingWithNewCode_sameKey() = assertEquals(screenKey(TvUiState.Waiting("u", "1234")), screenKey(TvUiState.Waiting("v", "9876")))
}
