package com.gamenight.design

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Recomposer
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.platform.AndroidUiDispatcher
import androidx.compose.ui.platform.compositionContext
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

/** Escala de animación fija en 1×: GameNight anima siempre a velocidad normal. */
object FullMotion : MotionDurationScale {
    override val scaleFactor: Float get() = 1f
}

/**
 * Compose toma la escala de animación de Android (Opciones de desarrollador) del contexto del recompositor de la
 * ventana; si está en 0×, las animaciones saltan al final. Esto instala un recompositor propio con [FullMotion]
 * para que GameNight se vea como se diseñó sin cambiar el ajuste del resto de la TV o del celular.
 * Llamar en `onCreate`, antes de `setContent`.
 */
fun ComponentActivity.useFullMotion() {
    val context = AndroidUiDispatcher.CurrentThread + FullMotion
    val recomposer = Recomposer(context)
    window.decorView.compositionContext = recomposer
    lifecycleScope.launch(context) {
        Log.i("GameNight", "Escala de animación de GameNight: ${coroutineContext[MotionDurationScale]?.scaleFactor}")
        recomposer.runRecomposeAndApplyChanges()
    }
    lifecycle.addObserver(object : DefaultLifecycleObserver {
        override fun onDestroy(owner: LifecycleOwner) = recomposer.cancel()
    })
}
