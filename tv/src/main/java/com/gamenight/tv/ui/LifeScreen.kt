package com.gamenight.tv.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.design.Neon
import com.gamenight.shared.protocol.TvScreen

/** Vida (Magic) en la TV: vida grande y daño de comandante de cada jugador; destella al cambiar la vida. */
@Composable
fun LifeScreen(s: TvScreen.Life, flash: ScoreFlash?) {
    val g = s.game
    val mode = when (g.startingLife) { 20 -> "Duelo"; 30 -> "Brawl"; else -> "Commander" }
    Column(Modifier.fillMaxSize().padding(start = 34.dp, end = 34.dp, top = 64.dp, bottom = 22.dp)) {
        TvText("VIDA · ${mode.uppercase()}", 13.sp, Palette.TextMuted)
        val cols = if (g.players.size == 3) 3 else 2
        val rows = g.players.chunked(cols)
        Column(Modifier.fillMaxSize().padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rows.forEachIndexed { r, row ->
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEachIndexed { c, _ ->
                        val i = r * cols + c
                        LifeTile(s, i, flash?.takeIf { it.playerId == g.players[i].id }, Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }
    }
}

@Composable
private fun LifeTile(s: TvScreen.Life, i: Int, flash: ScoreFlash?, modifier: Modifier) {
    val g = s.game
    val p = g.players[i]
    val c = Color(p.color)
    val why = g.eliminationReason(i)
    val shape = RoundedCornerShape(16.dp)
    val lifeColor by animateColorAsState(when { flash == null -> Neon.Text; flash.delta > 0 -> Neon.Gain; else -> Neon.Loss },
        tween(if (flash == null) 600 else 120), label = "life")
    Box(modifier.alpha(if (why != null) 0.45f else 1f)
        .background(Brush.linearGradient(listOf(lerp(Neon.Bg1, c, 0.22f), Color(0xFF0B0820))), shape)
        .border(1.dp, c.copy(alpha = 0.6f), shape).padding(horizontal = 20.dp, vertical = 14.dp)) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).background(c, CircleShape))
                TvText("  ${p.name}", 22.sp, Neon.Text, FontWeight.SemiBold)
            }
            TvText("${p.life}", if (g.players.size == 4) 84.sp else 110.sp, lifeColor, FontWeight.ExtraBold)
        }
        if (why != null) Column(Modifier.align(Alignment.TopEnd), horizontalAlignment = Alignment.End) {
            TvText("ELIMINADO", 14.sp, Neon.Loss, FontWeight.Bold)
            TvText(why, 12.sp, Palette.TextMuted)
        }
        Column(Modifier.align(Alignment.BottomEnd), horizontalAlignment = Alignment.End) {
            TvText("DAÑO DE COMANDANTE", 10.sp, Palette.TextMuted)
            FlowRow(Modifier.padding(top = 5.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                g.players.forEachIndexed { k, o ->
                    if (k == i) return@forEachIndexed
                    val dmg = p.commander[k]
                    Row(Modifier.border(1.dp, if (dmg >= 15) Neon.Loss else Color.White.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 9.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(7.dp).background(Color(o.color), CircleShape))
                        TvText(" ${o.name} ", 13.sp, Palette.TextMuted)
                        TvText("$dmg", 14.sp, if (dmg >= 15) Neon.Loss else Neon.Text, FontWeight.Bold)
                    }
                }
            }
        }
    }
}
