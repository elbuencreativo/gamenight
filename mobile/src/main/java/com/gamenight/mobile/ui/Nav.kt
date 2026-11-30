package com.gamenight.mobile.ui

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.gamenight.design.NeonBackground
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gamenight.mobile.GameNightApp
import com.gamenight.mobile.data.AppSettings
import com.gamenight.mobile.domain.AppState
import com.gamenight.mobile.domain.NightController
import com.gamenight.shared.model.MatchStatus

enum class Route { Home, Players, Templates, NewNight, QuickMatch, Night, NewMatch, Roulette, Scoreboard, MatchEnd, History, Settings, Pair }

/** Pila de navegación mínima (sin navigation-compose). */
class Nav(private val stack: SnapshotStateList<Route>) {
    val current: Route get() = stack.last()
    val canGoBack: Boolean get() = stack.size > 1
    fun go(r: Route) { stack += r }
    fun back() { if (canGoBack) stack.removeAt(stack.lastIndex) }
    /** Reemplaza la pila por Inicio + [r] (para no volver con "atrás" a pantallas ya cerradas). */
    fun reset(vararg r: Route) { stack.clear(); stack += Route.Home; stack += r }
}

/** A dónde ir al tocar "Continuar noche". */
fun routeForState(s: AppState): Route = when (s.current?.status) {
    MatchStatus.PLAYING -> Route.Scoreboard
    MatchStatus.SETUP -> Route.Roulette
    else -> Route.Night
}

@Composable
fun GameNightRoot(app: GameNightApp) {
    val nav = remember { Nav(mutableStateListOf(Route.Home)) }
    val state by app.controller.state.collectAsStateWithLifecycle()
    val settings by app.settingsStore.settings.collectAsStateWithLifecycle(AppSettings())
    BackHandler(nav.canGoBack) { nav.back() }
    val c: NightController = app.controller
    when (nav.current) {
        Route.Home -> HomeScreen(app, state, nav)
        Route.Players -> PlayersScreen(app, nav)
        Route.Templates -> TemplatesScreen(app, nav)
        Route.NewNight -> NewNightScreen(app, nav, quick = false)
        Route.QuickMatch -> NewNightScreen(app, nav, quick = true)
        Route.Night -> NightScreen(app, state, nav)
        Route.NewMatch -> NewMatchScreen(app, state, nav)
        Route.Roulette -> {
            val link by app.tvLink.status.collectAsStateWithLifecycle()
            RouletteScreen(c, state, settings, nav, tvConnected = link == com.gamenight.mobile.link.LinkStatus.CONNECTED)
        }
        Route.Scoreboard -> ScoreboardScreen(c, state, settings, nav)
        Route.MatchEnd -> MatchEndScreen(c, state, nav)
        Route.History -> HistoryScreen(app, nav)
        Route.Settings -> SettingsScreen(app, settings, nav)
        Route.Pair -> PairScreen(app, nav)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Page(
    title: String,
    nav: Nav,
    actions: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    fab: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    NeonBackground(Modifier.fillMaxSize()) { Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    if (nav.canGoBack) IconButton(onClick = nav::back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Atrás") }
                },
                actions = { actions() },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
        bottomBar = bottomBar,
        floatingActionButton = fab,
        containerColor = Color.Transparent,
        content = content,
    ) }
}

/** Columna con margen estándar para el contenido de una [Page]. */
@Composable
fun PageColumn(padding: PaddingValues, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) { content() }
}
