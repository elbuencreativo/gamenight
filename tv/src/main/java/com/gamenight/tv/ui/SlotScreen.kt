package com.gamenight.tv.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.design.Confetti
import com.gamenight.design.GradientText
import com.gamenight.design.LightRays
import com.gamenight.design.Neon
import com.gamenight.design.SlotEntry
import com.gamenight.design.SlotMachine
import com.gamenight.shared.protocol.TvScreen

/** Tragaperras en la TV (componente compartido con el celular) y revelación con rayos y confeti. */
@Composable
fun SlotScreen(s: TvScreen.FirstPlayer, spin: Pair<String, Long>?, onTick: () -> Unit) {
    var revealed by remember { mutableStateOf(if (spin == null) s.winnerId else null) }
    val pop = remember { Animatable(if (revealed != null) 1f else 0f) }
    LaunchedEffect(spin) { if (spin != null) { revealed = null; pop.snapTo(0f) } }
    LaunchedEffect(revealed) { if (revealed != null) pop.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)) }
    val winner = s.players.firstOrNull { it.id == revealed }
    Box(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxSize().padding(40.dp), verticalAlignment = Alignment.CenterVertically) {
            SlotMachine(
                s.players.map { SlotEntry(it.id, it.name, it.color) }, spin, if (spin == null) s.winnerId else null,
                rowHeight = 110.dp, width = 500.dp, textSize = 52.sp, onTick = onTick, onStop = { revealed = it },
            )
            Box(Modifier.padding(start = 30.dp), contentAlignment = Alignment.Center) {
                if (winner != null) LightRays(Modifier.size(420.dp).graphicsLayer { alpha = pop.value.coerceIn(0f, 1f) })
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TvText("🎰 Primer jugador", 28.sp, Palette.TextMuted)
                    if (winner != null) {
                        Column(Modifier.graphicsLayer { val k = 0.3f + 0.7f * pop.value; scaleX = k; scaleY = k; alpha = pop.value.coerceIn(0f, 1f) }) {
                            TvText("¡Empieza", 46.sp, Palette.Text, FontWeight.Bold)
                            GradientText("${winner.name}!", 76.sp)
                        }
                    } else {
                        TvText("¿Quién empieza?", 46.sp, Palette.Text, FontWeight.Bold)
                        TvText(if (spin != null) "Girando…" else "Gira desde el celular", 26.sp, Palette.TextMuted)
                    }
                }
            }
        }
        if (winner != null) Confetti(listOf(Color(winner.color), Neon.Gold, Neon.Magenta, Neon.Cyan), count = 90)
    }
}
