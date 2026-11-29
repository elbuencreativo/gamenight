package com.gamenight.mobile.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [PlayerEntity::class, TemplateEntity::class, NightEntity::class, MatchEntity::class, ScoreEventEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class GameNightDb : RoomDatabase() {
    abstract fun dao(): GameNightDao

    companion object {
        fun open(context: Context): GameNightDb =
            Room.databaseBuilder(context, GameNightDb::class.java, "gamenight.db").build()
    }
}
