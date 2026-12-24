package com.gamenight.mobile.ui

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gamenight.design.Neon
import com.gamenight.design.BrandRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.sp
import com.gamenight.design.NeonBackground
import com.gamenight.mobile.GameNightApp
import com.gamenight.mobile.data.AppSettings
import com.gamenight.mobile.domain.Tool
import com.gamenight.mobile.link.LinkStatus

enum class Route(val tool: Tool?) {
    Home(null), CounterSetup(Tool.COUNTER), Counter(Tool.COUNTER), FirstPlayer(Tool.FIRST_PLAYER),
    Dice(Tool.DICE), Timer(Tool.TIMER), LifeSetup(Tool.LIFE), Life(Tool.LIFE), Rules(Tool.RULES), Settings(null), Pair(null)
}

/** Pila de navegación mínima. */
class Nav(private val stack: SnapshotStateList<Route>) {
    val current: Route get() = stack.last()
    val canGoBack: Boolean get() = stack.size > 1
    fun go(r: Route) { stack += r }
    fun back() { if (canGoBack) stack.removeAt(stack.lastIndex) }
    /** Reemplaza la pila por Inicio + [r]. */
    fun reset(vararg r: Route) { stack.clear(); stack += Route.Home; stack += r }
}

@Composable
fun GameNightRoot(app: GameNightApp) {
    val nav = remember { Nav(mutableStateListOf(Route.Home)) }
    val state by app.tools.state.collectAsStateWithLifecycle()
    val settings by app.settingsStore.settings.collectAsStateWithLifecycle(AppSettings())
    val link by app.tvLink.status.collectAsStateWithLifecycle()
    val tvConnected = link == LinkStatus.CONNECTED
    BackHandler(nav.canGoBack) { nav.back() }
    // La TV muestra la herramienta de la pantalla actual (Inicio, Ajustes y Emparejar no muestran ninguna).
    LaunchedEffect(nav.current) { app.tools.open(nav.current.tool) }
    when (nav.current) {
        Route.Home -> HomeScreen(app, state, nav)
        Route.CounterSetup -> CounterSetupScreen(app, nav)
        Route.Counter -> CounterScreen(app, state, settings, tvConnected, nav)
        Route.FirstPlayer -> FirstPlayerScreen(app, state, settings, tvConnected, nav)
        Route.Dice -> DiceScreen(app, state, settings, tvConnected, nav)
        Route.Timer -> TimerScreen(app, state, settings, tvConnected, nav)
        Route.LifeSetup -> LifeSetupScreen(app, nav)
        Route.Life -> LifeScreen(app, state, settings, nav)
        Route.Rules -> RulesScreen(app, settings, nav)
        Route.Settings -> SettingsScreen(app, settings, nav)
        Route.Pair -> PairScreen(app, nav)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun Page(
    title: String,
    nav: Nav,
    actions: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    fab: @Composable () -> Unit = {},
    /** Ancho máximo del contenido y de la barra inferior, centrados: en tableta nada se estira de lado a lado. */
    maxWidth: Dp = Dp.Unspecified,
    content: @Composable (PaddingValues) -> Unit,
) {
    NeonBackground(Modifier.fillMaxSize()) {
        // La app dibuja de borde a borde, así que Android no la encoge con el teclado: hay que dejarle el espacio, o tapa
        // el campo que se está escribiendo. La barra inferior se oculta mientras tanto para que quepan más campos.
        val typing = WindowInsets.isImeVisible
        Scaffold(
            modifier = Modifier.imePadding(),
            topBar = {
                TopAppBar(
                    // Marca GameNight pequeña en todas las pantallas y el título debajo.
                    title = {
                        Column {
                            BrandRow(if (title.isEmpty()) 16.sp else 12.sp, color = if (title.isEmpty()) Neon.Text else Neon.Muted)
                            if (title.isNotEmpty()) Text(title, style = MaterialTheme.typography.titleLarge, color = Neon.Text)
                        }
                    },
                    expandedHeight = if (title.isEmpty()) 64.dp else 80.dp,
                    navigationIcon = {
                        if (nav.canGoBack) IconButton(onClick = nav::back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Atrás") }
                    },
                    actions = { actions() },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent, titleContentColor = Neon.Text,
                        navigationIconContentColor = Neon.Text, actionIconContentColor = Neon.Text,
                    ),
                )
            },
            bottomBar = {
                if (!typing) Box(Modifier.fillMaxWidth().navigationBarsPadding(), contentAlignment = Alignment.Center) {
                    Box(Modifier.widthIn(max = maxWidth)) { bottomBar() }
                }
            },
            floatingActionButton = fab,
            containerColor = Color.Transparent,
            // Sin esto el contenido no tiene color de texto y Android lo pinta negro.
            contentColor = Neon.Text,
        ) { pad ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Box(Modifier.widthIn(max = maxWidth).fillMaxSize(), contentAlignment = Alignment.TopCenter) { content(pad) }
            }
        }
    }
}

/** Columna con margen estándar para el contenido de una [Page]. */
@Composable
fun PageColumn(padding: PaddingValues, scroll: Boolean = false, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(padding).let { if (scroll) it.verticalScroll(rememberScrollState()) else it }.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) { content() }
}
