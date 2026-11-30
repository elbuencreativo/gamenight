package com.gamenight.design

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import kotlin.math.floor
import kotlin.math.pow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class SlotEntry(val id: String, val name: String, val color: Long)

/** Fila del carrete donde se detiene: [loops] vueltas completas y luego el ganador. */
fun slotStopRow(ids: List<String>, winnerId: String, loops: Int): Int = loops * ids.size + ids.indexOf(winnerId).coerceAtLeast(0)

/** Carrete: los jugadores repetidos lo suficiente para girar y detenerse con margen. */
fun <T> slotReel(items: List<T>, loops: Int): List<T> = List((loops + 2) * items.size) { items[it % items.size] }

/** Arranque rápido y frenado largo. */
fun slotEase(p: Float): Float = 1f - (1f - p.coerceIn(0f, 1f)).pow(3)

const val SLOT_LOOPS = 7
const val SLOT_SPIN_MS = 4_800
/** Desde el giro hasta la revelación (giro + temblor + pausa). */
const val SLOT_TOTAL_MS = SLOT_SPIN_MS + 600L

/**
 * Tragaperras de un carrete (la misma en el celular y la TV): luces que persiguen el marco, desenfoque de
 * movimiento mientras gira rápido, tic por nombre ([onTick]), temblor al detenerse y [onStop] con el ganador.
 * Con [shownWinnerId] y sin [spin] (TV reconectada) se queda quieta en ese nombre.
 */
@Composable
fun SlotMachine(
    entries: List<SlotEntry>,
    spin: Pair<String, Long>?,
    shownWinnerId: String?,
    rowHeight: Dp,
    width: Dp,
    textSize: TextUnit,
    onTick: () -> Unit = {},
    onStop: (String) -> Unit = {},
) {
    val ids = entries.map { it.id }
    val reel = remember(ids) { slotReel(entries, SLOT_LOOPS) }
    val pos = remember { Animatable(0f) }
    val shake = remember { Animatable(0f) }
    var progress by remember { mutableStateOf(1f) }
    var spinning by remember { mutableStateOf(false) }
    var stoppedOn by remember { mutableStateOf(shownWinnerId) }

    LaunchedEffect(ids) {
        var last = -1
        snapshotFlow { floor(pos.value).toInt() }.collect { r -> if (spinning && last >= 0 && r != last) onTick(); last = r }
    }
    LaunchedEffect(spin) {
        val (winner, _) = spin ?: return@LaunchedEffect
        stoppedOn = null; spinning = true
        pos.snapTo(pos.value % ids.size.coerceAtLeast(1))
        val start = pos.value
        val stop = slotStopRow(ids, winner, SLOT_LOOPS).toFloat()
        launch { snapshotFlow { pos.value }.collect { progress = ((it - start) / (stop - start)).coerceIn(0f, 1f) } }
        pos.animateTo(stop, tween(SLOT_SPIN_MS, easing = { slotEase(it) }))
        spinning = false
        launch { shake.animateTo(0f, keyframes { durationMillis = 500; -20f at 80; 20f at 180; -12f at 280; 6f at 380; 0f at 500 }) }
        delay(600)
        stoppedOn = winner
        onStop(winner)
    }
    LaunchedEffect(shownWinnerId) {
        if (spin == null && shownWinnerId != null) { pos.snapTo(slotStopRow(ids, shownWinnerId, 0).toFloat()); stoppedOn = shownWinnerId }
    }
    val chase by rememberInfiniteTransition(label = "chase").animateFloat(0f, 1f,
        infiniteRepeatable(tween(if (spinning) 600 else 2_400, easing = LinearEasing)), label = "c")
    val blurDp = if (spinning && progress < 0.75f && Build.VERSION.SDK_INT >= 31) (12f * (1f - progress / 0.75f)).dp else 0.dp
    val frame = RoundedCornerShape(rowHeight * 0.25f)

    Box(
        Modifier.width(width).height(rowHeight * 3).offset { IntOffset(shake.value.dp.roundToPx(), 0) }
            .neonGlow(if (stoppedOn != null) Neon.Gold else Neon.Magenta, 18.dp, rowHeight * 0.25f, 0.55f)
            .background(Neon.Bg0, frame)
            .border(3.dp, Brush.verticalGradient(listOf(Neon.Magenta, Neon.Cyan)), frame),
    ) {
        // Luces del marco que persiguen
        Canvas(Modifier.fillMaxSize()) {
            val n = 22
            val w = size.width; val h = size.height
            val per = 2 * (w + h)
            for (i in 0 until n) {
                var d = ((i.toFloat() / n + chase) % 1f) * per
                val p = when {
                    d < w -> Offset(d, 6f)
                    d < w + h -> { d -= w; Offset(w - 6f, d) }
                    d < 2 * w + h -> { d -= w + h; Offset(w - d, h - 6f) }
                    else -> { d -= 2 * w + h; Offset(6f, h - d) }
                }
                val on = i % 2 == 0
                drawCircle(if (on) Neon.Gold else Neon.Magenta.copy(alpha = 0.6f), radius = if (on) 5f else 3.5f, center = p)
            }
        }
        // Carrete con desvanecido arriba y abajo y desenfoque de movimiento
        Box(
            Modifier.fillMaxSize().padding(horizontal = 10.dp).clipToBounds()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(Brush.verticalGradient(0f to Color.Transparent, 0.3f to Color.Black, 0.7f to Color.Black, 1f to Color.Transparent),
                        blendMode = BlendMode.DstIn)
                },
        ) {
            Box(Modifier.fillMaxSize().then(if (blurDp > 0.dp) Modifier.blur(blurDp) else Modifier)) {
                val first = floor(pos.value).toInt()
                val frac = pos.value - first
                for (k in -2..2) {
                    val idx = first + k
                    if (idx < 0 || idx >= reel.size) continue
                    val e = reel[idx]
                    Row(
                        Modifier.fillMaxWidth().height(rowHeight).offset(y = rowHeight * (1 + k - frac)),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
                    ) {
                        Box(Modifier.size(rowHeight * 0.18f).background(Color(e.color), CircleShape))
                        val win = k == 0 && stoppedOn == e.id
                        val style = if (win) TextStyle(brush = Neon.TitleGradient, fontSize = textSize, fontWeight = FontWeight.ExtraBold, fontFamily = OutfitFamily)
                            else TextStyle(color = Neon.Text, fontSize = textSize, fontWeight = FontWeight.ExtraBold, fontFamily = OutfitFamily)
                        BasicText("  ${e.name}", maxLines = 1, style = style)
                    }
                }
            }
        }
        // Franja central
        Box(Modifier.fillMaxWidth().height(rowHeight).offset(y = rowHeight).padding(horizontal = 6.dp)
            .border(2.dp, if (stoppedOn != null) Neon.Gold else Neon.Cyan.copy(alpha = 0.8f), RoundedCornerShape(rowHeight * 0.15f)))
    }
}
