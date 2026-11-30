package com.gamenight.tv.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.shared.protocol.PlacementView
import com.gamenight.design.GradientText
import com.gamenight.design.Neon
import com.gamenight.design.neonGlow
import com.gamenight.design.LightRays
import com.gamenight.design.Confetti
import androidx.compose.foundation.border
import com.gamenight.shared.protocol.TvScreen
import kotlinx.coroutines.delay

private val Medal = mapOf(1 to "🥇", 2 to "🥈", 3 to "🥉")
private val BlockHeight = mapOf(1 to 170, 2 to 120, 3 to 80)

/** Momentos del podio (ms desde que aparece): 3.º, 2.º, redoble y 1.º. Cabe en los 8 s del podio. */
val PodiumRevealAtMs = listOf(400L, 1_500L, 3_300L)

/**
 * Podio con suspenso: sube el 3.º, luego el 2.º, aparece "Y el ganador es…" y por último el 1.º con foco de luz;
 * el confeti empieza solo cuando se revela el ganador.
 */
@Composable
fun PodiumScreen(s: TvScreen.Podium) {
    val byPlace = s.placements.filter { it.place <= 3 }.groupBy { it.place }
    var stage by remember(s) { mutableIntStateOf(0) } // 0 nada, 1 tercero, 2 segundo, 3 ganador
    LaunchedEffect(s) {
        var t = 0L
        PodiumRevealAtMs.forEachIndexed { i, at -> delay(at - t); t = at; stage = i + 1 }
    }
    val order = listOf(2, 1, 3).mapNotNull { pl -> byPlace[pl]?.let { pl to it } }
    Box(Modifier.fillMaxSize()) {
        if (stage >= 3) Canvas(Modifier.fillMaxSize()) {
            drawCircle(Brush.radialGradient(listOf(Neon.Gold.copy(alpha = 0.35f), Neon.Magenta.copy(alpha = 0.12f), Color.Transparent),
                center = center.copy(y = size.height * 0.55f), radius = size.minDimension * 0.55f), radius = size.minDimension * 0.55f,
                center = center.copy(y = size.height * 0.55f))
        }
        Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            TvText("🏁 ${s.title}", 36.sp, Palette.TextMuted)
            Spacer(Modifier.height(8.dp))
            if (stage == 2) GradientText("Y el ganador es…", 44.sp) else TvText(" ", 44.sp)
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.Bottom) {
                order.forEach { (place, players) ->
                    val visible = when (place) { 3 -> stage >= 1; 2 -> stage >= 2; else -> stage >= 3 }
                    PodiumBlock(place, players, visible)
                }
            }
        }
        if (stage >= 3) LightRays(Modifier.fillMaxSize().padding(top = 60.dp), intensity = 0.8f)
        if (stage >= 3) Confetti(s.placements.take(3).map { Color(it.player.color) } + listOf(Neon.Magenta, Neon.Cyan, Neon.Gold))
    }
}

@Composable
private fun PodiumBlock(place: Int, players: List<PlacementView>, visible: Boolean) {
    val rise = remember { Animatable(0f) }
    val pop = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        rise.animateTo(1f, tween(if (place == 1) 900 else 600))
        pop.animateTo(1f, spring(Spring.DampingRatioHighBouncy, Spring.StiffnessLow))
    }
    Column(Modifier.width(210.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value; alpha = pop.value.coerceIn(0f, 1f) }) {
            players.forEach { p ->
                PlayerAvatar(p.player, if (place == 1) 84.dp else 60.dp)
                if (place == 1) GradientText(p.player.name, 40.sp, brush = Neon.PodiumGradient) else TvText(p.player.name, 28.sp, weight = FontWeight.Bold)
                TvText("${p.total} pts", 24.sp, Palette.TextMuted)
            }
        }
        val blockShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
        Box(Modifier.width(210.dp).height(((BlockHeight[place] ?: 60) * rise.value).dp)
            .then(if (place == 1) Modifier.neonGlow(Neon.Gold, 26.dp, 16.dp).background(Neon.PodiumGradient, blockShape)
                  else Modifier.background(Palette.SurfaceHigh, blockShape).border(1.dp, Neon.GlassLine, blockShape)),
            contentAlignment = Alignment.Center) {
            if (rise.value > 0.6f) TvText(Medal[place] ?: "$place", 48.sp)
        }
    }
}
