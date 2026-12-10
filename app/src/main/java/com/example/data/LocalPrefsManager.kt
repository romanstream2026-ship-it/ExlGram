package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.exlgramDataStore: DataStore<Preferences> by preferencesDataStore(name = "exlgram_local_prefs")

class LocalPrefsManager(context: Context) {
    private val dataStore = context.applicationContext.exlgramDataStore

    private val compactModeKey = booleanPreferencesKey("compact_mode")
    private val motionEffectsKey = booleanPreferencesKey("motion_effects")

    val draftsFlow: Flow<Map<String, String>> = dataStore.data.map { prefs ->
        buildMap {
            prefs.asMap().forEach { (key, value) ->
                if (key.name.startsWith(DRAFT_PREFIX) && value is String && value.isNotBlank()) {
                    put(key.name.removePrefix(DRAFT_PREFIX), value)
                }
            }
        }
    }

    val compactModeFlow: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[compactModeKey] ?: true
    }

    val motionEffectsFlow: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[motionEffectsKey] ?: false
    }

    suspend fun saveDraft(chatId: String, text: String) {
        if (chatId.isBlank()) return
        val key = stringPreferencesKey("$DRAFT_PREFIX$chatId")
        dataStore.edit { prefs ->
            val trimmed = text.take(4000)
            if (trimmed.isBlank()) {
                prefs.remove(key)
            } else {
                prefs[key] = trimmed
            }
        }
    }

    suspend fun setCompactMode(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[compactModeKey] = enabled }
    }

    suspend fun setMotionEffects(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[motionEffectsKey] = enabled }
    }

    private companion object {
        const val DRAFT_PREFIX = "draft_"
    }
}
