package com.gamenight.tv

import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import android.widget.Toast
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import com.gamenight.tv.audio.Sounds
import com.gamenight.tv.server.TvServer
import com.gamenight.tv.spotify.SpotifyRepository
import com.gamenight.tv.server.TvUiState
import com.gamenight.tv.ui.TvRoot

class TvActivity : ComponentActivity() {
    private lateinit var server: TvServer
    private lateinit var sounds: Sounds
    private var lastBack = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        server = TvServer(applicationContext, lifecycleScope)
        server.start()
        sounds = Sounds(this)
        val spotify = SpotifyRepository(applicationContext)
        setContent { TvRoot(server, sounds, spotify) }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (server.ui.value is TvUiState.Confirming) {
            when (keyCode) {
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> { server.confirmReplace(true); return true }
                KeyEvent.KEYCODE_BACK -> { server.confirmReplace(false); return true }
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
        server.stop()
        sounds.release()
        super.onDestroy()
    }
}

private const val EXIT_WINDOW_MS = 2_500L
