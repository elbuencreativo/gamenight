package com.gamenight.updater

import com.gamenight.shared.update.UpdateInfo
import com.gamenight.shared.update.UpdateStatus
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

private class FakeSource(
    var status: UpdateStatus,
    var downloaded: File? = File("update.apk"),
    var canInstall: Boolean = true,
) : UpdateSource {
    var installs = 0
    var permissionOpened = 0
    override suspend fun check(currentCode: Int) = status
    override suspend fun download(info: UpdateInfo) = downloaded
    override fun canInstall() = canInstall
    override fun openInstallPermission() { permissionOpened++ }
    override fun install(apk: File): Boolean { installs++; return true }
}

@OptIn(ExperimentalCoroutinesApi::class)
class UpdateControllerTest {
    private val info = UpdateInfo(3, "0.3.0", "https://x/a.apk", null, "Notas")

    @Test fun check_upToDate() = runTest {
        val c = UpdateController(FakeSource(UpdateStatus.UpToDate), currentCode = 2, scope = backgroundScope)
        c.check(); runCurrent()
        assertEquals(UpdateUiState.UpToDate, c.state.value)
    }

    @Test fun check_available() = runTest {
        val c = UpdateController(FakeSource(UpdateStatus.Available(info)), 2, backgroundScope)
        c.check(); runCurrent()
        assertEquals(UpdateUiState.Available(info), c.state.value)
    }

    @Test fun check_failed() = runTest {
        val c = UpdateController(FakeSource(UpdateStatus.Failed), 2, backgroundScope)
        c.check(); runCurrent()
        assertEquals(UpdateUiState.Failed("No se pudo consultar GitHub"), c.state.value)
    }

    @Test fun install_withoutPermission_opensSettingsAndWaits() = runTest {
        val src = FakeSource(UpdateStatus.Available(info), canInstall = false)
        val c = UpdateController(src, 2, backgroundScope)
        c.check(); runCurrent(); c.install(); runCurrent()
        assertEquals(UpdateUiState.NeedsPermission(info), c.state.value)
        assertEquals(1, src.permissionOpened); assertEquals(0, src.installs)
    }

    @Test fun install_downloadsAndInstalls() = runTest {
        val src = FakeSource(UpdateStatus.Available(info))
        val c = UpdateController(src, 2, backgroundScope)
        c.check(); runCurrent(); c.install(); runCurrent()
        assertEquals(1, src.installs)
        assertEquals(UpdateUiState.Installing(info), c.state.value)
    }

    @Test fun install_badChecksumOrNetwork_fails() = runTest {
        val src = FakeSource(UpdateStatus.Available(info), downloaded = null)
        val c = UpdateController(src, 2, backgroundScope)
        c.check(); runCurrent(); c.install(); runCurrent()
        assertEquals(UpdateUiState.Failed("La descarga falló o no pasó la verificación"), c.state.value)
        assertEquals(0, src.installs)
    }

    @Test fun install_whenNothingAvailable_isNoOp() = runTest {
        val src = FakeSource(UpdateStatus.UpToDate)
        val c = UpdateController(src, 2, backgroundScope)
        c.install(); runCurrent()
        assertEquals(UpdateUiState.Idle, c.state.value)
    }
}
