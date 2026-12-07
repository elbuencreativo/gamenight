package com.gamenight.mobile.ui

import com.gamenight.shared.update.UpdateInfo
import com.gamenight.updater.UpdateUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HomeUpdateBarTest {
    private val info = UpdateInfo(19, "0.11.1", "u", null, null)

    @Test fun available_tapInstalls() = assertEquals(HomeUpdateBar("Nueva versión", "0.11.1", "Instalar", true), homeUpdateBar(UpdateUiState.Available(info)))
    @Test fun needsPermission_tapInstallsAgain() = assertEquals(true, homeUpdateBar(UpdateUiState.NeedsPermission(info))!!.tappable)
    @Test fun downloading_showsProgress_notTappable() = assertEquals(HomeUpdateBar("Descargando", "0.11.1", "…", false), homeUpdateBar(UpdateUiState.Downloading(info)))
    @Test fun failed_retries() = assertEquals(true, homeUpdateBar(UpdateUiState.Failed("x"))!!.tappable)
    @Test fun upToDate_hidden() { assertNull(homeUpdateBar(UpdateUiState.UpToDate)); assertNull(homeUpdateBar(UpdateUiState.Idle)) }
}
