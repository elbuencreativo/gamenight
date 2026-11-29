package com.gamenight.mobile

import android.app.Application
import com.gamenight.mobile.data.db.GameNightDb
import com.gamenight.mobile.data.db.RoomStore
import com.gamenight.mobile.domain.NightController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class GameNightApp : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    lateinit var store: RoomStore
        private set
    lateinit var controller: NightController
        private set

    override fun onCreate() {
        super.onCreate()
        store = RoomStore(GameNightDb.open(this))
        controller = NightController(store, appScope)
        appScope.launch { controller.restore() }
    }
}
