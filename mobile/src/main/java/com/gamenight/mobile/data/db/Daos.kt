package com.gamenight.mobile.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface GameNightDao {
    @Query("SELECT * FROM players") suspend fun players(): List<PlayerEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertPlayer(e: PlayerEntity)

    @Query("SELECT * FROM templates") suspend fun templates(): List<TemplateEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertTemplate(e: TemplateEntity)

    @Query("SELECT * FROM nights WHERE endedAt IS NULL ORDER BY startedAt DESC LIMIT 1") suspend fun openNight(): NightEntity?
    @Query("SELECT * FROM nights ORDER BY startedAt DESC") suspend fun nights(): List<NightEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertNight(e: NightEntity)

    @Query("SELECT * FROM matches WHERE nightId = :nightId ORDER BY startedAt") suspend fun matches(nightId: String): List<MatchEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertMatch(e: MatchEntity)

    @Query("SELECT * FROM score_events WHERE matchId = :matchId ORDER BY at, rowid") suspend fun events(matchId: String): List<ScoreEventEntity>
    @Insert suspend fun insertEvent(e: ScoreEventEntity)
    @Query("DELETE FROM score_events WHERE id = :id") suspend fun deleteEvent(id: String)
}
