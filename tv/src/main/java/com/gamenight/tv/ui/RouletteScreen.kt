package com.gamenight.tv.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.shared.protocol.TvScreen
import com.gamenight.design.GradientText
import com.gamenight.design.Neon
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Ángulo final (grados, ≥ [turns] vueltas) para que la flecha de arriba quede en el centro del sector del ganador. */
fun rouletteTargetAngle(players: List<String>, winnerId: String, turns: Int = 5): Float {
    val w = 360f / players.size
    val center = players.indexOf(winnerId).coerceAtLeast(0) * w + w / 2f
    return turns * 360f + ((360f - center) % 360f + 360f) % 360f
}

/** Sector que está bajo la flecha para una rotación dada (sentido horario desde arriba). */
fun sectorUnderPointer(rotation: Float, count: Int): Int {
    val w = 360f / count
    val a = ((360f - rotation % 360f) % 360f + 360f) % 360f
    return floor(a / w).toInt().coerceIn(0, count - 1)
}

/** Arranque rápido y final muy lento: los últimos sectores pasan de a uno, con suspenso. */
private val SpinEasing = CubicBezierEasing(0.1f, 0.75f, 0.12f, 1f)
const val SPIN_DURATION_MS = 6_500

/**
 * Ruleta con drama: gira despacio mientras espera; al tirar, la flecha "golpea" cada sector que pasa y frena lento;
 * al final un destello y el ganador aparece con rebote. [spin] cambia (con un nonce) con cada RouletteSpin.
 * Si la TV se reconectó y solo conoce [TvScreen.Roulette.winnerId], salta directo al resultado.
 */
@Composable
fun RouletteScreen(s: TvScreen.Roulette, spin: Pair<String, Long>?) {
    val ids = s.players.map { it.id }
    val scope = rememberCoroutineScope()
    val rotation = remember { Animatable(0f) }
    val pointerKick = remember { Animatable(0f) }
    val flash = remember { Animatable(0f) }
    val reveal = remember { Animatable(0f) }
    var spinning by remember { mutableStateOf(false) }
    var shownWinner by remember { mutableStateOf<String?>(null) }

    // Mientras espera el giro: la rueda da vueltas lentas.
    LaunchedEffect(spin, shownWinner) {
        if (spin == null && shownWinner == null) {
            while (true) rotation.animateTo(rotation.value + 360f, tween(24_000, easing = LinearEasing))
        }
    }
    // Golpecito de la flecha en cada sector.
    LaunchedEffect(ids.size) {
        var last = -1
        snapshotFlow { sectorUnderPointer(rotation.value, ids.size.coerceAtLeast(1)) }.collect { sec ->
            if (spinning && sec != last) scope.launch { pointerKick.snapTo(-22f); pointerKick.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessHigh)) }
            last = sec
        }
    }
    LaunchedEffect(spin) {
        val (winner, _) = spin ?: return@LaunchedEffect
        shownWinner = null; reveal.snapTo(0f)
        spinning = true
        val base = kotlin.math.ceil(rotation.value / 360f) * 360f
        rotation.animateTo(base + rouletteTargetAngle(ids, winner, turns = 6), tween(SPIN_DURATION_MS, easing = SpinEasing))
        spinning = false
        delay(450) // un instante de silencio antes de revelar
        shownWinner = winner
        launch { flash.snapTo(0.85f); flash.animateTo(0f, tween(700)) }
        reveal.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
    }
    LaunchedEffect(s.winnerId) {
        if (spin == null && s.winnerId != null && shownWinner == null) {
            rotation.snapTo(rouletteTargetAngle(ids, s.winnerId!!, turns = 0)); shownWinner = s.winnerId; reveal.snapTo(1f)
        }
    }
    val winner = s.players.firstOrNull { it.id == shownWinner }
    val glow by rememberInfiniteTransition(label = "glow").animateFloat(0.25f, 0.7f, infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "g")
    val cover by produceState<ImageBitmap?>(null, s.gameImage) { value = s.gameImage?.let { RemoteImages.load(it) } }

    Box(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxSize().padding(28.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(460.dp), contentAlignment = Alignment.Center) {
                // Halo pulsante mientras gira
                // Halo neón: pulsa más fuerte mientras gira.
                Canvas(Modifier.size(460.dp)) {
                    val a = if (spinning) glow else 0.18f
                    drawCircle(Brush.radialGradient(listOf(Neon.Magenta.copy(alpha = a), Neon.Violet.copy(alpha = a * 0.4f), Color.Transparent)), radius = size.minDimension / 2)
                }
                Wheel(s, rotation.value, shownWinner)
                // Estela de luz bajo la flecha mientras gira.
                if (spinning) Canvas(Modifier.size(410.dp)) {
                    drawArc(Brush.sweepGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent)),
                        startAngle = -130f, sweepAngle = 80f, useCenter = true, alpha = 0.6f)
                }
                Canvas(Modifier.size(460.dp)) {
                    rotate(pointerKick.value, Offset(size.width / 2, 30f)) {
                        val p = Path().apply { moveTo(size.width / 2 - 24f, 4f); lineTo(size.width / 2 + 24f, 4f); lineTo(size.width / 2, 58f); close() }
                        drawPath(p, Color.White)
                    }
                }
            }
            Column(Modifier.padding(start = 32.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    cover?.let { Image(it, null, Modifier.size(72.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop); Spacer(Modifier.width(14.dp)) }
                    TvText("${s.gameEmoji} ${s.gameName}", 32.sp, Palette.TextMuted)
                }
                if (winner != null) {
                    Column(Modifier.graphicsLayer { scaleX = 0.4f + 0.6f * reveal.value; scaleY = 0.4f + 0.6f * reveal.value; alpha = reveal.value.coerceIn(0f, 1f) }) {
                        TvText("¡Empieza", 48.sp, Palette.Text, FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PlayerAvatar(winner, 76.dp)
                            GradientText(" ${winner.name}!", 64.sp)
                        }
                    }
                } else {
                    TvText("¿Quién empieza?", 48.sp, Palette.Text, FontWeight.Bold)
                    TvText(if (spin != null) "Girando…" else "Gira la ruleta desde el celular", 26.sp, Palette.TextMuted)
                }
            }
        }
        if (flash.value > 0f) Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = flash.value)))
    }
}

@Composable
private fun Wheel(s: TvScreen.Roulette, rotation: Float, winnerId: String?) {
    val n = s.players.size.coerceAtLeast(1)
    val sweep = 360f / n
    Box(Modifier.size(410.dp).graphicsLayer { rotationZ = rotation }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(410.dp)) {
            s.players.forEachIndexed { i, p ->
                // Solo tras el resultado se atenúan los demás (la regla de rotación no se muestra).
                val alpha = if (winnerId == null || p.id == winnerId) 1f else 0.3f
                drawArc(Color(p.color).copy(alpha = alpha), -90f + i * sweep, sweep, useCenter = true, size = Size(size.width, size.height))
                drawArc(Palette.Background, -90f + i * sweep, sweep, useCenter = true, style = Stroke(5f), size = Size(size.width, size.height))
            }
            drawCircle(Neon.Cyan, radius = size.minDimension / 2, style = Stroke(6f))
            drawCircle(Palette.Background, radius = size.minDimension * 0.09f, center = Offset(size.width / 2, size.height / 2))
        }
        s.players.forEachIndexed { i, p ->
            val a = Math.toRadians((-90f + i * sweep + sweep / 2).toDouble())
            val r = 135f
            BasicText(
                p.emoji,
                Modifier.offset((cos(a) * r).dp, (sin(a) * r).dp).graphicsLayer { alpha = if (winnerId == null || p.id == winnerId) 1f else 0.35f },
                style = TextStyle(fontSize = 42.sp),
            )
        }
    }
}
