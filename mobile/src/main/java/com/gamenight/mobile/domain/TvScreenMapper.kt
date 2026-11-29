package com.gamenight.mobile.domain

import com.gamenight.shared.model.MatchStatus
import com.gamenight.shared.model.Player
import com.gamenight.shared.protocol.PlacementView
import com.gamenight.shared.protocol.PlayerView
import com.gamenight.shared.protocol.ScoreRow
import com.gamenight.shared.protocol.StandingView
import com.gamenight.shared.protocol.TvScreen
import com.gamenight.shared.rules.placements

private fun Player.view() = PlayerView(id, name, color, emoji)
private fun AppState.view(id: String) = players[id]?.view() ?: PlayerView(id, "?", 0xFF888888, "❔")
private fun AppState.standingViews() = standings().map { StandingView(view(it.playerId), it.wins, it.podiums, it.rank) }

/** Lo que la TV debe mostrar para este estado; null = sin noche abierta (la TV queda en su pantalla de espera). */
fun toTvScreen(state: AppState): TvScreen? {
    val night = state.night ?: return null
    val finished = state.matches.filter { it.id in state.results }
    val current = state.current
    return when {
        state.showChampion -> TvScreen.Champion(
            night.title, state.standingViews(), finished.size,
            (((night.endedAt ?: night.startedAt) - night.startedAt) / 60_000L).toInt(),
        )
        state.lastPodium != null -> TvScreen.Podium(
            finished.lastOrNull()?.gameName.orEmpty(),
            state.lastPodium.map { PlacementView(state.view(it.playerId), it.place, it.total) },
        )
        current?.status == MatchStatus.SETUP && state.draw != null ->
            TvScreen.Roulette(current.gameName, current.gameEmoji, current.playerIds.map { state.view(it) }, state.draw.excluded, state.pendingStarterId, current.gameImageUrl)
        current?.status == MatchStatus.PLAYING -> TvScreen.Scoreboard(
            current.gameName, current.gameEmoji,
            placements(state.totals(), current.rules.winRule).map { ScoreRow(state.view(it.playerId), it.total, it.place) },
            current.rules.targetScore, current.rules.winRule,
        )
        else -> TvScreen.NightIdle(night.title, state.standingViews(), finished.lastOrNull()?.gameName)
    }
}
