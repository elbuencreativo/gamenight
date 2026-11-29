package com.gamenight.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.mobile.GameNightApp
import com.gamenight.mobile.domain.AppState
import com.gamenight.shared.model.GameTemplate
import kotlinx.coroutines.launch

@Composable
fun NewMatchScreen(app: GameNightApp, state: AppState, nav: Nav) {
    val scope = rememberCoroutineScope()
    val night = state.night
    var templates by remember { mutableStateOf(emptyList<GameTemplate>()) }
    var chosen by remember { mutableStateOf<String?>(null) }
    var selected by remember(night?.playerIds) { mutableStateOf(night?.playerIds?.toSet() ?: emptySet()) }
    LaunchedEffect(nav.current) {
        templates = app.store.templates().sortedBy { it.name.lowercase() }
        if (chosen == null) chosen = state.matches.lastOrNull()?.templateId?.takeIf { id -> templates.any { it.id == id } }
    }
    if (night == null) { LaunchedEffect(Unit) { nav.reset() }; return }
    Page("Nueva partida", nav, bottomBar = {
        Button(
            onClick = {
                val t = templates.first { it.id == chosen }
                scope.launch {
                    app.controller.newMatch(t, night.playerIds.filter { it in selected })
                    nav.reset(Route.Night, Route.Roulette)
                }
            },
            enabled = chosen != null && selected.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().padding(16.dp).height(56.dp),
        ) { Text("Girar ruleta") }
    }) { pad ->
        LazyColumn(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            item { Text("¿Qué jugamos hoy? (${selected.size} jugadores)", style = MaterialTheme.typography.titleMedium) }
            val fitsFirst = templates.sortedBy { t -> if (fits(t, selected.size)) 0 else 1 }
            items(fitsFirst, key = { it.id }) { t ->
                Row(Modifier.fillMaxWidth()
                    .background(if (t.id == chosen) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent, RoundedCornerShape(12.dp))
                    .clickable { chosen = t.id }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(t.emoji, fontSize = 28.sp)
                    Column(Modifier.alpha(if (fits(t, selected.size)) 1f else 0.5f)) { Text(t.name, style = MaterialTheme.typography.titleMedium)
                        Text(describe(t) + if (fits(t, selected.size)) "" else " · no es para ${selected.size}",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
            item { TextButton(onClick = { nav.go(Route.Templates) }) { Text("＋ Nuevo juego") } }
            item { Text("¿Quiénes juegan esta partida?", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
            items(night.playerIds, key = { "p-$it" }) { id ->
                val p = state.players[id] ?: return@items
                Row(Modifier.fillMaxWidth().clickable { selected = selected.toggle(id) },
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Checkbox(id in selected, { selected = selected.toggle(id) })
                    PlayerAvatar(p.color, p.emoji, 32.dp); Text(p.name)
                }
            }
        }
    }
}

/** ¿El juego sirve para [players]? Sin datos de BGG no se descarta. */
fun fits(t: GameTemplate, players: Int): Boolean {
    val min = t.minPlayers; val max = t.maxPlayers
    return (min == null || players >= min) && (max == null || players <= max)
}
