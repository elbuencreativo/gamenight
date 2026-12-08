package com.gamenight.mobile.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class AppSettings(
    val showSpotify: Boolean = true,
    val soundsOn: Boolean = false,
    val haptics: Boolean = true,
    val tvName: String? = null,
    val tvHost: String? = null,
    val tvPort: Int? = null,
    val deviceToken: String? = null,
    val timerSounds: Boolean = true,
    val geminiKey: String? = null,
    val groqKey: String? = null,
    val tavilyKey: String? = null,
)

private val Context.dataStore by preferencesDataStore("settings")

class SettingsStore(private val context: Context) {
    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            showSpotify = p[SHOW_SPOTIFY] ?: true,
            soundsOn = p[SOUNDS] ?: false,
            haptics = p[HAPTICS] ?: true,
            tvName = p[TV_NAME], tvHost = p[TV_HOST], tvPort = p[TV_PORT], deviceToken = p[DEVICE_TOKEN],
            timerSounds = p[TIMER_SOUNDS] ?: true,
            geminiKey = p[GEMINI_KEY]?.ifBlank { null },
            groqKey = p[GROQ_KEY]?.ifBlank { null },
            tavilyKey = p[TAVILY_KEY]?.ifBlank { null },
        )
    }

    suspend fun setShowSpotify(v: Boolean) = context.dataStore.edit { it[SHOW_SPOTIFY] = v }
    suspend fun setSounds(v: Boolean) = context.dataStore.edit { it[SOUNDS] = v }
    suspend fun setHaptics(v: Boolean) = context.dataStore.edit { it[HAPTICS] = v }
    suspend fun setTimerSounds(v: Boolean) = context.dataStore.edit { it[TIMER_SOUNDS] = v }
    suspend fun setGeminiKey(v: String?) = context.dataStore.edit { if (v.isNullOrBlank()) it.remove(GEMINI_KEY) else it[GEMINI_KEY] = v.trim() }
    suspend fun setGroqKey(v: String?) = context.dataStore.edit { if (v.isNullOrBlank()) it.remove(GROQ_KEY) else it[GROQ_KEY] = v.trim() }
    suspend fun setTavilyKey(v: String?) = context.dataStore.edit { if (v.isNullOrBlank()) it.remove(TAVILY_KEY) else it[TAVILY_KEY] = v.trim() }

    suspend fun saveTv(name: String, host: String, port: Int, deviceToken: String) = context.dataStore.edit {
        it[TV_NAME] = name; it[TV_HOST] = host; it[TV_PORT] = port; it[DEVICE_TOKEN] = deviceToken
    }

    suspend fun forgetTv() = context.dataStore.edit {
        it.remove(TV_NAME); it.remove(TV_HOST); it.remove(TV_PORT); it.remove(DEVICE_TOKEN)
    }

    private companion object {
        val SHOW_SPOTIFY = booleanPreferencesKey("show_spotify")
        val SOUNDS = booleanPreferencesKey("sounds_on")
        val HAPTICS = booleanPreferencesKey("haptics")
        val TV_NAME = stringPreferencesKey("tv_name")
        val TV_HOST = stringPreferencesKey("tv_host")
        val TV_PORT = intPreferencesKey("tv_port")
        val DEVICE_TOKEN = stringPreferencesKey("device_token")
        val TIMER_SOUNDS = booleanPreferencesKey("timer_sounds")
        val GEMINI_KEY = stringPreferencesKey("gemini_key")
        val GROQ_KEY = stringPreferencesKey("groq_key")
        val TAVILY_KEY = stringPreferencesKey("tavily_key")
    }
}
