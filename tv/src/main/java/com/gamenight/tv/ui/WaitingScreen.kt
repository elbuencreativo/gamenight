package com.gamenight.tv.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.gamenight.design.Neon
import com.gamenight.design.OutfitFamily
import com.gamenight.design.SubtleGlass
import com.gamenight.design.ToolGlyph
import com.gamenight.design.ToolIcon
import com.gamenight.shared.protocol.parsePairUri
import com.gamenight.tv.server.TvUiState

@Composable
private fun Eyebrow(text: String) = BasicText(text.uppercase(), style = TextStyle(color = Neon.Champagne, fontSize = 12.sp,
    letterSpacing = 0.28.em, fontFamily = OutfitFamily, fontWeight = FontWeight.Medium))

@Composable
private fun Headline(text: String) = BasicText(text, style = TextStyle(color = Neon.Text, fontSize = 30.sp, fontWeight = FontWeight.Medium,
    fontFamily = OutfitFamily, lineHeight = 36.sp))

/** Home de la TV (prototipo aprobado): esperando el celular, o celular conectado sin herramienta abierta. */
@Composable
fun WaitingScreen(state: TvUiState.Waiting, updateLine: String = "", versionName: String = "") {
    Box(Modifier.fillMaxSize()) {
        if (versionName.isNotEmpty()) TvText("v$versionName", 12.sp, Palette.TextMuted, modifier = Modifier.align(Alignment.BottomEnd).padding(end = 34.dp, bottom = 28.dp)) // abajo: arriba va la tarjeta de Spotify
        if (state.message == null) PairingContent(state) else ConnectedContent(state.message)
        if (updateLine.isNotEmpty()) TvText(updateLine, 12.sp, Palette.TextMuted, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp))
    }
}

@Composable
private fun PairingContent(state: TvUiState.Waiting) {
    val qr = remember(state.pairUri) { qrBitmap(state.pairUri) }
    Row(Modifier.fillMaxSize().padding(start = 68.dp, end = 76.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Eyebrow("Conecta tu celular")
            Spacer(Modifier.height(10.dp))
            Headline("Abre GameNight en tu celular")
            Spacer(Modifier.height(10.dp))
            TvText("Escanea el código o escribe este número", 14.sp, Palette.TextMuted)
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                state.code.forEach { d ->
                    SubtleGlass(Modifier.width(52.dp).height(62.dp), corner = 12.dp) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { TvText("$d", 30.sp, Neon.Text, FontWeight.SemiBold) }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            parsePairUri(state.pairUri)?.let { TvText("IP de esta TV · ${it.host}", 12.sp, Palette.TextMuted) }
        }
        Box(Modifier.size(250.dp).background(Color.White.copy(alpha = 0.035f), RoundedCornerShape(18.dp))
            .border(1.dp, Neon.Champagne.copy(alpha = 0.35f), RoundedCornerShape(18.dp)).padding(16.dp)) {
            Image(qr, "Código QR para emparejar", Modifier.fillMaxSize().background(Neon.Text, RoundedCornerShape(10.dp)).padding(10.dp))
        }
    }
}

@Composable
private fun ConnectedContent(message: String) {
    val mismatch = message.startsWith("Actualiza")
    Column(Modifier.fillMaxSize().padding(horizontal = 68.dp), verticalArrangement = Arrangement.Center) {
        Eyebrow(if (mismatch) "Versiones distintas" else "Celular conectado")
        Spacer(Modifier.height(10.dp))
        Headline(if (mismatch) message else "Elige una herramienta en el celular")
        if (!mismatch) {
            Spacer(Modifier.height(26.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                listOf(ToolGlyph.COUNTER to "Contador", ToolGlyph.SLOT to "Primer jugador", ToolGlyph.DICE to "Dados",
                    ToolGlyph.TIMER to "Reloj de turno", ToolGlyph.LIFE to "Vida (Magic)", ToolGlyph.RULES to "Reglas").forEach { (g, t) ->
                    SubtleGlass(Modifier.weight(1f).height(110.dp), corner = 14.dp) {
                        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            ToolIcon(g, 34.dp)
                            Spacer(Modifier.height(10.dp))
                            TvText(t, 13.sp, Palette.TextMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmScreen(state: TvUiState.Confirming) {
    Column(Modifier.fillMaxSize().padding(68.dp), verticalArrangement = Arrangement.Center) {
        Eyebrow("Otro celular")
        Spacer(Modifier.height(10.dp))
        Headline("¿Cambiar de celular?")
        Spacer(Modifier.height(10.dp))
        TvText("${state.phoneName} quiere controlar GameNight", 16.sp, Palette.TextMuted)
        Spacer(Modifier.height(24.dp))
        TvText("OK para aceptar · Atrás para rechazar", 14.sp, Neon.Champagne)
    }
}
