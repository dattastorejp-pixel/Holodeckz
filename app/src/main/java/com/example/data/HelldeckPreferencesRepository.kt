package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.helldeckDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "helldeck_preferences"
)

class HelldeckPreferencesRepository(private val context: Context) {

    private object Keys {
        val SOUND_HAPTICS = booleanPreferencesKey("sound_haptics_enabled")
        val DEFAULT_SPEED = intPreferencesKey("default_speed")
        val SHOW_DAMAGE = booleanPreferencesKey("show_damage_numbers")
        val DISCOVERED_CARDS = stringSetPreferencesKey("discovered_card_ids")
        val RUNS_COMPLETED = intPreferencesKey("runs_completed")
        val BEST_WAVE = intPreferencesKey("best_wave_reached")
    }

    val settingsFlow: Flow<UserSettings> = context.helldeckDataStore.data.map { prefs ->
        val storedDiscovered = prefs[Keys.DISCOVERED_CARDS] ?: emptySet()
        UserSettings(
            soundHapticsEnabled = prefs[Keys.SOUND_HAPTICS] ?: true,
            defaultSpeed = (prefs[Keys.DEFAULT_SPEED] ?: 1).coerceIn(1, 3),
            showDamageNumbers = prefs[Keys.SHOW_DAMAGE] ?: true,
            discoveredCardIds = storedDiscovered + CardCatalog.starterCardIds,
            runsCompleted = prefs[Keys.RUNS_COMPLETED] ?: 0,
            bestWaveReached = prefs[Keys.BEST_WAVE] ?: 0
        )
    }

    suspend fun setSoundHaptics(enabled: Boolean) {
        context.helldeckDataStore.edit { it[Keys.SOUND_HAPTICS] = enabled }
    }

    suspend fun setDefaultSpeed(speed: Int) {
        context.helldeckDataStore.edit { it[Keys.DEFAULT_SPEED] = speed.coerceIn(1, 3) }
    }

    suspend fun setShowDamageNumbers(show: Boolean) {
        context.helldeckDataStore.edit { it[Keys.SHOW_DAMAGE] = show }
    }

    suspend fun markCardDiscovered(cardId: String) {
        context.helldeckDataStore.edit { prefs ->
            val current = prefs[Keys.DISCOVERED_CARDS] ?: CardCatalog.starterCardIds
            prefs[Keys.DISCOVERED_CARDS] = current + cardId
        }
    }

    suspend fun recordRunProgress(waveReached: Int, victory: Boolean) {
        context.helldeckDataStore.edit { prefs ->
            val best = prefs[Keys.BEST_WAVE] ?: 0
            if (waveReached > best) prefs[Keys.BEST_WAVE] = waveReached
            if (victory) {
                prefs[Keys.RUNS_COMPLETED] = (prefs[Keys.RUNS_COMPLETED] ?: 0) + 1
            }
        }
    }

    suspend fun resetCollectionAndStats() {
        context.helldeckDataStore.edit { prefs ->
            prefs[Keys.DISCOVERED_CARDS] = CardCatalog.starterCardIds
            prefs[Keys.RUNS_COMPLETED] = 0
            prefs[Keys.BEST_WAVE] = 0
        }
    }
}
