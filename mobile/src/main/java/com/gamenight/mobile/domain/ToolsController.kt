package com.gamenight.mobile.domain

import com.gamenight.shared.model.Placement
import com.gamenight.shared.model.WinRule
import com.gamenight.shared.protocol.PODIUM_DURATION_MS
import com.gamenight.shared.rules.placements
import com.gamenight.shared.tools.DiceRoll
import com.gamenight.shared.tools.LifeGame
import com.gamenight.shared.tools.newLifeGame
import com.gamenight.shared.tools.DieKind
import com.gamenight.shared.tools.TimerMode
import com.gamenight.shared.tools.TimerPhase
import com.gamenight.shared.tools.randomTurnMs
import java.util.UUID
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

enum class Tool { COUNTER, FIRST_PLAYER, DICE, TIMER, LIFE, RULES }

/** Colores por defecto para jugadores nuevos. */
val DefaultPlayerColors: List<Long> = listOf(
    0xFF3EE0FF, 0xFF3DFFA8, 0xFFFFD166, 0xFF7C5CFF, 0xFFFF4F6A, 0xFFF76B15, 0xFF0090FF, 0xFF46A758, 0xFFD6409F, 0xFFFF4FD8,
)

data class SetupPlayer(val name: String, val color: Long, val startScore: Int)

@Serializable data class CounterPlayer(val id: String, val name: String, val color: Long, val startScore: Int, val score: Int)
@Serializable data class ScoreChange(val playerId: String, val delta: Int)

@Serializable
data class CounterState(
    val players: List<CounterPlayer> = emptyList(),
    val history: List<ScoreChange> = emptyList(),
    val podium: List<Placement>? = null,
) {
    val started: Boolean get() = players.isNotEmpty()
}

data class SlotPlayer(val id: String, val name: String, val color: Long)
/** Jugador anotado para girar. [number] es fijo aunque se quiten otros: da el id, el color y el nombre por defecto. */
data class SlotDraft(val number: Int, val name: String = "") {
    val player: SlotPlayer get() = SlotPlayer("p$number", name.trim().ifEmpty { defaultName(number - 1) },
        DefaultPlayerColors[(number - 1) % DefaultPlayerColors.size])
}

data class FirstPlayerState(
    val drafts: List<SlotDraft> = List(3) { SlotDraft(it + 1) },
    /** Los que van en el carrete del último giro; vacío si no se ha girado. */
    val players: List<SlotPlayer> = emptyList(),
    val winnerId: String? = null,
    /** Sorteo sin repetir: cada giro elimina a quien sale, hasta que salgan todos. */
    val draw: Boolean = false,
    /** Orden de salida del sorteo. */
    val drawn: List<SlotPlayer> = emptyList(),
) {
    val remaining: List<SlotPlayer> get() = drafts.map { it.player }.filter { p -> drawn.none { it.id == p.id } }
}
data class DiceState(val pool: List<DieKind> = emptyList(), val modifier: Int = 0, val roll: DiceRoll? = null)

data class TimerState(
    val mode: TimerMode = TimerMode.FIXED,
    val fixedSeconds: Int = 60,
    val phase: TimerPhase = TimerPhase.READY,
    val totalMs: Long = 60_000,
    /** Restante en [markAt] (ms del reloj del controlador). */
    val remainingAtMark: Long = 60_000,
    val markAt: Long = 0,
    val turn: Int = 0,
) {
    fun remainingAt(now: Long): Long = when (phase) {
        TimerPhase.RUNNING -> (remainingAtMark - (now - markAt)).coerceAtLeast(0)
        TimerPhase.EXPIRED -> 0
        else -> remainingAtMark
    }
}

data class ToolsState(
    val active: Tool? = null,
    val counter: CounterState = CounterState(),
    val first: FirstPlayerState = FirstPlayerState(),
    val dice: DiceState = DiceState(),
    val timer: TimerState = TimerState(),
    val life: LifeGame? = null,
    val rules: RulesView = RulesView(),
)

/** Última consulta de reglas, para mostrarla en la TV. */
data class RulesView(
    val game: String = "",
    val question: String = "",
    val loading: Boolean = false,
    val answer: String? = null,
    val sources: List<String> = emptyList(),
    val provider: String? = null,
    val error: String? = null,
)

sealed interface Moment {
    data class Score(val playerId: String, val delta: Int) : Moment
    data class Lead(val playerId: String) : Moment
    data class Slot(val winnerId: String) : Moment
    data class Dice(val nonce: Long) : Moment
}

/** Guarda el contador para recuperarlo si la app se cierra a mitad de partida. */
interface CounterStore {
    suspend fun load(): CounterState?
    suspend fun save(state: CounterState)
}

fun defaultName(index: Int) = "Jugador ${index + 1}"

private fun soleLeader(players: List<CounterPlayer>): String? =
    placements(players.associate { it.id to it.score }, WinRule.HIGHEST).filter { it.place == 1 }.singleOrNull()?.playerId

/** Estado de las cuatro herramientas; la TV dibuja lo que mapea [toTvScreen]. */
class ToolsController(
    private val store: CounterStore,
    private val scope: CoroutineScope,
    private val clock: () -> Long = System::currentTimeMillis,
    private val random: Random = Random.Default,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) {
    private val _state = MutableStateFlow(ToolsState())
    val state: StateFlow<ToolsState> = _state.asStateFlow()
    private val _moments = MutableSharedFlow<Moment>(extraBufferCapacity = 16)
    val moments: SharedFlow<Moment> = _moments.asSharedFlow()
    private var expiry: Job? = null
    private var podiumJob: Job? = null

    suspend fun restore() {
        store.load()?.let { saved -> _state.update { it.copy(counter = saved.copy(podium = null)) } }
    }

    fun open(tool: Tool?) = _state.update { it.copy(active = tool) }

    // --- Reglas (solo para la TV: la consulta la hace RulesScreen) ---

    fun rulesAsking(game: String, question: String) = _state.update { it.copy(rules = RulesView(game.trim(), question.trim(), loading = true)) }

    fun rulesAnswered(answer: String, sources: List<String>, provider: String) =
        _state.update { it.copy(rules = it.rules.copy(loading = false, answer = answer, sources = sources, provider = provider)) }

    fun rulesFailed(message: String) =
        _state.update { it.copy(rules = it.rules.copy(loading = false, answer = null, sources = emptyList(), provider = null, error = message)) }

    // --- Contador ---

    suspend fun startCounter(setup: List<SetupPlayer>) {
        val players = setup.mapIndexed { i, p ->
            CounterPlayer(newId(), p.name.trim().ifEmpty { defaultName(i) }, p.color, p.startScore, p.startScore)
        }
        setCounter(CounterState(players))
    }

    suspend fun addScore(playerId: String, delta: Int) {
        if (delta == 0) return
        val c = _state.value.counter
        if (c.players.none { it.id == playerId }) return
        val before = soleLeader(c.players)
        val players = c.players.map { if (it.id == playerId) it.copy(score = it.score + delta) else it }
        setCounter(c.copy(players = players, history = c.history + ScoreChange(playerId, delta)))
        _moments.emit(Moment.Score(playerId, delta))
        val after = soleLeader(players)
        if (after != null && after != before) _moments.emit(Moment.Lead(after))
    }

    suspend fun undo() {
        val c = _state.value.counter
        val last = c.history.lastOrNull() ?: return
        setCounter(c.copy(players = c.players.map { if (it.id == last.playerId) it.copy(score = it.score - last.delta) else it },
            history = c.history.dropLast(1)))
    }

    suspend fun resetScores() {
        val c = _state.value.counter
        setCounter(c.copy(players = c.players.map { it.copy(score = it.startScore) }, history = emptyList(), podium = null))
    }

    suspend fun finishCounter() {
        val c = _state.value.counter
        if (!c.started) return
        val podium = placements(c.players.associate { it.id to it.score }, WinRule.HIGHEST)
        _state.update { it.copy(counter = c.copy(podium = podium)) }
        podiumJob?.cancel()
        podiumJob = scope.launch {
            delay(PODIUM_DURATION_MS)
            _state.update { s -> if (s.counter.podium === podium) s.copy(counter = s.counter.copy(podium = null)) else s }
        }
    }

    fun dismissPodium() = _state.update { it.copy(counter = it.counter.copy(podium = null)) }

    /** Quita a un jugador de la partida en curso, con sus puntos y su historial. Siempre queda al menos uno. */
    suspend fun removePlayer(playerId: String) {
        val c = _state.value.counter
        if (c.players.size <= 1) return
        setCounter(c.copy(players = c.players.filter { it.id != playerId }, history = c.history.filter { it.playerId != playerId }))
    }

    suspend fun clearCounter() = setCounter(CounterState())

    private suspend fun setCounter(c: CounterState) {
        _state.update { it.copy(counter = c) }
        store.save(c.copy(podium = null))
    }

    // --- Primer jugador ---

    /** Actualiza la lista de jugadores; quien se quita también sale del orden del sorteo. */
    fun setFirstPlayers(drafts: List<SlotDraft>) = _state.update { s ->
        val byId = drafts.map { it.player }.associateBy { it.id }
        s.copy(first = s.first.copy(drafts = drafts, drawn = s.first.drawn.mapNotNull { byId[it.id] }))
    }

    /** Cambia entre "primer jugador" y "sorteo sin repetir"; el avance del sorteo se conserva. */
    fun setDrawMode(draw: Boolean) = _state.update { s ->
        if (s.first.draw == draw) s else s.copy(first = s.first.copy(draw = draw, players = emptyList(), winnerId = null))
    }

    fun restartDraw() = _state.update { it.copy(first = it.first.copy(players = emptyList(), winnerId = null, drawn = emptyList())) }

    suspend fun spin() {
        val f = _state.value.first
        val players = if (f.draw) f.remaining else f.drafts.map { it.player }
        if (players.isEmpty()) return
        val winner = players.random(random)
        _state.update { it.copy(first = f.copy(players = players, winnerId = winner.id, drawn = if (f.draw) f.drawn + winner else f.drawn)) }
        _moments.emit(Moment.Slot(winner.id))
    }

    // --- Dados ---

    fun addDie(kind: DieKind) = _state.update { it.copy(dice = it.dice.copy(pool = it.dice.pool + kind)) }
    fun removeDieAt(index: Int) = _state.update { s ->
        s.copy(dice = s.dice.copy(pool = s.dice.pool.filterIndexed { i, _ -> i != index }))
    }
    fun clearDice() = _state.update { it.copy(dice = it.dice.copy(pool = emptyList(), roll = null)) }
    fun changeModifier(delta: Int) = _state.update { it.copy(dice = it.dice.copy(modifier = (it.dice.modifier + delta).coerceIn(-99, 99))) }

    suspend fun rollDice() {
        val d = _state.value.dice
        val roll = com.gamenight.shared.tools.rollDice(d.pool, d.modifier, random) ?: return
        _state.update { it.copy(dice = d.copy(roll = roll)) }
        _moments.emit(Moment.Dice(clock()))
    }

    // --- Vida (Magic) ---

    fun startLife(names: List<String>, startingLife: Int) = _state.update {
        it.copy(life = newLifeGame(names, names.indices.map { i -> DefaultPlayerColors[i % DefaultPlayerColors.size] }, startingLife))
    }

    /** Vida normal, o daño de comandante de [from] (que también resta vida). La TV destella el cambio de vida. */
    suspend fun changeLife(index: Int, delta: Int, from: Int?) {
        val g = _state.value.life ?: return
        val next = g.change(index, delta, from)
        if (next == g) return
        _state.update { it.copy(life = next) }
        val p = next.players[index]
        val lifeDelta = p.life - g.players[index].life
        if (lifeDelta != 0) _moments.emit(Moment.Score(p.id, lifeDelta))
    }

    fun resetLife() = _state.update { s -> s.copy(life = s.life?.reset()) }
    fun clearLife() = _state.update { it.copy(life = null) }

    // --- Reloj ---

    fun setTimerMode(mode: TimerMode) {
        expiry?.cancel()
        _state.update { s ->
            val sec = s.timer.fixedSeconds
            s.copy(timer = TimerState(mode = mode, fixedSeconds = sec, totalMs = sec * 1000L, remainingAtMark = sec * 1000L))
        }
    }

    fun setFixedSeconds(seconds: Int) = _state.update { s ->
        val sec = seconds.coerceIn(5, 3_600)
        s.copy(timer = if (s.timer.phase == TimerPhase.READY && s.timer.mode == TimerMode.FIXED)
            s.timer.copy(fixedSeconds = sec, totalMs = sec * 1000L, remainingAtMark = sec * 1000L) else s.timer.copy(fixedSeconds = sec))
    }

    /** Arranca un turno nuevo (en aleatorio, con otro tiempo al azar). */
    fun nextTurn() {
        val t = _state.value.timer
        val total = if (t.mode == TimerMode.RANDOM) randomTurnMs(random) else t.fixedSeconds * 1000L
        run(t.copy(totalMs = total, turn = t.turn + 1), total)
    }

    /** Detiene el conteo: vuelve a "listo" con el tiempo completo del turno (el turno no avanza). */
    fun stopTimer() {
        expiry?.cancel()
        _state.update { s ->
            val t = s.timer
            val total = if (t.mode == TimerMode.FIXED) t.fixedSeconds * 1000L else t.totalMs
            s.copy(timer = t.copy(phase = TimerPhase.READY, totalMs = total, remainingAtMark = total, markAt = clock()))
        }
    }

    fun pauseOrResume() {
        val t = _state.value.timer
        val now = clock()
        when (t.phase) {
            TimerPhase.RUNNING -> {
                expiry?.cancel()
                _state.update { it.copy(timer = t.copy(phase = TimerPhase.PAUSED, remainingAtMark = t.remainingAt(now), markAt = now)) }
            }
            TimerPhase.PAUSED -> run(t, t.remainingAtMark)
            else -> Unit
        }
    }

    private fun run(base: TimerState, remaining: Long) {
        expiry?.cancel()
        val now = clock()
        _state.update { it.copy(timer = base.copy(phase = TimerPhase.RUNNING, remainingAtMark = remaining, markAt = now)) }
        expiry = scope.launch {
            delay(remaining)
            _state.update { s -> s.copy(timer = s.timer.copy(phase = TimerPhase.EXPIRED, remainingAtMark = 0, markAt = clock())) }
        }
    }
}
