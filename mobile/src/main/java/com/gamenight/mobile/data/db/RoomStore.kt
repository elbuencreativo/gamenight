package com.gamenight.mobile.data.db

import com.gamenight.mobile.domain.Store
import com.gamenight.shared.model.GameTemplate
import com.gamenight.shared.model.Match
import com.gamenight.shared.model.Night
import com.gamenight.shared.model.Player
import com.gamenight.shared.model.ScoreEvent
import com.gamenight.shared.protocol.GameNightJson

class RoomStore(db: GameNightDb) : Store {
    private val dao = db.dao()
    private val json = GameNightJson

    override suspend fun players() = dao.players().map { json.decodeFromString<Player>(it.json) }
    override suspend fun savePlayer(p: Player) = dao.upsertPlayer(PlayerEntity(p.id, json.encodeToString(p)))

    override suspend fun templates() = dao.templates().map { json.decodeFromString<GameTemplate>(it.json) }
    override suspend fun saveTemplate(t: GameTemplate) = dao.upsertTemplate(TemplateEntity(t.id, json.encodeToString(t)))

    override suspend fun openNight() = dao.openNight()?.let { json.decodeFromString<Night>(it.json) }
    override suspend fun nights() = dao.nights().map { json.decodeFromString<Night>(it.json) }
    override suspend fun saveNight(n: Night) = dao.upsertNight(NightEntity(n.id, n.startedAt, n.endedAt, json.encodeToString(n)))

    override suspend fun matches(nightId: String) = dao.matches(nightId).map { json.decodeFromString<Match>(it.json) }
    override suspend fun saveMatch(m: Match) = dao.upsertMatch(MatchEntity(m.id, m.nightId, m.startedAt, json.encodeToString(m)))

    override suspend fun events(matchId: String) = dao.events(matchId).map { ScoreEvent(it.id, it.matchId, it.playerId, it.delta, it.at) }
    override suspend fun addEvent(e: ScoreEvent) = dao.insertEvent(ScoreEventEntity(e.id, e.matchId, e.playerId, e.delta, e.at))
    override suspend fun deleteEvent(id: String) = dao.deleteEvent(id)
}
