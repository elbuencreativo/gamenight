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
import com.gamenight.mobile.rules.OnceSuspend
import com.gamenight.shared.rulesai.RulesProvider
import com.gamenight.shared.rulesai.RulesAnswer
import com.gamenight.shared.rulesai.RulesBlock
import com.gamenight.shared.rulesai.Span
import com.gamenight.shared.rulesai.parseRulesText
import com.gamenight.shared.rulesai.tavilyQuery
import com.gamenight.shared.rulesai.RulesSetup
import com.gamenight.shared.rulesai.rulesSetup
import com.gamenight.shared.rulesai.googleAiUrl
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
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
    val twoPane = windowShape().twoPane
    val form = @Composable {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val setup = rulesSetup(settings.geminiKey != null, settings.groqKey != null, settings.tavilyKey != null)
            setup?.let { st ->
                SetupCard(st, open = { url -> runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } },
                    toSettings = { nav.go(Route.Settings) })
            }
            val canAskAi = setup?.canAsk != false
            NameField(game, { game = it }, "¿Qué juego?", games, emptyList(), Modifier.fillMaxWidth(), label = "Juego", maxLength = 40)
            OutlinedTextField(question, { question = capitalizeFirst(it.take(500)) }, Modifier.fillMaxWidth(), label = { Text("Tu pregunta") },
                placeholder = { Text("Ej.: ¿Se puede comerciar en el primer turno?") }, minLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
            val ready = game.isNotBlank() && question.isNotBlank()
            val ask: () -> Unit = {
                loading = true; error = null; answer = null
                scope.launch {
                    app.games.remember(listOf(game))
                    app.tools.rulesAsking(game, question)
                    val web = OnceSuspend { settings.tavilyKey?.let { app.tavily.search(it, tavilyQuery(game, question)) }.orEmpty() }
                    when (val r = askWithFallback(settings.geminiKey, settings.groqKey,
                        { app.gemini.ask(it, game, question, web::get) }, { app.groq.ask(it, game, question, web.get()) })) {
                        is RulesResult.Ok -> {
                            answer = r.answer
                            app.tools.rulesAnswered(r.answer.text, r.answer.sources.map { it.title },
                                if (r.answer.provider == RulesProvider.GROQ) "Groq" else "Gemini")
                        }
                        is RulesResult.Error -> { error = r.message; app.tools.rulesFailed(r.message) }
                    }
                    loading = false
                }
            }
            val openGoogle = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(googleAiUrl(game, question)))) }; Unit }
            // Las dos formas de preguntar en la misma línea: aquí (se ve en la TV) o en Google IA (más exacta, abre el navegador).
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (canAskAi) Column(Modifier.weight(1f)) {
                    NeonPrimaryButton(if (loading) "Consultando…" else "Preguntar aquí", ask, Modifier.fillMaxWidth(), enabled = !loading && ready)
                    Text("Se ve en la TV", fontSize = 11.sp, color = Neon.Muted, modifier = Modifier.padding(top = 6.dp, start = 4.dp))
                }
                Column(Modifier.weight(1f)) {
                    OutlinedButton(onClick = openGoogle, Modifier.fillMaxWidth().height(56.dp), enabled = ready, shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Neon.ChampagneLight),
                        border = BorderStroke(1.dp, if (ready) Neon.Champagne.copy(alpha = 0.7f) else Neon.Muted.copy(alpha = 0.3f))) {
                        Text("Google IA ↗", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    Text("Más exacto, pero te saca de la app", fontSize = 11.sp, color = Neon.Muted, modifier = Modifier.padding(top = 6.dp, start = 4.dp))
                }
            }
        }
    }
    val result = @Composable {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (loading) {
                val pulse by rememberInfiniteTransition(label = "p").animateFloat(0.3f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "a")
                Text("Revisando las reglas…", color = Neon.ChampagneLight, modifier = Modifier.alpha(pulse))
            }
            error?.let { Text(it, color = Neon.Loss) }
            answer?.let { a ->
                RulesAnswerCard(a) { uri -> runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri))) } }
                Text("Respuesta generada por IA: ante la duda, el reglamento del juego manda.", fontSize = 11.sp, color = Neon.Muted)
            }
        }
    }
    Page("Reglas", nav, maxWidth = if (twoPane) 1200.dp else 720.dp) { pad ->
        if (twoPane) Row(Modifier.padding(pad).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { form(); Spacer(Modifier.height(24.dp)) }
            Column(Modifier.weight(1.2f).verticalScroll(rememberScrollState())) {
                if (!loading && error == null && answer == null) Text("La respuesta aparece aquí.", color = Neon.Muted, modifier = Modifier.padding(top = 20.dp))
                result(); Spacer(Modifier.height(24.dp))
            }
        } else Column(Modifier.padding(pad).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            form(); result()
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Aviso de APIs sin conectar: qué falta, qué se pierde, un botón para crear cada clave y otro para pegarlas en Ajustes. */
@Composable
private fun SetupCard(st: RulesSetup, open: (String) -> Unit, toSettings: () -> Unit) {
    SubtleGlass(Modifier.fillMaxWidth(), gold = true) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("⚠  ${st.title}", fontWeight = FontWeight.SemiBold, color = if (st.canAsk) Neon.ChampagneLight else Neon.Text)
            Text(st.detail, fontSize = 13.sp, lineHeight = 19.sp, color = Neon.Muted)
            st.missing.forEach { api ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(api.label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Neon.Text)
                        Text(api.role, fontSize = 12.sp, color = Neon.Muted)
                    }
                    TextButton(onClick = { open(api.signupUrl) }) { Text("Crear clave ↗") }
                }
            }
            if (st.canAsk) OutlinedButton(onClick = toSettings, Modifier.fillMaxWidth()) { Text("Pegar claves en Ajustes") }
            else NeonPrimaryButton("Pegar claves en Ajustes", toSettings, Modifier.fillMaxWidth())
        }
    }
}

/** Tarjeta de respuesta: conclusión destacada, viñetas con aire, negritas en champaña y fuentes separadas. */
@Composable
private fun RulesAnswerCard(a: RulesAnswer, openUri: (String) -> Unit) {
    val blocks = remember(a.text) { parseRulesText(a.text) }
    SubtleGlass(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 18.dp)) {
            Text("RESPUESTA", fontSize = 11.sp, letterSpacing = 2.sp, color = Neon.Champagne)
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                blocks.forEachIndexed { i, block ->
                    val lead = i == 0 && block is RulesBlock.Paragraph
                    val text = styled(block.spans)
                    when (block) {
                        is RulesBlock.Paragraph -> Text(text, fontSize = if (lead) 17.sp else 15.sp, lineHeight = if (lead) 25.sp else 23.sp,
                            fontWeight = if (lead) FontWeight.Medium else FontWeight.Normal, color = Neon.Text)
                        is RulesBlock.Bullet -> Row {
                            Text(block.marker, fontSize = 15.sp, lineHeight = 23.sp, fontWeight = FontWeight.SemiBold, color = Neon.Champagne,
                                modifier = Modifier.width(22.dp))
                            Text(text, fontSize = 15.sp, lineHeight = 23.sp, color = Neon.Text, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            if (a.sources.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                HorizontalDivider(color = Neon.Muted.copy(alpha = 0.2f))
                Spacer(Modifier.height(14.dp))
                Text("FUENTES", fontSize = 11.sp, letterSpacing = 2.sp, color = Neon.Muted)
                Spacer(Modifier.height(4.dp))
                a.sources.forEach { s ->
                    Text("↗  ${s.title}", fontSize = 13.sp, color = Neon.ChampagneLight, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().clickable { openUri(s.uri) }.padding(vertical = 8.dp))
                }
            }
            if (a.sources.isEmpty()) {
                Spacer(Modifier.height(18.dp))
                HorizontalDivider(color = Neon.Muted.copy(alpha = 0.2f))
                Spacer(Modifier.height(12.dp))
                Text("Sin fuentes: respuesta del conocimiento del modelo (${if (a.provider == RulesProvider.GROQ) "Groq" else "Gemini"}).", fontSize = 12.sp, color = Neon.Muted)
            }
        }
    }
}

private fun styled(spans: List<Span>): AnnotatedString = buildAnnotatedString {
    spans.forEach { sp ->
        if (sp.bold) withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = Neon.ChampagneLight)) { append(sp.text) } else append(sp.text)
    }
}

/** Campo de una clave de IA en Ajustes: oculta, guardada solo en este dispositivo. */
@Composable
fun ApiKeyField(current: String?, emptyHint: String, onSave: (String?) -> Unit) {
    var text by remember(current) { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(if (current == null) emptyHint else "Clave guardada en este dispositivo (…${current.takeLast(4)}).",
            fontSize = 12.sp, color = Neon.Muted)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(text, { text = it.trim() }, Modifier.weight(1f), label = { Text(if (current == null) "Pega tu clave" else "Reemplazar clave") },
                singleLine = true, visualTransformation = PasswordVisualTransformation())
            TextButton(onClick = { onSave(text); text = "" }, enabled = text.length >= 20) { Text("Guardar") }
        }
        if (current != null) TextButton(onClick = { onSave(null) }) { Text("Borrar clave") }
    }
}
