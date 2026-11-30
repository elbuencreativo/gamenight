package com.gamenight.tv.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.shared.model.WinRule
import com.gamenight.design.GlassCard
import com.gamenight.design.GradientText
import com.gamenight.design.Neon
import com.gamenight.design.deltaColor
import androidx.compose.ui.draw.shadow
import com.gamenight.shared.protocol.ScoreRow
import com.gamenight.shared.protocol.TvScreen
import kotlinx.coroutines.launch

/** Último cambio de puntos; [nonce] distingue dos cambios iguales seguidos. */
data class ScoreFlash(val playerId: String, val delta: Int, val nonce: Long)

private val Gain = Neon.Gain
private val Loss = Neon.Loss

@Composable
fun ScoreboardScreen(s: TvScreen.Scoreboard, flash: ScoreFlash?, leadBanner: String?) {
    val cols = columnsFor(s.rows.size)
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 28.dp)) {
            GradientText("${s.gameEmoji} ${s.gameName}", 40.sp)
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
                    ScoreRowView(row, flash?.takeIf { it.playerId == row.player.id }, Modifier.animateItem(placementSpec = spring(Spring.DampingRatioLowBouncy, Spring.StiffnessLow)))
                }
            }
        }
        AnimatedVisibility(leadBanner != null, Modifier.align(Alignment.BottomCenter).padding(bottom = 40.dp),
            enter = scaleIn(spring(Spring.DampingRatioMediumBouncy)) + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
            TvText("👑 " + leadBanner.orEmpty(), 38.sp, Color.White, FontWeight.ExtraBold,
                Modifier.shadow(18.dp, RoundedCornerShape(40.dp), ambientColor = Neon.Magenta, spotColor = Neon.Magenta)
                    .background(Neon.PrimaryGradient, RoundedCornerShape(40.dp)).padding(horizontal = 36.dp, vertical = 14.dp))
        }
    }
}

@Composable
private fun ScoreRowView(row: ScoreRow, flash: ScoreFlash?, modifier: Modifier) {
    val shown by animateIntAsState(row.total, tween(700), label = "total")
    val first = row.place == 1
    val pop = remember { Animatable(1f) }
    val shake = remember { Animatable(0f) }
    val rise = remember { Animatable(0f) }
    LaunchedEffect(flash?.nonce) {
        val f = flash ?: return@LaunchedEffect
        launch { pop.snapTo(1.45f); pop.animateTo(1f, spring(Spring.DampingRatioHighBouncy, Spring.StiffnessMediumLow)) }
        launch { rise.snapTo(0f); rise.animateTo(1f, tween(1_100)) }
        if (f.delta < 0) shake.animateTo(0f, keyframes { durationMillis = 420; -14f at 60; 14f at 140; -10f at 220; 8f at 300; 0f at 420 })
    }
    val tint by animateColorAsState(
        when { flash == null -> Neon.Glass; flash.delta >= 0 -> Gain.copy(alpha = 0.35f); else -> Loss.copy(alpha = 0.35f) },
        tween(if (flash == null) 600 else 120), label = "tint",
    )
    Box(modifier.offset { IntOffset(shake.value.dp.roundToPx(), 0) }) {
        GlassCard(glow = first && row.total != 0, shape = RoundedCornerShape(18.dp), tint = tint) { Row(
            Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlayerAvatar(row.player, 52.dp)
            Spacer(Modifier.width(14.dp))
            TvText((if (first) "👑 " else "") + row.player.name, 28.sp, weight = if (first) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f))
            TvText("$shown", 64.sp, if (flash != null) deltaColor(flash.delta) else if (first && row.total != 0) Neon.Cyan else Palette.Text, FontWeight.ExtraBold,
                Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value })
        } }
        // El cambio sube flotando desde el número y se desvanece.
        if (flash != null && rise.value < 1f) {
            val d = flash.delta
            TvText(if (d >= 0) "+$d" else "$d", 48.sp, if (d >= 0) Gain else Loss, FontWeight.Black,
                Modifier.align(Alignment.CenterEnd).padding(end = 110.dp)
                    .graphicsLayer { translationY = -90f * rise.value; alpha = 1f - rise.value; scaleX = 0.8f + 0.5f * rise.value; scaleY = 0.8f + 0.5f * rise.value })
        }
    }
}
