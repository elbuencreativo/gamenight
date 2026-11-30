package com.gamenight.tv.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.design.GradientText
import com.gamenight.design.Neon
import com.gamenight.shared.protocol.TvScreen
import com.gamenight.shared.tools.TimerMode
import com.gamenight.shared.tools.TimerPhase
import com.gamenight.shared.tools.clockLabel
import com.gamenight.shared.tools.shouldTick
import com.gamenight.shared.tools.tickIntervalMs
import com.gamenight.shared.tools.TICK_PERIOD_MS
import com.gamenight.shared.tools.isTock
import kotlin.math.sin
import kotlinx.coroutines.delay

/**
 * Reloj de turno. Cuenta localmente desde el `remainingMs` recibido (sincronía suficiente con el celular).
 * Fijo: número grande y anillo. Aleatorio: sin segundos, solo una barra que late cada vez más rápido.
 * Tic-tac ([onTick]) y buzzer ([onBuzzer]) solo si [sounds].
 */
@Composable
fun TimerScreen(s: TvScreen.Timer, sounds: Boolean, onTick: (tock: Boolean) -> Unit, onBuzzer: () -> Unit) {
    val receivedAt = remember(s) { System.currentTimeMillis() }
    var now by remember(s) { mutableLongStateOf(receivedAt) }
    val running = s.phase == TimerPhase.RUNNING
    val remaining = if (running) (s.remainingMs - (now - receivedAt)).coerceAtLeast(0) else if (s.phase == TimerPhase.EXPIRED) 0 else s.remainingMs
    val elapsedFrac = if (s.totalMs > 0) 1f - remaining.toFloat() / s.totalMs else 0f
    val expired = s.phase == TimerPhase.EXPIRED || (running && remaining == 0L)
    val flash = remember { Animatable(0f) }

    LaunchedEffect(s) { while (running && now - receivedAt < s.remainingMs + 500) { now = System.currentTimeMillis(); delay(50) } }
    // Tic-tac: un sonido por segundo ("tic", "toc"…), alineado al segundo restante
    LaunchedEffect(s, sounds) {
        if (!running || !sounds) return@LaunchedEffect
        var i = 0
        delay((s.remainingMs % TICK_PERIOD_MS).let { if (it == 0L) 0 else it })
        while (true) {
            val rem = s.remainingMs - (System.currentTimeMillis() - receivedAt)
            if (rem <= 50) break
            if (shouldTick(s.mode, rem, s.totalMs)) onTick(isTock(i))
            i++
            delay(TICK_PERIOD_MS)
        }
    }
    // Buzzer y destello una sola vez por turno
    LaunchedEffect(s.turn, s.totalMs, expired) {
        if (!expired) return@LaunchedEffect
        if (sounds) onBuzzer()
        repeat(3) { flash.snapTo(0.7f); flash.animateTo(0f, tween(260)) }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            TvText("⏳ Reloj de turno${if (s.turn > 0) " · turno ${s.turn}" else ""}", 30.sp, Palette.TextMuted)
            when {
                expired -> TvText("¡TIEMPO!", 140.sp, Neon.Loss, FontWeight.Black)
                s.mode == TimerMode.FIXED -> Box(Modifier.size(360.dp).padding(top = 12.dp), contentAlignment = Alignment.Center) {
                    val danger = remaining <= 10_000 && running
                    Canvas(Modifier.size(340.dp)) {
                        drawArc(Neon.GlassLine, 0f, 360f, false, style = Stroke(18f))
                        drawArc(if (danger) Brush.sweepGradient(listOf(Neon.Loss, Neon.Magenta, Neon.Loss)) else Brush.sweepGradient(listOf(Neon.Cyan, Neon.Magenta, Neon.Cyan)),
                            -90f, 360f * (1f - elapsedFrac), false, style = Stroke(18f, cap = StrokeCap.Round), size = Size(size.width, size.height), topLeft = Offset.Zero)
                    }
                    if (danger) TvText(clockLabel(remaining), 110.sp, Neon.Loss, FontWeight.Black) else GradientText(clockLabel(remaining), 110.sp)
                }
                running -> {
                    // Pulso: la frecuencia sube con el tiempo transcurrido (sin mostrar cuánto queda)
                    val period = tickIntervalMs(elapsedFrac).toFloat()
                    val pulse = 0.55f + 0.45f * sin(now / period * Math.PI.toFloat()).let { if (it < 0) -it else it }
                    TvText("¿Cuánto queda? Nadie lo sabe…", 34.sp, Palette.Text)
                    Box(Modifier.fillMaxWidth(0.75f).height(54.dp).padding(top = 24.dp).alpha(pulse)
                        .background(Brush.horizontalGradient(listOf(Neon.Magenta, Neon.Cyan, Neon.Magenta)), RoundedCornerShape(27.dp)))
                }
                else -> TvText(if (s.mode == TimerMode.RANDOM) "Turno aleatorio · listo" else "Listo · ${clockLabel(s.totalMs)}", 64.sp, Palette.Text, FontWeight.ExtraBold)
            }
        }
        if (flash.value > 0f) Box(Modifier.fillMaxSize().background(Neon.Loss.copy(alpha = flash.value)))
    }
}
