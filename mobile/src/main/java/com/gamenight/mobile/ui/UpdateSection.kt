package com.gamenight.mobile.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gamenight.updater.UpdateController
import com.gamenight.updater.UpdateUiState
import com.gamenight.updater.installedVersionName

@Composable
fun UpdateSection(updates: UpdateController) {
    val context = LocalContext.current
    val s by updates.state.collectAsStateWithLifecycle()
    Column {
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
            is UpdateUiState.Available, is UpdateUiState.NeedsPermission ->
                Button(onClick = updates::install, modifier = Modifier.fillMaxWidth()) { Text("Instalar") }
            UpdateUiState.Checking, is UpdateUiState.Downloading, is UpdateUiState.Installing -> Unit
            else -> OutlinedButton(onClick = updates::check, modifier = Modifier.fillMaxWidth()) { Text("Buscar actualización") }
        }
    }
}
