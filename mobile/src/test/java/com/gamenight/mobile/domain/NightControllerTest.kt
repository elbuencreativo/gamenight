package com.gamenight.mobile.domain

import com.gamenight.shared.model.GameTemplate
import com.gamenight.shared.model.MatchStatus
import com.gamenight.shared.model.Player
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import com.gamenight.shared.protocol.PODIUM_DURATION_MS
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class NightControllerTest {
    private val catan = GameTemplate("catan", "Catan", "🏝️", targetScore = 10)
    private val all = listOf("ana", "leo", "caro")
    private var now = 1_000L

    private fun seeded() = FakeStore().apply {
        playerMap["ana"] = Player("ana", "Ana", 1, "🦊")
        playerMap["leo"] = Player("leo", "Leo", 2, "🐻")
        playerMap["caro"] = Player("caro", "Caro", 3, "🐙")
        templateMap["catan"] = catan
    }

    private fun TestScope.controller(store: FakeStore, prefix: String = "id"): NightController {
        var n = 0
        return NightController(store, backgroundScope, clock = { now }, random = Random(0), newId = { "$prefix-${n++}" })
    }

    private fun TestScope.collectMoments(c: NightController): MutableList<Moment> {
        val list = mutableListOf<Moment>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { c.moments.collect { list += it } }
        return list
    }

    /** Noche con los tres jugadores y una partida de Catan ya en juego. */
    private suspend fun NightController.playing(players: List<String> = all) {
        restore(); startNight("Sábado", players); newMatch(catan, players); spin(); startMatch()
    }

    @Test fun newMatch_inNewNight_allCandidates_andSpinPicksOne() = runTest {
        val c = controller(seeded()); c.restore(); c.startNight("Sábado", all); c.newMatch(catan, all)
        assertEquals(all.toSet(), c.state.value.draw!!.candidates.toSet())
        c.spin()
        assertTrue(c.state.value.pendingStarterId in all)
    }

    @Test fun startMatch_recordsStarter_andNextMatchExcludesThem() = runTest {
        val c = controller(seeded()); c.playing()
        val starter = c.state.value.current!!.starterId!!
        assertEquals(MatchStatus.PLAYING, c.state.value.current!!.status)
        c.finishMatch(); c.newMatch(catan, all)
        assertEquals(listOf(starter), c.state.value.draw!!.excluded)
    }

    @Test fun addScore_updatesTotals_andEmitsScoreMoment() = runTest {
        val c = controller(seeded()); val moments = collectMoments(c); c.playing()
        c.addScore("ana", 5)
        assertEquals(5, c.state.value.totals()["ana"])
        assertTrue(Moment.Score("ana", 5) in moments)
    }

    @Test fun addScore_newSoleLeader_emitsLead() = runTest {
        val c = controller(seeded()); val moments = collectMoments(c); c.playing()
        c.addScore("leo", 1)
        assertEquals(Moment.Lead("leo"), moments.last())
    }

    @Test fun addScore_tieForFirst_doesNotEmitLead() = runTest {
        val c = controller(seeded()); val moments = collectMoments(c); c.playing()
        c.addScore("leo", 1); c.addScore("ana", 1)
        assertEquals(1, moments.count { it is Moment.Lead })
    }

    @Test fun addScore_reachingTarget_setsTargetPrompt_once() = runTest {
        val c = controller(seeded()); c.playing()
        c.addScore("ana", 5); assertFalse(c.state.value.targetPrompt)
        c.addScore("ana", 5); assertTrue(c.state.value.targetPrompt)
        c.dismissTargetPrompt(); c.addScore("ana", 1)
        assertFalse(c.state.value.targetPrompt)
    }

    @Test fun addScore_negativesAlwaysAllowed_evenIfTemplateSaysNo() = runTest {
        val store = seeded(); val c = controller(store)
        c.restore(); c.startNight("Sábado", all); c.newMatch(catan.copy(allowNegative = false), all); c.spin(); c.startMatch()
        c.addScore("ana", 3); c.addScore("ana", -5)
        assertEquals(listOf(3, -5), store.eventList.map { it.delta })
        assertEquals(-2, c.state.value.totals()["ana"])
    }

    @Test fun undo_afterNegative_restoresPreviousTotal() = runTest {
        val c = controller(seeded()); c.playing()
        c.addScore("ana", 3); c.addScore("ana", -5); c.undo()
        assertEquals(3, c.state.value.totals()["ana"])
    }

    @Test fun newMatch_alwaysUsesStandardButtons() = runTest {
        val c = controller(seeded())
        c.restore(); c.startNight("Sábado", all); c.newMatch(catan.copy(buttons = listOf(2, 3)), all)
        assertEquals(listOf(1, 5, 10), c.state.value.current!!.rules.buttons)
    }

    @Test fun cancelMatch_discardsWithoutPodium_andReturnsToNight() = runTest {
        val store = seeded(); val c = controller(store); c.playing(); c.addScore("ana", 5)
        c.cancelMatch()
        assertNull(c.state.value.current); assertNull(c.state.value.lastPodium)
        assertTrue(c.state.value.results.isEmpty())
        assertEquals(MatchStatus.CANCELLED, store.matchMap.values.single().status)
    }

    @Test fun cancelMatch_doesNotCountForRotation() = runTest {
        val c = controller(seeded()); c.playing()
        c.cancelMatch(); c.newMatch(catan, all)
        assertTrue(c.state.value.draw!!.excluded.isEmpty())
    }

    @Test fun cancelMatch_duringSetup_isAllowed() = runTest {
        val c = controller(seeded()); c.restore(); c.startNight("Sábado", all); c.newMatch(catan, all)
        c.cancelMatch()
        assertNull(c.state.value.current); assertNull(c.state.value.draw)
    }

    @Test fun undo_withNoEvents_isNoOp() = runTest {
        val c = controller(seeded()); c.playing()
        val before = c.state.value
        c.undo()
        assertEquals(before, c.state.value)
    }

    @Test fun undo_afterFinish_isNoOp() = runTest {
        val store = seeded(); val c = controller(store); c.playing()
        c.addScore("ana", 5); c.finishMatch(); c.undo()
        assertEquals(1, store.eventList.size)
    }

    @Test fun finishMatch_setsPodium_withSharedPlaces() = runTest {
        val c = controller(seeded()); c.playing()
        c.addScore("ana", 5); c.addScore("leo", 5); c.addScore("caro", 1)
        c.finishMatch()
        assertEquals(listOf(1, 1, 3), c.state.value.lastPodium!!.map { it.place })
        assertNull(c.state.value.current)
    }

    @Test fun templateChangedAfterStart_matchKeepsOriginalRules() = runTest {
        val store = seeded(); val c = controller(store); c.playing()
        store.saveTemplate(catan.copy(winRule = com.gamenight.shared.model.WinRule.LOWEST))
        assertEquals(com.gamenight.shared.model.WinRule.HIGHEST, c.state.value.current!!.rules.winRule)
    }

    @Test fun addPlayerToNight_getsMinimumBaseline() = runTest {
        val store = seeded().apply { playerMap["dani"] = Player("dani", "Dani", 4, "🐸") }
        val c = controller(store); c.playing(); c.finishMatch()
        c.addPlayerToNight("dani")
        val night = c.state.value.night!!
        assertTrue("dani" in night.playerIds)
        assertEquals(0, night.startBaseline["dani"]) // mínimo actual: dos jugadores aún no empiezan
    }

    @Test fun restore_resumesPlayingMatchWithTotals() = runTest {
        val store = seeded(); val c1 = controller(store); c1.playing(); c1.addScore("ana", 5)
        val c2 = controller(store, prefix = "b"); c2.restore()
        assertEquals(MatchStatus.PLAYING, c2.state.value.current!!.status)
        assertEquals(5, c2.state.value.totals()["ana"])
    }

    @Test fun closeNight_setsEndedAt_andShowChampion() = runTest {
        val store = seeded(); val c = controller(store); c.playing(); c.finishMatch()
        now = 5_000L
        c.closeNight()
        assertEquals(5_000L, c.state.value.night!!.endedAt)
        assertTrue(c.state.value.showChampion)
        assertNull(store.openNight())
        c.dismissChampion()
        assertNull(c.state.value.night)
        assertNotNull(c.state.value.players["ana"])
    }

    @Test fun podium_autoDismissAfter8s() = runTest {
        val c = controller(seeded()); c.playing(); c.addScore("ana", 5)
        c.finishMatch()
        assertNotNull(c.state.value.lastPodium)
        advanceTimeBy(PODIUM_DURATION_MS - 1); runCurrent()
        assertNotNull(c.state.value.lastPodium)
        advanceTimeBy(2); runCurrent()
        assertNull(c.state.value.lastPodium)
    }
}
