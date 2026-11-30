package com.gamenight.mobile.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import com.gamenight.design.HaloAvatar
import com.gamenight.design.Neon
import com.gamenight.design.OutfitFamily
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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
    primary = Neon.Magenta,
    onPrimary = Color.White,
    secondary = Neon.Cyan,
    onSecondary = Neon.Bg0,
    tertiary = Neon.Violet,
    background = Neon.Bg0,
    surface = Neon.Bg1,
    surfaceVariant = Color(0xFF221A4A),
    onBackground = Neon.Text,
    onSurface = Neon.Text,
    onSurfaceVariant = Neon.Muted,
    outline = Neon.GlassLine,
    error = Neon.Loss,
)

private val NeonTypography = Typography().let { t ->
    fun TextStyle.o(w: FontWeight? = null) = copy(fontFamily = OutfitFamily, fontWeight = w ?: fontWeight)
    t.copy(
        displayLarge = t.displayLarge.o(FontWeight.ExtraBold), displayMedium = t.displayMedium.o(FontWeight.ExtraBold), displaySmall = t.displaySmall.o(FontWeight.ExtraBold),
        headlineLarge = t.headlineLarge.o(FontWeight.ExtraBold), headlineMedium = t.headlineMedium.o(FontWeight.ExtraBold), headlineSmall = t.headlineSmall.o(FontWeight.Bold),
        titleLarge = t.titleLarge.o(FontWeight.Bold), titleMedium = t.titleMedium.o(FontWeight.SemiBold), titleSmall = t.titleSmall.o(FontWeight.SemiBold),
        bodyLarge = t.bodyLarge.o(), bodyMedium = t.bodyMedium.o(), bodySmall = t.bodySmall.o(),
        labelLarge = t.labelLarge.o(FontWeight.SemiBold), labelMedium = t.labelMedium.o(), labelSmall = t.labelSmall.o(),
    )
}

@Composable
fun GameNightTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = Scheme, typography = NeonTypography, content = content)

/** Avatar de jugador con halo (sistema Neón). */
@Composable
fun PlayerAvatar(color: Long, emoji: String, size: Dp = 40.dp) = HaloAvatar(color, emoji, size)
