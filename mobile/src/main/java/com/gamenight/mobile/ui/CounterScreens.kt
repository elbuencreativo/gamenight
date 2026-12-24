package com.gamenight.mobile.ui

import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.design.GlassCard
import com.gamenight.design.RankRow
import com.gamenight.design.WinnersReveal
import com.gamenight.design.Neon
import com.gamenight.design.NeonPrimaryButton
import com.gamenight.mobile.GameNightApp
import com.gamenight.mobile.data.AppSettings
import com.gamenight.mobile.domain.DefaultPlayerColors
import com.gamenight.mobile.domain.SetupPlayer
import com.gamenight.mobile.domain.ToolsState
import com.gamenight.mobile.domain.defaultName
import com.gamenight.shared.model.WinRule
import com.gamenight.shared.model.Placement
import com.gamenight.mobile.domain.CounterPlayer
import com.gamenight.design.GradientText
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.LaunchedEffect
import com.gamenight.shared.rules.placements
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private class DraftPlayer(name: String, color: Long, score: String) {
    /** Identidad estable en la lista aunque se quiten otros jugadores. */
    val key = java.util.UUID.randomUUID().toString()
    var name by mutableStateOf(name)
    var color by mutableStateOf(color)
    var score by mutableStateOf(score)
}

/** − número + (como un contador grande). */
@Composable
fun Stepper(value: Int, onChange: (Int) -> Unit, min: Int, max: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        RoundButton("−", enabled = value > min) { onChange(value - 1) }
        Text("$value", fontSize = 48.sp, fontWeight = FontWeight.ExtraBold, color = Neon.Text)
        RoundButton("+", enabled = value < max) { onChange(value + 1) }
    }
}

@Composable
fun RoundButton(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.size(52.dp).border(2.dp, if (enabled) Neon.Text else Neon.GlassLine, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, fontSize = 28.sp, color = if (enabled) Neon.Text else Neon.Muted) }
}

@Composable
fun CounterSetupScreen(app: GameNightApp, nav: Nav) {
    val scope = rememberCoroutineScope()
    val drafts = remember { mutableStateListOf(DraftPlayer("", DefaultPlayerColors[0], "0"), DraftPlayer("", DefaultPlayerColors[1], "0")) }
    var initial by remember { mutableStateOf("") }
    val saved by app.names.names.collectAsStateWithLifecycle()
    fun resize(n: Int) {
        while (drafts.size < n) drafts += DraftPlayer("", DefaultPlayerColors.firstOrNull { c -> drafts.none { it.color == c } } ?: DefaultPlayerColors[drafts.size % DefaultPlayerColors.size], initial.ifEmpty { "0" })
        while (drafts.size > n) drafts.removeAt(drafts.lastIndex)
    }
    val columns = GridCells.Adaptive(340.dp) // una columna en celular; dos o tres en tableta
    Page("Contador de puntos", nav, maxWidth = 1120.dp, bottomBar = {
        NeonPrimaryButton("Empezar", {
            scope.launch {
                app.names.remember(drafts.map { it.name })
                app.tools.startCounter(drafts.map { SetupPlayer(it.name, it.color, it.score.toIntOrNull() ?: 0) })
                nav.reset(Route.Counter)
            }
        }, Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(16.dp))
    }) { pad ->
        LazyVerticalGrid(columns, Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Número de jugadores", style = MaterialTheme.typography.titleMedium)
                    Text("Nombre, color y puntaje inicial de cada uno", style = MaterialTheme.typography.bodySmall, color = Neon.Muted)
                    Spacer(Modifier.height(8.dp))
                    Stepper(drafts.size, ::resize, min = 1, max = 12)
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(contentAlignment = Alignment.Center) { GlassCard(Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(initial, { initial = it.filter { c -> c.isDigit() || c == '-' }.take(6) }, Modifier.weight(1f),
                            label = { Text("Puntuación inicial") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                        OutlinedButton(onClick = { drafts.forEach { it.score = initial.ifEmpty { "0" } } }) { Text("Aplicar a todos") }
                    }
                } }
            }
            gridItemsIndexed(drafts, key = { _, d -> d.key }) { i, d ->
                GlassCard(Modifier.fillMaxWidth().animateItem(), tint = Color(d.color).copy(alpha = 0.10f)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NameField(d.name, { d.name = it }, defaultName(i), saved, drafts.filter { it !== d }.map { it.name }, Modifier.weight(1f),
                                label = "Nombre")
                            OutlinedTextField(d.score, { d.score = it.filter { c -> c.isDigit() || c == '-' }.take(6) }, Modifier.width(88.dp),
                                label = { Text("Puntos") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                            if (drafts.size > 1) Box(Modifier.padding(top = 16.dp)) { RemoveButton(d.name.ifBlank { defaultName(i) }) { drafts.remove(d) } }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(DefaultPlayerColors) { c ->
                                Box(Modifier.size(32.dp).background(Color(c), CircleShape)
                                    .border(if (c == d.color) 3.dp else 0.dp, Color.White, CircleShape).clickable { d.color = c })
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun signed(n: Int) = if (n >= 0) "+$n" else "$n"
private val Steps = listOf(1, 2, 5, 10, 50)

@Composable
fun CounterScreen(app: GameNightApp, state: ToolsState, settings: AppSettings, tvConnected: Boolean, nav: Nav) {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val c = state.counter
    if (!c.started) { CounterSetupScreen(app, nav); return }
    var shownPodium by remember { mutableStateOf<List<Placement>?>(null) }
    shownPodium?.let { podium ->
        PhonePodium(podium, c.players, onBack = { shownPodium = null; app.tools.dismissPodium() },
            onNew = { shownPodium = null; scope.launch { app.tools.clearCounter(); nav.reset(Route.CounterSetup) } })
        return
    }
    var keypadFor by remember { mutableStateOf<String?>(null) }
    var confirmFinish by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    var confirmNew by remember { mutableStateOf(false) }
    var confirmRemove by remember { mutableStateOf<CounterPlayer?>(null) }
    val places = placements(c.players.associate { it.id to it.score }, WinRule.HIGHEST).associate { it.playerId to it.place }
    fun add(id: String, d: Int) {
        if (settings.haptics) view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
        scope.launch { app.tools.addScore(id, d) }
    }
    val last = c.history.lastOrNull()
    val big = windowShape().tablet
    Page("Contador de puntos", nav, maxWidth = 1120.dp, actions = { TextButton(onClick = { confirmNew = true }) { Text("Nueva", color = Neon.Text) } }, bottomBar = {
        Surface(color = if (big) Color.Transparent else Neon.Bg0.copy(alpha = 0.92f), contentColor = Neon.Text) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(last?.let { l -> "Último: ${c.players.firstOrNull { it.id == l.playerId }?.name ?: "?"} ${signed(l.delta)}" } ?: "Toca el número para escribir",
                        Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = Neon.Muted, maxLines = 1)
                    TextButton(onClick = { scope.launch { app.tools.undo() } }, enabled = last != null) { Text("Deshacer") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { confirmReset = true }, Modifier.weight(1f)) { Text("Reiniciar puntos") }
                    NeonPrimaryButton("Fin de la partida", { confirmFinish = true }, Modifier.weight(1f), height = 44.dp)
                }
            }
        }
    }) { pad ->
        LazyVerticalGrid(GridCells.Adaptive(340.dp), Modifier.padding(pad).padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            gridItems(c.players, key = { it.id }) { p ->
                val place = places[p.id] ?: 1
                val lead = place == 1 && c.players.any { it.score != p.score }
                GlassCard(Modifier.fillMaxWidth().animateItem(), glow = lead, tint = Color(p.color).copy(alpha = 0.10f)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(40.dp).background(Color(p.color), CircleShape), contentAlignment = Alignment.Center) {
                                Text("$place°", fontWeight = FontWeight.ExtraBold, color = Color.White)
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(p.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = Neon.Text)
                            Box(Modifier.background(Color(p.color), RoundedCornerShape(12.dp)).clickable { keypadFor = p.id }
                                .padding(horizontal = 14.dp, vertical = 4.dp)) {
                                Text("${p.score}", fontSize = if (big) 44.sp else 32.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            }
                            if (c.players.size > 1) RemoveButton(p.name) { confirmRemove = p }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Steps.forEach { s -> StepButton(s, Modifier.weight(1f)) { add(p.id, s) } } }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Steps.forEach { s -> StepButton(-s, Modifier.weight(1f)) { add(p.id, -s) } } }
                    }
                }
            }
        }
    }
    keypadFor?.let { id ->
        val p = c.players.firstOrNull { it.id == id }
        if (p != null) KeypadDialog(p.name, onDismiss = { keypadFor = null }) { d -> keypadFor = null; add(id, d) }
    }
    if (confirmFinish) ConfirmDialog("¿Fin de la partida?", "La TV mostrará al ganador y el podio.", "Mostrar ganador",
        { confirmFinish = false }) {
        confirmFinish = false
        scope.launch {
            app.tools.finishCounter()
            shownPodium = app.tools.state.value.counter.podium
            if (!tvConnected && settings.soundsOn) app.sounds.podium()
        }
    }
    if (confirmReset) ConfirmDialog("¿Reiniciar puntos?", "Todos vuelven a su puntaje inicial.", "Reiniciar",
        { confirmReset = false }) { confirmReset = false; scope.launch { app.tools.resetScores() } }
    confirmRemove?.let { p ->
        ConfirmDialog("¿Quitar a ${p.name}?", "Sale de la partida con sus puntos. Los demás siguen igual.", "Quitar",
            { confirmRemove = null }) { confirmRemove = null; scope.launch { app.tools.removePlayer(p.id) } }
    }
    if (confirmNew) ConfirmDialog("¿Nueva partida?", "Se borran los jugadores y los puntos.", "Nueva partida",
        { confirmNew = false }) { confirmNew = false; scope.launch { app.tools.clearCounter(); nav.reset(Route.CounterSetup) } }
}

@Composable
private fun StepButton(value: Int, modifier: Modifier, onPress: () -> Unit) {
    val color = if (value >= 0) Neon.Gain else Neon.Loss
    Box(
        modifier.height(if (windowShape().tablet) 56.dp else 44.dp).background(color.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(10.dp)).clickable(onClick = onPress),
        contentAlignment = Alignment.Center,
    ) { Text(signed(value), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = color) }
}

@Composable
fun ConfirmDialog(title: String, text: String, confirm: String, onDismiss: () -> Unit, onConfirm: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = { Text(text) },
    confirmButton = { TextButton(onClick = onConfirm) { Text(confirm) } },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
)

@Composable
private fun KeypadDialog(name: String, onDismiss: () -> Unit, onApply: (Int) -> Unit) {
    var text by remember { mutableStateOf("") }
    var negative by remember { mutableStateOf(false) }
    val value = text.toIntOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Puntos para $name") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(!negative, { negative = false }, label = { Text("Sumar") })
                    FilterChip(negative, { negative = true }, label = { Text("Restar") })
                }
                OutlinedTextField(text, { text = it.filter(Char::isDigit).take(5) }, label = { Text("Cantidad") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
        },
        confirmButton = { TextButton(enabled = value != null && value > 0, onClick = { onApply(if (negative) -value!! else value!!) }) { Text("Aplicar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

/** Ganadores en el celular (prototipo aprobado): lugares de abajo hacia arriba y el ganador al final, en dorado. */
@Composable
private fun PhonePodium(podium: List<Placement>, players: List<CounterPlayer>, onBack: () -> Unit, onNew: () -> Unit) {
    val byId = players.associateBy { it.id }
    val rows = remember(podium) { podium.mapNotNull { pl -> byId[pl.playerId]?.let { RankRow(pl.place, it.name, it.color, pl.total) } } }
    Box(Modifier.fillMaxSize().background(Neon.BackgroundBrush)) {
        val big = windowShape().tablet
        Column(Modifier.align(Alignment.Center).widthIn(max = 760.dp).fillMaxSize().systemBarsPadding().padding(16.dp)) {
            WinnersReveal(rows, textSize = if (big) 24.sp else 16.sp, rowGap = if (big) 12.dp else 8.dp, modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onBack, Modifier.weight(1f).height(52.dp)) { Text("Volver al contador") }
                NeonPrimaryButton("Nueva partida", onNew, Modifier.weight(1f), height = 52.dp)
            }
        }
    }
}
