package com.gamenight.mobile

import androidx.activity.SystemBarStyle
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.gamenight.mobile.ui.GameNightRoot
import com.gamenight.design.useFullMotion
import com.gamenight.mobile.ui.GameNightTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // La app siempre es oscura: íconos claros en las barras del sistema aunque el dispositivo esté en modo claro.
        val dark = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(dark, dark)
        // Mientras GameNight está abierto en pantalla, el celular no se duerme (se apaga normal al salir de la app).
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        useFullMotion() // animaciones a velocidad normal aunque el celular las tenga reducidas
        // Permiso para la notificación "GameNight conectado a la TV" (Android 13+); sin él la conexión igual se mantiene.
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        setContent { GameNightTheme { GameNightRoot(application as GameNightApp) } }
    }

    override fun onResume() {
        super.onResume()
        // Si el servicio no pudo arrancar en segundo plano, se reintenta al volver.
        val app = application as GameNightApp
        if (app.tvLink.status.value == com.gamenight.mobile.link.LinkStatus.CONNECTED) com.gamenight.mobile.link.LinkService.start(this, null)
    }

    override fun onStart() { super.onStart(); (application as GameNightApp).foreground.value = true }
    override fun onStop() { (application as GameNightApp).foreground.value = false; super.onStop() }
}
