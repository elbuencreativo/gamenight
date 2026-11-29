package com.gamenight.tv.ui

import com.gamenight.shared.update.UpdateInfo
import com.gamenight.updater.UpdateUiState
import kotlin.test.Test
import kotlin.test.assertEquals

class UpdateLineTest {
    @Test fun idleShowsVersionAndHint() = assertEquals("Versión 0.2.0 · OK: buscar actualización", updateLine(UpdateUiState.Idle, "0.2.0"))
    @Test fun availableOffersInstall() =
        assertEquals("⬆️ Nueva versión 0.3.0 · OK para instalar", updateLine(UpdateUiState.Available(UpdateInfo(3, "0.3.0", "https://x", null, null)), "0.2.0"))
}
