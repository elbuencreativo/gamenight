package com.gamenight.tv

import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import android.widget.Toast
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import com.gamenight.shared.update.UPDATE_INTERVAL_MS
import android.content.Intent
import com.gamenight.shared.update.UpdateApp
import com.gamenight.tv.audio.Sounds
import com.gamenight.design.useFullMotion
import com.gamenight.updater.GitHubUpdateSource
import com.gamenight.updater.UpdateController
import com.gamenight.updater.UpdateUiState
import com.gamenight.updater.installedVersionCode
import com.gamenight.updater.installedVersionName
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.gamenight.tv.server.TvServer
import com.gamenight.tv.server.TvServerHolder
import com.gamenight.tv.spotify.SpotifyRepository
import com.gamenight.tv.server.TvUiState
import com.gamenight.tv.ui.TvRoot

class TvActivity : ComponentActivity() {
    private lateinit var server: TvServer
    private lateinit var sounds: Sounds
    private var lastBack = 0L
    private lateinit var updates: UpdateController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        useFullMotion() // animaciones a velocidad normal aunque la TV tenga las animaciones apagadas
        server = TvServerHolder.get(this) // sobrevive si Android recrea la actividad
        server.start()
        sounds = Sounds(this)
        val spotify = SpotifyRepository(applicationContext)
        // El celular muestra en Ajustes si esta TV tiene el acceso para ver qué suena (y puede pedir abrirlo).
        lifecycleScope.launch { while (true) { server.setNowPlayingAccess(spotify.accessGranted); delay(ACCESS_CHECK_MS) } }
        lifecycleScope.launch {
            server.accessRequests.collect {
                runCatching {
                    startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
        }
        updates = UpdateController(GitHubUpdateSource(applicationContext, UpdateApp.TV), installedVersionCode(this), lifecycleScope)
        // Busca sola al abrir y cada 12 h mientras la app sigue abierta.
        lifecycleScope.launch { while (true) { if (updates.state.value !is UpdateUiState.Available) updates.check(); delay(UPDATE_INTERVAL_MS) } }
        val version = installedVersionName(this)
        setContent { TvRoot(server, sounds, spotify, updates, version) }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (server.ui.value is TvUiState.Confirming) {
            when (keyCode) {
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> { server.confirmReplace(true); return true }
                KeyEvent.KEYCODE_BACK -> { server.confirmReplace(false); return true }
            }
        }
        // OK en cualquier pantalla: si hay versión nueva, instalarla (el instalador de Android pide confirmar).
        // En la pantalla de espera, sin versión nueva, OK busca una.
        if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) {
            when (updates.state.value) {
                is UpdateUiState.Available, is UpdateUiState.NeedsPermission -> { updates.install(); return true }
                else -> if (server.ui.value is TvUiState.Waiting) { updates.check(); return true }
            }
        }
        // Salir cierra el servidor y se pierde la pantalla: pedir Atrás dos veces.
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            val now = SystemClock.uptimeMillis()
            if (now - lastBack > EXIT_WINDOW_MS) {
                lastBack = now
                Toast.makeText(this, "Pulsa Atrás otra vez para salir de GameNight", Toast.LENGTH_SHORT).show()
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onDestroy() {
        // Solo al salir de verdad (Atrás dos veces); si Android recrea la actividad, el servidor sigue.
        if (isFinishing) server.stop()
        sounds.release()
        super.onDestroy()
    }
}

private const val EXIT_WINDOW_MS = 2_500L

/** Cada cuánto se revisa si esta TV tiene el acceso para ver qué suena. */
private const val ACCESS_CHECK_MS = 5_000L
