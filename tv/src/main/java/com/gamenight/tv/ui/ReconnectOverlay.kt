package com.gamenight.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.foundation.border
import com.gamenight.design.Neon
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Aviso discreto sobre la última pantalla cuando el celular se desconecta. */
@Composable
fun ReconnectOverlay(pairCode: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomStart) {
        TvText(if (pairCode.isEmpty()) "📱 Reconectando…" else "📱 Reconectando… · Otro celular: código $pairCode", 24.sp, Palette.Text, modifier = Modifier.padding(24.dp)
            .background(Neon.Bg0.copy(alpha = 0.85f), RoundedCornerShape(20.dp)).border(1.dp, Neon.Magenta, RoundedCornerShape(20.dp)).padding(horizontal = 20.dp, vertical = 8.dp))
    }
}
