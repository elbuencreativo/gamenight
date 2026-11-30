package com.gamenight.design

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight

/** Outfit (OFL, ver design/OFL.txt): fuente variable, un peso por instancia. */
@OptIn(ExperimentalTextApi::class)
val OutfitFamily: FontFamily = FontFamily(
    listOf(400, 500, 600, 700, 800, 900).map { w ->
        Font(R.font.outfit, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
    },
)
