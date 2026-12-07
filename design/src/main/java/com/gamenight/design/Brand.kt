package com.gamenight.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp

private fun DrawScope.path(k: Float, vararg p: Float) = Path().apply {
    for (i in p.indices step 2) if (i == 0) moveTo(p[0] * k, p[1] * k) else lineTo(p[i] * k, p[i + 1] * k)
    close()
}

/** Ícono de GameNight (d20 con facetas champán y punto cian), el mismo del ícono de la app. */
@Composable
fun GameNightMark(size: Dp, modifier: Modifier = Modifier, withBackground: Boolean = true) {
    Canvas(modifier.size(size).clip(RoundedCornerShape(size * 0.28f))) {
        if (withBackground) drawRect(Brush.radialGradient(listOf(Color(0xFF1F1250), Color(0xFF0B0820), Color(0xFF05040F)),
            center = Offset(this.size.width * 0.3f, this.size.height * 0.25f), radius = this.size.maxDimension * 0.95f))
        val k = this.size.width / 108f
        val gold = Neon.Champagne
        val hex = path(k, 54f, 24f, 80f, 39f, 80f, 69f, 54f, 84f, 28f, 69f, 28f, 39f)
        drawPath(hex, gold.copy(alpha = 0.06f)); drawPath(hex, gold, style = Stroke(2.6f * k, join = StrokeJoin.Round))
        val tri = path(k, 54f, 38f, 68f, 62f, 40f, 62f)
        drawPath(tri, gold.copy(alpha = 0.10f)); drawPath(tri, gold, style = Stroke(1.4f * k, join = StrokeJoin.Round))
        listOf(54f to 24f to (54f to 38f), 80f to 69f to (68f to 62f), 28f to 69f to (40f to 62f), 28f to 39f to (40f to 62f),
            80f to 39f to (68f to 62f), 54f to 84f to (40f to 62f), 54f to 84f to (68f to 62f)).forEach { (a, b) ->
            drawLine(gold.copy(alpha = 0.45f), Offset(a.first * k, a.second * k), Offset(b.first * k, b.second * k), strokeWidth = 1.1f * k)
        }
        drawCircle(Neon.Cyan, radius = 3.4f * k, center = Offset(54f * k, 53.5f * k))
    }
}

/** Marca pequeña "ícono + GameNight" que se ve en todas las pantallas. */
@Composable
fun BrandRow(textSize: TextUnit, modifier: Modifier = Modifier, color: Color = Neon.Text) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy((textSize.value * 0.5f).dp)) {
        GameNightMark((textSize.value * 1.7f).dp)
        BasicText("GameNight", style = TextStyle(color = color, fontSize = textSize, fontWeight = FontWeight.SemiBold, fontFamily = OutfitFamily))
    }
}

enum class ToolGlyph { COUNTER, SLOT, DICE, TIMER, LIFE, RULES }

/** Íconos de línea fina y dorada para las herramientas (sin emojis). */
@Composable
fun ToolIcon(glyph: ToolGlyph, size: Dp, modifier: Modifier = Modifier, color: Color = Neon.Champagne) {
    Canvas(modifier.size(size)) {
        val k = this.size.width / 32f
        val st = Stroke(1.6f * k, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (glyph) {
            ToolGlyph.COUNTER -> {
                drawRoundRect(color, Offset(5f * k, 7f * k), Size(22f * k, 18f * k), CornerRadius(4f * k), style = st)
                drawLine(color, Offset(11f * k, 16f * k), Offset(15f * k, 16f * k), 1.6f * k, StrokeCap.Round)
                drawLine(color, Offset(13f * k, 14f * k), Offset(13f * k, 18f * k), 1.6f * k, StrokeCap.Round)
                drawLine(color, Offset(19f * k, 16f * k), Offset(22f * k, 16f * k), 1.6f * k, StrokeCap.Round)
            }
            ToolGlyph.SLOT -> {
                drawRoundRect(color, Offset(6f * k, 6f * k), Size(20f * k, 20f * k), CornerRadius(5f * k), style = st)
                drawLine(color, Offset(6f * k, 13f * k), Offset(26f * k, 13f * k), 1.6f * k)
                drawLine(color, Offset(6f * k, 19f * k), Offset(26f * k, 19f * k), 1.6f * k)
                drawCircle(color, 1.5f * k, Offset(16f * k, 16f * k))
            }
            ToolGlyph.DICE -> {
                drawPath(path(k, 16f, 4f, 27f, 10.5f, 27f, 21.5f, 16f, 28f, 5f, 21.5f, 5f, 10.5f), color, style = st)
                drawPath(path(k, 16f, 10f, 22f, 20f, 10f, 20f), color, style = st)
            }
            ToolGlyph.LIFE -> { // escudo con una línea de vida
                drawPath(Path().apply {
                    moveTo(16f * k, 4f * k); lineTo(26f * k, 8f * k); lineTo(26f * k, 15f * k)
                    cubicTo(26f * k, 22f * k, 21f * k, 26f * k, 16f * k, 28.5f * k)
                    cubicTo(11f * k, 26f * k, 6f * k, 22f * k, 6f * k, 15f * k); lineTo(6f * k, 8f * k); close()
                }, color, style = st)
                drawPath(Path().apply { moveTo(9.5f * k, 16f * k); lineTo(13f * k, 16f * k); lineTo(15f * k, 12f * k); lineTo(17.5f * k, 20f * k); lineTo(19.5f * k, 16f * k); lineTo(22.5f * k, 16f * k) },
                    color, style = Stroke(1.4f * k, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            ToolGlyph.RULES -> { // libro abierto
                drawPath(Path().apply { moveTo(16f * k, 9f * k); cubicTo(12f * k, 6.5f * k, 8f * k, 6.5f * k, 4.5f * k, 8f * k); lineTo(4.5f * k, 25f * k)
                    cubicTo(8f * k, 23.5f * k, 12f * k, 23.5f * k, 16f * k, 26f * k); close() }, color, style = st)
                drawPath(Path().apply { moveTo(16f * k, 9f * k); cubicTo(20f * k, 6.5f * k, 24f * k, 6.5f * k, 27.5f * k, 8f * k); lineTo(27.5f * k, 25f * k)
                    cubicTo(24f * k, 23.5f * k, 20f * k, 23.5f * k, 16f * k, 26f * k); close() }, color, style = st)
            }
            ToolGlyph.TIMER -> {
                drawCircle(color, 9f * k, Offset(16f * k, 18f * k), style = st)
                drawLine(color, Offset(16f * k, 18f * k), Offset(20f * k, 15f * k), 1.6f * k, StrokeCap.Round)
                drawLine(color, Offset(13f * k, 5f * k), Offset(19f * k, 5f * k), 1.6f * k, StrokeCap.Round)
                drawLine(color, Offset(16f * k, 5f * k), Offset(16f * k, 9f * k), 1.6f * k, StrokeCap.Round)
            }
        }
    }
}

/** Tarjeta de vidrio sutil (homes premium): fondo blanco al 3,5 % y borde fino; [gold] para la destacada. */
@Composable
fun SubtleGlass(modifier: Modifier = Modifier, gold: Boolean = false, corner: Dp = 18.dp, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(corner)
    val fill = if (gold) Brush.horizontalGradient(listOf(Neon.Champagne.copy(alpha = 0.10f), Color.White.copy(alpha = 0.02f)))
        else Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.035f), Color.White.copy(alpha = 0.035f)))
    Box(modifier.background(fill, shape).border(1.dp, if (gold) Neon.Champagne.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.10f), shape)) { content() }
}
