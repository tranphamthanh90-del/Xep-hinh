package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.BoostersState
import com.example.game.GameMode
import com.example.game.SavedData
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.jewelDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "jewel_infinite_tpt_v1"
)

class GameRepository(private val context: Context) {

    private object Keys {
        val BEST_SCORE = intPreferencesKey("best_score")
        val HIGHEST_LEVEL = intPreferencesKey("highest_level")
        val CURRENT_LEVEL = intPreferencesKey("current_level")
        val GAME_MODE = stringPreferencesKey("game_mode")
        val SOUND_ON = booleanPreferencesKey("sound_on")
        val BOOSTER_HAMMER = intPreferencesKey("booster_hammer")
        val BOOSTER_SHUFFLE = intPreferencesKey("booster_shuffle")
        val BOOSTER_HINT = intPreferencesKey("booster_hint")
    }

    suspend fun loadSavedData(): SavedData {
        return try {
            context.jewelDataStore.data.map { prefs ->
                SavedData(
                    bestScore = prefs[Keys.BEST_SCORE] ?: 0,
                    highestLevel = (prefs[Keys.HIGHEST_LEVEL] ?: 1).coerceAtLeast(1),
                    currentLevel = (prefs[Keys.CURRENT_LEVEL] ?: 1).coerceAtLeast(1),
                    mode = if (prefs[Keys.GAME_MODE] == GameMode.ENDLESS.name) GameMode.ENDLESS else GameMode.MOVES,
                    soundOn = prefs[Keys.SOUND_ON] ?: true,
                    boosters = BoostersState(
                        hammer = prefs[Keys.BOOSTER_HAMMER] ?: 3,
                        shuffle = prefs[Keys.BOOSTER_SHUFFLE] ?: 3,
                        hint = prefs[Keys.BOOSTER_HINT] ?: 5,
                    ),
                )
            }.first()
        } catch (_: Throwable) {
            SavedData()
        }
    }

    suspend fun save(data: SavedData) {
        try {
            context.jewelDataStore.edit { prefs ->
                prefs[Keys.BEST_SCORE] = data.bestScore
                prefs[Keys.HIGHEST_LEVEL] = data.highestLevel
                prefs[Keys.CURRENT_LEVEL] = data.currentLevel
                prefs[Keys.GAME_MODE] = data.mode.name
                prefs[Keys.SOUND_ON] = data.soundOn
                prefs[Keys.BOOSTER_HAMMER] = data.boosters.hammer
                prefs[Keys.BOOSTER_SHUFFLE] = data.boosters.shuffle
                prefs[Keys.BOOSTER_HINT] = data.boosters.hint
            }
        } catch (_: Throwable) {
            // Safe fail
        }
    }
}
