package com.gamenight.tv.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.design.DiceTray
import com.gamenight.design.GradientText
import com.gamenight.design.LightRays
import com.gamenight.shared.protocol.TvScreen

/** Dados en la TV (componente compartido con el celular): ruedan en 3D, caen con su valor dentro y luego el total. */
@Composable
fun DiceScreen(s: TvScreen.Dice, rollNonce: Long?) {
    val roll = s.roll
    var showTotal by remember { mutableStateOf(rollNonce == null) }
    val pop = remember { Animatable(1f) }
    LaunchedEffect(rollNonce) { if (rollNonce != null) { showTotal = false; pop.snapTo(0f) } }
    LaunchedEffect(showTotal) { if (showTotal) pop.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)) }
    Column(Modifier.fillMaxSize().padding(36.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        TvText("🎲 Tirar dados", 28.sp, Palette.TextMuted)
        val sides = roll?.results?.map { it.kind.sides } ?: s.pool.map { it.sides }
        if (sides.isEmpty()) { TvText("Arma tu grupo de dados en el celular", 36.sp, Palette.TextMuted); return@Column }
        DiceTray(sides, roll?.results?.map { it.value }, rollNonce, faceSize = if (sides.size > 6) 96.dp else 124.dp,
            modifier = Modifier.padding(vertical = 26.dp), onDone = { showTotal = true })
        if (roll != null && showTotal) {
            Box(contentAlignment = Alignment.Center) {
                LightRays(Modifier.size(300.dp).graphicsLayer { alpha = pop.value.coerceIn(0f, 1f) * 0.8f }, rays = 10)
                Column(horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.graphicsLayer { val k = 0.4f + 0.6f * pop.value; scaleX = k; scaleY = k; alpha = pop.value.coerceIn(0f, 1f) }) {
                    GradientText("${roll.total}", 120.sp)
                    if (roll.modifier != 0) TvText("modificador ${if (roll.modifier > 0) "+" else ""}${roll.modifier}", 26.sp, Palette.TextMuted)
                }
            }
        } else if (roll == null && s.modifier != 0) {
            TvText("modificador ${if (s.modifier > 0) "+" else ""}${s.modifier}", 28.sp, Palette.TextMuted)
        }
    }
}
