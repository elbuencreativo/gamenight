package com.gamenight.mobile.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.design.DiceTray
import com.gamenight.design.DieFace
import com.gamenight.design.GlassCard
import com.gamenight.design.GradientText
import com.gamenight.design.Neon
import com.gamenight.design.NeonPrimaryButton
import com.gamenight.design.SlotEntry
import com.gamenight.design.SlotMachine
import com.gamenight.design.ShimmerText
import com.gamenight.design.SoftSpotlight
import com.gamenight.mobile.GameNightApp
import com.gamenight.mobile.data.AppSettings
import com.gamenight.mobile.domain.ToolsState
import com.gamenight.mobile.domain.defaultName
import com.gamenight.shared.tools.DieKind
import com.gamenight.shared.tools.TICK_PERIOD_MS
import com.gamenight.shared.tools.TimerMode
import com.gamenight.shared.tools.TimerPhase
import com.gamenight.shared.tools.clockLabel
import com.gamenight.shared.tools.isTock
import com.gamenight.shared.tools.shouldTick
import com.gamenight.shared.tools.tickIntervalMs
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ---------------- Primer jugador ----------------

@Composable
fun FirstPlayerScreen(app: GameNightApp, state: ToolsState, settings: AppSettings, tvConnected: Boolean, nav: Nav) {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val names = remember { mutableStateListOf("", "", "") }
    var spin by remember { mutableStateOf<Pair<String, Long>?>(null) }
    var revealed by remember { mutableStateOf<String?>(null) }
    val pop = remember { Animatable(0f) }
    LaunchedEffect(revealed) {
        if (revealed == null) return@LaunchedEffect
        if (settings.haptics) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        pop.snapTo(0f); pop.animateTo(1f, tween(900, easing = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)))
    }
    val players = state.first.players
    val winner = players.firstOrNull { it.id == revealed }
    Box(Modifier.fillMaxSize()) {
        Page("Primer jugador", nav, bottomBar = {
            NeonPrimaryButton(if (spin == null) "Girar" else "Girar de nuevo", {
                app.tools.setFirstPlayers(names.toList())
                scope.launch {
                    app.tools.spin()
                    revealed = null
                    app.tools.state.value.first.winnerId?.let { spin = it to System.nanoTime() }
                }
            }, Modifier.fillMaxWidth().padding(16.dp), height = 64.dp)
        }) { pad ->
            LazyColumn(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        if (players.isNotEmpty() && spin != null) {
                            Box(contentAlignment = Alignment.Center) {
                                SoftSpotlight(Modifier.size(340.dp), winner != null)
                                SlotMachine(players.map { SlotEntry(it.id, it.name, it.color) }, spin, null,
                                    rowHeight = 62.dp, width = 320.dp, textSize = 26.sp,
                                    onTick = { if (!tvConnected) app.sounds.tick() },
                                    onStop = { revealed = it })
                            }
                            Column(Modifier.height(86.dp).padding(top = 12.dp).graphicsLayer { alpha = pop.value.coerceIn(0f, 1f); translationY = (1f - pop.value) * 14f * density },
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                if (winner != null) { Text("EMPIEZA", color = Neon.Muted, letterSpacing = 3.sp, fontSize = 13.sp); ShimmerText(winner.name, 36.sp, key = spin) }
                            }
                        } else {
                            Text("🎰 ¿Quién empieza?", style = MaterialTheme.typography.titleLarge)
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
}

// ---------------- Dados ----------------

@Composable
fun DiceScreen(app: GameNightApp, state: ToolsState, settings: AppSettings, tvConnected: Boolean, nav: Nav) {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val d = state.dice
    var rollNonce by remember { mutableStateOf<Long?>(null) }
    var showTotal by remember { mutableStateOf(true) }
    LaunchedEffect(showTotal) {
        if (showTotal && rollNonce != null && settings.haptics) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
    Page("Tirar dados", nav, bottomBar = {
        Column(Modifier.background(Neon.Bg0.copy(alpha = 0.92f)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(DieKind.entries) { k -> DieFace(k.sides, "${k.sides}", 58.dp, Modifier.clickable { app.tools.addDie(k) }) }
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
                scope.launch {
                    app.tools.rollDice()
                    showTotal = false
                    rollNonce = System.nanoTime()
                    if (!tvConnected && settings.soundsOn) app.sounds.spin()
                }
            }, Modifier.fillMaxWidth(), enabled = d.pool.isNotEmpty(), height = 60.dp)
        }
    }) { pad ->
        Column(Modifier.padding(pad).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val roll = d.roll
            val sides = if (roll != null && rollNonce != null) roll.results.map { it.kind.sides } else d.pool.map { it.sides }
            if (sides.isEmpty()) {
                Spacer(Modifier.height(40.dp))
                Text("Toca los dados de abajo para armar tu grupo", color = Neon.Muted)
            } else {
                DiceTray(sides, if (rollNonce != null) roll?.results?.map { it.value } else null, rollNonce,
                    faceSize = if (sides.size > 4) 64.dp else 84.dp, modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
                    onDone = { showTotal = true })
                if (roll != null && rollNonce != null && showTotal) PhoneDiceTotal(roll.total, roll.modifier, rollNonce)
                if (rollNonce == null || showTotal) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Tu grupo (${d.pool.size})", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        if (d.pool.isNotEmpty()) OutlinedButton(onClick = { rollNonce = null; app.tools.clearDice() }) { Text("Vaciar") }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        d.pool.forEachIndexed { i, k -> DieFace(k.sides, "${k.sides}", 48.dp, Modifier.clickable { rollNonce = null; app.tools.removeDieAt(i) }) }
                    }
                    if (d.pool.isNotEmpty()) Text("Toca un dado del grupo para quitarlo", style = MaterialTheme.typography.labelSmall, color = Neon.Muted)
                }
            }
        }
    }
}

/** "TOTAL" con el número dorado que cuenta hacia arriba y una línea dorada (prototipo aprobado). */
@Composable
private fun PhoneDiceTotal(total: Int, modifier: Int, key: Any?) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(key) { p.snapTo(0f); p.animateTo(1f, tween(700)) }
    val eased = 1f - (1f - p.value) * (1f - p.value) * (1f - p.value)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("TOTAL", color = Neon.Muted, letterSpacing = 3.sp, fontSize = 13.sp)
        Text("${(total * eased).toInt()}", fontSize = 72.sp, fontWeight = FontWeight.ExtraBold, color = Neon.ChampagneLight)
        Box(Modifier.fillMaxWidth(0.3f * eased).height(1.dp).background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color.Transparent, Neon.Champagne, Color.Transparent))))
        if (modifier != 0) Text("incluye modificador ${if (modifier > 0) "+" else ""}$modifier", color = Neon.Muted, modifier = Modifier.padding(top = 6.dp))
    }
}

// ---------------- Reloj ----------------

@Composable
fun TimerScreen(app: GameNightApp, state: ToolsState, settings: AppSettings, tvConnected: Boolean, nav: Nav) {
    val scope = rememberCoroutineScope()
    val t = state.timer
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(t.phase, t.markAt) { while (t.phase == TimerPhase.RUNNING) { now = System.currentTimeMillis(); delay(50) }; now = System.currentTimeMillis() }
    // Sin TV, el tic-tac y el buzzer suenan en el celular.
    val phoneSounds = settings.timerSounds && !tvConnected
    LaunchedEffect(t.phase, t.markAt, phoneSounds) {
        if (t.phase != TimerPhase.RUNNING || !phoneSounds) return@LaunchedEffect
        var i = 0
        delay(t.remainingAt(System.currentTimeMillis()) % TICK_PERIOD_MS)
        while (true) {
            val rem = t.remainingAt(System.currentTimeMillis())
            if (rem <= 50) break
            if (shouldTick(t.mode, rem, t.totalMs)) app.sounds.tick(isTock(i))
            i++; delay(TICK_PERIOD_MS)
        }
    }
    LaunchedEffect(t.phase, t.turn) { if (t.phase == TimerPhase.EXPIRED && phoneSounds) app.sounds.buzzer() }
    var secondsText by remember(t.fixedSeconds) { mutableStateOf(t.fixedSeconds.toString()) }
    val remaining = t.remainingAt(now)
    val elapsed = if (t.totalMs > 0) 1f - remaining.toFloat() / t.totalMs else 0f
    val flash = rememberInfiniteTransition(label = "flash").animateFloat(0f, 1f, infiniteRepeatable(tween(300), RepeatMode.Reverse), label = "f")
    Page("Reloj de turno", nav, bottomBar = {
        Column(Modifier.background(Neon.Bg0.copy(alpha = 0.92f)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            NeonPrimaryButton(if (t.turn == 0) "Empezar" else "Siguiente turno", app.tools::nextTurn, Modifier.fillMaxWidth(), height = 88.dp)
            OutlinedButton(onClick = app.tools::stopTimer, Modifier.fillMaxWidth().height(48.dp),
                enabled = t.phase == TimerPhase.RUNNING || t.phase == TimerPhase.EXPIRED) { Text("Detener contador") }
        }
    }) { pad ->
        PageColumn(pad) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(t.mode == TimerMode.FIXED, { app.tools.setTimerMode(TimerMode.FIXED) }, label = { Text("⏱ Fijo") })
                FilterChip(t.mode == TimerMode.RANDOM, { app.tools.setTimerMode(TimerMode.RANDOM) }, label = { Text("🎲 Aleatorio") })
                Spacer(Modifier.weight(1f))
                FilterChip(settings.timerSounds, { scope.launch { app.settingsStore.setTimerSounds(!settings.timerSounds) } },
                    label = { Text(if (settings.timerSounds) "🔊 Sonido" else "🔇 Sonido") })
            }
            if (t.mode == TimerMode.FIXED) {
                OutlinedTextField(secondsText, { v -> secondsText = v.filter(Char::isDigit).take(4); secondsText.toIntOrNull()?.let(app.tools::setFixedSeconds) },
                    Modifier.fillMaxWidth(), label = { Text("Duración del turno (segundos)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 60, 90, 120).forEach { s -> FilterChip(t.fixedSeconds == s, { secondsText = "$s"; app.tools.setFixedSeconds(s) }, label = { Text("$s s") }) }
                }
            } else {
                Text("Cada turno dura entre 15 y 45 segundos. Nadie sabe cuánto queda: solo el tic-tac… y el buzzer.", color = Neon.Muted)
            }
            Spacer(Modifier.height(12.dp))
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                if (t.turn > 0) Text("Turno ${t.turn}", color = Neon.Muted)
                when {
                    t.phase == TimerPhase.EXPIRED -> Text("¡TIEMPO!", fontSize = 64.sp, fontWeight = FontWeight.Black, color = Neon.Loss,
                        modifier = Modifier.alpha(0.5f + 0.5f * flash.value))
                    t.mode == TimerMode.FIXED -> if (remaining <= 10_000 && t.phase == TimerPhase.RUNNING)
                        Text(clockLabel(remaining), fontSize = 96.sp, fontWeight = FontWeight.Black, color = Neon.Loss) else GradientText(clockLabel(remaining), 96.sp)
                    t.phase == TimerPhase.RUNNING -> {
                        val period = tickIntervalMs(elapsed).toFloat()
                        val pulse = 0.5f + 0.5f * kotlin.math.abs(sin(now / period * Math.PI.toFloat()))
                        Box(Modifier.fillMaxWidth(0.85f).height(36.dp).alpha(pulse).background(Neon.PrimaryGradient, RoundedCornerShape(18.dp)))
                    }
                    else -> Text("Listo", fontSize = 44.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
