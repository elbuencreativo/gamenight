package com.gamenight.design

import androidx.compose.runtime.rememberUpdatedState
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

data class SlotEntry(val id: String, val name: String, val color: Long)

/** Fila del carrete donde se detiene: [loops] vueltas completas y luego el ganador. */
fun slotStopRow(ids: List<String>, winnerId: String, loops: Int): Int = loops * ids.size + ids.indexOf(winnerId).coerceAtLeast(0)

/** Carrete: los jugadores repetidos lo suficiente para girar y detenerse con margen. */
fun <T> slotReel(items: List<T>, loops: Int): List<T> = List((loops + 2) * items.size) { items[it % items.size] }

/** Frenado largo con un pequeño sobrepaso que se asienta (prototipo aprobado: backOut c1 = 0,9). */
fun slotEase(p: Float): Float {
    val c1 = 0.9f; val c3 = c1 + 1f; val x = p.coerceIn(0f, 1f) - 1f
    return 1f + c3 * x.pow(3) + c1 * x.pow(2)
}

const val SLOT_LOOPS = 7
const val SLOT_SPIN_MS = 4_800
/** Del giro a la revelación del nombre (giro + 450 ms). */
const val SLOT_TOTAL_MS = SLOT_SPIN_MS + 450L

/**
 * Tragaperras de un carrete (celular y TV), según el prototipo aprobado: ventana de vidrio con franja dorada
 * fina, desenfoque proporcional a la velocidad, tic por nombre ([onTick]), frenado largo que se asienta con un
 * pequeño rebote y nombre ganador en dorado que crece un poco. Avisa [onStop] al detenerse.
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
    var pos by remember { mutableFloatStateOf(1f) }
    var speed by remember { mutableFloatStateOf(0f) } // filas por segundo
    var stoppedOn by remember { mutableStateOf(shownWinnerId) }
    val winScale = remember { Animatable(1f) }

    // En el sorteo la lista cambia en cada giro y en la TV puede llegar un instante después del aviso de giro: la parada
    // se calcula siempre con la lista vigente para no detenerse en otro nombre.
    val currentIds by rememberUpdatedState(ids)
    LaunchedEffect(spin) {
        val (winner, _) = spin ?: return@LaunchedEffect
        stoppedOn = null; winScale.snapTo(1f)
        fun stop() = slotStopRow(currentIds, winner, SLOT_LOOPS).toFloat()
        val start = pos % ids.size.coerceAtLeast(1)
        val anim = Animatable(0f)
        var lastRow = start.roundToInt(); var lastPos = start; var lastT = System.nanoTime()
        anim.animateTo(1f, tween(SLOT_SPIN_MS, easing = { it })) {
            pos = start + (stop() - start) * slotEase(value)
            val now = System.nanoTime()
            speed = abs(pos - lastPos) / ((now - lastT).coerceAtLeast(1) / 1e9f); lastPos = pos; lastT = now
            val r = pos.roundToInt(); if (r != lastRow) { lastRow = r; if (value < 1f) onTick() }
        }
        speed = 0f; pos = stop()
        stoppedOn = winner
        winScale.animateTo(1.12f, tween(700, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)))
        delay(SLOT_TOTAL_MS - SLOT_SPIN_MS - 0L)
        onStop(winner)
    }
    LaunchedEffect(shownWinnerId) {
        if (spin == null && shownWinnerId != null) {
            pos = slotStopRow(ids, shownWinnerId, 1).toFloat() // con una vuelta siempre hay un nombre encima
            stoppedOn = shownWinnerId; winScale.snapTo(1.12f)
        }
    }
    // Desenfoque de movimiento solo vertical (la dirección del giro) y en pasos de 2 dp: la mitad del costo de GPU y
    // sin recrear el efecto en cada cuadro (en la TV de Teatro el desenfoque completo rozaba el límite de 60 fps).
    val blurDp = if (Build.VERSION.SDK_INT >= 31) (round((speed / 8f).coerceAtMost(6f) / 2f) * 2f).dp else 0.dp
    val shape = RoundedCornerShape(rowHeight * 0.3f)

    Box(Modifier.width(width).height(rowHeight * 3)) {
        Box(
            Modifier.fillMaxSize().clipToBounds()
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.015f))), shape)
                .border(1.dp, Color.White.copy(alpha = 0.10f), shape),
        ) {
            Box(Modifier.fillMaxSize().then(if (blurDp > 0.4.dp) Modifier.blur(radiusX = 0.dp, radiusY = blurDp) else Modifier)) {
                val first = floor(pos).toInt()
                val frac = pos - first
                for (k in -2..2) {
                    val idx = first + k
                    if (idx < 0 || idx >= reel.size) continue
                    val e = reel[idx]
                    val win = stoppedOn == e.id && k == 0 && frac < 0.01f
                    Row(
                        Modifier.fillMaxWidth().height(rowHeight).offset(y = rowHeight * (1 + k - frac))
                            .graphicsLayer { if (win) { scaleX = winScale.value; scaleY = winScale.value } },
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
                    ) {
                        Box(Modifier.size(rowHeight * 0.14f).background(Color(e.color), CircleShape))
                        BasicText("  ${e.name}", maxLines = 1, style = TextStyle(
                            color = if (win) Neon.ChampagneLight else Neon.Text.copy(alpha = 0.92f),
                            fontSize = textSize, fontWeight = FontWeight.SemiBold, fontFamily = OutfitFamily))
                    }
                }
            }
            // Sombras interiores arriba y abajo (desvanecido de la ventana)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                0f to Neon.Bg0, 0.34f to Color.Transparent, 0.66f to Color.Transparent, 1f to Neon.Bg0)))
        }
        // Franja central: líneas doradas finas con un rombo en cada lado
        Canvas(Modifier.fillMaxSize()) {
            val top = size.height / 3f; val bottom = size.height * 2f / 3f
            val gold = Neon.Champagne.copy(alpha = 0.55f)
            drawLine(gold, Offset(-4f, top), Offset(size.width + 4f, top), strokeWidth = 1.2f * density)
            drawLine(gold, Offset(-4f, bottom), Offset(size.width + 4f, bottom), strokeWidth = 1.2f * density)
            val mid = size.height / 2f; val d = 5f * density
            for (x in listOf(0f, size.width)) {
                drawPath(Path().apply { moveTo(x, mid - d); lineTo(x + d, mid); lineTo(x, mid + d); lineTo(x - d, mid); close() }, Neon.Champagne)
            }
        }
        // Marco dorado fino
        Box(Modifier.fillMaxSize().border(1.dp, Neon.Champagne.copy(alpha = 0.35f), shape))
    }
}
