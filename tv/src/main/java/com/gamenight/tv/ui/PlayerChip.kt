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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.shared.protocol.PlayerView
import com.gamenight.design.HaloAvatar
import com.gamenight.design.OutfitFamily

@Composable
fun PlayerAvatar(p: PlayerView, size: Dp = 48.dp) = HaloAvatar(p.color, p.emoji, size)

@Composable
fun TvText(
    text: String,
    size: TextUnit = 24.sp,
    color: Color = Palette.Text,
    weight: FontWeight = FontWeight.Normal,
    modifier: Modifier = Modifier,
) = BasicText(text, modifier, style = TextStyle(color = color, fontSize = size, fontWeight = weight, fontFamily = OutfitFamily), maxLines = 1)
