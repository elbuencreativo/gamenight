package com.gamenight.mobile.domain

import com.gamenight.shared.model.GameTemplate
import com.gamenight.shared.model.Match
import com.gamenight.shared.model.Night
import com.gamenight.shared.model.Player
import com.gamenight.shared.model.ScoreEvent

/** Persistencia del celular (Room en la app, memoria en pruebas). */
interface Store {
    suspend fun players(): List<Player>
    suspend fun savePlayer(p: Player)
    suspend fun templates(): List<GameTemplate>
    suspend fun saveTemplate(t: GameTemplate)
    suspend fun openNight(): Night?
    suspend fun saveNight(n: Night)
    /** Historial, la más reciente primero. */
    suspend fun nights(): List<Night>
    suspend fun matches(nightId: String): List<Match>
    suspend fun saveMatch(m: Match)
    suspend fun events(matchId: String): List<ScoreEvent>
    suspend fun addEvent(e: ScoreEvent)
    suspend fun deleteEvent(id: String)
}
