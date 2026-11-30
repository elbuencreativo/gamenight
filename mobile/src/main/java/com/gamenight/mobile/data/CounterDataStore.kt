package com.gamenight.mobile.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gamenight.mobile.domain.CounterState
import com.gamenight.mobile.domain.CounterStore
import com.gamenight.shared.protocol.GameNightJson
import kotlinx.coroutines.flow.first

private val Context.counterStore by preferencesDataStore("counter")
private val COUNTER = stringPreferencesKey("counter_json")

/** El contador en curso, como JSON, para recuperarlo si la app se cierra. */
class CounterDataStore(private val context: Context) : CounterStore {
    override suspend fun load(): CounterState? =
        context.counterStore.data.first()[COUNTER]?.let { runCatching { GameNightJson.decodeFromString<CounterState>(it) }.getOrNull() }

    override suspend fun save(state: CounterState) {
        context.counterStore.edit { it[COUNTER] = GameNightJson.encodeToString(CounterState.serializer(), state) }
    }
}
