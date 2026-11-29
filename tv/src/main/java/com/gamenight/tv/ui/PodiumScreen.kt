package com.gamenight.tv.ui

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.shared.protocol.PlacementView
import com.gamenight.shared.protocol.TvScreen

private val Medal = mapOf(1 to "🥇", 2 to "🥈", 3 to "🥉")
private val BlockHeight = mapOf(1 to 170, 2 to 120, 3 to 80)

@Composable
fun PodiumScreen(s: TvScreen.Podium) {
    val top = s.placements.filter { it.place <= 3 }
    // Orden visual: 2.º, 1.º, 3.º (los empates se agrupan en el mismo bloque)
    val byPlace = top.groupBy { it.place }
    val order = listOf(2, 1, 3).mapNotNull { pl -> byPlace[pl]?.let { pl to it } }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            TvText("🏁 ${s.gameName}", 36.sp, Palette.TextMuted)
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.Bottom) {
                order.forEach { (place, players) -> PodiumBlock(place, players) }
            }
        }
        Confetti(s.placements.take(3).map { Color(it.player.color) } + listOf(Palette.Accent, Palette.Secondary))
    }
}

@Composable
private fun PodiumBlock(place: Int, players: List<PlacementView>) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        players.forEach { p ->
            PlayerAvatar(p.player, if (place == 1) 80.dp else 60.dp)
            TvText(p.player.name, if (place == 1) 36.sp else 28.sp, weight = FontWeight.Bold)
            TvText("${p.total} pts", 24.sp, Palette.TextMuted)
        }
        Box(Modifier.width(200.dp).height((BlockHeight[place] ?: 60).dp)
            .background(if (place == 1) Palette.Accent else Palette.SurfaceHigh, RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)),
            contentAlignment = Alignment.Center) {
            TvText(Medal[place] ?: "$place", 48.sp)
        }
    }
}
