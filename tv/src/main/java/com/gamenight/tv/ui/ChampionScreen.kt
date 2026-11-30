package com.gamenight.tv.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.shared.protocol.TvScreen
import com.gamenight.design.GradientText
import com.gamenight.design.Neon

fun durationLabel(minutes: Int): String = if (minutes >= 60) "${minutes / 60} h ${minutes % 60} min" else "$minutes min"

@Composable
fun ChampionScreen(s: TvScreen.Champion) {
    val champs = s.standings.filter { it.rank == 1 && it.wins > 0 }
    val pulse by rememberInfiniteTransition(label = "trophy").animateFloat(1f, 1.12f,
        infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "pulse")
    Box(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxSize().padding(40.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TvText(if (champs.isEmpty()) "🎲" else "🏆", 120.sp, modifier = Modifier.graphicsLayer { scaleX = pulse; scaleY = pulse })
                TvText(
                    when { champs.isEmpty() -> "Noche cerrada · sin partidas ganadas"; champs.size > 1 -> "Campeones de la noche"; else -> "Campeón de la noche" },
                    32.sp, Palette.TextMuted,
                )
                champs.forEach { c ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PlayerAvatar(c.player, 64.dp); Spacer(Modifier.width(12.dp))
                        GradientText(c.player.name, 56.sp)
                    }
                }
                TvText("${s.matchCount} ${if (s.matchCount == 1) "partida" else "partidas"} · ${durationLabel(s.durationMinutes)}", 26.sp, Palette.TextMuted)
            }
            Column(Modifier.width(360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TvText(s.title, 28.sp, Palette.TextMuted)
                s.standings.take(6).forEach { st ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TvText("${st.rank}.", 26.sp, Palette.TextMuted, modifier = Modifier.width(44.dp))
                        PlayerAvatar(st.player, 40.dp); Spacer(Modifier.width(10.dp))
                        TvText(st.player.name, 26.sp, modifier = Modifier.weight(1f))
                        TvText("${st.wins} 🏅", 26.sp)
                    }
                }
            }
        }
        if (champs.isNotEmpty()) Confetti(champs.map { Color(it.player.color) } + listOf(Neon.Magenta, Neon.Cyan, Neon.Gold))
    }
}
