package com.gamenight.tv.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.slideInVertically
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.design.GlassCard
import com.gamenight.design.Neon
import com.gamenight.design.deltaColor
import com.gamenight.shared.protocol.ScoreRow
import com.gamenight.shared.protocol.TvScreen
import kotlinx.coroutines.launch

/** Último cambio de puntos; [nonce] distingue dos cambios iguales seguidos. */
data class ScoreFlash(val playerId: String, val delta: Int, val nonce: Long)

private val Ease = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val Gain = Neon.Gain
private val Loss = Neon.Loss

@Composable
fun CounterScreen(s: TvScreen.Counter, flash: ScoreFlash?, leadBanner: String?) {
    val cols = columnsFor(s.rows.size)
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(start = 40.dp, end = 40.dp, top = 64.dp, bottom = 24.dp)) {
            TvText("Contador de puntos", 32.sp, weight = FontWeight.Medium)
            Spacer(Modifier.height(16.dp))
            LazyVerticalGrid(GridCells.Fixed(cols), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(s.rows, key = { it.player.id }) { row ->
                    ScoreRowView(row, flash?.takeIf { it.playerId == row.player.id }, Modifier.animateItem(placementSpec = tween(500, easing = Ease)))
                }
            }
        }
        AnimatedVisibility(leadBanner != null, Modifier.align(Alignment.BottomCenter).padding(bottom = 40.dp),
            enter = slideInVertically(tween(400, easing = Ease)) { it / 2 } + fadeIn(tween(400)), exit = slideOutVertically { it } + fadeOut()) {
            TvText(leadBanner.orEmpty(), 36.sp, Neon.OnMagenta, FontWeight.Medium,
                Modifier.background(Neon.Magenta, RoundedCornerShape(16.dp)).padding(horizontal = 32.dp, vertical = 12.dp))
        }
    }
}

@Composable
private fun ScoreRowView(row: ScoreRow, flash: ScoreFlash?, modifier: Modifier) {
    val shown by animateIntAsState(row.total, tween(700), label = "total")
    val first = row.place == 1
    val pop = remember { Animatable(1f) }
    val rise = remember { Animatable(0f) }
    LaunchedEffect(flash?.nonce) {
        if (flash == null) return@LaunchedEffect
        launch { pop.snapTo(1.12f); pop.animateTo(1f, tween(400, easing = Ease)) }
        launch { rise.snapTo(0f); rise.animateTo(1f, tween(1_100)) }
    }
    val tint by animateColorAsState(
        when { flash == null -> Neon.Bg1; flash.delta >= 0 -> lerp(Neon.Bg1, Gain, 0.3f); else -> lerp(Neon.Bg1, Loss, 0.3f) },
        tween(if (flash == null) 600 else 120), label = "tint",
    )
    Box(modifier) {
        GlassCard(accent = first && row.total != 0, tint = tint) { Row(
            Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlaceDot(row.place, row.player.color, 48.dp)
            Spacer(Modifier.width(16.dp))
            TvText(row.player.name, 28.sp, weight = FontWeight.Medium, modifier = Modifier.weight(1f))
            TvText("$shown", 64.sp, if (flash != null) deltaColor(flash.delta) else Palette.Text, FontWeight.SemiBold,
                Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value })
        } }
        // El cambio sube flotando desde el número y se desvanece.
        if (flash != null && rise.value < 1f) {
            val d = flash.delta
            TvText(if (d >= 0) "+$d" else "$d", 48.sp, if (d >= 0) Gain else Loss, FontWeight.SemiBold,
                Modifier.align(Alignment.CenterEnd).padding(end = 112.dp)
                    .graphicsLayer { translationY = -90f * rise.value; alpha = 1f - rise.value; scaleX = 0.8f + 0.5f * rise.value; scaleY = 0.8f + 0.5f * rise.value })
        }
    }
}
