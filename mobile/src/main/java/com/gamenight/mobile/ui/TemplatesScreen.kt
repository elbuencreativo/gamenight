package com.gamenight.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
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
import com.gamenight.mobile.bgg.BggClient
import com.gamenight.mobile.bgg.BggResult
import com.gamenight.mobile.data.AppSettings
import com.gamenight.shared.bgg.BggHit
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gamenight.shared.model.GameTemplate
import com.gamenight.shared.model.WinRule
import java.util.UUID
import kotlinx.coroutines.launch

fun describe(t: GameTemplate): String = buildString {
    append(if (t.winRule == WinRule.HIGHEST) "Gana el más alto" else "Gana el más bajo")
    playersLabel(t.minPlayers, t.maxPlayers)?.let { append(" · $it") }
    t.playingTime?.let { append(" · $it min") }
}

fun playersLabel(min: Int?, max: Int?): String? = when {
    min == null && max == null -> null
    min == max -> "$min jugadores"
    min == null -> "hasta $max jugadores"
    max == null -> "$min+ jugadores"
    else -> "$min–$max jugadores"
}

@Composable
fun TemplatesScreen(app: GameNightApp, nav: Nav) {
    val scope = rememberCoroutineScope()
    var templates by remember { mutableStateOf(emptyList<GameTemplate>()) }
    var editing by remember { mutableStateOf<GameTemplate?>(null) }
    suspend fun reload() { templates = app.store.templates().sortedBy { it.name.lowercase() } }
    LaunchedEffect(Unit) { reload() }
    Page("Juegos", nav, fab = {
        FloatingActionButton(onClick = { editing = GameTemplate(UUID.randomUUID().toString(), "", GameEmojis.first()) }) {
            Icon(Icons.Filled.Add, "Nuevo juego")
        }
    }) { pad ->
        LazyColumn(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (templates.isEmpty()) item { Text("Aún no hay juegos. Toca ＋ para crear uno.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(templates, key = { it.id }) { t ->
                Row(Modifier.fillMaxWidth().clickable { editing = t }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(t.emoji, fontSize = 30.sp)
                    Column {
                        Text(t.name, style = MaterialTheme.typography.titleMedium)
                        Text(describe(t), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
    editing?.let { t ->
        TemplateDialog(t, app, onDismiss = { editing = null }, onSave = { scope.launch { app.store.saveTemplate(it); editing = null; reload() } })
    }
}

@Composable
fun TemplateDialog(initial: GameTemplate, app: GameNightApp, onDismiss: () -> Unit, onSave: (GameTemplate) -> Unit) {
    val scope = rememberCoroutineScope()
    val settings by app.settingsStore.settings.collectAsStateWithLifecycle(AppSettings())
    var draft by remember { mutableStateOf(initial) }
    var query by remember { mutableStateOf("") }
    var hits by remember { mutableStateOf(emptyList<BggHit>()) }
    var status by remember { mutableStateOf<String?>(null) }
    val bgg = remember { BggClient() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.name.isEmpty()) "Nuevo juego" else "Editar juego") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val token = settings.bggToken
                if (token != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(query, { query = it }, label = { Text("Buscar en BoardGameGeek") }, singleLine = true, modifier = Modifier.weight(1f))
                        TextButton(enabled = query.isNotBlank(), onClick = {
                            status = "Buscando…"; hits = emptyList()
                            scope.launch {
                                when (val r = bgg.search(query, token)) {
                                    is BggResult.Ok -> { hits = r.value; status = if (r.value.isEmpty()) "Sin resultados" else null }
                                    is BggResult.Error -> status = r.message
                                }
                            }
                        }) { Text("Buscar") }
                    }
                    hits.forEach { h ->
                        Text("${h.name}${h.year?.let { " ($it)" } ?: ""}", Modifier.fillMaxWidth().clickable {
                            status = "Cargando ${h.name}…"; hits = emptyList()
                            scope.launch {
                                when (val r = bgg.game(h.id, token)) {
                                    is BggResult.Ok -> {
                                        val g = r.value
                                        draft = draft.copy(name = g.name.take(40), bggId = g.id, imageUrl = g.thumbnail,
                                            minPlayers = g.minPlayers, maxPlayers = g.maxPlayers, playingTime = g.playingTime)
                                        status = null
                                    }
                                    is BggResult.Error -> status = r.message
                                }
                            }
                        }.padding(vertical = 6.dp))
                    }
                    status?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                } else {
                    Text("Para buscar juegos en BoardGameGeek, agrega tu token en Ajustes.", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedTextField(draft.name, { draft = draft.copy(name = it.take(40)) }, label = { Text("Nombre") }, singleLine = true)
                if (draft.bggId != null) {
                    Text(listOfNotNull("BoardGameGeek #${draft.bggId}", playersLabel(draft.minPlayers, draft.maxPlayers),
                        draft.playingTime?.let { "$it min" }).joinToString(" · "), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    GameEmojis.forEach { e ->
                        Text(e, fontSize = 24.sp, modifier = Modifier
                            .background(if (e == draft.emoji) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent, CircleShape)
                            .clickable { draft = draft.copy(emoji = e) }.padding(4.dp))
                    }
                }
                Text("¿Quién gana?", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(draft.winRule == WinRule.HIGHEST, { draft = draft.copy(winRule = WinRule.HIGHEST) }, label = { Text("El más alto") })
                    FilterChip(draft.winRule == WinRule.LOWEST, { draft = draft.copy(winRule = WinRule.LOWEST) }, label = { Text("El más bajo") })
                }
            }
        },
        confirmButton = {
            TextButton(enabled = draft.name.isNotBlank(), onClick = { onSave(draft.copy(name = draft.name.trim(), allowNegative = true)) }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
