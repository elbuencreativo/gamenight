package com.gamenight.mobile.domain

import com.gamenight.shared.model.GameTemplate
import com.gamenight.shared.model.Match
import com.gamenight.shared.model.MatchStatus
import com.gamenight.shared.model.Night
import com.gamenight.shared.model.Placement
import com.gamenight.shared.model.Player
import com.gamenight.shared.model.ScoreEvent
import com.gamenight.shared.model.toRules
import com.gamenight.shared.rules.RouletteDraw
import com.gamenight.shared.rules.Standing
import com.gamenight.shared.rules.baselineForNewcomer
import com.gamenight.shared.rules.clampedDelta
import com.gamenight.shared.rules.effectiveStarts
import com.gamenight.shared.rules.fairCandidates
import com.gamenight.shared.rules.nightStandings
import com.gamenight.shared.rules.pickStarter
import com.gamenight.shared.rules.placements
import com.gamenight.shared.rules.targetReached
import com.gamenight.shared.rules.totals
import java.util.UUID
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.gamenight.shared.protocol.PODIUM_DURATION_MS

data class AppState(
    val night: Night? = null,
    val players: Map<String, Player> = emptyMap(),
    /** Partidas de la noche abierta, incluida la actual. */
    val matches: List<Match> = emptyList(),
    /** Partida en SETUP o PLAYING. */
    val current: Match? = null,
    val draw: RouletteDraw? = null,
    /** Resultado de la ruleta aún no confirmado con "Empezar partida". */
    val pendingStarterId: String? = null,
    /** Eventos de [current]. */
    val events: List<ScoreEvent> = emptyList(),
    /** Podio de cada partida terminada de la noche, por id de partida. */
    val results: Map<String, List<Placement>> = emptyMap(),
    val lastPodium: List<Placement>? = null,
    val showChampion: Boolean = false,
    val targetPrompt: Boolean = false,
)

sealed interface Moment {
    data class Spin(val winnerId: String) : Moment
    data class Score(val playerId: String, val delta: Int) : Moment
    data class Lead(val playerId: String) : Moment
}

fun AppState.totals(): Map<String, Int> = current?.let { totals(it.playerIds, events) } ?: emptyMap()

fun AppState.standings(): List<Standing> {
    val n = night ?: return emptyList()
    val finished = matches.filter { it.id in results }.map { results.getValue(it.id) }
    return nightStandings(n.playerIds, finished)
}

/** Único jugador en primer lugar, o null si hay empate. */
private fun soleLeader(m: Match, totals: Map<String, Int>): String? =
    placements(totals, m.rules.winRule).filter { it.place == 1 }.singleOrNull()?.playerId

/** Fuente de verdad de la noche: escribe primero en [store] y luego publica el estado. */
class NightController(
    private val store: Store,
    private val scope: CoroutineScope,
    private val clock: () -> Long = System::currentTimeMillis,
    private val random: Random = Random.Default,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) {
    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state.asStateFlow()
    private val _moments = MutableSharedFlow<Moment>(extraBufferCapacity = 16)
    val moments: SharedFlow<Moment> = _moments.asSharedFlow()

    suspend fun restore() {
        val players = store.players().associateBy { it.id }
        val night = store.openNight()
        if (night == null) { _state.value = AppState(players = players); return }
        val matches = store.matches(night.id)
        val results = matches.filter { it.status == MatchStatus.FINISHED }
            .associate { m -> m.id to placements(totals(m.playerIds, store.events(m.id)), m.rules.winRule) }
        val current = matches.lastOrNull { it.status == MatchStatus.SETUP || it.status == MatchStatus.PLAYING }
        val base = AppState(night, players, matches, current, results = results,
            events = current?.let { store.events(it.id) } ?: emptyList())
        _state.value = if (current?.status == MatchStatus.SETUP) base.copy(draw = drawFor(base, current.playerIds)) else base
    }

    /** Recarga jugadores tras crear o editar uno en la biblioteca. */
    suspend fun refreshPlayers() {
        val players = store.players().associateBy { it.id }
        _state.update { it.copy(players = players) }
    }

    suspend fun startNight(title: String, playerIds: List<String>) {
        val night = Night(newId(), title, clock(), playerIds = playerIds)
        store.saveNight(night)
        _state.value = AppState(night = night, players = store.players().associateBy { it.id })
    }

    suspend fun addPlayerToNight(playerId: String) {
        val s = _state.value
        val night = s.night ?: return
        if (playerId in night.playerIds) return
        val base = baselineForNewcomer(effective(s))
        val updated = night.copy(playerIds = night.playerIds + playerId, startBaseline = night.startBaseline + (playerId to base))
        store.saveNight(updated)
        _state.update { it.copy(night = updated) }
    }

    suspend fun newMatch(template: GameTemplate, playerIds: List<String>) {
        val s = _state.value
        val night = s.night ?: return
        val match = Match(newId(), night.id, template.id, template.name, template.emoji, template.toRules(), playerIds, startedAt = clock(), gameImageUrl = template.imageUrl)
        store.saveMatch(match)
        val matches = s.matches.filterNot { it.status == MatchStatus.SETUP } + match
        val next = s.copy(matches = matches, current = match, events = emptyList(), pendingStarterId = null,
            lastPodium = null, targetPrompt = false)
        _state.value = next.copy(draw = drawFor(next, playerIds))
    }

    suspend fun spin() {
        val draw = _state.value.draw ?: return
        val winner = pickStarter(draw, random)
        _state.update { it.copy(pendingStarterId = winner) }
        _moments.emit(Moment.Spin(winner))
    }

    suspend fun startMatch() {
        val s = _state.value
        val m = s.current?.takeIf { it.status == MatchStatus.SETUP } ?: return
        val starter = s.pendingStarterId ?: s.draw?.let { pickStarter(it, random) } ?: m.playerIds.first()
        val started = m.copy(starterId = starter, status = MatchStatus.PLAYING, startedAt = clock())
        store.saveMatch(started)
        _state.update { it.copy(current = started, matches = it.matches.upsert(started), draw = null, pendingStarterId = null) }
    }

    suspend fun addScore(playerId: String, delta: Int) {
        val s = _state.value
        val m = s.current?.takeIf { it.status == MatchStatus.PLAYING } ?: return
        if (playerId !in m.playerIds) return
        val before = s.totals()
        val d = clampedDelta(before.getValue(playerId), delta, m.rules.allowNegative)
        if (d == 0) return
        val event = ScoreEvent(newId(), m.id, playerId, d, clock())
        store.addEvent(event)
        val after = totals(m.playerIds, s.events + event)
        val reachedNow = !targetReached(before, m.rules.targetScore) && targetReached(after, m.rules.targetScore)
        _state.update { it.copy(events = it.events + event, targetPrompt = it.targetPrompt || reachedNow) }
        _moments.emit(Moment.Score(playerId, d))
        val leader = soleLeader(m, after)
        if (leader != null && leader != soleLeader(m, before)) _moments.emit(Moment.Lead(leader))
    }

    suspend fun undo() {
        val s = _state.value
        val m = s.current?.takeIf { it.status == MatchStatus.PLAYING } ?: return
        val last = s.events.lastOrNull() ?: return
        store.deleteEvent(last.id)
        val events = s.events.dropLast(1)
        _state.update {
            it.copy(events = events, targetPrompt = it.targetPrompt && targetReached(totals(m.playerIds, events), m.rules.targetScore))
        }
    }

    fun dismissTargetPrompt() = _state.update { it.copy(targetPrompt = false) }

    suspend fun finishMatch() {
        val s = _state.value
        val m = s.current?.takeIf { it.status == MatchStatus.PLAYING } ?: return
        val podium = placements(s.totals(), m.rules.winRule)
        val finished = m.copy(status = MatchStatus.FINISHED, endedAt = clock())
        store.saveMatch(finished)
        _state.update {
            it.copy(current = null, events = emptyList(), matches = it.matches.upsert(finished),
                results = it.results + (m.id to podium), lastPodium = podium, targetPrompt = false)
        }
        scope.launch {
            delay(PODIUM_DURATION_MS)
            _state.update { s -> if (s.lastPodium === podium) s.copy(lastPodium = null) else s }
        }
    }

    /** Descarta la partida en curso (en ruleta o en juego): no hay podio ni cuenta para la rotación. */
    suspend fun cancelMatch() {
        val s = _state.value
        val m = s.current ?: return
        val cancelled = m.copy(status = MatchStatus.CANCELLED, endedAt = clock())
        store.saveMatch(cancelled)
        _state.update {
            it.copy(current = null, draw = null, pendingStarterId = null, events = emptyList(),
                matches = it.matches.filterNot { x -> x.id == m.id } + cancelled, targetPrompt = false)
        }
    }

    fun dismissPodium() = _state.update { it.copy(lastPodium = null) }

    suspend fun closeNight() {
        val night = _state.value.night ?: return
        val ended = night.copy(endedAt = clock())
        store.saveNight(ended)
        _state.update { it.copy(night = ended, current = null, draw = null, lastPodium = null, showChampion = true) }
    }

    fun dismissChampion() = _state.update { AppState(players = it.players) }

    // --- Rotación ---

    private fun starterHistory(s: AppState): List<String> =
        s.matches.filter { it.status == MatchStatus.PLAYING || it.status == MatchStatus.FINISHED }.sortedBy { it.startedAt }.mapNotNull { it.starterId }

    private fun effective(s: AppState): Map<String, Int> {
        val night = s.night ?: return emptyMap()
        return effectiveStarts(night.playerIds, starterHistory(s), night.startBaseline)
    }

    private fun drawFor(s: AppState, playerIds: List<String>): RouletteDraw =
        fairCandidates(playerIds, effective(s), starterHistory(s).lastOrNull())

    private fun List<Match>.upsert(m: Match): List<Match> =
        if (any { it.id == m.id }) map { if (it.id == m.id) m else it } else this + m
}
