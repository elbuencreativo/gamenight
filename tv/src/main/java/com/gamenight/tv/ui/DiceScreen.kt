package com.gamenight.tv.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.design.DiceTray
import com.gamenight.design.Neon
import com.gamenight.shared.protocol.TvScreen

/** Dados en la TV (prototipo aprobado): silueta de cada dado, giro en plano y total que cuenta hacia arriba. */
@Composable
fun DiceScreen(s: TvScreen.Dice, rollNonce: Long?) {
    val roll = s.roll
    var showTotal by remember { mutableStateOf(rollNonce == null) }
    LaunchedEffect(rollNonce) { if (rollNonce != null) showTotal = false }
    Box(Modifier.fillMaxSize()) {
        TvText("TIRAR DADOS", 18.sp, Palette.TextMuted, modifier = Modifier.padding(start = 40.dp, top = 64.dp))
        Column(Modifier.fillMaxSize().padding(horizontal = 40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            val sides = roll?.results?.map { it.kind.sides } ?: s.pool.map { it.sides }
            if (sides.isEmpty()) { TvText("Arma tu grupo de dados en el celular", 32.sp, Palette.TextMuted); return@Column }
            DiceTray(sides, roll?.results?.map { it.value }, rollNonce, faceSize = if (sides.size > 5) 92.dp else 118.dp,
                modifier = Modifier.padding(bottom = 26.dp), onDone = { showTotal = true })
            Box(Modifier.height(150.dp)) { if (roll != null && showTotal) DiceTotal(roll.total, roll.modifier, rollNonce) }
        }
    }
}

/** "TOTAL" con el número dorado que cuenta hacia arriba y una línea dorada que se abre. */
@Composable
fun DiceTotal(total: Int, modifier: Int, key: Any?) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(key) { p.snapTo(0f); p.animateTo(1f, tween(700)) }
    val eased = 1f - (1f - p.value) * (1f - p.value) * (1f - p.value)
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.graphicsLayer { alpha = (p.value * 1.6f).coerceAtMost(1f) }) {
        TvText("TOTAL", 18.sp, Palette.TextMuted)
        TvText("${(total * eased).toInt()}", 96.sp, Neon.ChampagneLight, FontWeight.ExtraBold)
        Box(Modifier.fillMaxWidth(0.28f * eased).height(1.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, Neon.Champagne, Color.Transparent))))
        if (modifier != 0) TvText("incluye modificador ${if (modifier > 0) "+" else ""}$modifier", 20.sp, Palette.TextMuted, modifier = Modifier.padding(top = 8.dp))
    }
}
