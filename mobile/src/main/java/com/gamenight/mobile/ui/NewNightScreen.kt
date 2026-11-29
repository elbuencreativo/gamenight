package com.gamenight.mobile.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.gamenight.mobile.GameNightApp
import com.gamenight.shared.model.Player
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

fun todayLabel(): String = SimpleDateFormat("d MMM", Locale("es")).format(Date())

/** Nueva noche, o "Partida rápida" ([quick]): crea la noche por detrás y salta a elegir el juego. */
@Composable
fun NewNightScreen(app: GameNightApp, nav: Nav, quick: Boolean) {
    val scope = rememberCoroutineScope()
    var players by remember { mutableStateOf(emptyList<Player>()) }
    var selected by remember { mutableStateOf(emptySet<String>()) }
    var title by remember { mutableStateOf(if (quick) "Partida rápida · ${todayLabel()}" else "Noche · ${todayLabel()}") }
    LaunchedEffect(Unit) {
        players = app.store.players().filterNot { it.archived }.sortedBy { it.name.lowercase() }
        selected = players.map { it.id }.toSet()
    }
    Page(if (quick) "Partida rápida" else "Nueva noche", nav, bottomBar = {
        Button(
            onClick = {
                scope.launch {
                    app.controller.startNight(title.trim(), players.map { it.id }.filter { it in selected })
                    nav.reset(Route.Night, Route.NewMatch)
                }
            },
            enabled = selected.isNotEmpty() && title.isNotBlank(),
            modifier = Modifier.fillMaxWidth().padding(16.dp).height(56.dp),
        ) { Text(if (quick) "Elegir juego" else "Empezar noche") }
    }) { pad ->
        LazyColumn(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (!quick) item { OutlinedTextField(title, { title = it.take(40) }, label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
            item { Text("¿Quiénes juegan?", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp)) }
            if (players.isEmpty()) item { TextButton(onClick = { nav.go(Route.Players) }) { Text("Crear jugadores primero") } }
            items(players, key = { it.id }) { p ->
                Row(Modifier.fillMaxWidth().clickable { selected = selected.toggle(p.id) }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Checkbox(p.id in selected, { selected = selected.toggle(p.id) })
                    PlayerAvatar(p.color, p.emoji, 36.dp)
                    Text(p.name)
                }
            }
            item { TextButton(onClick = { nav.go(Route.Players) }) { Text("＋ Nuevo jugador") } }
        }
    }
}

fun <T> Set<T>.toggle(x: T): Set<T> = if (x in this) this - x else this + x
