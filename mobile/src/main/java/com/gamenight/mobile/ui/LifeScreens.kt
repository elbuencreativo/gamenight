package com.gamenight.mobile.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenight.design.Neon
import com.gamenight.design.NeonPrimaryButton
import com.gamenight.mobile.GameNightApp
import com.gamenight.mobile.data.AppSettings
import com.gamenight.mobile.domain.ToolsState
import com.gamenight.mobile.domain.defaultName
import com.gamenight.shared.tools.LifeGame
import com.gamenight.shared.tools.StartingLifeOptions
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle

// ---------------- Configuración ----------------

@Composable
fun LifeSetupScreen(app: GameNightApp, nav: Nav) {
    val names = remember { mutableStateListOf("", "", "", "") }
    var count by remember { mutableIntStateOf(4) }
    var start by remember { mutableIntStateOf(40) }
    val saved by app.names.names.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    Page("Vida (Magic)", nav, maxWidth = 640.dp, bottomBar = {
        NeonPrimaryButton("Empezar", {
            scope.launch { app.names.remember(names.take(count)) }
            app.tools.startLife(names.take(count), start)
            nav.reset(Route.Life)
        }, Modifier.fillMaxWidth().padding(16.dp), height = 60.dp)
    }) { pad ->
        LazyColumn(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Jugadores", style = MaterialTheme.typography.titleMedium)
                    Stepper(count, { count = it }, min = 2, max = 4)
                }
            }
            item {
                Text("Vida inicial", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StartingLifeOptions.forEach { l ->
                        FilterChip(start == l, { start = l }, label = { Text(when (l) { 20 -> "20 · Duelo"; 30 -> "30 · Brawl"; else -> "40 · Commander" }) })
                    }
                }
                Text("Pierde quien llega a 0 o recibe 21 de daño de un mismo comandante.", fontSize = 12.sp, color = Neon.Muted, modifier = Modifier.padding(top = 6.dp))
            }
            items(count) { i ->
                NameField(names[i], { names[i] = it }, defaultName(i), saved, names.take(count).filterIndexed { k, _ -> k != i }, Modifier.fillMaxWidth(), maxLength = 16)
            }
        }
    }
}

// ---------------- Tablero ----------------

/** Gira el contenido 0/90/180/270° intercambiando ancho y alto, para que cada panel mire a su jugador. */
private fun Modifier.rotateLayout(degrees: Int): Modifier = layout { measurable, c ->
    val sideways = degrees % 180 != 0
    val p = measurable.measure(if (sideways) Constraints(c.minHeight, c.maxHeight, c.minWidth, c.maxWidth) else c)
    val w = if (sideways) p.height else p.width
    val h = if (sideways) p.width else p.height
    layout(w, h) { p.placeWithLayer((w - p.width) / 2, (h - p.height) / 2) { rotationZ = degrees.toFloat() } }
}

private data class Seat(val index: Int, val rotation: Int)

@Composable
fun LifeScreen(app: GameNightApp, state: ToolsState, settings: AppSettings, nav: Nav) {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val game = state.life
    if (game == null) { LaunchedEffect(Unit) { nav.reset(Route.LifeSetup) }; return }
    val cmdMode = remember { mutableStateMapOf<Int, Int>() }
    var menu by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    BackHandler { menu = true }
    fun change(i: Int, d: Int) {
        if (settings.haptics) view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
        scope.launch { app.tools.changeLife(i, d, cmdMode[i]) }
    }
    val win = windowShape()
    val hex = if (win.tablet) 80.dp else 56.dp
    Box(Modifier.fillMaxSize().background(Color.Black).systemBarsPadding().padding(8.dp)) {
        val n = game.players.size
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Pantalla apaisada sobre la mesa: los jugadores están en los lados largos, así que nadie lee de costado.
            val rows: List<List<Seat>> = if (win.landscape && n > 2) listOf((0 until n / 2).map { Seat(it, 180) }, (n / 2 until n).map { Seat(it, 0) })
            else when (n) {
                2 -> listOf(listOf(Seat(0, 180)), listOf(Seat(1, 0)))
                3 -> listOf(listOf(Seat(0, 180)), listOf(Seat(1, 90), Seat(2, 270)))
                else -> listOf(listOf(Seat(0, 90), Seat(1, 270)), listOf(Seat(2, 90), Seat(3, 270)))
            }
            rows.forEachIndexed { r, row ->
                Row(Modifier.fillMaxWidth().weight(if (n == 3 && r == 1 && !win.landscape) 1.25f else 1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { seat ->
                        Box(Modifier.weight(1f).fillMaxHeight()) {
                            LifePanel(game, seat.index, cmdMode[seat.index], Modifier.fillMaxSize().rotateLayout(seat.rotation),
                                onChange = { d -> change(seat.index, d) },
                                onCommander = { k -> cmdMode[seat.index] = k },
                                onDone = { cmdMode.remove(seat.index) })
                        }
                    }
                }
            }
        }
        // Hexágono del centro: menú
        Box(Modifier.align(Alignment.Center).size(hex).background(Neon.Bg0, HexShape).border(1.5.dp, Neon.Champagne, HexShape)
            .clickable { menu = true }, contentAlignment = Alignment.Center) {
            Text("≡", fontSize = if (win.tablet) 38.sp else 26.sp, color = Neon.Champagne)
        }
    }
    if (menu) AlertDialog(
        onDismissRequest = { menu = false },
        title = { Text("Vida (Magic)") },
        text = {
            Column {
                TextButton(onClick = { menu = false; confirmReset = true }) { Text("Reiniciar vida") }
                TextButton(onClick = { menu = false; app.tools.clearLife(); nav.reset(Route.LifeSetup) }) { Text("Cambiar jugadores o nombres") }
                TextButton(onClick = { menu = false; nav.reset() }) { Text("Salir al inicio") }
            }
        },
        confirmButton = { TextButton(onClick = { menu = false }) { Text("Cerrar") } },
    )
    if (confirmReset) ConfirmDialog("¿Reiniciar vida?", "Todos vuelven a ${game.startingLife} y el daño de comandante a 0.", "Reiniciar",
        { confirmReset = false }) { confirmReset = false; cmdMode.clear(); app.tools.resetLife() }
}

private val HexShape = GenericShape { size, _ ->
    moveTo(size.width * 0.5f, 0f); lineTo(size.width * 0.93f, size.height * 0.25f); lineTo(size.width * 0.93f, size.height * 0.75f)
    lineTo(size.width * 0.5f, size.height); lineTo(size.width * 0.07f, size.height * 0.75f); lineTo(size.width * 0.07f, size.height * 0.25f); close()
}

/**
 * Panel de un jugador visto desde su asiento (prototipo aprobado): − a la izquierda y + a la derecha del número
 * (mantener = ±10), nombre arriba y "Daño de comandante" con un chip por rival abajo. En modo comandante el
 * número es el daño de ese rival, que también resta vida.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LifePanel(game: LifeGame, index: Int, from: Int?, modifier: Modifier, onChange: (Int) -> Unit, onCommander: (Int) -> Unit, onDone: () -> Unit) {
    val p = game.players[index]
    val c = Color(p.color)
    val shape = RoundedCornerShape(22.dp)
    val why = game.eliminationReason(index)
    // Cambio reciente (+3) que se borra a los 1,6 s
    var recent by remember { mutableIntStateOf(0) }
    var lastLife by remember { mutableIntStateOf(p.life) }
    LaunchedEffect(p.life) { if (p.life != lastLife) { recent += p.life - lastLife; lastLife = p.life; delay(1_600); recent = 0 } }
    BoxWithConstraints(
        modifier.background(Brush.radialGradient(listOf(lerp(Neon.Bg1, c, 0.34f), Color(0xFF0B0820))), shape)
            .border(if (from != null) 2.dp else 1.5.dp, if (from != null) Neon.Champagne else c.copy(alpha = 0.7f), shape),
    ) {
        val density = LocalDensity.current
        val k = if (windowShape().tablet) 1.6f else 1f // textos y chips más grandes en tableta
        val lifeSize = with(density) { minOf(maxHeight.toPx() * 0.40f, maxWidth.toPx() * 0.26f).toSp() }
        val small = with(density) { minOf(maxHeight.toPx() * 0.055f, 9.dp.toPx() * 1.4f * k).toSp() }
        // Zonas de toque: mitad izquierda resta, mitad derecha suma
        Row(Modifier.fillMaxSize()) {
            listOf(-1, 1).forEach { sign ->
                Box(Modifier.weight(1f).fillMaxHeight().combinedClickable(onClick = { onChange(sign) }, onLongClick = { onChange(10 * sign) }),
                    contentAlignment = if (sign < 0) Alignment.CenterStart else Alignment.CenterEnd) {
                    Text(if (sign < 0) "−" else "+", fontSize = (28 * k).sp, fontWeight = FontWeight.Light, color = Color.White.copy(alpha = 0.38f),
                        modifier = Modifier.padding(horizontal = 18.dp))
                }
            }
        }
        Column(Modifier.fillMaxSize().padding(vertical = maxHeight * 0.07f, horizontal = maxWidth * 0.18f),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
            if (from != null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("DAÑO DE COMANDANTE DE ${game.players[from].name.uppercase()}", fontSize = small, letterSpacing = 1.5.sp, color = Neon.ChampagneLight, maxLines = 1)
                    Text("también resta vida · vida ${p.life}", fontSize = small, color = Color.White.copy(alpha = 0.6f), maxLines = 1)
                }
            } else Text(p.name, fontSize = (small.value * 1.5f).sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.85f), maxLines = 1)
            Box(contentAlignment = Alignment.Center) {
                Text(if (from != null) "${p.commander[from]}" else "${p.life}", fontSize = lifeSize, fontWeight = FontWeight.ExtraBold,
                    color = if (from != null) Neon.ChampagneLight else Color.White, lineHeight = lifeSize)
                if (recent != 0) Text(if (recent > 0) "+$recent" else "$recent", fontSize = (small.value * 1.8f).sp, fontWeight = FontWeight.ExtraBold,
                    color = if (recent > 0) Neon.Gain else Neon.Loss, modifier = Modifier.align(Alignment.TopEnd).padding(start = 4.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("DAÑO DE COMANDANTE", fontSize = (small.value * 0.85f).sp, letterSpacing = 1.4.sp, color = Color.White.copy(alpha = 0.5f), maxLines = 1)
                Spacer(Modifier.height(3.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp * k * k)) {
                    game.players.forEachIndexed { rival, o ->
                        if (rival == index) return@forEachIndexed
                        val dmg = p.commander[rival]
                        Row(Modifier.background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                            .border(1.dp, if (dmg >= 15) Neon.Loss else Color(o.color).copy(alpha = 0.75f), RoundedCornerShape(999.dp))
                            .clickable { onCommander(rival) }.padding(horizontal = 8.dp * k, vertical = 3.dp * k * k),
                            verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(6.dp * k).background(Color(o.color), CircleShape))
                            Text(" $dmg", fontSize = (small.value * 1.25f).sp, fontWeight = FontWeight.Bold, color = if (dmg >= 15) Color(0xFFFFD0D6) else Color.White)
                        }
                    }
                }
            }
        }
        if (from != null) Text("Listo", fontSize = (12 * k).sp, color = Neon.ChampagneLight, modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
            .border(1.dp, Neon.Champagne, RoundedCornerShape(999.dp)).clickable(onClick = onDone).padding(horizontal = 10.dp, vertical = 4.dp))
        if (why != null) Box(Modifier.fillMaxSize().background(Color(0xB8040410), shape), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("ELIMINADO", fontSize = (18 * k).sp, letterSpacing = 3.sp, fontWeight = FontWeight.Bold, color = Neon.Loss)
                Text(why, fontSize = (11 * k).sp, color = Neon.Muted)
            }
        }
    }
}
