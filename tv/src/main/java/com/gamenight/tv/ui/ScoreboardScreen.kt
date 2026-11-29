package com.gamenight.tv.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.shared.model.WinRule
import com.gamenight.shared.protocol.ScoreRow
import com.gamenight.shared.protocol.TvScreen

/** Último cambio de puntos para el "+5" flotante; [nonce] distingue dos cambios iguales seguidos. */
data class ScoreFlash(val playerId: String, val delta: Int, val nonce: Long)

@Composable
fun ScoreboardScreen(s: TvScreen.Scoreboard, flash: ScoreFlash?, leadBanner: String?) {
    val cols = columnsFor(s.rows.size)
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 28.dp)) {
            TvText("${s.gameEmoji} ${s.gameName}", 36.sp, Palette.Accent, FontWeight.Bold)
            val leader = s.rows.firstOrNull()
            val toWin = leader?.let { pointsToWin(it.total, s.target, s.winRule == WinRule.HIGHEST) }
            TvText(
                when {
                    toWin != null -> "${leader.player.name} está a $toWin ${if (toWin == 1) "punto" else "puntos"} de ganar"
                    s.winRule == WinRule.LOWEST -> "Gana el puntaje más bajo"
                    else -> " "
                },
                24.sp, Palette.TextMuted,
            )
            Spacer(Modifier.height(16.dp))
            LazyVerticalGrid(GridCells.Fixed(cols), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(s.rows, key = { it.player.id }) { row ->
                    ScoreRowView(row, flash?.takeIf { it.playerId == row.player.id }, Modifier.animateItem(placementSpec = tween(600)))
                }
            }
        }
        AnimatedVisibility(leadBanner != null, Modifier.align(Alignment.BottomCenter).padding(bottom = 40.dp),
            enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
            TvText(leadBanner.orEmpty(), 36.sp, Palette.Background, FontWeight.Bold,
                Modifier.background(Palette.Accent, RoundedCornerShape(40.dp)).padding(horizontal = 36.dp, vertical = 14.dp))
        }
    }
}

@Composable
private fun ScoreRowView(row: ScoreRow, flash: ScoreFlash?, modifier: Modifier) {
    val shown by animateIntAsState(row.total, tween(700), label = "total")
    val first = row.place == 1
    Row(
        modifier.background(if (first) Palette.SurfaceHigh else Palette.Surface, RoundedCornerShape(18.dp))
            .padding(horizontal = 18.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayerAvatar(row.player, 52.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            TvText(row.player.name, 28.sp, weight = if (first) FontWeight.Bold else FontWeight.Normal)
            val alpha by animateFloatAsState(if (flash != null) 1f else 0f, tween(250), label = "flash")
            val d = flash?.delta ?: 0
            Box(Modifier.height(30.dp).alpha(alpha)) {
                TvText(if (d >= 0) "+$d" else "$d", 26.sp, if (d >= 0) Palette.Accent else Color(0xFFFF7A7A), FontWeight.Bold)
            }
        }
        TvText("$shown", 64.sp, if (first) Palette.Accent else Palette.Text, FontWeight.Bold)
    }
}
