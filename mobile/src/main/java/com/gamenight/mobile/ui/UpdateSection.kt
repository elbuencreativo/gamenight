package com.gamenight.mobile.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gamenight.updater.UpdateController
import com.gamenight.updater.UpdateUiState
import com.gamenight.updater.installedVersionName

@Composable
fun UpdateSection(updates: UpdateController) {
    val context = LocalContext.current
    val s by updates.state.collectAsStateWithLifecycle()
    Column(Modifier.padding(top = 16.dp)) {
        Text("Actualización", style = MaterialTheme.typography.titleMedium)
        Text("Versión instalada ${installedVersionName(context)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            when (val st = s) {
                UpdateUiState.Idle -> ""
                UpdateUiState.Checking -> "Buscando…"
                UpdateUiState.UpToDate -> "Tienes la última versión."
                is UpdateUiState.Available -> "Nueva versión ${st.info.versionName}" + (st.info.notes?.let { ": $it" } ?: "")
                is UpdateUiState.NeedsPermission -> "Permite instalar apps desde GameNight y vuelve a tocar Instalar."
                is UpdateUiState.Downloading -> "Descargando ${st.info.versionName}…"
                is UpdateUiState.Installing -> "Abriendo el instalador…"
                is UpdateUiState.Failed -> st.message
            },
        )
        when (s) {
            is UpdateUiState.Available, is UpdateUiState.NeedsPermission -> TextButton(onClick = updates::install) { Text("Instalar") }
            UpdateUiState.Checking, is UpdateUiState.Downloading, is UpdateUiState.Installing -> Unit
            else -> TextButton(onClick = updates::check) { Text("Buscar actualización") }
        }
    }
}
