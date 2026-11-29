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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.mobile.data.AppSettings
import com.gamenight.mobile.domain.AppState
import com.gamenight.mobile.domain.NightController
import com.gamenight.shared.model.MatchStatus
import kotlinx.coroutines.launch

@Composable
fun RouletteScreen(c: NightController, state: AppState, settings: AppSettings, nav: Nav) {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val m = state.current
    val draw = state.draw
    if (m == null || m.status != MatchStatus.SETUP || draw == null) {
        LaunchedEffect(Unit) { if (m?.status == MatchStatus.PLAYING) nav.reset(Route.Night, Route.Scoreboard) else nav.reset(Route.Night) }
        return
    }
    val winner = state.pendingStarterId?.let { state.players[it] }
    LaunchedEffect(state.pendingStarterId) {
        if (state.pendingStarterId != null && settings.haptics) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
    Page("${m.gameEmoji} ${m.gameName}", nav) { pad ->
        PageColumn(pad) {
            Text("¿Quién empieza?", style = MaterialTheme.typography.titleLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                m.playerIds.forEach { id ->
                    val p = state.players[id] ?: return@forEach
                    val out = id in draw.excluded
                    androidx.compose.foundation.layout.Column(Modifier.alpha(if (out) 0.35f else 1f)) {
                        PlayerAvatar(p.color, p.emoji, 56.dp); Text(p.name)
                    }
                }
            }
            if (draw.excluded.isNotEmpty()) Text("Atenuados: ya empezaron esta noche.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (winner != null) {
                Text("¡Empieza ${winner.name}!", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(vertical = 16.dp))
                Button(onClick = { scope.launch { c.startMatch(); nav.reset(Route.Night, Route.Scoreboard) } }, Modifier.fillMaxWidth().height(56.dp)) {
                    Text("Empezar partida")
                }
                FilledTonalButton(onClick = { scope.launch { c.spin() } }, Modifier.fillMaxWidth()) { Text("Volver a girar") }
            } else {
                Button(onClick = { scope.launch { c.spin() } }, Modifier.fillMaxWidth().height(72.dp)) { Text("Girar", fontSize = 24.sp) }
            }
        }
    }
}
