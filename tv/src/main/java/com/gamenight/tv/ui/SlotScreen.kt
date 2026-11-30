package com.gamenight.tv.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.design.GradientText
import com.gamenight.design.Neon
import com.gamenight.shared.protocol.PlayerView
import com.gamenight.shared.protocol.TvScreen
import kotlin.math.floor
import kotlin.math.pow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Fila del carrete donde se detiene: [loops] vueltas completas y luego el ganador. */
fun slotStopRow(players: List<String>, winnerId: String, loops: Int): Int = loops * players.size + players.indexOf(winnerId).coerceAtLeast(0)

/** Carrete: los jugadores repetidos lo suficiente para girar y detenerse con una fila de margen. */
fun <T> slotReel(players: List<T>, loops: Int): List<T> = List((loops + 2) * players.size) { players[it % players.size] }

/** Arranque rápido y frenado largo (como Regalo Robado). */
fun slotEase(p: Float): Float = 1f - (1f - p.coerceIn(0f, 1f)).pow(3)

private const val SLOT_LOOPS = 7
private const val SLOT_SPIN_MS = 4_800
private val RowHeight = 110.dp

/**
 * Tragaperras de un carrete: [spin] cambia (con un nonce) con cada SlotSpin. Hace tic al pasar cada nombre,
 * tiembla al detenerse y revela al ganador. Sin animación previa (TV reconectada) muestra el resultado directo.
 */
@Composable
fun SlotScreen(s: TvScreen.FirstPlayer, spin: Pair<String, Long>?, onTick: () -> Unit) {
    val ids = s.players.map { it.id }
    val reel = remember(ids) { slotReel(s.players, SLOT_LOOPS) }
    val pos = remember { Animatable(0f) } // en filas
    val shake = remember { Animatable(0f) }
    val reveal = remember { Animatable(0f) }
    var shownWinner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(ids) {
        var last = -1
        snapshotFlow { floor(pos.value).toInt() }.collect { r -> if (last >= 0 && r != last && shownWinner == null) onTick(); last = r }
    }
    LaunchedEffect(spin) {
        val (winner, _) = spin ?: return@LaunchedEffect
        shownWinner = null; reveal.snapTo(0f)
        pos.snapTo((pos.value % ids.size.coerceAtLeast(1)))
        val stop = slotStopRow(ids, winner, SLOT_LOOPS).toFloat()
        pos.animateTo(stop, tween(SLOT_SPIN_MS, easing = { slotEase(it) }))
        launch { shake.animateTo(0f, keyframes { durationMillis = 500; -22f at 80; 22f at 180; -14f at 280; 8f at 380; 0f at 500 }) }
        delay(550)
        shownWinner = winner
        reveal.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
    }
    LaunchedEffect(s.winnerId) {
        if (spin == null && s.winnerId != null && shownWinner == null) {
            pos.snapTo(slotStopRow(ids, s.winnerId!!, 0).toFloat()); shownWinner = s.winnerId; reveal.snapTo(1f)
        }
    }
    val winner = s.players.firstOrNull { it.id == shownWinner }

    Row(Modifier.fillMaxSize().padding(40.dp), verticalAlignment = Alignment.CenterVertically) {
        // Máquina
        Box(
            Modifier.width(520.dp).height(RowHeight * 3).offset { IntOffset(shake.value.dp.roundToPx(), 0) }
                .background(Neon.Bg0.copy(alpha = 0.7f), RoundedCornerShape(24.dp))
                .border(3.dp, Brush.verticalGradient(listOf(Neon.Magenta, Neon.Cyan)), RoundedCornerShape(24.dp)),
        ) {
            // Carrete con desvanecido arriba y abajo
            Box(
                Modifier.fillMaxSize().clipToBounds()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(Brush.verticalGradient(0f to Color.Transparent, 0.32f to Color.Black, 0.68f to Color.Black, 1f to Color.Transparent),
                            blendMode = BlendMode.DstIn)
                    },
            ) {
                val first = floor(pos.value).toInt()
                val frac = pos.value - first
                for (k in -2..2) {
                    val idx = first + k
                    if (idx < 0 || idx >= reel.size) continue
                    val p = reel[idx]
                    val y = RowHeight * (1 + k - frac)
                    SlotRow(p, Modifier.offset(y = y), highlight = k == 0 && shownWinner == p.id)
                }
            }
            // Franja central
            Box(Modifier.fillMaxWidth().height(RowHeight).offset(y = RowHeight)
                .border(2.dp, Neon.Cyan.copy(alpha = 0.8f), RoundedCornerShape(12.dp)))
        }
        Column(Modifier.padding(start = 40.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TvText("🎰 Primer jugador", 30.sp, Palette.TextMuted)
            if (winner != null) {
                Column(Modifier.graphicsLayer { val k = 0.4f + 0.6f * reveal.value; scaleX = k; scaleY = k; alpha = reveal.value.coerceIn(0f, 1f) }) {
                    TvText("¡Empieza", 48.sp, Palette.Text, FontWeight.Bold)
                    GradientText("${winner.name}!", 72.sp)
                }
            } else {
                TvText("¿Quién empieza?", 48.sp, Palette.Text, FontWeight.Bold)
                TvText(if (spin != null) "Girando…" else "Gira desde el celular", 26.sp, Palette.TextMuted)
            }
        }
    }
}

@Composable
private fun SlotRow(p: PlayerView, modifier: Modifier, highlight: Boolean) {
    Row(modifier.fillMaxWidth().height(RowHeight).padding(horizontal = 28.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center) {
        Box(Modifier.width(18.dp).height(18.dp).background(Color(p.color), RoundedCornerShape(9.dp)))
        TvText("  ${p.name}", 52.sp, if (highlight) Neon.Cyan else Palette.Text, FontWeight.ExtraBold)
    }
}
