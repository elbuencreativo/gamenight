package com.gamenight.design

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Fondo radial de la marca. Se pinta una sola vez en una imagen y luego solo se copia: dibujar el degradado en cada
 * cuadro le costaba ~10 ms de GPU a la TV de Teatro y bajaba las animaciones a 30 fps.
 */
@Composable
fun NeonBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) =
    Box(modifier.cachedBackground(Neon.BackgroundBrush), content = content)

/** Pinta [brush] en un bitmap del tamaño del nodo (solo cuando cambia el tamaño) y en cada cuadro dibuja ese bitmap. */
fun Modifier.cachedBackground(brush: Brush): Modifier = drawWithCache {
    val w = size.width.toInt(); val h = size.height.toInt()
    if (w <= 0 || h <= 0) return@drawWithCache onDrawBehind { }
    val bitmap = ImageBitmap(w, h)
    CanvasDrawScope().draw(this, layoutDirection, Canvas(bitmap), size) { drawRect(brush) }
    onDrawBehind { drawImage(bitmap) }
}

/**
 * Tarjeta de vidrio. Con [glow], borde cian con halo y un destello que lo recorre (se dibuja en la capa de dibujo,
 * sin recomponer).
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    glow: Boolean = false,
    shape: Shape = RoundedCornerShape(16.dp),
    tint: Color = Neon.Glass,
    content: @Composable BoxScope.() -> Unit,
) {
    val base = modifier
        .then(if (glow) Modifier.neonGlow(Neon.Cyan, 14.dp, 16.dp) else Modifier)
        .background(Neon.Bg0.copy(alpha = 0.55f), shape)
        .background(tint, shape)
        .border(1.dp, if (glow) Neon.Cyan else Neon.GlassLine, shape)
    if (!glow) { Box(base, content = content); return }
    val sweep by rememberInfiniteTransition(label = "sweep").animateFloat(
        0f, 1f, infiniteRepeatable(tween(2_400, easing = LinearEasing), RepeatMode.Restart), label = "s",
    )
    Box(
        base.drawWithContent {
            drawContent()
            val x = size.width * (sweep * 1.6f - 0.3f)
            drawRect(
                Brush.linearGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.22f), Color.Transparent),
                    start = Offset(x - 120f, 0f), end = Offset(x + 120f, size.height),
                ),
                style = Stroke(width = 3f),
            )
        },
        content = content,
    )
}

/** Título o nombre destacado en degradado magenta → cian. */
@Composable
fun GradientText(
    text: String,
    size: TextUnit,
    modifier: Modifier = Modifier,
    weight: FontWeight = FontWeight.ExtraBold,
    brush: Brush = Neon.TitleGradient,
) = BasicText(text, modifier, style = TextStyle(brush = brush, fontSize = size, fontWeight = weight, fontFamily = OutfitFamily), maxLines = 1)

/** Avatar de jugador: su color con halo y su emoji. */
@Composable
fun HaloAvatar(color: Long, emoji: String, size: Dp = 48.dp) {
    val c = Color(color)
    Box(
        Modifier.size(size).neonGlow(c, size / 4, null, 0.7f).background(c, CircleShape),
        contentAlignment = Alignment.Center,
    ) { BasicText(emoji, style = TextStyle(fontSize = (size.value * 0.5f).sp)) }
}

/** Botón principal: degradado magenta → violeta con halo. */
@Composable
fun NeonPrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, height: Dp = 56.dp) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .then(if (enabled) Modifier.neonGlow(Neon.Magenta, 12.dp, 16.dp, 0.6f) else Modifier)
            .background(if (enabled) Neon.PrimaryGradient else Brush.horizontalGradient(listOf(Neon.Glass, Neon.Glass)), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .height(height)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = TextStyle(color = if (enabled) Color.White else Neon.Muted, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold,
            fontFamily = OutfitFamily, textAlign = TextAlign.Center))
    }
}
