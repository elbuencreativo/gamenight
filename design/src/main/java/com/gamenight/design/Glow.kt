package com.gamenight.design

import android.graphics.BlurMaskFilter
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Brillo neón alrededor del borde (solo por fuera). A diferencia de `Modifier.shadow`, no deja ver bloques negros
 * a través de fondos semitransparentes ni se deforma con rotaciones.
 * [cornerRadius] = null dibuja un círculo.
 */
fun Modifier.neonGlow(color: Color, radius: Dp = 16.dp, cornerRadius: Dp? = 16.dp, alpha: Float = 0.8f): Modifier = drawBehind {
    val r = radius.toPx()
    if (r <= 0f) return@drawBehind
    drawIntoCanvas { canvas ->
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color.copy(alpha = alpha).toArgb()
            maskFilter = BlurMaskFilter(r, BlurMaskFilter.Blur.OUTER)
        }
        val nc = canvas.nativeCanvas
        if (cornerRadius == null) {
            nc.drawCircle(center.x, center.y, size.minDimension / 2f, paint)
        } else {
            val c = cornerRadius.toPx()
            nc.drawRoundRect(0f, 0f, size.width, size.height, c, c, paint)
        }
    }
}
