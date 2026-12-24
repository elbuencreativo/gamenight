package com.gamenight.mobile.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import com.gamenight.design.Neon
import com.gamenight.design.OutfitFamily
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

private val Scheme = darkColorScheme(
    primary = Neon.Magenta,
    onPrimary = Neon.OnMagenta,
    secondary = Neon.Text,
    onSecondary = Neon.Bg0,
    // Selección (chips): el acento muy diluido, liso.
    secondaryContainer = lerp(Neon.Bg1, Neon.Magenta, 0.24f),
    onSecondaryContainer = Neon.Text,
    background = Neon.Bg0,
    surface = Neon.Bg1,
    surfaceVariant = Neon.Bg2,
    surfaceContainerLow = Neon.Bg1,
    surfaceContainer = Neon.Bg1,
    surfaceContainerHigh = Neon.Bg1,
    surfaceContainerHighest = Neon.Bg2,
    onBackground = Neon.Text,
    onSurface = Neon.Text,
    onSurfaceVariant = Neon.Muted,
    outline = Color.White.copy(alpha = 0.28f),
    outlineVariant = Neon.GlassLine,
    error = Neon.Loss,
)

private val NeonTypography = Typography().let { t ->
    fun TextStyle.o(w: FontWeight? = null) = copy(fontFamily = OutfitFamily, fontWeight = w ?: fontWeight, letterSpacing = 0.sp)
    t.copy(
        displayLarge = t.displayLarge.o(FontWeight.Medium), displayMedium = t.displayMedium.o(FontWeight.Medium), displaySmall = t.displaySmall.o(FontWeight.Medium),
        headlineLarge = t.headlineLarge.o(FontWeight.Medium), headlineMedium = t.headlineMedium.o(FontWeight.Medium), headlineSmall = t.headlineSmall.o(FontWeight.Medium),
        titleLarge = t.titleLarge.o(FontWeight.Medium), titleMedium = t.titleMedium.o(FontWeight.Medium), titleSmall = t.titleSmall.o(FontWeight.Medium),
        bodyLarge = t.bodyLarge.o(), bodyMedium = t.bodyMedium.o(), bodySmall = t.bodySmall.o(),
        labelLarge = t.labelLarge.o(FontWeight.Medium), labelMedium = t.labelMedium.o(), labelSmall = t.labelSmall.o(),
    )
}

@Composable
fun GameNightTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = Scheme, typography = NeonTypography) {
    // Interlineado proporcional para los textos que solo cambian el tamaño. No va en bodyLarge: los campos de texto lo
    // interpolan con bodySmall al mover su etiqueta, y mezclar em con sp cierra la app.
    CompositionLocalProvider(LocalTextStyle provides NeonTypography.bodyLarge.copy(lineHeight = 1.4.em), content = content)
}

/** Botón secundario: mismas esquinas que el principal, solo línea fina. */
@Composable
fun QuietButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable RowScope.() -> Unit) = OutlinedButton(
    onClick, modifier, enabled, shape = RoundedCornerShape(12.dp),
    colors = ButtonDefaults.outlinedButtonColors(contentColor = Neon.Text, disabledContentColor = Neon.Muted.copy(alpha = 0.6f)),
    border = BorderStroke(1.dp, if (enabled) Color.White.copy(alpha = 0.28f) else Neon.GlassLine), content = content,
)
