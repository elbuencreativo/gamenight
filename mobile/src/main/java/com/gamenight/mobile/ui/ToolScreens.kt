package com.gamenight.mobile.ui

import com.gamenight.mobile.domain.SlotDraft
import androidx.compose.runtime.toMutableStateList
import androidx.compose.material3.TextButton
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
import com.gamenight.shared.tools.TimerMode
import com.gamenight.shared.tools.TimerPhase
import com.gamenight.shared.tools.clockLabel
import com.gamenight.shared.tools.isTock
import com.gamenight.shared.tools.tickIntervalAt
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.width
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle

// ---------------- Primer jugador ----------------

private const val MAX_SLOT_PLAYERS = 12

/** Dos modos sobre la misma lista: quién empieza (siempre giran todos) y sorteo (quien sale queda eliminado). */
@Composable
fun FirstPlayerScreen(app: GameNightApp, state: ToolsState, settings: AppSettings, tvConnected: Boolean, nav: Nav) {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val first = state.first
    val drafts = remember { app.tools.state.value.first.drafts.toMutableStateList() }
    val saved by app.names.names.collectAsStateWithLifecycle()
    var spin by remember { mutableStateOf<Pair<String, Long>?>(null) }
    var revealed by remember { mutableStateOf<String?>(null) }
    val pop = remember { Animatable(0f) }
    LaunchedEffect(revealed) {
        if (revealed == null) return@LaunchedEffect
        if (settings.haptics) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        pop.snapTo(0f); pop.animateTo(1f, tween(900, easing = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)))
    }
    fun edited() = app.tools.setFirstPlayers(drafts.toList())
    fun clearReel() { spin = null; revealed = null }
    val spinning = spin != null && revealed == null
    val winner = first.players.firstOrNull { it.id == revealed }
    // Mientras gira, el orden no muestra a quien está por salir.
    val drawn = if (spinning) first.drawn.filter { it.id != first.winnerId } else first.drawn
    val allOut = first.draw && first.remaining.isEmpty()
    Page("Primer jugador", nav, bottomBar = {
        NeonPrimaryButton(when {
            allOut && !spinning -> "Empezar otro sorteo"
            first.draw -> if (first.drawn.isEmpty()) "Sortear" else "Sacar al siguiente"
            spin == null -> "Girar"
            else -> "Girar de nuevo"
        }, {
            if (allOut) { clearReel(); app.tools.restartDraw() } else scope.launch {
                app.names.remember(drafts.map { it.name })
                app.tools.spin()
                revealed = null
                app.tools.state.value.first.winnerId?.let { spin = it to System.nanoTime() }
            }
        }, Modifier.fillMaxWidth().padding(16.dp), enabled = !(first.draw && spinning), height = 64.dp)
    }) { pad ->
        LazyColumn(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item(key = "top") {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(false to "Quién empieza", true to "Sorteo sin repetir").forEach { (draw, label) ->
                            FilterChip(first.draw == draw, { if (first.draw != draw) { clearReel(); app.tools.setDrawMode(draw) } }, label = { Text(label) })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (first.players.isNotEmpty() && spin != null) {
                        Box(contentAlignment = Alignment.Center) {
                            SoftSpotlight(Modifier.size(340.dp), winner != null)
                            SlotMachine(first.players.map { SlotEntry(it.id, it.name, it.color) }, spin, null,
                                rowHeight = 62.dp, width = 320.dp, textSize = 26.sp,
                                onTick = { if (!tvConnected) app.sounds.tick() },
                                onStop = { revealed = it })
                        }
                        Column(Modifier.height(86.dp).padding(top = 12.dp).graphicsLayer { alpha = pop.value.coerceIn(0f, 1f); translationY = (1f - pop.value) * 14f * density },
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            if (winner != null) {
                                Text(if (first.draw) "${drawn.size}.º EN SALIR" else "EMPIEZA", color = Neon.Muted, letterSpacing = 3.sp, fontSize = 13.sp)
                                ShimmerText(winner.name, 36.sp, key = spin)
                            }
                        }
                    } else {
                        Text(if (first.draw) "¿Quién sale?" else "🎰 ¿Quién empieza?", style = MaterialTheme.typography.titleLarge)
                        if (first.draw) Text("Quien sale queda eliminado, hasta que salgan todos.", fontSize = 13.sp, color = Neon.Muted, modifier = Modifier.padding(top = 4.dp))
                    }
                    if (first.draw && drawn.isNotEmpty()) DrawOrder(drawn.map { it.name }, drafts.size - drawn.size, enabled = !spinning) {
                        clearReel(); app.tools.restartDraw()
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Jugadores", style = MaterialTheme.typography.titleMedium)
                    Stepper(drafts.size, { n ->
                        // El número libre más bajo: así "Jugador 2" no aparece dos veces tras quitar a alguien.
                        while (drafts.size < n) drafts += SlotDraft((1..MAX_SLOT_PLAYERS).first { k -> drafts.none { it.number == k } })
                        while (drafts.size > n) drafts.removeAt(drafts.lastIndex)
                        edited()
                    }, min = 2, max = MAX_SLOT_PLAYERS)
                }
            }
            items(drafts, key = { it.number }) { d ->
                val out = if (first.draw) drawn.indexOfFirst { it.id == d.player.id } else -1
                Row(Modifier.fillMaxWidth().animateItem().alpha(if (out >= 0) 0.55f else 1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    NameField(d.name, { v -> drafts[drafts.indexOfFirst { it.number == d.number }] = d.copy(name = v); edited() }, defaultName(d.number - 1), saved,
                        drafts.filter { it.number != d.number }.map { it.name }, Modifier.weight(1f),
                        label = if (out >= 0) "Ya salió · ${out + 1}.º" else "Nombre (opcional)")
                    if (drafts.size > 2) Box(Modifier.padding(top = 16.dp)) { RemoveButton(d.player.name) { drafts.removeAll { it.number == d.number }; edited() } }
                }
            }
        }
    }
}

/** Orden de salida del sorteo y cuántos faltan. */
@Composable
private fun DrawOrder(names: List<String>, left: Int, enabled: Boolean, onRestart: () -> Unit) {
    GlassCard(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (left > 0) "Orden · faltan $left" else "Orden final", Modifier.weight(1f), color = Neon.Muted, fontSize = 13.sp)
                if (left > 0) TextButton(onRestart, enabled = enabled) { Text("Reiniciar") }
            }
            names.forEachIndexed { i, n -> Text("${i + 1}. $n", color = Neon.Text, modifier = Modifier.padding(vertical = 2.dp)) }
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
    // Sin TV, el tic-tac (que se acelera al final) y el buzzer suenan en el celular.
    val phoneSounds = settings.timerSounds && !tvConnected
    LaunchedEffect(t.phase, t.markAt, phoneSounds) {
        if (t.phase != TimerPhase.RUNNING || !phoneSounds) return@LaunchedEffect
        var i = 0
        while (true) {
            val rem = t.remainingAt(System.currentTimeMillis())
            if (rem <= 50) break
            app.sounds.tick(isTock(i)); i++
            delay(tickIntervalAt(rem, t.totalMs).coerceAtMost(rem))
        }
    }
    LaunchedEffect(t.phase, t.turn) { if (t.phase == TimerPhase.EXPIRED && phoneSounds) app.sounds.buzzer() }
    var secondsText by remember(t.fixedSeconds) { mutableStateOf(t.fixedSeconds.toString()) }
    val remaining = t.remainingAt(now)
    val running = t.phase == TimerPhase.RUNNING
    val expired = t.phase == TimerPhase.EXPIRED
    val left = if (t.totalMs > 0) remaining.toFloat() / t.totalMs else 1f
    val blink = rememberInfiniteTransition(label = "blink").animateFloat(0.45f, 1f, infiniteRepeatable(tween(300), RepeatMode.Reverse), label = "b")
    Page("Reloj de turno", nav) { pad ->
        Column(Modifier.padding(pad).padding(horizontal = 16.dp).fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(t.mode == TimerMode.FIXED, { app.tools.setTimerMode(TimerMode.FIXED) }, label = { Text("Fijo") })
                FilterChip(t.mode == TimerMode.RANDOM, { app.tools.setTimerMode(TimerMode.RANDOM) }, label = { Text("Aleatorio") })
                Spacer(Modifier.weight(1f))
                FilterChip(settings.timerSounds, { scope.launch { app.settingsStore.setTimerSounds(!settings.timerSounds) } },
                    label = { Text(if (settings.timerSounds) "🔊 Sonido" else "🔇 Sonido") })
            }
            if (t.mode == TimerMode.FIXED) {
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(secondsText, { v -> secondsText = v.filter(Char::isDigit).take(4); secondsText.toIntOrNull()?.let(app.tools::setFixedSeconds) },
                        Modifier.width(110.dp), label = { Text("Segundos") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    listOf(30, 60, 90).forEach { s -> FilterChip(t.fixedSeconds == s, { secondsText = "$s"; app.tools.setFixedSeconds(s) }, label = { Text("$s s") }) }
                }
            } else {
                Text("Entre 15 y 45 s al azar. Nadie sabe cuánto queda.", fontSize = 12.sp, color = Neon.Muted, modifier = Modifier.padding(top = 8.dp))
            }
            Spacer(Modifier.weight(1f))
            // Botón principal: un círculo grande al centro; tocarlo pasa al siguiente turno.
            Box(Modifier.size(270.dp).clip(CircleShape).clickable(onClick = app.tools::nextTurn), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize().padding(10.dp)) {
                    val stroke = androidx.compose.ui.graphics.drawscope.Stroke(14f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    drawCircle(Neon.Bg1, radius = size.minDimension / 2)
                    drawArc(Color.White.copy(alpha = 0.08f), 0f, 360f, false, style = stroke)
                    val ringColor = when { expired -> Neon.Loss; t.mode == TimerMode.FIXED && running && remaining <= 10_000 -> Neon.Loss; else -> Neon.Champagne }
                    when {
                        expired -> drawArc(ringColor.copy(alpha = blink.value), 0f, 360f, false, style = stroke)
                        t.mode == TimerMode.FIXED -> drawArc(ringColor, -90f, 360f * left, false, style = stroke)
                        running -> drawArc(ringColor.copy(alpha = blink.value), 0f, 360f, false, style = stroke)
                        else -> drawArc(ringColor.copy(alpha = 0.6f), 0f, 360f, false, style = stroke)
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (t.turn > 0) Text("TURNO ${t.turn}", fontSize = 11.sp, letterSpacing = 3.sp, color = Neon.Muted)
                    when {
                        expired -> Text("¡TIEMPO!", fontSize = 40.sp, fontWeight = FontWeight.Black, color = Neon.Loss, modifier = Modifier.alpha(blink.value))
                        t.mode == TimerMode.FIXED -> Text(clockLabel(remaining), fontSize = 64.sp, fontWeight = FontWeight.ExtraBold,
                            color = if (running && remaining <= 10_000) Neon.Loss else Neon.Text)
                        running -> Text("· · ·", fontSize = 44.sp, fontWeight = FontWeight.ExtraBold, color = Neon.Champagne, modifier = Modifier.alpha(blink.value))
                        else -> Text("Listo", fontSize = 40.sp, fontWeight = FontWeight.Medium, color = Neon.Text)
                    }
                    Text(if (t.turn == 0) "Toca para empezar" else "Toca: siguiente turno", fontSize = 12.sp, color = Neon.ChampagneLight,
                        modifier = Modifier.padding(top = 6.dp))
                }
            }
            Spacer(Modifier.weight(1f))
            OutlinedButton(onClick = app.tools::stopTimer, Modifier.padding(bottom = 20.dp), enabled = running || expired) { Text("Detener contador") }
        }
    }
}
