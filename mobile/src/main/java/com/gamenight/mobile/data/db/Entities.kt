package com.gamenight.mobile.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// Cada fila guarda el objeto del modelo como JSON (GameNightJson) más las columnas por las que se consulta.

@Entity(tableName = "players")
data class PlayerEntity(@PrimaryKey val id: String, val json: String)

@Entity(tableName = "templates")
data class TemplateEntity(@PrimaryKey val id: String, val json: String)

@Entity(tableName = "nights")
data class NightEntity(@PrimaryKey val id: String, val startedAt: Long, val endedAt: Long?, val json: String)

@Entity(tableName = "matches", indices = [Index("nightId")])
data class MatchEntity(@PrimaryKey val id: String, val nightId: String, val startedAt: Long, val json: String)

@Entity(tableName = "score_events", indices = [Index("matchId")])
data class ScoreEventEntity(@PrimaryKey val id: String, val matchId: String, val playerId: String, val delta: Int, val at: Long)
