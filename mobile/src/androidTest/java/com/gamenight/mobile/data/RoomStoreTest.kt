package com.gamenight.mobile.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.gamenight.mobile.data.db.GameNightDb
import com.gamenight.mobile.data.db.RoomStore
import com.gamenight.shared.model.Match
import com.gamenight.shared.model.MatchRules
import com.gamenight.shared.model.Night
import com.gamenight.shared.model.Player
import com.gamenight.shared.model.ScoreEvent
import com.gamenight.shared.model.WinRule
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomStoreTest {
    private val db = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, GameNightDb::class.java).build()
    private val store = RoomStore(db)

    @After fun close() = db.close()

    @Test fun player_roundTrip() = runTest {
        val p = Player("a", "Ana", 0xFFE5484DL, "🦊")
        store.savePlayer(p); store.savePlayer(p.copy(archived = true))
        assertEquals(listOf(p.copy(archived = true)), store.players())
    }

    @Test fun match_keepsRulesAndNightBaseline() = runTest {
        val n = Night("n", "Sábado", 10, playerIds = listOf("a", "b"), startBaseline = mapOf("b" to 1))
        val m = Match("m", "n", "t", "Catan", "🏝️", MatchRules(listOf(2, 3), WinRule.LOWEST, 50, true), listOf("a", "b"), "a", 20)
        store.saveNight(n); store.saveMatch(m)
        assertEquals(n, store.openNight()); assertEquals(listOf(m), store.matches("n"))
    }

    @Test fun events_addAndDelete() = runTest {
        store.addEvent(ScoreEvent("1", "m", "a", 5, 1)); store.addEvent(ScoreEvent("2", "m", "a", -1, 2))
        store.deleteEvent("2")
        assertEquals(listOf(ScoreEvent("1", "m", "a", 5, 1)), store.events("m"))
    }

    @Test fun openNight_ignoresEndedNights() = runTest {
        store.saveNight(Night("old", "Viernes", 1, endedAt = 2, playerIds = emptyList()))
        assertNull(store.openNight())
        assertEquals(1, store.nights().size)
    }
}
