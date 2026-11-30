package com.gamenight.tv.ui

import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.design.GradientText
import com.gamenight.shared.protocol.TvScreen
import com.gamenight.shared.tools.DieKind
import kotlin.random.Random
import kotlinx.coroutines.delay

private val DieColors = mapOf(
    DieKind.D4 to Color(0xFF7C5CFF), DieKind.D6 to Color(0xFF3DFFA8), DieKind.D8 to Color(0xFFFFD166),
    DieKind.D10 to Color(0xFFFF4FD8), DieKind.D12 to Color(0xFF3EE0FF), DieKind.D20 to Color(0xFFFF4F6A),
)

private const val SHAKE_MS = 1_100L
private const val LAND_STAGGER_MS = 160L

/**
 * Dados: con cada DiceRolled ([rollNonce]) los dados se agitan girando con números al azar (como Marvel RPG),
 * caen uno a uno con su valor y al final aparece el total.
 */
@Composable
fun DiceScreen(s: TvScreen.Dice, rollNonce: Long?) {
    val roll = s.roll
    // Fase: 0 = sin animar (mostrar todo), 1 = agitando, 2.. = dados caídos (cuántos) y luego total
    var landed by remember { mutableIntStateOf(Int.MAX_VALUE) }
    var shaking by remember { mutableStateOf(false) }
    val total = remember { Animatable(1f) }
    LaunchedEffect(rollNonce) {
        if (rollNonce == null || roll == null) return@LaunchedEffect
        total.snapTo(0f); landed = 0; shaking = true
        delay(SHAKE_MS)
        shaking = false
        for (i in 1..roll.results.size) { landed = i; delay(LAND_STAGGER_MS) }
        total.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
    }
    val wobble by rememberInfiniteTransition(label = "wobble").animateFloat(-10f, 10f, infiniteRepeatable(tween(90), RepeatMode.Reverse), label = "w")
    var flicker by remember { mutableIntStateOf(0) }
    LaunchedEffect(shaking) { while (shaking) { flicker++; delay(70) } }

    Column(Modifier.fillMaxSize().padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        TvText("🎲 Tirar dados", 30.sp, Palette.TextMuted)
        val kinds = roll?.results?.map { it.kind } ?: s.pool
        if (kinds.isEmpty()) {
            TvText("Arma tu grupo de dados en el celular", 36.sp, Palette.TextMuted)
            return@Column
        }
        FlowRow(Modifier.padding(vertical = 28.dp), horizontalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(22.dp)) {
            kinds.forEachIndexed { i, k ->
                val value: String = when {
                    roll == null -> "d${k.sides}"
                    shaking -> "${Random(flicker * 31 + i).nextInt(1, k.sides + 1)}"
                    i < landed -> "${roll.results[i].value}"
                    else -> "?"
                }
                DieFace(k, value, rotation = if (shaking) wobble * (if (i % 2 == 0) 1 else -1) else 0f, landing = !shaking && i == landed - 1)
            }
        }
        if (roll != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer { scaleX = 0.5f + 0.5f * total.value; scaleY = 0.5f + 0.5f * total.value; alpha = total.value.coerceIn(0f, 1f) }) {
                GradientText("${roll.total}", 120.sp)
                if (roll.modifier != 0) TvText("modificador ${if (roll.modifier > 0) "+" else ""}${roll.modifier}", 26.sp, Palette.TextMuted)
            }
        } else if (s.modifier != 0) {
            TvText("modificador ${if (s.modifier > 0) "+" else ""}${s.modifier}", 28.sp, Palette.TextMuted)
        }
    }
}

@Composable
private fun DieFace(kind: DieKind, value: String, rotation: Float, landing: Boolean) {
    val c = DieColors.getValue(kind)
    val pop = remember { Animatable(1f) }
    LaunchedEffect(landing) { if (landing) { pop.snapTo(1.4f); pop.animateTo(1f, spring(Spring.DampingRatioHighBouncy, Spring.StiffnessMedium)) } }
    Box(
        Modifier.size(120.dp).graphicsLayer { rotationZ = rotation; scaleX = pop.value; scaleY = pop.value }
            .shadow(16.dp, RoundedCornerShape(24.dp), ambientColor = c, spotColor = c)
            .background(c.copy(alpha = 0.18f), RoundedCornerShape(24.dp)).border(3.dp, c, RoundedCornerShape(24.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            TvText(value, if (value.startsWith("d")) 38.sp else 56.sp, Color.White, FontWeight.ExtraBold)
            if (!value.startsWith("d")) TvText("d${kind.sides}", 18.sp, c)
        }
    }
}
