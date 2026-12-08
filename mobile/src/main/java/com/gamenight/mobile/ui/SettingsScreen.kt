package com.gamenight.mobile.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.height
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.gamenight.mobile.GameNightApp
import com.gamenight.mobile.data.AppSettings
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(app: GameNightApp, settings: AppSettings, nav: Nav) {
    val scope = rememberCoroutineScope()
    val s = app.settingsStore
    Page("Ajustes", nav) { pad ->
        PageColumn(pad, scroll = true) {
            Text("TV", style = MaterialTheme.typography.titleMedium)
            Text(settings.tvName?.let { "Emparejada con $it" } ?: "Sin TV emparejada", color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = { nav.go(Route.Pair) }) { Text(if (settings.tvName == null) "Emparejar TV" else "Cambiar de TV") }
            SettingSwitch("Tarjeta de Spotify en la TV", "Muestra lo que suena en tu casa.", settings.showSpotify) { scope.launch { s.setShowSpotify(it) } }
            SettingSwitch("Sonidos en la TV", "Tragaperras, dados y podio: clips cortos que bajan la música un instante.", settings.soundsOn) { scope.launch { s.setSounds(it) } }
            SettingSwitch("Sonidos del reloj", "Tic-tac que se acelera y buzzer al llegar a cero.", settings.timerSounds) { scope.launch { s.setTimerSounds(it) } }
            Text("Celular", style = MaterialTheme.typography.titleMedium)
            SettingSwitch("Vibración", "Confirma los puntos y la ruleta.", settings.haptics) { scope.launch { s.setHaptics(it) } }
            Text("Buscador de reglas", style = MaterialTheme.typography.titleMedium)
            Text("Gemini (busca en Google y muestra fuentes)", fontSize = 13.sp)
            ApiKeyField(settings.geminiKey, "Sin clave. Créala gratis en aistudio.google.com (Get API key).") { k -> scope.launch { s.setGeminiKey(k) } }
            Text("Groq (respaldo cuando Gemini se queda sin cuota)", fontSize = 13.sp)
            ApiKeyField(settings.groqKey, "Sin clave. Créala gratis en console.groq.com (API Keys).") { k -> scope.launch { s.setGroqKey(k) } }
            Text("Tavily (búsqueda web para Groq; 1.000 gratis al mes)", fontSize = 13.sp)
            ApiKeyField(settings.tavilyKey, "Sin clave. Créala gratis en tavily.com (sin tarjeta).") { k -> scope.launch { s.setTavilyKey(k) } }
            val saved by app.names.names.collectAsStateWithLifecycle()
            Text("Nombres guardados", style = MaterialTheme.typography.titleMedium)
            Text(if (saved.isEmpty()) "Todavía no hay nombres guardados." else saved.joinToString(" · "), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (saved.isNotEmpty()) TextButton(onClick = { scope.launch { app.names.clear() } }) { Text("Borrar nombres guardados") }
            UpdateSection(app.updates)
            androidx.compose.foundation.layout.Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
fun SettingSwitch(title: String, detail: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(value, onChange)
    }
}
