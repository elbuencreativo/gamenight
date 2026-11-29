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

class UpdateBadgeTest {
    @Test fun availableShowsBadge() =
        assertEquals("⬆️ Versión 0.4.0 disponible · pulsa OK", updateBadge(UpdateUiState.Available(UpdateInfo(5, "0.4.0", "https://x", null, null))))
    @Test fun nothingAvailable_noBadge() = assertEquals(null, updateBadge(UpdateUiState.UpToDate))
    @Test fun downloading_showsProgress() =
        assertEquals("Descargando 0.4.0…", updateBadge(UpdateUiState.Downloading(UpdateInfo(5, "0.4.0", "https://x", null, null))))
}
