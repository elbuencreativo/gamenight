package com.gamenight.mobile.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.mobile.GameNightApp
import com.gamenight.mobile.domain.AppState
import com.gamenight.mobile.domain.standings
import com.gamenight.shared.rules.champions
import kotlinx.coroutines.launch

@Composable
fun NightScreen(app: GameNightApp, state: AppState, nav: Nav) {
    val scope = rememberCoroutineScope()
    val c = app.controller
    var confirmClose by remember { mutableStateOf(false) }
    var addingPlayer by remember { mutableStateOf(false) }
    val night = state.night
    if (night == null) { LaunchedEffect(Unit) { nav.reset() }; return }
    val standings = state.standings()

    if (state.showChampion) {
        val names = standings.champions().mapNotNull { state.players[it]?.name }
        Page(night.title, nav) { pad ->
            PageColumn(pad) {
                Text(if (names.isEmpty()) "🎲" else "🏆", fontSize = 72.sp)
                Text(
                    when { names.isEmpty() -> "Noche cerrada sin partidas ganadas"; names.size > 1 -> "Campeones de la noche"; else -> "Campeón de la noche" },
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(names.joinToString(" y "), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                StandingsTable(state)
                Button(onClick = { c.dismissChampion(); nav.reset() }, Modifier.fillMaxWidth().height(56.dp)) { Text("Listo") }
            }
        }
        return
    }

    Page(night.title, nav, bottomBar = {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { nav.go(Route.NewMatch) }, Modifier.fillMaxWidth().height(56.dp)) { Text("Nueva partida") }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { addingPlayer = true }, Modifier.weight(1f)) { Text("Agregar jugador") }
                OutlinedButton(onClick = { confirmClose = true }, Modifier.weight(1f)) { Text("Cerrar noche") }
            }
        }
    }) { pad ->
        LazyColumn(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { StandingsTable(state) }
            val finished = state.matches.filter { it.id in state.results }
            if (finished.isNotEmpty()) item { Text("Partidas", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp)) }
            items(finished.reversed(), key = { it.id }) { m ->
                val winners = state.results.getValue(m.id).filter { it.place == 1 }.mapNotNull { state.players[it.playerId]?.name }
                Text("${m.gameEmoji} ${m.gameName} · ganó ${winners.joinToString(" y ")}")
            }
        }
    }

    if (confirmClose) AlertDialog(
        onDismissRequest = { confirmClose = false },
        title = { Text("¿Cerrar la noche?") },
        text = { Text("La TV mostrará al campeón de la noche.") },
        confirmButton = { TextButton(onClick = { confirmClose = false; scope.launch { c.closeNight() } }) { Text("Cerrar noche") } },
        dismissButton = { TextButton(onClick = { confirmClose = false }) { Text("Cancelar") } },
    )
    if (addingPlayer) {
        val others = state.players.values.filter { !it.archived && it.id !in night.playerIds }.sortedBy { it.name }
        AlertDialog(
            onDismissRequest = { addingPlayer = false },
            title = { Text("Agregar jugador") },
            text = {
                Column {
                    if (others.isEmpty()) Text("No hay más jugadores. Créalos en Jugadores.")
                    others.forEach { p ->
                        Row(Modifier.fillMaxWidth().clickable { addingPlayer = false; scope.launch { c.addPlayerToNight(p.id) } }.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            PlayerAvatar(p.color, p.emoji, 32.dp); Text(p.name)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { addingPlayer = false; nav.go(Route.Players) }) { Text("Nuevo jugador") } },
            dismissButton = { TextButton(onClick = { addingPlayer = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
fun StandingsTable(state: AppState) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row { Text("Jugador", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
            Text("Victorias", Modifier.width(72.dp), style = MaterialTheme.typography.labelMedium)
            Text("Podios", Modifier.width(56.dp), style = MaterialTheme.typography.labelMedium) }
        HorizontalDivider()
        state.standings().forEach { s ->
            val p = state.players[s.playerId]
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${s.rank}.", Modifier.width(28.dp))
                if (p != null) PlayerAvatar(p.color, p.emoji, 28.dp)
                Text(" ${p?.name ?: "?"}", Modifier.weight(1f))
                Text("${s.wins}", Modifier.width(72.dp), fontWeight = FontWeight.Bold)
                Text("${s.podiums}", Modifier.width(56.dp))
            }
        }
    }
}
