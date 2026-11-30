package com.gamenight.mobile.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gamenight.design.GlassCard
import com.gamenight.design.GradientText
import com.gamenight.design.Neon
import com.gamenight.mobile.GameNightApp
import com.gamenight.mobile.domain.ToolsState
import com.gamenight.mobile.link.LinkStatus
import com.gamenight.updater.UpdateUiState

@Composable
fun HomeScreen(app: GameNightApp, state: ToolsState, nav: Nav) {
    val link by app.tvLink.status.collectAsStateWithLifecycle()
    val update by app.updates.state.collectAsStateWithLifecycle()
    Page("", nav, actions = {
        IconButton(onClick = { nav.go(Route.Settings) }) { Icon(Icons.Filled.Settings, "Ajustes") }
    }) { pad ->
        Column(
            Modifier.padding(pad).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GradientText("GameNight", 40.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = { nav.go(Route.Pair) }, label = { Text(linkLabel(link)) },
                    colors = AssistChipDefaults.assistChipColors(labelColor = Neon.Text))
                (update as? UpdateUiState.Available)?.let {
                    AssistChip(onClick = { nav.go(Route.Settings) }, label = { Text("⬆️ ${it.info.versionName}") },
                        colors = AssistChipDefaults.assistChipColors(labelColor = Neon.Text))
                }
            }
            Spacer(Modifier.height(4.dp))
            ToolCard("🔢", "Contador de puntos",
                if (state.counter.started) "Partida en curso · ${state.counter.players.size} jugadores" else "Suma y resta puntos; la TV muestra la tabla") {
                nav.go(if (state.counter.started) Route.Counter else Route.CounterSetup)
            }
            ToolCard("🎰", "Primer jugador", "Tragaperras en la TV para ver quién empieza") { nav.go(Route.FirstPlayer) }
            ToolCard("🎲", "Tirar dados", "Arma tu grupo de dados y lánzalos en la TV") { nav.go(Route.Dice) }
            ToolCard("⏳", "Reloj de turno", "Cuenta regresiva fija o aleatoria con buzzer") { nav.go(Route.Timer) }
        }
    }
}

@Composable
private fun ToolCard(emoji: String, title: String, detail: String, onClick: () -> Unit) {
    GlassCard(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, fontSize = 34.sp)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge, color = Neon.Text)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = Neon.Muted)
            }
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
