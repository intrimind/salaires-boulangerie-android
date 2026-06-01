package com.example.ui.utils

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore by preferencesDataStore(name = "settings")

class PreferencesManager(private val context: Context) {
    private val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
    private val APP_PASSWORD = stringPreferencesKey("app_password")
    private val IS_REMINDER_ACTIVE = booleanPreferencesKey("is_reminder_active")
    private val REMINDER_TIME = stringPreferencesKey("reminder_time")

    val isDarkModeFlow: Flow<Boolean?> = context.dataStore.data.map { preferences ->
        preferences[IS_DARK_MODE]
    }

    val appPasswordFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[APP_PASSWORD] ?: ""
    }

    val isReminderActiveFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[IS_REMINDER_ACTIVE] ?: false
    }

    val reminderTimeFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[REMINDER_TIME] ?: "18:00"
    }

    suspend fun setDarkMode(isDark: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[IS_DARK_MODE] = isDark
        }
    }

    suspend fun setAppPassword(password: String) {
        context.dataStore.edit { preferences ->
            preferences[APP_PASSWORD] = password
        }
    }

    suspend fun setReminderActive(isActive: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[IS_REMINDER_ACTIVE] = isActive
        }
    }

    suspend fun setReminderTime(time: String) {
        context.dataStore.edit { preferences ->
            preferences[REMINDER_TIME] = time
        }
    }
}
