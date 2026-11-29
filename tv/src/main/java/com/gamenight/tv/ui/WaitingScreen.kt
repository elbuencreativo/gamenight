package com.gamenight.tv.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.shared.protocol.parsePairUri
import com.gamenight.tv.server.TvUiState

@Composable
fun WaitingScreen(state: TvUiState.Waiting, updateLine: String = "") {
    val qr = remember(state.pairUri) { qrBitmap(state.pairUri) }
    Row(Modifier.fillMaxSize().background(Palette.Background).padding(64.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            BasicText("🎲 GameNight", style = TextStyle(color = Palette.Accent, fontSize = 56.sp, fontWeight = FontWeight.Bold))
            BasicText(state.message ?: "Abre GameNight en tu celular", style = TextStyle(color = Palette.Text, fontSize = 32.sp))
            if (state.message == null) {
                BasicText("Escanea el código o escribe este número:", style = TextStyle(color = Palette.TextMuted, fontSize = 24.sp))
                BasicText(state.code.toCharArray().joinToString(" "), style = TextStyle(color = Palette.Text, fontSize = 72.sp, fontWeight = FontWeight.Bold))
                parsePairUri(state.pairUri)?.let { BasicText("IP de esta TV: ${it.host}", style = TextStyle(color = Palette.TextMuted, fontSize = 24.sp)) }
            }
            if (updateLine.isNotEmpty()) BasicText(updateLine, style = TextStyle(color = Palette.Accent, fontSize = 24.sp))
        }
        Spacer(Modifier.width(48.dp))
        if (state.message == null) {
            Image(qr, "Código QR para emparejar", Modifier.size(320.dp).background(Palette.Text, RoundedCornerShape(16.dp)).padding(12.dp))
        }
    }
}

@Composable
fun ConfirmScreen(state: TvUiState.Confirming) {
    Column(Modifier.fillMaxSize().background(Palette.Background).padding(64.dp), verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally) {
        BasicText("¿Cambiar de celular?", style = TextStyle(color = Palette.Text, fontSize = 48.sp, fontWeight = FontWeight.Bold))
        Spacer(Modifier.size(16.dp))
        BasicText("${state.phoneName} quiere controlar GameNight.", style = TextStyle(color = Palette.TextMuted, fontSize = 28.sp))
        Spacer(Modifier.size(32.dp))
        BasicText("OK para aceptar · Atrás para rechazar", style = TextStyle(color = Palette.Accent, fontSize = 28.sp))
    }
}
