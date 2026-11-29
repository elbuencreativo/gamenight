package com.gamenight.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Colores de jugador (ARGB). */
val PlayerColors: List<Long> = listOf(
    0xFFE5484D, 0xFFF76B15, 0xFFFFC53D, 0xFF46A758, 0xFF12A594,
    0xFF0090FF, 0xFF3E63DD, 0xFF8E4EC6, 0xFFD6409F, 0xFF8D8D86,
)

val PlayerEmojis: List<String> = listOf(
    "🦊", "🐻", "🐙", "🐸", "🦁", "🐼", "🐧", "🦄", "🐝", "🐢", "🦖", "🐳", "🦉", "🐯", "🐨", "🐵",
)

val GameEmojis: List<String> = listOf("🎲", "🃏", "♟️", "🏝️", "🚂", "🧩", "🏰", "🐉", "🌍", "🎯", "🏆", "🔮")

private val Scheme = darkColorScheme(
    primary = Color(0xFFFFB347),
    onPrimary = Color(0xFF2A1700),
    secondary = Color(0xFF8E7CFF),
    background = Color(0xFF0E0B1F),
    surface = Color(0xFF17132E),
    surfaceVariant = Color(0xFF231D42),
    onBackground = Color(0xFFF2EEFF),
    onSurface = Color(0xFFF2EEFF),
    onSurfaceVariant = Color(0xFFB9B2D9),
)

@Composable
fun GameNightTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = Scheme, content = content)

@Composable
fun PlayerAvatar(color: Long, emoji: String, size: Dp = 40.dp) {
    Box(Modifier.size(size).background(Color(color), CircleShape), contentAlignment = Alignment.Center) {
        Text(emoji, fontSize = (size.value * 0.5f).sp)
    }
}
