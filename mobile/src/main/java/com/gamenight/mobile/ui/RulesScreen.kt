package com.gamenight.mobile.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gamenight.design.Neon
import com.gamenight.design.NeonPrimaryButton
import com.gamenight.design.SubtleGlass
import com.gamenight.mobile.GameNightApp
import com.gamenight.mobile.data.AppSettings
import com.gamenight.mobile.rules.RulesResult
import com.gamenight.mobile.rules.askWithFallback
import com.gamenight.shared.rulesai.RulesProvider
import com.gamenight.shared.rulesai.RulesAnswer
import com.gamenight.shared.tools.capitalizeFirst
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import kotlinx.coroutines.launch

/** Buscador de reglas: primero Gemini (con búsqueda de Google y fuentes); si se queda sin cuota, Groq (sin fuentes). */
@Composable
fun RulesScreen(app: GameNightApp, settings: AppSettings, nav: Nav) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val games by app.games.names.collectAsStateWithLifecycle()
    var game by remember { mutableStateOf(games.firstOrNull().orEmpty()) }
    var question by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var answer by remember { mutableStateOf<RulesAnswer?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    Page("Reglas", nav) { pad ->
        Column(Modifier.padding(pad).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (settings.geminiKey == null && settings.groqKey == null) {
                SubtleGlass(Modifier.fillMaxWidth(), gold = true) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Falta una clave de IA", fontWeight = FontWeight.SemiBold, color = Neon.Text)
                        Text("Crea una clave gratis de Gemini (aistudio.google.com) o de Groq (console.groq.com) y pégala en Ajustes. Queda guardada solo en este celular.",
                            fontSize = 13.sp, color = Neon.Muted)
                        OutlinedButton(onClick = { nav.go(Route.Settings) }) { Text("Ir a Ajustes") }
                    }
                }
                return@Column
            }
            NameField(game, { game = it }, "¿Qué juego?", games, emptyList(), Modifier.fillMaxWidth(), label = "Juego", maxLength = 40)
            OutlinedTextField(question, { question = capitalizeFirst(it.take(500)) }, Modifier.fillMaxWidth(), label = { Text("Tu pregunta") },
                placeholder = { Text("Ej.: ¿Se puede comerciar en el primer turno?") }, minLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
            NeonPrimaryButton(if (loading) "Consultando…" else "Preguntar", {
                loading = true; error = null; answer = null
                scope.launch {
                    app.games.remember(listOf(game))
                    when (val r = askWithFallback(settings.geminiKey, settings.groqKey, { app.gemini.ask(it, game, question) }, { app.groq.ask(it, game, question) })) {
                        is RulesResult.Ok -> answer = r.answer
                        is RulesResult.Error -> error = r.message
                    }
                    loading = false
                }
            }, Modifier.fillMaxWidth(), enabled = !loading && game.isNotBlank() && question.isNotBlank())
            if (loading) {
                val pulse by rememberInfiniteTransition(label = "p").animateFloat(0.3f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "a")
                Text("Revisando las reglas…", color = Neon.ChampagneLight, modifier = Modifier.alpha(pulse))
            }
            error?.let { Text(it, color = Neon.Loss) }
            answer?.let { a ->
                SubtleGlass(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("RESPUESTA", fontSize = 11.sp, letterSpacing = 2.sp, color = Neon.Champagne)
                        Spacer(Modifier.height(8.dp))
                        Text(a.text, fontSize = 15.sp, lineHeight = 22.sp, color = Neon.Text)
                        if (a.provider == RulesProvider.GROQ) {
                            Spacer(Modifier.height(12.dp))
                            Text("Sin fuentes: respuesta del conocimiento del modelo (Groq).", fontSize = 12.sp, color = Neon.Muted)
                        }
                        if (a.sources.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Text("FUENTES", fontSize = 11.sp, letterSpacing = 2.sp, color = Neon.Muted)
                            a.sources.forEach { s ->
                                Text("↗ ${s.title}", fontSize = 13.sp, color = Neon.ChampagneLight, modifier = Modifier.padding(top = 6.dp).clickable {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(s.uri))) }
                                })
                            }
                        }
                    }
                }
                Text("Respuesta generada por IA: ante la duda, el reglamento del juego manda.", fontSize = 11.sp, color = Neon.Muted)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Campo de una clave de IA en Ajustes: oculta, guardada solo en este celular. */
@Composable
fun ApiKeyField(current: String?, emptyHint: String, onSave: (String?) -> Unit) {
    var text by remember(current) { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(if (current == null) emptyHint else "Clave guardada en este celular (…${current.takeLast(4)}).",
            fontSize = 12.sp, color = Neon.Muted)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(text, { text = it.trim() }, Modifier.weight(1f), label = { Text(if (current == null) "Pega tu clave" else "Reemplazar clave") },
                singleLine = true, visualTransformation = PasswordVisualTransformation())
            TextButton(onClick = { onSave(text); text = "" }, enabled = text.length >= 20) { Text("Guardar") }
        }
        if (current != null) TextButton(onClick = { onSave(null) }) { Text("Borrar clave") }
    }
}
