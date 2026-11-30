package com.gamenight.mobile.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.design.GlassCard
import com.gamenight.design.GradientText
import com.gamenight.design.Neon
import com.gamenight.design.NeonPrimaryButton
import com.gamenight.mobile.GameNightApp
import com.gamenight.mobile.data.AppSettings
import com.gamenight.mobile.domain.ToolsState
import com.gamenight.mobile.domain.defaultName
import com.gamenight.shared.protocol.DICE_REVEAL_MS
import com.gamenight.shared.protocol.SLOT_REVEAL_MS
import com.gamenight.shared.tools.DieKind
import com.gamenight.shared.tools.TimerMode
import com.gamenight.shared.tools.TimerPhase
import com.gamenight.shared.tools.clockLabel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ---------------- Primer jugador ----------------

@Composable
fun FirstPlayerScreen(app: GameNightApp, state: ToolsState, settings: AppSettings, tvConnected: Boolean, nav: Nav) {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val names = remember { mutableStateListOf("", "", "") }
    // No adelantar el resultado: con la TV conectada se espera a que la tragaperras termine.
    var revealed by remember { mutableStateOf<String?>(null) }
    var spinNonce by remember { mutableLongStateOf(0L) }
    LaunchedEffect(spinNonce) {
        if (spinNonce == 0L) return@LaunchedEffect
        revealed = null
        if (tvConnected) delay(SLOT_REVEAL_MS)
        revealed = state.first.winnerId ?: app.tools.state.value.first.winnerId
        if (settings.haptics) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
    val winner = app.tools.state.value.first.players.firstOrNull { it.id == revealed }
    Page("Primer jugador", nav, bottomBar = {
        NeonPrimaryButton(if (spinNonce == 0L) "Girar" else "Girar de nuevo", {
            app.tools.setFirstPlayers(names.toList())
            scope.launch { app.tools.spin(); spinNonce = System.nanoTime() }
        }, Modifier.fillMaxWidth().padding(16.dp))
    }) { pad ->
        LazyColumn(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    when {
                        spinNonce != 0L && winner == null -> Text("🎰 Mira la TV…", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                        winner != null -> { Text("Empieza", color = Neon.Muted); GradientText(winner.name, 40.sp) }
                        else -> Text("¿Quién empieza?", style = MaterialTheme.typography.titleLarge)
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Jugadores", style = MaterialTheme.typography.titleMedium)
                    Stepper(names.size, { n ->
                        while (names.size < n) names += ""
                        while (names.size > n) names.removeAt(names.lastIndex)
                    }, min = 2, max = 12)
                }
            }
            items(names.size) { i ->
                OutlinedTextField(names[i], { names[i] = it.take(20) }, Modifier.fillMaxWidth(),
                    label = { Text("Nombre (opcional)") }, placeholder = { Text(defaultName(i)) }, singleLine = true)
            }
        }
    }
}

// ---------------- Dados ----------------

private val DieColors = mapOf(
    DieKind.D4 to Color(0xFF7C5CFF), DieKind.D6 to Color(0xFF3DFFA8), DieKind.D8 to Color(0xFFFFD166),
    DieKind.D10 to Color(0xFFFF4FD8), DieKind.D12 to Color(0xFF3EE0FF), DieKind.D20 to Color(0xFFFF4F6A),
)
fun dieColor(k: DieKind): Color = DieColors.getValue(k)

@Composable
private fun DieTile(kind: DieKind, size: Int = 64, onClick: () -> Unit) {
    val c = dieColor(kind)
    Box(
        Modifier.size(size.dp).background(c.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
            .border(2.dp, c, RoundedCornerShape(14.dp)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text("d${kind.sides}", fontSize = (size / 3.4).sp, fontWeight = FontWeight.ExtraBold, color = c) }
}

@Composable
fun DiceScreen(app: GameNightApp, state: ToolsState, settings: AppSettings, tvConnected: Boolean, nav: Nav) {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val d = state.dice
    var rollNonce by remember { mutableLongStateOf(0L) }
    var showResult by remember { mutableStateOf(true) }
    LaunchedEffect(rollNonce) {
        if (rollNonce == 0L) return@LaunchedEffect
        showResult = false
        if (tvConnected) delay(DICE_REVEAL_MS)
        showResult = true
        if (settings.haptics) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
    Page("Tirar dados", nav, bottomBar = {
        Column(Modifier.background(Neon.Bg0.copy(alpha = 0.92f)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(DieKind.entries) { k -> DieTile(k) { app.tools.addDie(k) } }
            }
            GlassCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Modificador", color = Neon.Muted)
                        Text(if (d.modifier >= 0) "+${d.modifier}" else "${d.modifier}", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    RoundButton("−") { app.tools.changeModifier(-1) }
                    Spacer(Modifier.size(10.dp))
                    RoundButton("+") { app.tools.changeModifier(1) }
                }
            }
            NeonPrimaryButton("Lanzar dados", {
                scope.launch { app.tools.rollDice(); rollNonce = System.nanoTime() }
            }, Modifier.fillMaxWidth(), enabled = d.pool.isNotEmpty())
        }
    }) { pad ->
        Column(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            val roll = d.roll
            when {
                rollNonce != 0L && !showResult -> Text("🎲 Mira la TV…", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                roll != null && showResult -> {
                    GradientText("${roll.total}", 72.sp)
                    Text(roll.results.joinToString("  ") { "d${it.kind.sides}: ${it.value}" } +
                        if (roll.modifier != 0) "   (${if (roll.modifier > 0) "+" else ""}${roll.modifier})" else "", color = Neon.Muted)
                }
                else -> Text("Toca los dados de abajo para armar tu grupo", color = Neon.Muted)
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Tu grupo (${d.pool.size})", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                if (d.pool.isNotEmpty()) OutlinedButton(onClick = { app.tools.clearDice() }) { Text("Vaciar") }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                d.pool.forEachIndexed { i, k -> DieTile(k, 52) { app.tools.removeDieAt(i) } }
            }
            if (d.pool.isNotEmpty()) Text("Toca un dado del grupo para quitarlo", style = MaterialTheme.typography.labelSmall, color = Neon.Muted)
        }
    }
}

// ---------------- Reloj ----------------

@Composable
fun TimerScreen(app: GameNightApp, state: ToolsState, nav: Nav) {
    val t = state.timer
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(t.phase, t.markAt) { while (t.phase == TimerPhase.RUNNING) { now = System.currentTimeMillis(); delay(100) } ; now = System.currentTimeMillis() }
    var secondsText by remember(t.fixedSeconds) { mutableStateOf(t.fixedSeconds.toString()) }
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(0.35f, 1f, infiniteRepeatable(tween(450), RepeatMode.Reverse), label = "p")
    Page("Reloj de turno", nav, bottomBar = {
        Row(Modifier.background(Neon.Bg0.copy(alpha = 0.92f)).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = app.tools::restartTurn, Modifier.weight(1f).height(52.dp), enabled = t.turn > 0) { Text("Reiniciar conteo") }
            NeonPrimaryButton(if (t.turn == 0) "Empezar" else "Siguiente turno", app.tools::nextTurn, Modifier.weight(1f), height = 52.dp)
        }
    }) { pad ->
        PageColumn(pad) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(t.mode == TimerMode.FIXED, { app.tools.setTimerMode(TimerMode.FIXED) }, label = { Text("⏱ Tiempo fijo") })
                FilterChip(t.mode == TimerMode.RANDOM, { app.tools.setTimerMode(TimerMode.RANDOM) }, label = { Text("🎲 Aleatorio") })
            }
            if (t.mode == TimerMode.FIXED) {
                OutlinedTextField(secondsText, { v -> secondsText = v.filter(Char::isDigit).take(4); secondsText.toIntOrNull()?.let(app.tools::setFixedSeconds) },
                    Modifier.fillMaxWidth(), label = { Text("Duración del turno (segundos)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 60, 90, 120).forEach { s ->
                        FilterChip(t.fixedSeconds == s, { secondsText = "$s"; app.tools.setFixedSeconds(s) }, label = { Text("$s s") })
                    }
                }
            } else {
                Text("Cada turno dura entre 15 y 45 segundos. Nadie ve cuánto queda: solo el tic-tac… y el buzzer.", color = Neon.Muted)
            }
            Spacer(Modifier.height(16.dp))
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                if (t.turn > 0) Text("Turno ${t.turn}", color = Neon.Muted)
                when {
                    t.phase == TimerPhase.EXPIRED -> Text("¡TIEMPO!", fontSize = 56.sp, fontWeight = FontWeight.ExtraBold, color = Neon.Loss)
                    t.mode == TimerMode.FIXED -> GradientText(clockLabel(t.remainingAt(now)), 88.sp)
                    t.phase == TimerPhase.RUNNING -> Box(Modifier.fillMaxWidth(0.8f).height(28.dp).alpha(pulse)
                        .background(Neon.PrimaryGradient, RoundedCornerShape(14.dp)))
                    else -> Text("Listo", fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
