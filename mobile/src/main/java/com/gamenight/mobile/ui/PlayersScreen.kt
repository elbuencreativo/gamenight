package com.gamenight.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.mobile.GameNightApp
import com.gamenight.shared.model.Player
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
fun PlayersScreen(app: GameNightApp, nav: Nav) {
    val scope = rememberCoroutineScope()
    var players by remember { mutableStateOf(emptyList<Player>()) }
    var editing by remember { mutableStateOf<Player?>(null) }
    suspend fun reload() { players = app.store.players().filterNot { it.archived }.sortedBy { it.name.lowercase() }; app.controller.refreshPlayers() }
    LaunchedEffect(Unit) { reload() }
    Page("Jugadores", nav, fab = {
        FloatingActionButton(onClick = {
            editing = Player(UUID.randomUUID().toString(), "", PlayerColors[players.size % PlayerColors.size], PlayerEmojis[players.size % PlayerEmojis.size])
        }) { Icon(Icons.Filled.Add, "Nuevo jugador") }
    }) { pad ->
        LazyColumn(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (players.isEmpty()) item { Text("Aún no hay jugadores. Toca ＋ para crear el primero.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(players, key = { it.id }) { p ->
                Row(Modifier.fillMaxWidth().clickable { editing = p }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PlayerAvatar(p.color, p.emoji)
                    Text(p.name, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
    editing?.let { p ->
        PlayerDialog(
            initial = p,
            onDismiss = { editing = null },
            onSave = { scope.launch { app.store.savePlayer(it); editing = null; reload() } },
            onArchive = if (players.any { it.id == p.id }) ({ scope.launch { app.store.savePlayer(p.copy(archived = true)); editing = null; reload() } }) else null,
        )
    }
}

@Composable
fun PlayerDialog(initial: Player, onDismiss: () -> Unit, onSave: (Player) -> Unit, onArchive: (() -> Unit)?) {
    var name by remember { mutableStateOf(initial.name) }
    var color by remember { mutableStateOf(initial.color) }
    var emoji by remember { mutableStateOf(initial.emoji) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.name.isEmpty()) "Nuevo jugador" else "Editar jugador") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(name, { name = it.take(20) }, label = { Text("Nombre") }, singleLine = true)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PlayerColors.forEach { c ->
                        Box(Modifier.size(32.dp).background(Color(c), CircleShape)
                            .border(if (c == color) 3.dp else 0.dp, Color.White, CircleShape).clickable { color = c })
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    PlayerEmojis.forEach { e ->
                        Text(e, fontSize = 26.sp, modifier = Modifier
                            .background(if (e == emoji) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent, CircleShape)
                            .clickable { emoji = e }.padding(4.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(initial.copy(name = name.trim(), color = color, emoji = emoji)) }, enabled = name.isNotBlank()) { Text("Guardar") } },
        dismissButton = {
            Row {
                if (onArchive != null) TextButton(onClick = onArchive) { Text("Archivar") }
                TextButton(onClick = onDismiss) { Text("Cancelar") }
            }
        },
    )
}
