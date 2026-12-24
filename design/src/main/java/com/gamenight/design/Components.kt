package com.gamenight.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Fondo liso de la marca. */
@Composable
fun NeonBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) =
    Box(modifier.background(Neon.Bg0), content = content)

/** Tarjeta: un paso sobre el fondo y una línea fina. Con [accent] (el líder, un aviso) la línea va en el acento. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    corner: Dp = 16.dp,
    tint: Color = Neon.Bg1,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(corner)
    Box(modifier.clip(shape).background(tint).border(1.dp, if (accent) Neon.Magenta else Neon.GlassLine, shape), content = content)
}

/** Botón principal: acento liso con texto oscuro. */
@Composable
fun NeonPrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, height: Dp = 56.dp) {
    Box(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (enabled) Neon.Magenta else Neon.Bg2)
            .clickable(enabled = enabled, onClick = onClick)
            .height(height)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = TextStyle(color = if (enabled) Neon.OnMagenta else Neon.Muted, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
            fontFamily = OutfitFamily, textAlign = TextAlign.Center))
    }
}
