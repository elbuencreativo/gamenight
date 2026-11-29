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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.mobile.GameNightApp
import com.gamenight.shared.model.GameTemplate
import com.gamenight.shared.model.WinRule
import java.util.UUID
import kotlinx.coroutines.launch

/** "2, 3 ,x" -> [2, 3]. Solo enteros positivos, sin repetir; vacío -> [1, 5, 10]. */
fun parseButtons(text: String): List<Int> =
    text.split(',', ' ').mapNotNull { it.trim().toIntOrNull() }.filter { it > 0 }.distinct().ifEmpty { listOf(1, 5, 10) }

fun describe(t: GameTemplate): String = buildString {
    append(t.buttons.joinToString(" ") { "+$it" })
    append(if (t.winRule == WinRule.HIGHEST) " · gana el más alto" else " · gana el más bajo")
    t.targetScore?.let { append(" · meta $it") }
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
        TemplateDialog(t, onDismiss = { editing = null }, onSave = { scope.launch { app.store.saveTemplate(it); editing = null; reload() } })
    }
}

@Composable
fun TemplateDialog(initial: GameTemplate, onDismiss: () -> Unit, onSave: (GameTemplate) -> Unit) {
    var name by remember { mutableStateOf(initial.name) }
    var emoji by remember { mutableStateOf(initial.emoji) }
    var buttons by remember { mutableStateOf(initial.buttons.joinToString(", ")) }
    var rule by remember { mutableStateOf(initial.winRule) }
    var target by remember { mutableStateOf(initial.targetScore?.toString().orEmpty()) }
    var negative by remember { mutableStateOf(initial.allowNegative) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.name.isEmpty()) "Nuevo juego" else "Editar juego") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it.take(24) }, label = { Text("Nombre") }, singleLine = true)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    GameEmojis.forEach { e ->
                        Text(e, fontSize = 24.sp, modifier = Modifier
                            .background(if (e == emoji) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent, CircleShape)
                            .clickable { emoji = e }.padding(4.dp))
                    }
                }
                OutlinedTextField(buttons, { buttons = it }, label = { Text("Botones (ej. 1, 5, 10)") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(rule == WinRule.HIGHEST, { rule = WinRule.HIGHEST }, label = { Text("Gana el más alto") })
                    FilterChip(rule == WinRule.LOWEST, { rule = WinRule.LOWEST }, label = { Text("Gana el más bajo") })
                }
                OutlinedTextField(target, { target = it.filter(Char::isDigit).take(5) }, label = { Text("Meta (opcional)") },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Permitir puntos negativos", Modifier.weight(1f)); Switch(negative, { negative = it })
                }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = {
                onSave(initial.copy(name = name.trim(), emoji = emoji, buttons = parseButtons(buttons), winRule = rule,
                    targetScore = target.toIntOrNull()?.takeIf { it > 0 }, allowNegative = negative))
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
