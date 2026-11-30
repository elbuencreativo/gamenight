package com.gamenight.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Color de cada tipo de dado (por número de caras). */
fun dieColor(sides: Int): Color = when (sides) {
    4 -> Neon.Violet; 6 -> Neon.Gain; 8 -> Neon.Gold; 10 -> Neon.Magenta; 12 -> Neon.Cyan; else -> Neon.Loss
}

const val DICE_TUMBLE_MS = 1_200L
const val DICE_LAND_STAGGER_MS = 180L
/** Tiempo total de la animación hasta mostrar el total (celular y TV). */
fun diceRevealMs(count: Int): Long = DICE_TUMBLE_MS + DICE_LAND_STAGGER_MS * count + 350

/** Una cara de dado: fondo opaco del color del dado (sin transparencias que dejen ver bloques negros) y brillo neón. */
@Composable
fun DieFace(sides: Int, label: String, size: Dp, modifier: Modifier = Modifier, showKind: Boolean = true, crit: Boolean = false) {
    val c = dieColor(sides)
    val shape = RoundedCornerShape(size * 0.2f)
    val isKind = label.startsWith("d")
    Box(
        modifier.size(size)
            .neonGlow(if (crit) Neon.Gold else c, size * 0.16f, size * 0.2f, if (crit) 1f else 0.7f)
            .background(lerp(Neon.Bg1, c, 0.32f), shape)
            .border(size * 0.03f, if (crit) Neon.Gold else c, shape),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText(label, style = TextStyle(color = Color.White, fontSize = (size.value * if (isKind) 0.3f else 0.46f).sp,
                fontWeight = FontWeight.ExtraBold, fontFamily = OutfitFamily))
            if (showKind && !isKind) BasicText("d$sides", style = TextStyle(color = c, fontSize = (size.value * 0.15f).sp, fontFamily = OutfitFamily))
        }
    }
}

/**
 * Bandeja de dados animada (la misma en el celular y la TV). Con cada [rollNonce] los dados ruedan en 3D con números
 * al azar, caen rebotando uno a uno con su valor dentro y avisa [onDone]. Un crítico (el número máximo) brilla en oro.
 * Sin [rollNonce] muestra los valores (o "d6" si no hay tirada).
 */
@Composable
fun DiceTray(sides: List<Int>, values: List<Int>?, rollNonce: Long?, faceSize: Dp, modifier: Modifier = Modifier, onDone: () -> Unit = {}) {
    var landed by remember { mutableIntStateOf(Int.MAX_VALUE) }
    var tumbling by remember { mutableStateOf(false) }
    LaunchedEffect(rollNonce) {
        if (rollNonce == null || values == null) return@LaunchedEffect
        landed = 0; tumbling = true
        delay(DICE_TUMBLE_MS)
        tumbling = false
        for (i in 1..values.size) { landed = i; delay(DICE_LAND_STAGGER_MS) }
        delay(170)
        onDone()
    }
    val t = rememberInfiniteTransition(label = "tumble")
    val spin by t.animateFloat(0f, 360f, infiniteRepeatable(tween(420, easing = LinearEasing)), label = "s")
    val hop by t.animateFloat(0f, 1f, infiniteRepeatable(tween(260), RepeatMode.Reverse), label = "h")
    var flicker by remember { mutableIntStateOf(0) }
    LaunchedEffect(tumbling) { while (tumbling) { flicker++; delay(65) } }

    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(faceSize * 0.22f, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(faceSize * 0.22f)) {
        sides.forEachIndexed { i, s ->
            val v = values?.getOrNull(i)
            val label = when {
                v == null -> "d$s"
                tumbling -> "${Random(flicker * 31 + i).nextInt(1, s + 1)}"
                i < landed -> "$v"
                else -> ""
            }
            LandingDie(s, label, faceSize, tumbling, spin + i * 47f, hop, justLanded = !tumbling && i == landed - 1,
                hidden = !tumbling && v != null && i >= landed, crit = v == s && !tumbling && i < landed)
        }
    }
}

@Composable
private fun LandingDie(sides: Int, label: String, size: Dp, tumbling: Boolean, spin: Float, hop: Float, justLanded: Boolean, hidden: Boolean, crit: Boolean) {
    val drop = remember { Animatable(0f) }
    val pop = remember { Animatable(1f) }
    LaunchedEffect(justLanded) {
        if (!justLanded) return@LaunchedEffect
        launch { drop.snapTo(-1f); drop.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow)) }
        pop.snapTo(0.6f); pop.animateTo(1f, spring(Spring.DampingRatioHighBouncy, Spring.StiffnessMedium))
    }
    DieFace(sides, label, size, crit = crit, modifier = Modifier.graphicsLayer {
        cameraDistance = 14f * density
        if (tumbling) {
            rotationX = spin; rotationY = spin * 0.7f; rotationZ = spin * 0.3f
            translationY = -hop * size.toPx() * 0.25f
        } else {
            translationY = drop.value * size.toPx() * 0.9f
            scaleX = pop.value; scaleY = pop.value
        }
        alpha = if (hidden) 0f else 1f
    })
}
