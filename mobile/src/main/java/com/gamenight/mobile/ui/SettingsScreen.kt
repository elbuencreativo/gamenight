package com.gamenight.mobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.height
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import com.gamenight.mobile.GameNightApp
import com.gamenight.mobile.data.AppSettings
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(app: GameNightApp, settings: AppSettings, nav: Nav) {
    val scope = rememberCoroutineScope()
    val s = app.settingsStore
    val twoPane = windowShape().twoPane
    val general = @Composable {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("TV", style = MaterialTheme.typography.titleMedium)
            Text(settings.tvName?.let { "Emparejada con $it" } ?: "Sin TV emparejada", color = MaterialTheme.colorScheme.onSurfaceVariant)
            QuietButton(onClick = { nav.go(Route.Pair) }) { Text(if (settings.tvName == null) "Emparejar TV" else "Cambiar de TV") }
            SettingSwitch("Tarjeta de Spotify en la TV", "Muestra lo que suena en el Spotify de la TV, sea la cuenta que sea. No usa tu cuenta ni internet.",
                settings.showSpotify) { scope.launch { s.setShowSpotify(it) } }
            NowPlayingAccessLine(app.tvLink.tvStatus.collectAsStateWithLifecycle().value?.nowPlayingAccess) { app.tvLink.openNowPlayingAccess() }
            SettingSwitch("Sonidos en la TV", "Tragaperras, dados y podio: clips cortos que bajan la música un instante.", settings.soundsOn) { scope.launch { s.setSounds(it) } }
            SettingSwitch("Sonidos del reloj", "Tic-tac que se acelera y buzzer al llegar a cero.", settings.timerSounds) { scope.launch { s.setTimerSounds(it) } }
            Text("Este dispositivo", Modifier.padding(top = 16.dp), style = MaterialTheme.typography.titleMedium)
            SettingSwitch("Vibración", "Confirma los puntos y la ruleta.", settings.haptics) { scope.launch { s.setHaptics(it) } }
        }
    }
    val rules = @Composable {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Buscador de reglas", Modifier.padding(top = 16.dp), style = MaterialTheme.typography.titleMedium)
            Text("Gemini (busca en Google y muestra fuentes)", fontSize = 14.sp)
            ApiKeyField(settings.geminiKey, "Sin clave. Créala gratis en aistudio.google.com (Get API key).") { k -> scope.launch { s.setGeminiKey(k) } }
            Text("Groq (respaldo cuando Gemini se queda sin cuota)", fontSize = 14.sp)
            ApiKeyField(settings.groqKey, "Sin clave. Créala gratis en console.groq.com (API Keys).") { k -> scope.launch { s.setGroqKey(k) } }
            Text("Tavily (búsqueda web para Groq; 1.000 gratis al mes)", fontSize = 14.sp)
            ApiKeyField(settings.tavilyKey, "Sin clave. Créala gratis en tavily.com (sin tarjeta).") { k -> scope.launch { s.setTavilyKey(k) } }
            val saved by app.names.names.collectAsStateWithLifecycle()
            Text("Nombres guardados", Modifier.padding(top = 16.dp), style = MaterialTheme.typography.titleMedium)
            Text(if (saved.isEmpty()) "Todavía no hay nombres guardados." else saved.joinToString(" · "), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (saved.isNotEmpty()) TextButton(onClick = { scope.launch { app.names.clear() } }) { Text("Borrar nombres guardados") }
        }
    }
    Page("Ajustes", nav, maxWidth = if (twoPane) 1200.dp else 640.dp) { pad ->
        PageColumn(pad, scroll = true) {
            if (twoPane) Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) { general(); UpdateSection(app.updates) }
                Column(Modifier.weight(1f)) { rules() }
            } else { general(); rules(); UpdateSection(app.updates) }
            androidx.compose.foundation.layout.Spacer(Modifier.height(32.dp))
        }
    }
}

/** Estado del acceso de la TV para leer qué suena; si falta, tocarla abre esa pantalla en la TV. null = TV sin conectar. */
@Composable
private fun NowPlayingAccessLine(granted: Boolean?, openOnTv: () -> Unit) {
    val (state, detail) = when (granted) {
        true -> "concedido" to "La TV puede ver qué suena en su Spotify."
        false -> "falta" to "Toca para abrir el permiso en la TV (Acceso a notificaciones → GameNight). Si la TV no lo muestra, se concede por ADB."
        null -> "sin datos" to "Conecta la TV para ver el estado."
    }
    Column(Modifier.fillMaxWidth().then(if (granted == false) Modifier.clickable(onClick = openOnTv) else Modifier)) {
        Text("Acceso para ver qué suena: $state", color = if (granted == false) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun SettingSwitch(title: String, detail: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(value, onChange)
    }
}
