package io.github.henriquebrisola.bateponto.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.henriquebrisola.bateponto.domain.model.GameState
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.gameStateDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bateponto_state"
)

interface GameStateStore {
    suspend fun load(): GameState?
    suspend fun save(state: GameState)
}

class DataStoreGameStateRepository(
    private val context: Context,
) : GameStateStore {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override suspend fun load(): GameState? {
        val prefs = context.gameStateDataStore.data.first()
        val raw = prefs[KEY_GAME_STATE] ?: return null
        return runCatching {
            json.decodeFromString<GameState>(raw)
        }.getOrNull()
    }

    override suspend fun save(state: GameState) {
        val encoded = json.encodeToString(state)
        context.gameStateDataStore.edit { prefs ->
            prefs[KEY_GAME_STATE] = encoded
        }
    }

    companion object {
        private val KEY_GAME_STATE = stringPreferencesKey("game_state_json")
    }
}
