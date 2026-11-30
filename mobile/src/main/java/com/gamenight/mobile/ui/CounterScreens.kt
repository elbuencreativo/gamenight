package com.gamenight.mobile.ui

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import com.gamenight.design.Confetti
import com.gamenight.design.GradientText
import com.gamenight.design.LightRays
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.LaunchedEffect
import com.gamenight.shared.rules.placements
import kotlinx.coroutines.launch

private class DraftPlayer(name: String, color: Long, score: String) {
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
    fun resize(n: Int) {
        while (drafts.size < n) drafts += DraftPlayer("", DefaultPlayerColors[drafts.size % DefaultPlayerColors.size], initial.ifEmpty { "0" })
        while (drafts.size > n) drafts.removeAt(drafts.lastIndex)
    }
    Page("Contador de puntos", nav, bottomBar = {
        NeonPrimaryButton("Empezar", {
            scope.launch {
                app.tools.startCounter(drafts.map { SetupPlayer(it.name, it.color, it.score.toIntOrNull() ?: 0) })
                nav.reset(Route.Counter)
            }
        }, Modifier.fillMaxWidth().padding(16.dp))
    }) { pad ->
        LazyColumn(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Número de jugadores", style = MaterialTheme.typography.titleMedium)
                    Text("Nombre, color y puntaje inicial de cada uno", style = MaterialTheme.typography.bodySmall, color = Neon.Muted)
                    Spacer(Modifier.height(8.dp))
                    Stepper(drafts.size, ::resize, min = 1, max = 12)
                }
            }
            item {
                GlassCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(initial, { initial = it.filter { c -> c.isDigit() || c == '-' }.take(6) }, Modifier.weight(1f),
                            label = { Text("Puntuación inicial") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                        OutlinedButton(onClick = { drafts.forEach { it.score = initial.ifEmpty { "0" } } }) { Text("Aplicar a todos") }
                    }
                }
            }
            itemsIndexed(drafts) { i, d ->
                GlassCard(Modifier.fillMaxWidth(), tint = Color(d.color).copy(alpha = 0.10f)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(d.name, { d.name = it.take(20) }, Modifier.weight(1f), label = { Text("Nombre del jugador") },
                                placeholder = { Text(defaultName(i)) }, singleLine = true)
                            OutlinedTextField(d.score, { d.score = it.filter { c -> c.isDigit() || c == '-' }.take(6) }, Modifier.width(96.dp),
                                label = { Text("Puntos") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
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
    DisposableEffect(Unit) {
        val w = (view.context as? android.app.Activity)?.window
        w?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { w?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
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
    val places = placements(c.players.associate { it.id to it.score }, WinRule.HIGHEST).associate { it.playerId to it.place }
    fun add(id: String, d: Int) {
        if (settings.haptics) view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
        scope.launch { app.tools.addScore(id, d) }
    }
    val last = c.history.lastOrNull()
    Page("Contador de puntos", nav, actions = { TextButton(onClick = { confirmNew = true }) { Text("Nueva", color = Neon.Text) } }, bottomBar = {
        Surface(color = Neon.Bg0.copy(alpha = 0.92f), contentColor = Neon.Text) {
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
        LazyColumn(Modifier.padding(pad).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(c.players, key = { it.id }) { p ->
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
                                Text("${p.score}", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            }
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
    if (confirmNew) ConfirmDialog("¿Nueva partida?", "Se borran los jugadores y los puntos.", "Nueva partida",
        { confirmNew = false }) { confirmNew = false; scope.launch { app.tools.clearCounter(); nav.reset(Route.CounterSetup) } }
}

@Composable
private fun StepButton(value: Int, modifier: Modifier, onPress: () -> Unit) {
    val color = if (value >= 0) Neon.Gain else Neon.Loss
    Box(
        modifier.height(44.dp).background(color.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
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

private val Medals = mapOf(1 to "🥇", 2 to "🥈", 3 to "🥉")

/** Ganador y orden de lugares en el celular (funciona también sin TV). */
@Composable
private fun PhonePodium(podium: List<Placement>, players: List<CounterPlayer>, onBack: () -> Unit, onNew: () -> Unit) {
    val byId = players.associateBy { it.id }
    val winners = podium.filter { it.place == 1 }.mapNotNull { byId[it.playerId] }
    val pop = remember { Animatable(0f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)) }
    Box(Modifier.fillMaxSize().background(Neon.BackgroundBrush)) {
        LightRays(Modifier.fillMaxWidth().height(420.dp))
        Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(40.dp))
            Text("🏆", fontSize = 72.sp, modifier = Modifier.graphicsLayer { val k = 0.3f + 0.7f * pop.value; scaleX = k; scaleY = k })
            Text(if (winners.size > 1) "¡Empate en el primer lugar!" else "¡Ganador!", color = Neon.Muted, fontSize = 20.sp)
            winners.forEach { GradientText(it.name, 44.sp, Modifier.graphicsLayer { val k = 0.3f + 0.7f * pop.value; scaleX = k; scaleY = k }) }
            Spacer(Modifier.height(24.dp))
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(podium) { pl ->
                    val p = byId[pl.playerId] ?: return@items
                    GlassCard(Modifier.fillMaxWidth(), glow = pl.place == 1, tint = Color(p.color).copy(alpha = 0.12f)) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(Medals[pl.place] ?: "${pl.place}°", fontSize = 26.sp, modifier = Modifier.width(48.dp))
                            Box(Modifier.size(14.dp).background(Color(p.color), CircleShape))
                            Text("  ${p.name}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = Neon.Text)
                            Text("${pl.total}", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = if (pl.place == 1) Neon.Cyan else Neon.Text)
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onBack, Modifier.weight(1f).height(52.dp)) { Text("Volver al contador") }
                NeonPrimaryButton("Nueva partida", onNew, Modifier.weight(1f), height = 52.dp)
            }
        }
        Confetti(winners.map { Color(it.color) } + listOf(Neon.Gold, Neon.Magenta, Neon.Cyan), count = 90)
    }
}
