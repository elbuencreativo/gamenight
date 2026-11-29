package com.gamenight.mobile.domain

import com.gamenight.shared.model.GameTemplate
import com.gamenight.shared.model.Match
import com.gamenight.shared.model.Night
import com.gamenight.shared.model.Player
import com.gamenight.shared.model.ScoreEvent

/** Store en memoria para pruebas. */
class FakeStore : Store {
    val playerMap = linkedMapOf<String, Player>()
    val templateMap = linkedMapOf<String, GameTemplate>()
    val nightMap = linkedMapOf<String, Night>()
    val matchMap = linkedMapOf<String, Match>()
    val eventList = mutableListOf<ScoreEvent>()

    override suspend fun players() = playerMap.values.toList()
    override suspend fun savePlayer(p: Player) { playerMap[p.id] = p }
    override suspend fun templates() = templateMap.values.toList()
    override suspend fun saveTemplate(t: GameTemplate) { templateMap[t.id] = t }
    override suspend fun openNight() = nightMap.values.lastOrNull { it.endedAt == null }
    override suspend fun saveNight(n: Night) { nightMap[n.id] = n }
    override suspend fun nights() = nightMap.values.sortedByDescending { it.startedAt }
    override suspend fun matches(nightId: String) = matchMap.values.filter { it.nightId == nightId }.sortedBy { it.startedAt }
    override suspend fun saveMatch(m: Match) { matchMap[m.id] = m }
    override suspend fun events(matchId: String) = eventList.filter { it.matchId == matchId }.sortedBy { it.at }
    override suspend fun addEvent(e: ScoreEvent) { eventList += e }
    override suspend fun deleteEvent(id: String) { eventList.removeAll { it.id == id } }
}
