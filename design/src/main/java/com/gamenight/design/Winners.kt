package com.gamenight.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

data class RankRow(val place: Int, val name: String, val color: Long, val points: Int)

private val Rise = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

/** Momento (ms) en que aparece cada fila, de la última a la primera; el ganador llega al final. */
fun rankRevealTimes(count: Int): List<Long> {
    if (count <= 0) return emptyList()
    val step = minOf(650L, 3_600L / count.coerceAtLeast(1))
    val others = (1 until count).map { k -> 400L + (count - 1 - k) * step } // índice 1..n-1 (de abajo hacia arriba)
    val first = 400L + (count - 1) * step + 700L
    return listOf(first) + others
}

/** Revelación de ganadores: las filas suben de la última a la primera con pausa; el primero llega al final, más grande y en el acento. */
@Composable
fun WinnersReveal(rows: List<RankRow>, textSize: TextUnit, rowGap: Dp, modifier: Modifier = Modifier, title: String = "Fin de la partida") {
    var tick by remember(rows) { mutableIntStateOf(0) }
    val times = remember(rows) { rankRevealTimes(rows.size) }
    var elapsed by remember(rows) { mutableIntStateOf(0) }
    LaunchedEffect(rows) {
        val t0 = System.currentTimeMillis()
        while (elapsed < (times.maxOrNull() ?: 0) + 100) { delay(50); elapsed = (System.currentTimeMillis() - t0).toInt(); tick++ }
    }
    val firstOn = rows.isNotEmpty() && elapsed >= times[0]
    Box(modifier) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            BasicText(title, style = TextStyle(color = Neon.Muted.copy(alpha = if (firstOn) 1f else 0f),
                fontSize = textSize * 0.8f, fontFamily = OutfitFamily))
            Spacer(Modifier.size(rowGap * 1.5f))
            Column(verticalArrangement = Arrangement.spacedBy(rowGap)) {
                rows.forEachIndexed { i, r -> RankLine(r, i == 0, elapsed >= times[i], textSize) }
            }
        }
    }
}

@Composable
private fun RankLine(r: RankRow, first: Boolean, on: Boolean, textSize: TextUnit) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(on) { if (on) a.animateTo(1f, tween(800, easing = Rise)) }
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth(0.62f)
            .graphicsLayer { alpha = a.value; translationY = (1f - a.value) * 18f * density }
            .background(Neon.Bg1, shape)
            .border(1.dp, if (first) Neon.Magenta else Neon.GlassLine, shape)
            .padding(horizontal = 24.dp, vertical = if (first) 16.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText("${r.place}°", Modifier.width((textSize.value * 2.4f).dp), style = TextStyle(
            color = Neon.Muted, fontSize = textSize, fontWeight = FontWeight.Medium, fontFamily = OutfitFamily))
        Box(Modifier.size((textSize.value * 0.5f).dp).background(Color(r.color), CircleShape))
        Spacer(Modifier.width(12.dp))
        Box(Modifier.weight(1f)) {
            BasicText(r.name, maxLines = 1, style = TextStyle(color = if (first) Neon.Magenta else Neon.Text,
                fontSize = if (first) textSize * 1.7f else textSize, fontWeight = FontWeight.Medium, fontFamily = OutfitFamily))
        }
        BasicText("${r.points}", style = TextStyle(color = Neon.Text,
            fontSize = if (first) textSize * 1.5f else textSize, fontWeight = FontWeight.SemiBold, fontFamily = OutfitFamily))
    }
}
