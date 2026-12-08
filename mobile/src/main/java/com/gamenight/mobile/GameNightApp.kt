package com.gamenight.mobile

import com.gamenight.mobile.link.pauseWhenIdle

import android.app.Application
import com.gamenight.mobile.data.CounterDataStore
import com.gamenight.mobile.data.SettingsStore
import com.gamenight.mobile.domain.Moment
import com.gamenight.mobile.domain.ToolsController
import com.gamenight.mobile.domain.toTvScreen
import com.gamenight.mobile.link.OkHttpTransport
import com.gamenight.mobile.link.TvLink
import com.gamenight.mobile.link.LinkService
import com.gamenight.mobile.link.LinkStatus
import com.gamenight.shared.protocol.DiceRolled
import com.gamenight.shared.protocol.LeadChanged
import com.gamenight.shared.protocol.RejectReason
import com.gamenight.shared.protocol.ScoreChanged
import com.gamenight.shared.protocol.Settings
import com.gamenight.shared.protocol.SlotSpin
import com.gamenight.shared.update.UpdateApp
import com.gamenight.updater.GitHubUpdateSource
import com.gamenight.updater.UpdateController
import com.gamenight.updater.installedVersionCode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class GameNightApp : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    lateinit var tools: ToolsController
        private set
    lateinit var settingsStore: SettingsStore
        private set
    lateinit var tvLink: TvLink
        private set
    lateinit var updates: UpdateController
        private set
    lateinit var sounds: com.gamenight.mobile.audio.PhoneSounds
        private set
    lateinit var names: com.gamenight.mobile.data.NameMemory
        private set
    lateinit var games: com.gamenight.mobile.data.NameMemory
        private set
    /** Si alguna pantalla de la app está visible (lo actualiza MainActivity). */
    val foreground = kotlinx.coroutines.flow.MutableStateFlow(false)
    val gemini = com.gamenight.mobile.rules.GeminiClient()
    val groq = com.gamenight.mobile.rules.GroqClient()
    val tavily = com.gamenight.mobile.rules.TavilyClient()

    override fun onCreate() {
        super.onCreate()
        tools = ToolsController(CounterDataStore(this), appScope)
        settingsStore = SettingsStore(this)
        sounds = com.gamenight.mobile.audio.PhoneSounds(this)
        names = com.gamenight.mobile.data.NameMemory(this, appScope)
        games = com.gamenight.mobile.data.NameMemory(this, appScope, "recent_games")
        tvLink = TvLink(OkHttpTransport(), appScope)
        updates = UpdateController(GitHubUpdateSource(this, UpdateApp.MOBILE), installedVersionCode(this), appScope)
        updates.check()
        appScope.launch { tools.restore() }

        // Herramienta abierta + ajustes -> TV
        appScope.launch {
            combine(tools.state, settingsStore.settings) { s, set ->
                toTvScreen(s, System.currentTimeMillis()) to Settings(set.showSpotify, set.soundsOn, set.timerSounds)
            }.collect { (screen, settings) -> tvLink.publish(screen, settings) }
        }
        // Momentos -> TV
        appScope.launch {
            tools.moments.collect { m ->
                tvLink.moment(when (m) {
                    is Moment.Score -> ScoreChanged(m.playerId, m.delta)
                    is Moment.Lead -> LeadChanged(m.playerId)
                    is Moment.Slot -> SlotSpin(m.winnerId)
                    is Moment.Dice -> DiceRolled(m.nonce)
                })
            }
        }
        appScope.launch { tvLink.pairedEvents.collect { settingsStore.saveTv(it.name, it.host, it.port, it.deviceToken) } }
        // Mientras haya TV enlazada, servicio en primer plano para no perder la conexión al cambiar de app.
        appScope.launch {
            tvLink.status.collect { st ->
                when (st) {
                    LinkStatus.CONNECTED -> LinkService.start(this@GameNightApp, settingsStore.settings.first().tvName)
                    LinkStatus.UNPAIRED, LinkStatus.REJECTED -> LinkService.stop(this@GameNightApp)
                    else -> Unit
                }
            }
        }
        // Batería: en segundo plano y sin TV por 2 minutos, deja de reintentar y suelta el Wi‑Fi; al volver, retoma.
        appScope.pauseWhenIdle(tvLink.status, foreground, graceMs = 2 * 60_000L) {
            tvLink.pause(); LinkService.stop(this@GameNightApp)
        }
        appScope.launch { foreground.collect { if (it) tvLink.resume() } }
        appScope.launch { tvLink.rejections.collect { if (it == RejectReason.BAD_CREDENTIALS) settingsStore.forgetTv() } }
        appScope.launch {
            val s = settingsStore.settings.first()
            if (s.tvHost != null && s.tvPort != null && s.deviceToken != null) tvLink.connectSaved(s.tvHost, s.tvPort, s.deviceToken)
        }
    }

    suspend fun forgetTv() {
        tvLink.forget()
        settingsStore.forgetTv()
    }
}
