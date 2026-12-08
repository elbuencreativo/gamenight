package com.gamenight.tv.ui

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.draw.blur
import com.gamenight.design.NeonMotion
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import com.gamenight.tv.spotify.SpotifyCard
import com.gamenight.tv.spotify.SpotifyRepository
import com.gamenight.tv.spotify.spotifyCardVisible
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gamenight.shared.protocol.LeadChanged
import com.gamenight.shared.protocol.SlotSpin
import com.gamenight.shared.protocol.DiceRolled
import com.gamenight.tv.audio.Clip
import com.gamenight.design.Neon
import com.gamenight.design.BrandRow
import com.gamenight.design.NeonBackground
import com.gamenight.updater.UpdateController
import com.gamenight.updater.UpdateUiState
import com.gamenight.tv.audio.Sounds
import com.gamenight.shared.protocol.ScoreChanged
import com.gamenight.shared.protocol.TvScreen
import com.gamenight.tv.server.TvServer
import com.gamenight.tv.server.TvUiState
import kotlinx.coroutines.delay

@Composable
fun TvRoot(server: TvServer, sounds: Sounds? = null, spotify: SpotifyRepository? = null, updates: UpdateController? = null, versionName: String = "") {
    val ui by server.ui.collectAsStateWithLifecycle()
    var step by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(BURN_IN_STEP_MS); step++ } }

    // Momentos del marcador
    var flash by remember { mutableStateOf<ScoreFlash?>(null) }
    var leadBanner by remember { mutableStateOf<String?>(null) }
    var spin by remember { mutableStateOf<Pair<String, Long>?>(null) }
    var diceNonce by remember { mutableStateOf<Long?>(null) }
    val screenType = ((ui as? TvUiState.Showing)?.screen)?.let { it::class }
    LaunchedEffect(screenType) {
        if (screenType != TvScreen.FirstPlayer::class) spin = null
        if (screenType != TvScreen.Dice::class) diceNonce = null
        if (screenType == TvScreen.Podium::class) sounds?.play(Clip.PODIUM, server.settings.value.soundsOn)
    }
    LaunchedEffect(Unit) {
        server.moments.collect { m ->
            val screen = (server.ui.value as? TvUiState.Showing)?.screen as? TvScreen.Counter
            when (m) {
                is ScoreChanged -> flash = ScoreFlash(m.playerId, m.delta, System.nanoTime())
                is SlotSpin -> spin = m.winnerId to System.nanoTime()
                is DiceRolled -> { diceNonce = m.nonce; sounds?.play(Clip.SPIN, server.settings.value.soundsOn) }
                is LeadChanged -> leadBanner = screen?.rows?.firstOrNull { it.player.id == m.playerId }?.let { "¡${it.player.name} toma el liderato!" }
                else -> Unit
            }
        }
    }
    LaunchedEffect(flash) { if (flash != null) { delay(1_200); flash = null } }
    LaunchedEffect(leadBanner) { if (leadBanner != null) { delay(2_500); leadBanner = null } }

    NeonBackground(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().offset { burnInOffset(step) }) {
            // Transición entre pantallas: la nueva entra deslizándose, escalada y desenfocada, y se enfoca.
            AnimatedContent(
                targetState = ui,
                contentKey = ::screenKey,
                transitionSpec = {
                    (slideInVertically(tween(NeonMotion.MEDIUM)) { it / 14 } + scaleIn(tween(NeonMotion.MEDIUM), initialScale = 0.96f) +
                        fadeIn(tween(NeonMotion.MEDIUM))) togetherWith
                        (fadeOut(tween(NeonMotion.SHORT)) + scaleOut(tween(NeonMotion.SHORT), targetScale = 1.02f))
                },
                label = "screen",
            ) { st ->
                val blur by transition.animateDp(label = "blur") { if (it == EnterExitState.Visible) 0.dp else 12.dp }
                // El desenfoque solo mientras dura la transición: aplicado siempre (aunque en 0) obliga a la GPU a
                // componer la pantalla entera en una capa aparte en cada cuadro.
                Box(Modifier.fillMaxSize().then(if (Build.VERSION.SDK_INT >= 31 && blur > 0.5.dp) Modifier.blur(blur) else Modifier)) {
                    when (st) {
                        is TvUiState.Waiting -> {
                            val u = updates?.state?.collectAsStateWithLifecycle()?.value
                            WaitingScreen(st, updateLine(u, versionName), versionName)
                        }
                        is TvUiState.Confirming -> ConfirmScreen(st)
                        is TvUiState.Showing -> {
                            val set by server.settings.collectAsStateWithLifecycle()
                            ScreenFor(st.screen, flash, leadBanner, spin, diceNonce, set.timerSounds, sounds)
                        }
                    }
                }
            }
            // Marca GameNight en todas las pantallas (fuera de la transición).
            BrandRow(14.sp, Modifier.padding(start = 34.dp, top = 24.dp))
            // Fuera de la transición: avisos que no deben animarse con la pantalla.
            (ui as? TvUiState.Showing)?.let { s ->
                if (!s.connected) ReconnectOverlay(s.pairCode)
                updateBadge(updates?.state?.collectAsStateWithLifecycle()?.value)?.let { msg ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) {
                        TvText(msg, 22.sp, androidx.compose.ui.graphics.Color.White, FontWeight.Bold, Modifier.padding(20.dp)
                            .background(Neon.PrimaryGradient, RoundedCornerShape(20.dp)).padding(horizontal = 18.dp, vertical = 8.dp))
                    }
                }
            }
        }
        if (spotify != null) {
            val settings by server.settings.collectAsStateWithLifecycle()
            SpotifyCard(spotify, spotifyCardVisible(ui, settings.showSpotify), Modifier.align(Alignment.TopEnd).padding(end = 48.dp, top = 21.dp))
        }
    }
}

@Composable
private fun ScreenFor(
    screen: TvScreen, flash: ScoreFlash?, leadBanner: String?, spin: Pair<String, Long>?, diceNonce: Long?,
    timerSounds: Boolean, sounds: Sounds?,
) {
    when (screen) {
        is TvScreen.Counter -> CounterScreen(screen, flash, leadBanner)
        is TvScreen.Podium -> PodiumScreen(screen)
        is TvScreen.FirstPlayer -> SlotScreen(screen, spin) { sounds?.tick() }
        is TvScreen.Dice -> DiceScreen(screen, diceNonce)
        is TvScreen.Life -> LifeScreen(screen, flash)
        is TvScreen.Rules -> RulesScreen(screen)
        is TvScreen.Timer -> TimerScreen(screen, timerSounds, onTick = { tock -> sounds?.tick(tock) }, onBuzzer = { sounds?.play(Clip.BUZZER, true) })
    }
}

/** Línea de actualización en la pantalla de espera (OK busca o instala). */
fun updateLine(s: UpdateUiState?, versionName: String): String = when (s) {
    null -> ""
    UpdateUiState.Idle, UpdateUiState.UpToDate -> "OK en el control · buscar actualización"
    UpdateUiState.Checking -> "Buscando actualización…"
    is UpdateUiState.Available -> "⬆️ Nueva versión ${s.info.versionName} · OK para instalar"
    is UpdateUiState.NeedsPermission -> "Permite instalar apps desde GameNight y pulsa OK otra vez"
    is UpdateUiState.Downloading -> "Descargando ${s.info.versionName}…"
    is UpdateUiState.Installing -> "Abriendo el instalador…"
    is UpdateUiState.Failed -> "${s.message} · OK para reintentar"
}

/** Aviso de actualización en cualquier pantalla (no solo en la de espera); OK la instala. */
fun updateBadge(s: UpdateUiState?): String? = when (s) {
    is UpdateUiState.Available -> "⬆️ Versión ${s.info.versionName} disponible · pulsa OK"
    is UpdateUiState.NeedsPermission -> "Permite instalar apps desde GameNight y pulsa OK"
    is UpdateUiState.Downloading -> "Descargando ${s.info.versionName}…"
    is UpdateUiState.Installing -> "Abriendo el instalador…"
    else -> null
}

/** Clave estable por tipo de pantalla: cambios de datos o de conexión no disparan una transición. */
fun screenKey(ui: TvUiState): String = when (ui) {
    is TvUiState.Waiting -> "waiting"
    is TvUiState.Confirming -> "confirm"
    is TvUiState.Showing -> when (ui.screen) {
        is TvScreen.Counter -> "counter"
        is TvScreen.Podium -> "podium"
        is TvScreen.FirstPlayer -> "first_player"
        is TvScreen.Dice -> "dice"
        is TvScreen.Timer -> "timer"
        is TvScreen.Life -> "life"
        is TvScreen.Rules -> "rules"
    }
}
