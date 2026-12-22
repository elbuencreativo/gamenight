package com.gamenight.mobile.domain

import com.gamenight.shared.model.WinRule
import com.gamenight.shared.protocol.PlacementView
import com.gamenight.shared.protocol.PlayerView
import com.gamenight.shared.protocol.ScoreRow
import com.gamenight.shared.protocol.TvScreen
import com.gamenight.shared.rules.placements

private fun CounterPlayer.view() = PlayerView(id, name, color)
private fun SlotPlayer.view() = PlayerView(id, name, color)

/** Lo que la TV debe mostrar; null = sin herramienta abierta o contador sin configurar. */
fun toTvScreen(state: ToolsState, now: Long): TvScreen? = when (state.active) {
    null -> null
    Tool.COUNTER -> {
        val c = state.counter
        val byId = c.players.associateBy { it.id }
        val podium = c.podium
        when {
            podium != null -> TvScreen.Podium("Contador de puntos",
                podium.mapNotNull { p -> byId[p.playerId]?.let { PlacementView(it.view(), p.place, p.total) } })
            c.started -> TvScreen.Counter(placements(c.players.associate { it.id to it.score }, WinRule.HIGHEST)
                .mapNotNull { p -> byId[p.playerId]?.let { ScoreRow(it.view(), p.total, p.place) } })
            else -> null
        }
    }
    Tool.FIRST_PLAYER -> state.first.takeIf { it.players.isNotEmpty() }?.let { f ->
        TvScreen.FirstPlayer(f.players.map { it.view() }, f.winnerId, f.draw, if (f.draw) f.drawn.map { it.view() } else emptyList())
    }
    Tool.DICE -> TvScreen.Dice(state.dice.pool, state.dice.modifier, state.dice.roll)
    Tool.LIFE -> state.life?.let { TvScreen.Life(it) }
    Tool.RULES -> state.rules.let { r -> TvScreen.Rules(r.game, r.question, r.loading, r.answer, r.sources, r.provider, r.error) }
    Tool.TIMER -> state.timer.let { t -> TvScreen.Timer(t.mode, t.phase, t.remainingAt(now), t.totalMs, t.turn) }
}
