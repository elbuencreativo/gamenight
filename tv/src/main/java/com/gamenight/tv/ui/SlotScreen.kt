package com.gamenight.tv.ui

import androidx.compose.foundation.layout.width
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.gamenight.design.ShimmerText
import com.gamenight.design.SlotEntry
import com.gamenight.design.SlotMachine
import com.gamenight.design.SoftSpotlight
import com.gamenight.shared.protocol.TvScreen

/** Tragaperras en la TV (prototipo aprobado): foco suave y nombre dorado con un brillo, sin rayos ni confeti. */
@Composable
fun SlotScreen(s: TvScreen.FirstPlayer, spin: Pair<String, Long>?, onTick: () -> Unit) {
    var revealed by remember { mutableStateOf(if (spin == null) s.winnerId else null) }
    val rise = remember { Animatable(if (revealed != null) 1f else 0f) }
    LaunchedEffect(spin) { if (spin != null) { revealed = null; rise.snapTo(0f) } }
    LaunchedEffect(revealed) { if (revealed != null) rise.animateTo(1f, tween(900, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f))) }
    val winner = s.players.firstOrNull { it.id == revealed }
    Box(Modifier.fillMaxSize()) {
        SoftSpotlight(Modifier.fillMaxSize(), winner != null)
        // Orden de salida; quien está por salir no aparece hasta que el carrete se detiene.
        val out = s.drawn.filter { it.id != s.winnerId || revealed == s.winnerId }
        if (out.isNotEmpty()) Column(Modifier.align(Alignment.CenterStart).padding(start = 40.dp).width(160.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            TvText("ORDEN", 14.sp, Palette.TextMuted)
            out.forEachIndexed { i, p -> TvText("${i + 1}. ${p.name}", 18.sp) }
        }
        TvText(if (s.draw) "SORTEO" else "PRIMER JUGADOR", 18.sp, Palette.TextMuted, modifier = Modifier.padding(start = 40.dp, top = 64.dp))
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            SlotMachine(
                s.players.map { SlotEntry(it.id, it.name, it.color) }, spin, if (spin == null) s.winnerId else null,
                rowHeight = 84.dp, width = 540.dp, textSize = 36.sp, onTick = onTick, onStop = { revealed = it },
            )
            Column(Modifier.height(110.dp).padding(top = 18.dp).graphicsLayer { alpha = rise.value; translationY = (1f - rise.value) * 14f * density },
                horizontalAlignment = Alignment.CenterHorizontally) {
                if (winner != null) {
                    TvText(if (s.draw) "${s.drawn.size}.º EN SALIR" else "EMPIEZA", 18.sp, Palette.TextMuted)
                    ShimmerText(winner.name, 52.sp, key = spin)
                }
            }
        }
    }
}
