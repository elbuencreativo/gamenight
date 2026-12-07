package com.gamenight.mobile.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gamenight.shared.protocol.GameNightJson
import com.gamenight.shared.tools.mergeRecentNames
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer

private val Context.namesStore by preferencesDataStore("names")
private val Codec = ListSerializer(String.serializer())

/** Nombres usados antes (solo nombres), para sugerirlos y no tener que escribirlos siempre. */
class NameMemory(private val context: Context, scope: CoroutineScope, keyName: String = "recent_names") {
    private val NAMES = stringPreferencesKey(keyName)
    val names: StateFlow<List<String>> = context.namesStore.data
        .map { p -> p[NAMES]?.let { runCatching { GameNightJson.decodeFromString(Codec, it) }.getOrNull() } ?: emptyList() }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    suspend fun remember(used: List<String>) {
        context.namesStore.edit { it[NAMES] = GameNightJson.encodeToString(Codec, mergeRecentNames(names.value, used)) }
    }

    suspend fun clear() { context.namesStore.edit { it.remove(NAMES) } }
}
