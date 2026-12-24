package com.gamenight.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gamenight.design.Neon
import com.gamenight.design.GlassCard
import com.gamenight.design.ToolGlyph
import com.gamenight.design.ToolIcon
import com.gamenight.mobile.GameNightApp
import com.gamenight.mobile.domain.ToolsState
import com.gamenight.mobile.link.LinkStatus
import com.gamenight.updater.UpdateUiState

/** Home del celular (prototipo aprobado): marca pequeña, estado de la TV, cuadrícula 2×2 de herramientas. */
@Composable
fun HomeScreen(app: GameNightApp, state: ToolsState, nav: Nav) {
    val link by app.tvLink.status.collectAsStateWithLifecycle()
    val update by app.updates.state.collectAsStateWithLifecycle()
    Page("", nav, maxWidth = 1120.dp, actions = {
        IconButton(onClick = { nav.go(Route.Settings) }) { Icon(Icons.Filled.Settings, "Ajustes", tint = Neon.Muted) }
    }) { pad ->
        val win = windowShape()
        val big = win.tablet
        // En tableta las fichas se reparten el alto disponible.
        val perRow = if (win.twoPane) 3 else 2
        val tileHeight = if (big) ((win.height - 290) / (6 / perRow)).coerceIn(150, 240).dp else 140.dp
        val tiles = listOf(
            HomeTile(ToolGlyph.COUNTER, "Contador", "Puntos de cada jugador", if (state.counter.started) "Partida · ${state.counter.players.size}" else null) {
                nav.go(if (state.counter.started) Route.Counter else Route.CounterSetup)
            },
            HomeTile(ToolGlyph.SLOT, "Primer jugador", "Tragaperras para ver quién empieza") { nav.go(Route.FirstPlayer) },
            HomeTile(ToolGlyph.DICE, "Dados", "d4 a d20 con modificador") { nav.go(Route.Dice) },
            HomeTile(ToolGlyph.TIMER, "Reloj de turno", "Fijo o aleatorio con buzzer") { nav.go(Route.Timer) },
            HomeTile(ToolGlyph.LIFE, "Vida (Magic)", "2 a 4 jugadores con daño de comandante", state.life?.let { "En curso · ${it.players.size}" }) {
                nav.go(if (state.life != null) Route.Life else Route.LifeSetup)
            },
            HomeTile(ToolGlyph.RULES, "Reglas", "Pregúntale a Gemini una regla") { nav.go(Route.Rules) },
        )
        Column(Modifier.padding(pad).padding(horizontal = if (big) 32.dp else 16.dp).verticalScroll(rememberScrollState())) {
            TvPill(link) { nav.go(Route.Pair) }
            Spacer(Modifier.height(24.dp))
            Text("¿Qué jugamos hoy?", fontSize = if (big) 32.sp else 22.sp, fontWeight = FontWeight.Medium, color = Neon.Text)
            Text("Elige una herramienta; la TV la muestra en grande", fontSize = if (big) 16.sp else 12.sp, color = Neon.Muted, modifier = Modifier.padding(top = 8.dp))
            Spacer(Modifier.height(if (big) 28.dp else 20.dp))
            val gap = if (big) 16.dp else 12.dp
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                tiles.chunked(perRow).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) { row.forEach { ToolTile(it, big, tileHeight < 180.dp, Modifier.weight(1f).height(tileHeight)) } }
                }
            }
            homeUpdateBar(update)?.let { bar ->
                Spacer(Modifier.height(16.dp))
                GlassCard(Modifier.fillMaxWidth().clickable(enabled = bar.tappable) { if (update is UpdateUiState.Failed || update is UpdateUiState.Installing) app.updates.check() else app.updates.install() }, accent = true, corner = 12.dp) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${bar.label} ", fontSize = 12.sp, color = Neon.Text)
                        Text(bar.version, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Neon.Text)
                        Spacer(Modifier.weight(1f))
                        Text(bar.action, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Neon.Magenta)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun TvPill(link: LinkStatus, onClick: () -> Unit) {
    val (dot, label) = when (link) {
        LinkStatus.CONNECTED -> Neon.Gain to "TV conectada"
        LinkStatus.CONNECTING -> Neon.Text to "Buscando la TV…"
        LinkStatus.AWAITING_TV_CONFIRMATION -> Neon.Text to "Acepta en la TV"
        LinkStatus.REJECTED -> Neon.Loss to "La TV rechazó la conexión"
        LinkStatus.UNPAIRED -> Neon.Muted to "Sin TV · tocar para emparejar"
    }
    Row(
        Modifier.background(Neon.Bg1, RoundedCornerShape(999.dp)).border(1.dp, Neon.GlassLine, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).background(dot, CircleShape))
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 12.sp, color = Neon.Text)
    }
}

private class HomeTile(val glyph: ToolGlyph, val title: String, val detail: String, val badge: String? = null, val onClick: () -> Unit)

@Composable
private fun ToolTile(t: HomeTile, big: Boolean, short: Boolean, modifier: Modifier) {
    GlassCard(modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = t.onClick)) {
        Box(Modifier.fillMaxSize().padding(when { !big -> 16.dp; short -> 16.dp; else -> 20.dp })) {
            Column(Modifier.fillMaxHeight()) {
                ToolIcon(t.glyph, when { !big -> 30.dp; short -> 36.dp; else -> 48.dp })
                Spacer(if (big) Modifier.weight(1f) else Modifier.height(16.dp))
                Text(t.title, fontSize = if (big) 20.sp else 14.sp, fontWeight = FontWeight.Medium, color = Neon.Text)
                Text(t.detail, fontSize = if (big) 16.sp else 12.sp, color = Neon.Muted, lineHeight = if (big) 20.sp else 16.sp, modifier = Modifier.padding(top = 4.dp))
            }
            if (t.badge != null) Text(t.badge, fontSize = if (big) 14.sp else 12.sp, color = Neon.Magenta, modifier = Modifier.align(Alignment.TopEnd))
        }
    }
}

fun linkLabel(s: LinkStatus): String = when (s) {
    LinkStatus.CONNECTED -> "TV conectada"
    LinkStatus.CONNECTING -> "Buscando la TV…"
    LinkStatus.AWAITING_TV_CONFIRMATION -> "Acepta en la TV"
    LinkStatus.REJECTED -> "La TV rechazó la conexión"
    LinkStatus.UNPAIRED -> "Sin TV emparejada"
}

/** Barra de actualización del inicio: tocarla instala directo (descarga, verifica y abre el instalador). */
internal data class HomeUpdateBar(val label: String, val version: String, val action: String, val tappable: Boolean)

internal fun homeUpdateBar(s: UpdateUiState): HomeUpdateBar? = when (s) {
    is UpdateUiState.Available -> HomeUpdateBar("Nueva versión", s.info.versionName, "Instalar", true)
    is UpdateUiState.NeedsPermission -> HomeUpdateBar("Permite instalar desde GameNight", s.info.versionName, "Reintentar", true)
    is UpdateUiState.Downloading -> HomeUpdateBar("Descargando", s.info.versionName, "…", false)
    is UpdateUiState.Installing -> HomeUpdateBar("Instalador abierto", s.info.versionName, "Reintentar", true)
    is UpdateUiState.Failed -> HomeUpdateBar("No se pudo actualizar", "", "Reintentar", true)
    else -> null
}
