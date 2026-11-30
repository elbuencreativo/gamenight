package com.gamenight.tv.ui

import com.gamenight.shared.protocol.TvScreen
import com.gamenight.shared.tools.TimerMode
import com.gamenight.shared.tools.TimerPhase
import com.gamenight.tv.server.TvUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class TransitionTest {
    private fun counter(n: Int) = TvUiState.Showing(TvScreen.Counter(emptyList()), n % 2 == 0)
    private fun timer(ms: Long) = TvUiState.Showing(TvScreen.Timer(TimerMode.FIXED, TimerPhase.RUNNING, ms, 60_000, 1), true)

    @Test fun sameToolWithNewData_sameKey() { assertEquals(screenKey(counter(1)), screenKey(counter(2))); assertEquals(screenKey(timer(5)), screenKey(timer(9))) }
    @Test fun differentTools_differ() =
        assertNotEquals(screenKey(TvUiState.Showing(TvScreen.Dice(emptyList(), 0), true)), screenKey(timer(1)))
    @Test fun waitingAndConfirming_differ() = assertNotEquals(screenKey(TvUiState.Waiting("u", "1234")), screenKey(TvUiState.Confirming("Pixel")))
}
