package com.gamenight.mobile.domain

import com.gamenight.shared.protocol.PODIUM_DURATION_MS
import com.gamenight.shared.protocol.TvScreen
import com.gamenight.shared.tools.DieKind
import com.gamenight.shared.tools.TimerMode
import com.gamenight.shared.tools.TimerPhase
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

private class MemCounterStore : CounterStore {
    var saved: CounterState? = null
    override suspend fun load() = saved
    override suspend fun save(state: CounterState) { saved = state }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ToolsControllerTest {
    private fun TestScope.controller(store: MemCounterStore = MemCounterStore()) =
        ToolsController(store, backgroundScope, clock = { testScheduler.currentTime }, random = Random(3))

    private fun TestScope.moments(c: ToolsController) = mutableListOf<Moment>().also { l ->
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { c.moments.collect { l += it } }
    }

    private val two = listOf(SetupPlayer("Leo", 0xFFFF4FD8, 0), SetupPlayer("", 0xFF3EE0FF, 5))

    // --- Contador ---
    @Test fun counter_emptyNameBecomesJugadorN_andStartScore() = runTest {
        val c = controller(); c.startCounter(two)
        assertEquals(listOf("Leo", "Jugador 2"), c.state.value.counter.players.map { it.name })
        assertEquals(listOf(0, 5), c.state.value.counter.players.map { it.score })
    }

    @Test fun counter_addEmitsScoreAndLead_andUndo() = runTest {
        val c = controller(); val m = moments(c); c.startCounter(two)
        val leo = c.state.value.counter.players[0].id
        c.addScore(leo, 10)
        assertEquals(10, c.state.value.counter.players[0].score)
        assertTrue(Moment.Score(leo, 10) in m); assertTrue(Moment.Lead(leo) in m)
        c.undo()
        assertEquals(0, c.state.value.counter.players[0].score)
    }

    @Test fun counter_negativesAllowed() = runTest {
        val c = controller(); c.startCounter(two)
        c.addScore(c.state.value.counter.players[0].id, -50)
        assertEquals(-50, c.state.value.counter.players[0].score)
    }

    @Test fun counter_resetGoesBackToStartScores() = runTest {
        val c = controller(); c.startCounter(two)
        c.state.value.counter.players.forEach { c.addScore(it.id, 7) }
        c.resetScores()
        assertEquals(listOf(0, 5), c.state.value.counter.players.map { it.score })
        assertTrue(c.state.value.counter.history.isEmpty())
    }

    @Test fun counter_finishShowsPodium_thenAutoDismiss() = runTest {
        val c = controller(); c.startCounter(two); c.open(Tool.COUNTER)
        c.addScore(c.state.value.counter.players[0].id, 10)
        c.finishCounter()
        val s = assertIs<TvScreen.Podium>(toTvScreen(c.state.value, 0))
        assertEquals("Leo", s.placements.first().player.name)
        advanceTimeBy(PODIUM_DURATION_MS + 1); runCurrent()
        assertNull(c.state.value.counter.podium)
    }

    @Test fun counter_isRestoredFromStore() = runTest {
        val store = MemCounterStore(); val c1 = controller(store); c1.startCounter(two)
        c1.addScore(c1.state.value.counter.players[1].id, 3)
        val c2 = controller(store); c2.restore()
        assertEquals(8, c2.state.value.counter.players[1].score)
    }

    // --- Primer jugador ---
    @Test fun firstPlayer_spinPicksOneOfThePlayers() = runTest {
        val c = controller(); val m = moments(c)
        c.setFirstPlayers(listOf(SlotDraft(1, "Ana"), SlotDraft(2), SlotDraft(3, "Caro")))
        c.spin()
        assertEquals(listOf("Ana", "Jugador 2", "Caro"), c.state.value.first.players.map { it.name })
        c.spin()
        assertEquals(3, c.state.value.first.players.size) // aquí nadie queda eliminado
        val w = c.state.value.first.winnerId
        assertTrue(w in c.state.value.first.players.map { it.id })
        assertEquals(Moment.Slot(w!!), m.last())
    }

    @Test fun draw_neverRepeats_untilEveryoneIsOut() = runTest {
        val c = controller(); val m = moments(c); c.open(Tool.FIRST_PLAYER)
        c.setFirstPlayers(List(5) { SlotDraft(it + 1) }); c.setDrawMode(true)
        repeat(5) { i ->
            c.spin()
            val f = c.state.value.first
            assertEquals(5 - i, f.players.size); assertEquals(f.winnerId, f.drawn.last().id)
        }
        assertEquals(5, c.state.value.first.drawn.map { it.id }.toSet().size)
        c.spin() // ya salieron todos: no pasa nada
        assertEquals(5, m.size)
        val tv = assertIs<TvScreen.FirstPlayer>(toTvScreen(c.state.value, 0))
        assertTrue(tv.draw); assertEquals(5, tv.drawn.size)
        c.restartDraw()
        assertEquals(5, c.state.value.first.remaining.size)
    }

    @Test fun draw_removedPlayerNeverComesOut_andLeavesTheOrder() = runTest {
        val c = controller(); val all = List(4) { SlotDraft(it + 1) }
        c.setFirstPlayers(all); c.setDrawMode(true); c.spin()
        val out = c.state.value.first.winnerId
        val gone = all.first { it.player.id != out }
        c.setFirstPlayers(all - gone)
        repeat(2) { c.spin() }
        assertEquals(3, c.state.value.first.drawn.size); assertTrue(c.state.value.first.drawn.none { it.id == gone.player.id })
        c.setFirstPlayers((all - gone).filter { it.player.id != out })
        assertEquals(2, c.state.value.first.drawn.size)
    }

    @Test fun draw_progressSurvivesSwitchingModes() = runTest {
        val c = controller(); c.setDrawMode(true); c.spin(); c.setDrawMode(false); c.spin()
        assertEquals(3, c.state.value.first.players.size)
        c.setDrawMode(true)
        assertEquals(1, c.state.value.first.drawn.size)
    }

    @Test fun counter_removePlayer_dropsHistory_andKeepsAtLeastOne() = runTest {
        val store = MemCounterStore(); val c = controller(store); c.startCounter(two)
        val (a, b) = c.state.value.counter.players.map { it.id }
        c.addScore(b, 2); c.addScore(a, 3)
        c.removePlayer(a)
        assertEquals(listOf(b), store.saved!!.players.map { it.id })
        assertEquals(listOf(ScoreChange(b, 2)), store.saved!!.history)
        c.undo(); assertEquals(5, c.state.value.counter.players.single().score)
        c.removePlayer(b); assertEquals(1, c.state.value.counter.players.size)
    }

    // --- Dados ---
    @Test fun dice_poolAddRemoveModifierAndRoll() = runTest {
        val c = controller(); val m = moments(c)
        c.addDie(DieKind.D6); c.addDie(DieKind.D20); c.addDie(DieKind.D6); c.removeDieAt(1)
        assertEquals(listOf(DieKind.D6, DieKind.D6), c.state.value.dice.pool)
        c.changeModifier(-1); c.changeModifier(-1)
        c.rollDice()
        val r = assertNotNull(c.state.value.dice.roll)
        assertEquals(r.results.sumOf { it.value } - 2, r.total)
        assertIs<Moment.Dice>(m.last())
    }

    @Test fun dice_emptyPool_doesNotRoll() = runTest {
        val c = controller(); c.rollDice(); assertNull(c.state.value.dice.roll)
    }

    // --- Reloj ---
    @Test fun timer_fixedCountsDownAndExpires() = runTest {
        val c = controller(); c.setTimerMode(TimerMode.FIXED); c.setFixedSeconds(30); c.open(Tool.TIMER)
        c.nextTurn()
        assertEquals(TimerPhase.RUNNING, c.state.value.timer.phase)
        advanceTimeBy(10_000); runCurrent()
        assertEquals(20_000, c.state.value.timer.remainingAt(testScheduler.currentTime))
        advanceTimeBy(20_001); runCurrent()
        assertEquals(TimerPhase.EXPIRED, c.state.value.timer.phase)
    }

    @Test fun timer_randomBetween15And45_andNextTurnRerolls() = runTest {
        val c = controller(); c.setTimerMode(TimerMode.RANDOM)
        c.nextTurn(); val t1 = c.state.value.timer.totalMs
        assertTrue(t1 in 15_000L..45_000L)
        assertEquals(1, c.state.value.timer.turn)
        c.nextTurn()
        assertEquals(2, c.state.value.timer.turn)
        assertTrue(c.state.value.timer.totalMs in 15_000L..45_000L)
    }

    @Test fun timer_stop_returnsToReady_noStaleExpiry() = runTest {
        val c = controller(); c.setTimerMode(TimerMode.FIXED); c.setFixedSeconds(20)
        c.nextTurn(); advanceTimeBy(15_000); runCurrent()
        c.stopTimer()
        assertEquals(TimerPhase.READY, c.state.value.timer.phase)
        assertEquals(20_000, c.state.value.timer.remainingAt(testScheduler.currentTime))
        advanceTimeBy(30_000); runCurrent()
        assertEquals(TimerPhase.READY, c.state.value.timer.phase) // el vencimiento anterior se canceló
        c.nextTurn()
        assertEquals(2, c.state.value.timer.turn)
    }

    @Test fun timer_tvScreenCarriesRemaining() = runTest {
        val c = controller(); c.setTimerMode(TimerMode.FIXED); c.setFixedSeconds(60); c.open(Tool.TIMER); c.nextTurn()
        advanceTimeBy(5_000); runCurrent()
        val s = assertIs<TvScreen.Timer>(toTvScreen(c.state.value, testScheduler.currentTime))
        assertEquals(55_000, s.remainingMs)
    }

    @Test fun noToolOpen_tvShowsNothing() = runTest { assertNull(toTvScreen(controller().state.value, 0)) }

    // --- Reglas ---
    @Test fun rules_openShowsPrompt_thenAskingAnswerAndError() = runTest {
        val c = controller(); c.open(Tool.RULES)
        assertEquals(TvScreen.Rules("", ""), toTvScreen(c.state.value, 0))
        c.rulesAsking("Coup", "¿Golpe con 7?")
        assertEquals(TvScreen.Rules("Coup", "¿Golpe con 7?", loading = true), toTvScreen(c.state.value, 0))
        c.rulesAnswered("**No**.", listOf("Reglamento"), "Gemini")
        assertEquals(TvScreen.Rules("Coup", "¿Golpe con 7?", answer = "**No**.", sources = listOf("Reglamento"), provider = "Gemini"),
            toTvScreen(c.state.value, 0))
        c.rulesAsking("Coup", "Otra"); c.rulesFailed("Sin cuota")
        assertEquals(TvScreen.Rules("Coup", "Otra", error = "Sin cuota"), toTvScreen(c.state.value, 0))
    }

    // --- Vida (Magic) ---
    @Test fun life_startChangeCommanderAndTvScreen() = runTest {
        val c = controller(); val m = moments(c); c.open(Tool.LIFE)
        c.startLife(listOf("Fercho", "Leo G", "", ""), 40)
        assertEquals("Jugador 3", c.state.value.life!!.players[2].name)
        c.changeLife(0, 5, from = 1)
        assertEquals(35, c.state.value.life!!.players[0].life)
        assertEquals(Moment.Score("l0", -5), m.last()) // la TV destella la vida que bajó
        val s = assertIs<TvScreen.Life>(toTvScreen(c.state.value, 0))
        assertEquals(5, s.game.players[0].commander[1])
    }

    @Test fun life_resetKeepsPlayersAndStartingLife() = runTest {
        val c = controller(); c.startLife(listOf("A", "B"), 20); c.changeLife(1, -7, null)
        c.resetLife()
        assertEquals(listOf(20, 20), c.state.value.life!!.players.map { it.life })
        assertEquals(listOf("A", "B"), c.state.value.life!!.players.map { it.name })
    }

    @Test fun life_notStarted_tvShowsNothing() = runTest {
        val c = controller(); c.open(Tool.LIFE); assertNull(toTvScreen(c.state.value, 0))
    }
}
