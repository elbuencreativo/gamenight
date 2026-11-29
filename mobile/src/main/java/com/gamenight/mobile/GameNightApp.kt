package com.gamenight.mobile

import android.app.Application
import com.gamenight.mobile.data.SettingsStore
import com.gamenight.mobile.data.db.GameNightDb
import com.gamenight.mobile.data.db.RoomStore
import com.gamenight.mobile.domain.NightController
import com.gamenight.mobile.link.LinkStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class GameNightApp : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    lateinit var store: RoomStore
        private set
    lateinit var controller: NightController
        private set
    lateinit var settingsStore: SettingsStore
        private set
    /** Estado del enlace con la TV (lo alimenta TvLink en la tarea 9). */
    val linkStatus: StateFlow<LinkStatus> = MutableStateFlow(LinkStatus.UNPAIRED)

    override fun onCreate() {
        super.onCreate()
        store = RoomStore(GameNightDb.open(this))
        controller = NightController(store, appScope)
        settingsStore = SettingsStore(this)
        appScope.launch { controller.restore() }
    }
}
