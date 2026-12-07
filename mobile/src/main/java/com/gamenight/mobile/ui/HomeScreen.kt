package com.gamenight.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gamenight.design.Neon
import com.gamenight.design.SubtleGlass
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
    Page("", nav, actions = {
        IconButton(onClick = { nav.go(Route.Settings) }) { Icon(Icons.Filled.Settings, "Ajustes", tint = Neon.Muted) }
    }) { pad ->
        Column(Modifier.padding(pad).padding(horizontal = 18.dp).verticalScroll(rememberScrollState())) {
            TvPill(link) { nav.go(Route.Pair) }
            Spacer(Modifier.height(22.dp))
            Text("¿Qué jugamos hoy?", fontSize = 22.sp, fontWeight = FontWeight.Medium, color = Neon.Text)
            Text("Elige una herramienta; la TV la muestra en grande.", fontSize = 12.sp, color = Neon.Muted, modifier = Modifier.padding(top = 6.dp))
            Spacer(Modifier.height(20.dp))
            val counterBadge = if (state.counter.started) "Partida · ${state.counter.players.size}" else null
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ToolTile(ToolGlyph.COUNTER, "Contador", "Puntos de cada jugador", counterBadge, Modifier.weight(1f)) {
                    nav.go(if (state.counter.started) Route.Counter else Route.CounterSetup)
                }
                ToolTile(ToolGlyph.SLOT, "Primer jugador", "Tragaperras para ver quién empieza", null, Modifier.weight(1f)) { nav.go(Route.FirstPlayer) }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ToolTile(ToolGlyph.DICE, "Dados", "d4 a d20 con modificador", null, Modifier.weight(1f)) { nav.go(Route.Dice) }
                ToolTile(ToolGlyph.TIMER, "Reloj de turno", "Fijo o aleatorio con buzzer", null, Modifier.weight(1f)) { nav.go(Route.Timer) }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ToolTile(ToolGlyph.LIFE, "Vida (Magic)", "2 a 4 jugadores con daño de comandante",
                    state.life?.let { "En curso · ${it.players.size}" }, Modifier.weight(1f)) {
                    nav.go(if (state.life != null) Route.Life else Route.LifeSetup)
                }
                ToolTile(ToolGlyph.RULES, "Reglas", "Pregúntale a Gemini una regla", null, Modifier.weight(1f)) { nav.go(Route.Rules) }
            }
            homeUpdateBar(update)?.let { bar ->
                Spacer(Modifier.height(14.dp))
                SubtleGlass(Modifier.fillMaxWidth().clickable(enabled = bar.tappable) { if (update is UpdateUiState.Failed || update is UpdateUiState.Installing) app.updates.check() else app.updates.install() }, gold = true, corner = 14.dp) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${bar.label} ", fontSize = 12.sp, color = Neon.Text)
                        Text(bar.version, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Neon.ChampagneLight)
                        Spacer(Modifier.weight(1f))
                        Text(if (bar.tappable) "${bar.action} →" else bar.action, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Neon.ChampagneLight)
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
        LinkStatus.CONNECTING -> Neon.Champagne to "Buscando la TV…"
        LinkStatus.AWAITING_TV_CONFIRMATION -> Neon.Champagne to "Acepta en la TV"
        LinkStatus.REJECTED -> Neon.Loss to "La TV rechazó la conexión"
        LinkStatus.UNPAIRED -> Neon.Muted to "Sin TV · tocar para emparejar"
    }
    Row(
        Modifier.background(Color.White.copy(alpha = 0.04f), RoundedCornerShape(999.dp)).border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(7.dp).background(dot, CircleShape))
        Spacer(Modifier.width(7.dp))
        Text(label, fontSize = 12.sp, color = Neon.Text)
    }
}

@Composable
private fun ToolTile(glyph: ToolGlyph, title: String, detail: String, badge: String?, modifier: Modifier, onClick: () -> Unit) {
    SubtleGlass(modifier.height(140.dp).clickable(onClick = onClick)) {
        Box(Modifier.padding(14.dp)) {
            Column {
                ToolIcon(glyph, 30.dp)
                Spacer(Modifier.height(16.dp))
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Neon.Text)
                Text(detail, fontSize = 11.sp, color = Neon.Muted, lineHeight = 15.sp, modifier = Modifier.padding(top = 3.dp))
            }
            if (badge != null) Text(badge, fontSize = 10.sp, color = Neon.ChampagneLight, modifier = Modifier.align(Alignment.TopEnd)
                .border(1.dp, Neon.Champagne.copy(alpha = 0.45f), RoundedCornerShape(999.dp)).padding(horizontal = 8.dp, vertical = 3.dp))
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
