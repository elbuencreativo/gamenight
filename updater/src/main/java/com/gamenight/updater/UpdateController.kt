package com.gamenight.updater

import com.gamenight.shared.update.UpdateInfo
import com.gamenight.shared.update.UpdateStatus
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Origen de actualizaciones (GitHub en la app, falso en pruebas). */
interface UpdateSource {
    suspend fun check(currentCode: Int): UpdateStatus
    /** APK descargado y verificado, o null si falló la red o el checksum. */
    suspend fun download(info: UpdateInfo): File?
    fun canInstall(): Boolean
    fun openInstallPermission()
    fun install(apk: File): Boolean
}

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data object UpToDate : UpdateUiState
    data class Available(val info: UpdateInfo) : UpdateUiState
    data class NeedsPermission(val info: UpdateInfo) : UpdateUiState
    data class Downloading(val info: UpdateInfo) : UpdateUiState
    data class Installing(val info: UpdateInfo) : UpdateUiState
    data class Failed(val message: String) : UpdateUiState
}

/** Buscar e instalar actualizaciones; lo usan el celular (Ajustes) y la TV (OK en la pantalla de espera). */
class UpdateController(private val source: UpdateSource, val currentCode: Int, private val scope: CoroutineScope) {
    private val _state = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    fun check() {
        if (_state.value is UpdateUiState.Checking || _state.value is UpdateUiState.Downloading) return
        _state.value = UpdateUiState.Checking
        scope.launch {
            _state.value = when (val s = source.check(currentCode)) {
                UpdateStatus.UpToDate -> UpdateUiState.UpToDate
                is UpdateStatus.Available -> UpdateUiState.Available(s.info)
                UpdateStatus.Failed -> UpdateUiState.Failed("No se pudo consultar GitHub")
            }
        }
    }

    fun install() {
        val info = when (val s = _state.value) {
            is UpdateUiState.Available -> s.info
            is UpdateUiState.NeedsPermission -> s.info
            else -> return
        }
        if (!source.canInstall()) {
            _state.value = UpdateUiState.NeedsPermission(info)
            source.openInstallPermission()
            return
        }
        _state.value = UpdateUiState.Downloading(info)
        scope.launch {
            val apk = source.download(info)
            _state.value = when {
                apk == null -> UpdateUiState.Failed("La descarga falló o no pasó la verificación")
                source.install(apk) -> UpdateUiState.Installing(info)
                else -> UpdateUiState.Failed("El instalador no se pudo abrir")
            }
        }
    }
}
