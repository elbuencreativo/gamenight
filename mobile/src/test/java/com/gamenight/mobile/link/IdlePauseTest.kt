package com.gamenight.mobile.link

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class IdlePauseTest {
    private val status = MutableStateFlow(LinkStatus.CONNECTED)
    private val foreground = MutableStateFlow(true)
    private var pauses = 0

    private fun kotlinx.coroutines.test.TestScope.watch() =
        backgroundScope.pauseWhenIdle(status, foreground, graceMs = 120_000) { pauses++ }

    @Test fun backgroundAndDisconnected_pausesAfterGrace() = runTest {
        watch(); foreground.value = false; status.value = LinkStatus.CONNECTING; runCurrent()
        advanceTimeBy(119_000); assertEquals(0, pauses)
        advanceTimeBy(2_000); assertEquals(1, pauses)
    }

    @Test fun reconnectsDuringGrace_noPause() = runTest {
        watch(); foreground.value = false; status.value = LinkStatus.CONNECTING; runCurrent()
        advanceTimeBy(60_000); status.value = LinkStatus.CONNECTED; runCurrent()
        advanceTimeBy(200_000); assertEquals(0, pauses)
    }

    @Test fun connectedInBackground_neverPauses() = runTest {
        watch(); foreground.value = false; runCurrent()
        advanceTimeBy(3_600_000); assertEquals(0, pauses)
    }

    @Test fun disconnectedInForeground_neverPauses() = runTest {
        watch(); status.value = LinkStatus.CONNECTING; runCurrent()
        advanceTimeBy(3_600_000); assertEquals(0, pauses)
    }
}
