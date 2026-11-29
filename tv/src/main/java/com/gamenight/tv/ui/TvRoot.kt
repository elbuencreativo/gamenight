package com.gamenight.tv.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gamenight.shared.protocol.LeadChanged
import com.gamenight.shared.protocol.ScoreChanged
import com.gamenight.shared.protocol.TvScreen
import com.gamenight.tv.server.TvServer
import com.gamenight.tv.server.TvUiState
import kotlinx.coroutines.delay

@Composable
fun TvRoot(server: TvServer) {
    val ui by server.ui.collectAsStateWithLifecycle()
    var step by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(BURN_IN_STEP_MS); step++ } }

    // Momentos del marcador
    var flash by remember { mutableStateOf<ScoreFlash?>(null) }
    var leadBanner by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        server.moments.collect { m ->
            val screen = (server.ui.value as? TvUiState.Showing)?.screen as? TvScreen.Scoreboard
            when (m) {
                is ScoreChanged -> flash = ScoreFlash(m.playerId, m.delta, System.nanoTime())
                is LeadChanged -> leadBanner = screen?.rows?.firstOrNull { it.player.id == m.playerId }?.let { "¡${it.player.name} toma el liderato!" }
                else -> Unit
            }
        }
    }
    LaunchedEffect(flash) { if (flash != null) { delay(1_200); flash = null } }
    LaunchedEffect(leadBanner) { if (leadBanner != null) { delay(2_500); leadBanner = null } }

    Box(Modifier.fillMaxSize().background(Palette.Background)) {
        Box(Modifier.fillMaxSize().offset { burnInOffset(step) }) {
            when (val s = ui) {
                is TvUiState.Waiting -> WaitingScreen(s)
                is TvUiState.Confirming -> ConfirmScreen(s)
                is TvUiState.Showing -> {
                    Crossfade(s.screen::class, label = "screen") { _ ->
                        ScreenFor(s.screen, flash, leadBanner)
                    }
                    if (!s.connected) ReconnectOverlay()
                }
            }
        }
        DimOverlay(ui)
    }
}

@Composable
private fun ScreenFor(screen: TvScreen, flash: ScoreFlash?, leadBanner: String?) {
    when (screen) {
        is TvScreen.NightIdle -> NightIdleScreen(screen)
        is TvScreen.Scoreboard -> ScoreboardScreen(screen, flash, leadBanner)
        else -> Box(Modifier.fillMaxSize()) { TvText(screen::class.simpleName.orEmpty()) }
    }
}

/** Reposo de la noche sin cambios por [DIM_AFTER_MS] → capa negra al 40 %. */
@Composable
private fun DimOverlay(ui: TvUiState) {
    var dim by remember { mutableStateOf(false) }
    val idle = (ui as? TvUiState.Showing)?.screen as? TvScreen.NightIdle
    LaunchedEffect(ui) {
        dim = false
        if (idle != null) { delay(DIM_AFTER_MS); dim = true }
    }
    if (dim) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f)))
}
