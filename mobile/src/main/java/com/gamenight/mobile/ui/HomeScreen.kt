package com.gamenight.mobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gamenight.mobile.GameNightApp
import com.gamenight.design.GradientText
import com.gamenight.design.NeonPrimaryButton
import androidx.compose.ui.unit.sp
import com.gamenight.mobile.domain.AppState
import com.gamenight.mobile.link.LinkStatus
import com.gamenight.updater.UpdateUiState

@Composable
fun HomeScreen(app: GameNightApp, state: AppState, nav: Nav) {
    val link by app.tvLink.status.collectAsStateWithLifecycle()
    Page("", nav, actions = {
        IconButton(onClick = { nav.go(Route.Settings) }) { Icon(Icons.Filled.Settings, "Ajustes") }
    }) { pad ->
        PageColumn(pad) {
            GradientText("GameNight", 40.sp)
            AssistChip(onClick = { nav.go(Route.Pair) }, label = { Text(linkLabel(link)) })
            val update by app.updates.state.collectAsStateWithLifecycle()
            (update as? UpdateUiState.Available)?.let {
                AssistChip(onClick = { nav.go(Route.Settings) }, label = { Text("⬆️ Nueva versión ${it.info.versionName}") })
            }
            Spacer(Modifier.height(8.dp))
            val night = state.night
            if (night != null) {
                Text(night.title, style = MaterialTheme.typography.titleLarge)
                NeonPrimaryButton("Continuar noche", { nav.go(routeForState(state)) }, Modifier.fillMaxWidth())
            } else {
                NeonPrimaryButton("Nueva noche", { nav.go(Route.NewNight) }, Modifier.fillMaxWidth())
                FilledTonalButton(onClick = { nav.go(Route.QuickMatch) }, Modifier.fillMaxWidth()) { Text("Partida rápida") }
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { nav.go(Route.Players) }, Modifier.weight(1f)) { Text("Jugadores") }
                OutlinedButton(onClick = { nav.go(Route.Templates) }, Modifier.weight(1f)) { Text("Juegos") }
            }
            OutlinedButton(onClick = { nav.go(Route.History) }, Modifier.fillMaxWidth()) { Text("Historial") }
        }
    }
}

fun linkLabel(s: LinkStatus): String = when (s) {
    LinkStatus.CONNECTED -> "📺 TV conectada"
    LinkStatus.CONNECTING -> "📺 Buscando la TV…"
    LinkStatus.AWAITING_TV_CONFIRMATION -> "📺 Acepta en la TV"
    LinkStatus.REJECTED -> "📺 La TV rechazó la conexión"
    LinkStatus.UNPAIRED -> "📺 Sin emparejar · tocar para emparejar"
}
