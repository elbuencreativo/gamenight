package com.gamenight.mobile.ui

import android.app.Activity
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.gamenight.mobile.data.AppSettings
import com.gamenight.design.GlassCard
import com.gamenight.design.Neon
import com.gamenight.design.NeonPrimaryButton
import androidx.compose.foundation.border
import com.gamenight.mobile.domain.AppState
import com.gamenight.mobile.domain.NightController
import com.gamenight.mobile.domain.totals
import com.gamenight.shared.model.MatchStatus
import com.gamenight.shared.model.Player
import com.gamenight.shared.rules.placements
import kotlinx.coroutines.launch

private fun signed(n: Int) = if (n >= 0) "+$n" else "$n"

@Composable
fun ScoreboardScreen(c: NightController, state: AppState, settings: AppSettings, nav: Nav) {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val m = state.current
    if (m == null || m.status != MatchStatus.PLAYING) {
        LaunchedEffect(Unit) { if (state.lastPodium != null) nav.reset(Route.Night, Route.MatchEnd) else if (state.night != null) nav.reset(Route.Night) else nav.reset() }
        return
    }
    DisposableEffect(Unit) {
        val window = (view.context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    var confirmFinish by remember { mutableStateOf(false) }
    var confirmCancel by remember { mutableStateOf(false) }
    var keypadFor by remember { mutableStateOf<Player?>(null) }
    val totals = state.totals()
    val order = placements(totals, m.rules.winRule)
    fun add(id: String, d: Int) {
        if (settings.haptics) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        scope.launch { c.addScore(id, d) }
    }
    val last = state.events.lastOrNull()

    Page("${m.gameEmoji} ${m.gameName}", nav, bottomBar = {
        Surface(color = Neon.Bg0.copy(alpha = 0.92f)) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        last?.let { "Último: ${state.players[it.playerId]?.name ?: "?"} ${signed(it.delta)}" } ?: "Toca el número para escribir",
                        Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall, maxLines = 1,
                    )
                    OutlinedButton(onClick = { scope.launch { c.undo() } }, enabled = last != null) { Text("Deshacer") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { confirmCancel = true }, Modifier.weight(1f)) { Text("Cancelar partida") }
                    NeonPrimaryButton("Fin de la partida", { confirmFinish = true }, Modifier.weight(1f), height = 44.dp)
                }
            }
        }
    }) { pad ->
        LazyColumn(Modifier.padding(pad).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(order, key = { it.playerId }) { pl ->
                val p = state.players[pl.playerId] ?: return@items
                GlassCard(Modifier.animateItem(), glow = pl.place == 1 && pl.total != 0) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PlayerAvatar(p.color, p.emoji, 40.dp)
                            Text(p.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text("${pl.total}", fontSize = 40.sp, fontWeight = FontWeight.ExtraBold,
                                color = if (pl.place == 1 && pl.total != 0) Neon.Cyan else Neon.Text,
                                modifier = Modifier.clickable { keypadFor = p }.padding(horizontal = 8.dp))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            m.rules.buttons.forEach { b -> ScoreButton(b, Neon.Gain, Modifier.weight(1f)) { add(p.id, b) } }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            m.rules.buttons.forEach { b -> ScoreButton(-b, Neon.Loss, Modifier.weight(1f)) { add(p.id, -b) } }
                        }
                    }
                }
            }
        }
    }

    keypadFor?.let { p ->
        KeypadDialog(p.name, onDismiss = { keypadFor = null }) { d -> keypadFor = null; add(p.id, d) }
    }
    if (confirmFinish) AlertDialog(
        onDismissRequest = { confirmFinish = false },
        title = { Text("¿Fin de la partida?") },
        text = { Text("La TV mostrará al ganador y el podio.") },
        confirmButton = { TextButton(onClick = { confirmFinish = false; scope.launch { c.finishMatch(); nav.reset(Route.Night, Route.MatchEnd) } }) { Text("Mostrar ganador") } },
        dismissButton = { TextButton(onClick = { confirmFinish = false }) { Text("Seguir jugando") } },
    )
    if (confirmCancel) AlertDialog(
        onDismissRequest = { confirmCancel = false },
        title = { Text("¿Cancelar la partida?") },
        text = { Text("Se descartan los puntos y no cuenta para la noche.") },
        confirmButton = { TextButton(onClick = { confirmCancel = false; scope.launch { c.cancelMatch(); nav.reset(Route.Night) } }) { Text("Cancelar partida") } },
        dismissButton = { TextButton(onClick = { confirmCancel = false }) { Text("Seguir jugando") } },
    )
    if (state.targetPrompt) {
        val leader = order.firstOrNull()?.let { state.players[it.playerId]?.name } ?: "?"
        AlertDialog(
            onDismissRequest = c::dismissTargetPrompt,
            title = { Text("¿$leader ganó?") },
            text = { Text("Se alcanzó la meta de ${m.rules.targetScore} puntos.") },
            confirmButton = { TextButton(onClick = { scope.launch { c.finishMatch(); nav.reset(Route.Night, Route.MatchEnd) } }) { Text("Terminar") } },
            dismissButton = { TextButton(onClick = c::dismissTargetPrompt) { Text("Seguir jugando") } },
        )
    }
}

@Composable
private fun ScoreButton(value: Int, color: Color, modifier: Modifier, onPress: () -> Unit) {
    Box(
        modifier.height(48.dp).widthIn(min = 56.dp)
            .background(color.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .clickable(onClick = onPress),
        contentAlignment = Alignment.Center,
    ) { Text(signed(value), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = color) }
}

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
        confirmButton = {
            TextButton(enabled = value != null && value > 0, onClick = { onApply(if (negative) -value!! else value!!) }) { Text("Aplicar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
