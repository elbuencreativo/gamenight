package com.gamenight.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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

/** Color de cada tipo de dado (prototipo aprobado). */
fun dieColor(sides: Int): Color = when (sides) {
    4 -> Color(0xFF9B82FF); 6 -> Color(0xFF3DFFA8); 8 -> Color(0xFFFFD166)
    10 -> Color(0xFFFF6FDF); 12 -> Color(0xFF3EE0FF); else -> Color(0xFFFF5A74)
}

/** Silueta 2D de cada dado en un cuadro de 100×100: contorno, facetas, polígono interior y altura del número (%). */
private class DieShape(val outline: List<Pair<Float, Float>>?, val facets: List<FloatArray>, val inner: List<Pair<Float, Float>>?, val numY: Float)

private fun pts(vararg v: Float) = v.toList().chunked(2) { it[0] to it[1] }

private val Shapes = mapOf(
    4 to DieShape(pts(50f, 8f, 94f, 88f, 6f, 88f), emptyList(), null, 0.62f),
    6 to DieShape(null, emptyList(), null, 0.50f), // cuadrado redondeado
    8 to DieShape(pts(50f, 4f, 94f, 64f, 50f, 96f, 6f, 64f), emptyList(), pts(50f, 4f, 94f, 64f, 6f, 64f), 0.45f),
    10 to DieShape(pts(50f, 4f, 92f, 40f, 50f, 96f, 8f, 40f),
        listOf(floatArrayOf(8f, 40f, 50f, 56f), floatArrayOf(92f, 40f, 50f, 56f), floatArrayOf(50f, 56f, 50f, 96f)), pts(50f, 4f, 92f, 40f, 50f, 56f, 8f, 40f), 0.34f),
    12 to DieShape(pts(50f, 5f, 94f, 37f, 77f, 90f, 23f, 90f, 6f, 37f),
        listOf(floatArrayOf(50f, 5f, 50f, 24f), floatArrayOf(94f, 37f, 74f, 44f), floatArrayOf(77f, 90f, 63f, 70f),
            floatArrayOf(23f, 90f, 37f, 70f), floatArrayOf(6f, 37f, 26f, 44f)),
        pts(50f, 24f, 74f, 44f, 63f, 70f, 37f, 70f, 26f, 44f), 0.50f),
    20 to DieShape(pts(50f, 4f, 90f, 27f, 90f, 73f, 50f, 96f, 10f, 73f, 10f, 27f),
        listOf(floatArrayOf(50f, 4f, 50f, 26f), floatArrayOf(90f, 73f, 72f, 62f), floatArrayOf(10f, 73f, 28f, 62f),
            floatArrayOf(10f, 27f, 28f, 62f), floatArrayOf(90f, 27f, 72f, 62f), floatArrayOf(50f, 96f, 28f, 62f), floatArrayOf(50f, 96f, 72f, 62f)),
        pts(50f, 26f, 72f, 62f, 28f, 62f), 0.51f),
)

private fun DrawScope.poly(points: List<Pair<Float, Float>>): Path {
    val k = size.width / 100f
    return Path().apply { points.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x * k, y * k) else lineTo(x * k, y * k) }; close() }
}

/** Dibuja el dado como una pieza pintada: caras laterales más oscuras y la cara del número más clara, sin halo. */
@Composable
fun DieSilhouette(sides: Int, modifier: Modifier) {
    val c = dieColor(sides)
    val shape = Shapes[sides] ?: Shapes.getValue(20)
    val face = lerp(c, Color.Black, 0.36f)
    val side = lerp(c, Color.Black, 0.54f)
    val edge = lerp(c, Color.Black, 0.18f)
    Canvas(modifier) {
        val k = size.width / 100f
        val line = Stroke(1.4f * k, join = StrokeJoin.Round)
        val outline = shape.outline
        if (outline == null) {
            drawRoundRect(side, Offset(12f * k, 12f * k), Size(76f * k, 76f * k), CornerRadius(14f * k))
            drawRoundRect(face, Offset(18f * k, 18f * k), Size(64f * k, 64f * k), CornerRadius(10f * k))
        } else drawPath(poly(outline), if (shape.inner == null) face else side)
        shape.facets.forEach { f -> drawLine(edge, Offset(f[0] * k, f[1] * k), Offset(f[2] * k, f[3] * k), strokeWidth = 1.4f * k) }
        shape.inner?.let { val p = poly(it); drawPath(p, face); drawPath(p, edge, style = line) }
    }
}

/**
 * Un dado: silueta con el número dentro y el tipo ("d6") debajo, fuera de la figura.
 * [showKind] = false para el selector, donde el número ya es el tipo.
 */
@Composable
fun DieFace(sides: Int, label: String, size: Dp, modifier: Modifier = Modifier, showKind: Boolean = true) {
    val numY = (Shapes[sides] ?: Shapes.getValue(20)).numY
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(size)) {
            DieSilhouette(sides, Modifier.fillMaxSize())
            BasicText(label, Modifier.align(Alignment.TopCenter).offset(y = size * numY - (size.value * 0.19f).dp),
                style = TextStyle(color = Color.White, fontSize = (size.value * 0.38f).sp, fontWeight = FontWeight.SemiBold, fontFamily = OutfitFamily))
        }
        if (showKind) BasicText("d$sides", Modifier.padding(top = 8.dp), style = TextStyle(color = Neon.Muted,
            fontSize = (size.value * 0.12f).coerceAtLeast(12f).sp, fontWeight = FontWeight.SemiBold, fontFamily = OutfitFamily))
    }
}

private val DiceEasing = CubicBezierEasing(0.15f, 0.75f, 0.25f, 1f)
private const val DIE_DELAY_MS = 130L
private const val DIE_BASE_MS = 1_300
private const val DIE_EXTRA_MS = 110

/** Tiempo total de la animación hasta mostrar el total (celular y TV). */
fun diceRevealMs(count: Int): Long = if (count <= 0) 0 else (count - 1) * DIE_DELAY_MS + DIE_BASE_MS + (count - 1) * DIE_EXTRA_MS + 150

/** Interpolación de los cuadros clave del prototipo (sobre el progreso ya suavizado). */
private fun keyframe(p: Float, startX: Float, startRot: Float): Pair<Float, Float> {
    fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
    return when {
        p < 0.78f -> { val t = p / 0.78f; lerp(startX, 0.07f, t) to lerp(startRot, 12f, t) }
        p < 0.90f -> { val t = (p - 0.78f) / 0.12f; lerp(0.07f, -0.03f, t) to lerp(12f, -4f, t) }
        else -> { val t = (p - 0.90f) / 0.10f; lerp(-0.03f, 0f, t) to lerp(-4f, 0f, t) }
    }
}

/**
 * Bandeja de dados (prototipo aprobado): cada dado entra deslizándose y girando en plano, sus números cambian
 * mientras rueda, frena con un rebote y queda con su valor dentro. Avisa [onDone] para mostrar el total.
 * Sin [rollNonce] muestra los valores (o el tipo, si no hay tirada).
 */
@Composable
fun DiceTray(sides: List<Int>, values: List<Int>?, rollNonce: Long?, faceSize: Dp, modifier: Modifier = Modifier, onDone: () -> Unit = {}) {
    var rolling by remember { mutableStateOf(false) }
    LaunchedEffect(rollNonce) {
        if (rollNonce == null || values == null) return@LaunchedEffect
        rolling = true
        delay(diceRevealMs(sides.size))
        rolling = false
        onDone()
    }
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(faceSize * 0.24f, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(faceSize * 0.2f)) {
        sides.forEachIndexed { i, s ->
            RollingDie(s, values?.getOrNull(i), i, faceSize, rollNonce.takeIf { values != null })
        }
    }
}

@Composable
private fun RollingDie(sides: Int, value: Int?, index: Int, size: Dp, nonce: Long?) {
    val p = remember { Animatable(1f) }
    val pop = remember { Animatable(1f) }
    var shown by remember { mutableIntStateOf(value ?: 0) }
    var visible by remember { mutableStateOf(true) }
    LaunchedEffect(nonce) {
        if (nonce == null || value == null) { shown = value ?: 0; return@LaunchedEffect }
        visible = false; p.snapTo(0f)
        delay(index * DIE_DELAY_MS)
        visible = true
        val dur = DIE_BASE_MS + index * DIE_EXTRA_MS
        val flicker = launch { val rnd = Random(nonce + index); while (true) { shown = rnd.nextInt(1, sides + 1); delay(70) } }
        launch { delay((dur * 0.8f).toLong()); flicker.cancel(); shown = value
            pop.snapTo(1.12f); pop.animateTo(1f, tween(380, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f))) }
        p.animateTo(1f, tween(dur, easing = DiceEasing))
    }
    val turns = 2 + index % 2
    val (x, rot) = keyframe(p.value, -(2.4f + index * 0.3f), -turns * 360f)
    DieFace(sides, if (value == null) "$sides" else "$shown", size, Modifier.graphicsLayer {
        translationX = x * size.toPx(); rotationZ = rot
        scaleX = pop.value; scaleY = pop.value
        alpha = if (visible) 1f else 0f
    })
}
