package com.gamenight.tv.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.design.RankRow
import com.gamenight.design.WinnersReveal
import com.gamenight.shared.protocol.TvScreen

/** Ganadores en la TV (prototipo aprobado): lugares de abajo hacia arriba y el ganador al final, en el acento. */
@Composable
fun PodiumScreen(s: TvScreen.Podium) {
    val rows = remember(s) { s.placements.take(8).map { RankRow(it.place, it.player.name, it.player.color, it.total) } }
    WinnersReveal(rows, textSize = 24.sp, rowGap = 12.dp, modifier = Modifier.fillMaxSize())
}
