package com.gamenight.mobile.ui

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.mobile.data.AppSettings
import com.gamenight.mobile.domain.AppState
import com.gamenight.mobile.domain.NightController
import com.gamenight.shared.model.MatchStatus
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gamenight.shared.protocol.ROULETTE_REVEAL_MS

@Composable
fun RouletteScreen(c: NightController, state: AppState, settings: AppSettings, nav: Nav, tvConnected: Boolean = false) {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val m = state.current
    val draw = state.draw
    if (m == null || m.status != MatchStatus.SETUP || draw == null) {
        LaunchedEffect(Unit) { if (m?.status == MatchStatus.PLAYING) nav.reset(Route.Night, Route.Scoreboard) else nav.reset(Route.Night) }
        return
    }
    // No adelantar el resultado: con la TV conectada se espera a que su ruleta termine.
    var revealed by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state.pendingStarterId) {
        val id = state.pendingStarterId ?: run { revealed = null; return@LaunchedEffect }
        revealed = null
        if (tvConnected) delay(ROULETTE_REVEAL_MS)
        revealed = id
        if (settings.haptics) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
    val winner = revealed?.let { state.players[it] }
    Page("${m.gameEmoji} ${m.gameName}", nav) { pad ->
        PageColumn(pad) {
            Text("¿Quién empieza?", style = MaterialTheme.typography.titleLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                m.playerIds.forEach { id ->
                    val p = state.players[id] ?: return@forEach
                    androidx.compose.foundation.layout.Column {
                        PlayerAvatar(p.color, p.emoji, 56.dp); Text(p.name)
                    }
                }
            }
            if (state.pendingStarterId != null && winner == null) {
                Text("🎡 Mira la TV…", fontSize = 32.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 16.dp))
            } else if (winner != null) {
                Text("¡Empieza ${winner.name}!", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(vertical = 16.dp))
                Button(onClick = { scope.launch { c.startMatch(); nav.reset(Route.Night, Route.Scoreboard) } }, Modifier.fillMaxWidth().height(56.dp)) {
                    Text("Empezar partida")
                }
                FilledTonalButton(onClick = { scope.launch { c.spin() } }, Modifier.fillMaxWidth()) { Text("Volver a girar") }
            } else {
                Button(onClick = { scope.launch { c.spin() } }, Modifier.fillMaxWidth().height(72.dp)) { Text("Girar", fontSize = 24.sp) }
            }
            androidx.compose.material3.TextButton(onClick = { scope.launch { c.cancelMatch(); nav.reset(Route.Night) } }) { Text("Cancelar partida") }
        }
    }
}
