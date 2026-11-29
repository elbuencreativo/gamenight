package com.gamenight.mobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.gamenight.mobile.GameNightApp
import com.gamenight.mobile.domain.Store
import com.gamenight.shared.model.MatchStatus
import com.gamenight.shared.rules.champions
import com.gamenight.shared.rules.nightStandings
import com.gamenight.shared.rules.placements
import com.gamenight.shared.rules.totals

data class NightSummary(val title: String, val games: List<String>, val champions: List<String>, val open: Boolean)

suspend fun summarize(store: Store): List<NightSummary> {
    val names = store.players().associate { it.id to it.name }
    return store.nights().map { n ->
        val finished = store.matches(n.id).filter { it.status == MatchStatus.FINISHED }
        val results = finished.map { m -> placements(totals(m.playerIds, store.events(m.id)), m.rules.winRule) }
        val champs = if (finished.isEmpty()) emptyList() else nightStandings(n.playerIds, results).champions().map { names[it] ?: "?" }
        NightSummary(n.title, finished.map { "${it.gameEmoji} ${it.gameName}" }, champs, n.endedAt == null)
    }
}

@Composable
fun HistoryScreen(app: GameNightApp, nav: Nav) {
    var nights by remember { mutableStateOf<List<NightSummary>?>(null) }
    LaunchedEffect(Unit) { nights = summarize(app.store) }
    Page("Historial", nav) { pad ->
        LazyColumn(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            val list = nights
            if (list != null && list.isEmpty()) item { Text("Todavía no hay noches.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(list.orEmpty()) { n ->
                Column {
                    Text(n.title + if (n.open) " · en curso" else "", style = MaterialTheme.typography.titleMedium)
                    if (n.champions.isNotEmpty()) Text("🏆 ${n.champions.joinToString(" y ")}")
                    Text(if (n.games.isEmpty()) "Sin partidas" else n.games.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
