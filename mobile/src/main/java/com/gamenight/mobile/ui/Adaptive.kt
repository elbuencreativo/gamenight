package com.gamenight.mobile.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration

/** Tamaño de la ventana (dp): decide entre el diseño de celular y el de tableta. */
data class WindowShape(val width: Int, val height: Int, val smallest: Int = minOf(width, height)) {
    val landscape: Boolean get() = width > height
    /**
     * Tableta (o plegable abierto): hay espacio de sobra en los dos sentidos, todo crece. Se mira [smallest] y no el
     * alto: Android descuenta del alto las barras del sistema y una tableta de 8" acostada parecería un celular.
     */
    val tablet: Boolean get() = smallest >= 600
    /** Caben dos paneles lado a lado: el resultado a la izquierda y los controles a la derecha. */
    val twoPane: Boolean get() = landscape && width >= 840 && tablet
}

@Composable
@ReadOnlyComposable
fun windowShape(): WindowShape = LocalConfiguration.current.let { WindowShape(it.screenWidthDp, it.screenHeightDp, it.smallestScreenWidthDp) }
