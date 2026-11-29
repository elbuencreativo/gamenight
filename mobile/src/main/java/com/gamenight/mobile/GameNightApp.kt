package com.gamenight.mobile

import android.app.Application
import com.gamenight.mobile.data.SettingsStore
import com.gamenight.mobile.data.db.GameNightDb
import com.gamenight.mobile.data.db.RoomStore
import com.gamenight.mobile.domain.Moment
import com.gamenight.mobile.domain.NightController
import com.gamenight.mobile.domain.toTvScreen
import com.gamenight.mobile.link.OkHttpTransport
import com.gamenight.mobile.link.TvLink
import com.gamenight.shared.protocol.LeadChanged
import com.gamenight.shared.protocol.RejectReason
import com.gamenight.shared.protocol.RouletteSpin
import com.gamenight.shared.protocol.ScoreChanged
import com.gamenight.shared.protocol.Settings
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
    lateinit var store: RoomStore
        private set
    lateinit var controller: NightController
        private set
    lateinit var settingsStore: SettingsStore
        private set
    lateinit var tvLink: TvLink
        private set
    lateinit var updates: UpdateController
        private set

    override fun onCreate() {
        super.onCreate()
        store = RoomStore(GameNightDb.open(this))
        controller = NightController(store, appScope)
        settingsStore = SettingsStore(this)
        tvLink = TvLink(OkHttpTransport(), appScope)
        updates = UpdateController(GitHubUpdateSource(this, UpdateApp.MOBILE), installedVersionCode(this), appScope)
        updates.check()
        appScope.launch { controller.restore() }

        // Pantalla + ajustes -> TV
        appScope.launch {
            combine(controller.state, settingsStore.settings) { s, set -> toTvScreen(s) to Settings(set.showSpotify, set.soundsOn) }
                .collect { (screen, settings) -> tvLink.publish(screen, settings) }
        }
        // Momentos -> TV
        appScope.launch {
            controller.moments.collect { m ->
                tvLink.moment(when (m) {
                    is Moment.Spin -> RouletteSpin(m.winnerId)
                    is Moment.Score -> ScoreChanged(m.playerId, m.delta)
                    is Moment.Lead -> LeadChanged(m.playerId)
                })
            }
        }
        appScope.launch { tvLink.pairedEvents.collect { settingsStore.saveTv(it.name, it.host, it.port, it.deviceToken) } }
        appScope.launch { tvLink.rejections.collect { if (it == RejectReason.BAD_CREDENTIALS) settingsStore.forgetTv() } }
        // Reconectar con la TV guardada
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
