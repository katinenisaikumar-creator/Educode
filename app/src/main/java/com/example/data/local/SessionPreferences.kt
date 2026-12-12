package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "student_prefs")

class SessionPreferences(private val context: Context) {
    companion object {
        private val KEY_ACTIVE_USER_ID = stringPreferencesKey("active_user_id")
        private val KEY_SIMULATED_OFFLINE = booleanPreferencesKey("simulated_offline")
        private val KEY_DEMO_SEEDED = booleanPreferencesKey("demo_seeded")
    }

    val activeUserId: Flow<String?> = context.dataStore.data.map { it[KEY_ACTIVE_USER_ID] }
    val simulatedOffline: Flow<Boolean> = context.dataStore.data.map { it[KEY_SIMULATED_OFFLINE] ?: false }
    val demoSeeded: Flow<Boolean> = context.dataStore.data.map { it[KEY_DEMO_SEEDED] ?: false }

    suspend fun setActiveUserId(userId: String?) {
        context.dataStore.edit { prefs ->
            if (userId == null) prefs.remove(KEY_ACTIVE_USER_ID)
            else prefs[KEY_ACTIVE_USER_ID] = userId
        }
    }

    suspend fun setSimulatedOffline(offline: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SIMULATED_OFFLINE] = offline
        }
    }

    suspend fun setDemoSeeded(seeded: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DEMO_SEEDED] = seeded
        }
    }
}
