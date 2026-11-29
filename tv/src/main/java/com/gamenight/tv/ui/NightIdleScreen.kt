package com.gamenight.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.shared.protocol.TvScreen

@Composable
fun NightIdleScreen(s: TvScreen.NightIdle) {
    Column(Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 32.dp)) {
        TvText("🎲 ${s.title}", 40.sp, Palette.Accent, FontWeight.Bold)
        TvText(s.lastMatch?.let { "Última partida: $it" } ?: "Elige el primer juego en el celular", 24.sp, Palette.TextMuted)
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            TvText("", modifier = Modifier.weight(1f))
            TvText("Victorias", 24.sp, Palette.TextMuted, modifier = Modifier.width(150.dp))
            TvText("Podios", 24.sp, Palette.TextMuted, modifier = Modifier.width(110.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            s.standings.take(6).forEach { st ->
                Row(
                    Modifier.fillMaxWidth().background(if (st.rank == 1 && st.wins > 0) Palette.SurfaceHigh else Palette.Surface, RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TvText("${st.rank}", 28.sp, Palette.TextMuted, modifier = Modifier.width(40.dp))
                    PlayerAvatar(st.player, 44.dp)
                    Spacer(Modifier.width(14.dp))
                    TvText(st.player.name, 28.sp, modifier = Modifier.weight(1f))
                    TvText("${st.wins}", 32.sp, Palette.Accent, FontWeight.Bold, Modifier.width(150.dp))
                    TvText("${st.podiums}", 28.sp, modifier = Modifier.width(110.dp))
                }
            }
            if (s.standings.size > 6) TvText("y ${s.standings.size - 6} más…", 24.sp, Palette.TextMuted)
        }
    }
}
