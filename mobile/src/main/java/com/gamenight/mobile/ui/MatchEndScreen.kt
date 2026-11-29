package com.gamenight.mobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.mobile.domain.AppState
import com.gamenight.mobile.domain.NightController

private val Medals = mapOf(1 to "🥇", 2 to "🥈", 3 to "🥉")

/** Resultado de la última partida terminada (no depende de lastPodium, que la TV retira a los 8 s). */
@Composable
fun MatchEndScreen(c: NightController, state: AppState, nav: Nav) {
    val last = state.matches.lastOrNull { it.id in state.results }
    if (last == null) { LaunchedEffect(Unit) { nav.reset(Route.Night) }; return }
    val podium = state.results.getValue(last.id)
    Page("${last.gameEmoji} ${last.gameName}", nav) { pad ->
        PageColumn(pad) {
            Text("Resultado", style = MaterialTheme.typography.titleLarge)
            podium.forEach { pl ->
                val p = state.players[pl.playerId] ?: return@forEach
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(Medals[pl.place] ?: "${pl.place}.", fontSize = 28.sp)
                    PlayerAvatar(p.color, p.emoji, 36.dp)
                    Text(p.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Text("${pl.total}", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
            }
            Button(onClick = { c.dismissPodium(); nav.reset(Route.Night, Route.NewMatch) }, Modifier.fillMaxWidth().height(56.dp)) { Text("Siguiente partida") }
            OutlinedButton(onClick = { c.dismissPodium(); nav.reset(Route.Night) }, Modifier.fillMaxWidth()) { Text("Volver a la noche") }
        }
    }
}
