package com.gamenight.tv.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.shared.protocol.TvScreen
import kotlin.math.cos
import kotlin.math.sin

/** Ángulo final (grados, ≥ [turns] vueltas) para que la flecha de arriba quede en el centro del sector del ganador. */
fun rouletteTargetAngle(players: List<String>, winnerId: String, turns: Int = 5): Float {
    val w = 360f / players.size
    val center = players.indexOf(winnerId).coerceAtLeast(0) * w + w / 2f
    return turns * 360f + ((360f - center) % 360f + 360f) % 360f
}

private val SpinEasing = CubicBezierEasing(0.15f, 0.85f, 0.25f, 1f)
const val SPIN_DURATION_MS = 4_200

/**
 * Ruleta: [spin] cambia (con un nonce) cuando llega un RouletteSpin y dispara la animación.
 * Si la TV se reconectó y solo conoce [TvScreen.Roulette.winnerId], salta directo al resultado.
 */
@Composable
fun RouletteScreen(s: TvScreen.Roulette, spin: Pair<String, Long>?) {
    val ids = s.players.map { it.id }
    val rotation = remember { Animatable(0f) }
    var shownWinner by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(spin) {
        val (winner, _) = spin ?: return@LaunchedEffect
        shownWinner = null
        val base = (kotlin.math.ceil(rotation.value / 360f) * 360f)
        rotation.animateTo(base + rouletteTargetAngle(ids, winner), tween(SPIN_DURATION_MS, easing = SpinEasing))
        shownWinner = winner
    }
    LaunchedEffect(s.winnerId) {
        if (spin == null && s.winnerId != null && shownWinner == null) {
            rotation.snapTo(rouletteTargetAngle(ids, s.winnerId!!, turns = 0)); shownWinner = s.winnerId
        }
    }
    val winner = s.players.firstOrNull { it.id == shownWinner }
    val zoom by animateFloatAsState(if (winner != null) 1.08f else 1f, tween(600), label = "zoom")

    Row(Modifier.fillMaxSize().padding(32.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(440.dp).graphicsLayer { scaleX = zoom; scaleY = zoom }, contentAlignment = Alignment.Center) {
            Wheel(s, rotation.value)
            // Flecha fija arriba
            Canvas(Modifier.size(440.dp)) {
                val p = Path().apply {
                    moveTo(size.width / 2 - 22f, 0f); lineTo(size.width / 2 + 22f, 0f); lineTo(size.width / 2, 44f); close()
                }
                drawPath(p, Palette.Text)
            }
        }
        Column(Modifier.padding(start = 40.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            TvText("${s.gameEmoji} ${s.gameName}", 32.sp, Palette.TextMuted)
            if (winner != null) {
                TvText("¡Empieza", 48.sp, Palette.Text, FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PlayerAvatar(winner, 64.dp)
                    TvText(" ${winner.name}!", 56.sp, Palette.Accent, FontWeight.Bold)
                }
            } else {
                TvText("¿Quién empieza?", 48.sp, Palette.Text, FontWeight.Bold)
                TvText(if (spin != null) "Girando…" else "Gira la ruleta desde el celular", 26.sp, Palette.TextMuted)
            }
            if (s.excluded.isNotEmpty() && winner == null) TvText("Atenuados: ya empezaron esta noche", 24.sp, Palette.TextMuted)
        }
    }
}

@Composable
private fun Wheel(s: TvScreen.Roulette, rotation: Float) {
    val n = s.players.size.coerceAtLeast(1)
    val sweep = 360f / n
    Box(Modifier.size(400.dp).graphicsLayer { rotationZ = rotation }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(400.dp)) {
            s.players.forEachIndexed { i, p ->
                val alpha = if (p.id in s.excluded) 0.35f else 1f
                drawArc(Color(p.color).copy(alpha = alpha), -90f + i * sweep, sweep, useCenter = true, size = Size(size.width, size.height))
                drawArc(Palette.Background, -90f + i * sweep, sweep, useCenter = true, style = Stroke(4f), size = Size(size.width, size.height))
            }
            drawCircle(Palette.Background, radius = size.minDimension * 0.09f, center = Offset(size.width / 2, size.height / 2))
        }
        s.players.forEachIndexed { i, p ->
            val a = Math.toRadians((-90f + i * sweep + sweep / 2).toDouble())
            val r = 130f
            BasicText(
                p.emoji,
                Modifier.offset((cos(a) * r).dp, (sin(a) * r).dp).graphicsLayer { alpha = if (p.id in s.excluded) 0.4f else 1f },
                style = TextStyle(fontSize = 40.sp),
            )
        }
    }
}
