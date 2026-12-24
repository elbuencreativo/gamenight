package com.gamenight.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.gamenight.design.onColor
import com.gamenight.design.OutfitFamily

/** Ficha del jugador: su color con el puesto adentro (igual que en el celular). */
@Composable
fun PlaceDot(place: Int, color: Long, size: Dp) {
    val c = Color(color)
    Box(Modifier.size(size).background(c, CircleShape), contentAlignment = Alignment.Center) {
        TvText("$place°", (size.value * 0.4f).sp, onColor(c), FontWeight.SemiBold)
    }
}

@Composable
fun TvText(
    text: String,
    size: TextUnit = 24.sp,
    color: Color = Palette.Text,
    weight: FontWeight = FontWeight.Normal,
    modifier: Modifier = Modifier,
) = BasicText(text, modifier, style = TextStyle(color = color, fontSize = size, fontWeight = weight, fontFamily = OutfitFamily, // Cifras del mismo ancho solo en números: el reloj y los puntos no saltan.
    fontFeatureSettings = if (text.none(Char::isLetter)) "tnum" else null), maxLines = 1)
