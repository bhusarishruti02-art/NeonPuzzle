package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "neon_puzzle_prefs")

data class LocalAppSettings(
    val darkTheme: Boolean = true,
    val sfxEnabled: Boolean = true,
    val musicEnabled: Boolean = false,
)

class UserPrefsStore(private val context: Context) {
    private val keyDarkTheme = booleanPreferencesKey("dark_theme")
    private val keySfx = booleanPreferencesKey("sfx_enabled")
    private val keyMusic = booleanPreferencesKey("music_enabled")

    val settingsFlow: Flow<LocalAppSettings> = context.dataStore.data.map { prefs ->
        LocalAppSettings(
            darkTheme = prefs[keyDarkTheme] ?: true,
            sfxEnabled = prefs[keySfx] ?: true,
            musicEnabled = prefs[keyMusic] ?: false,
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[keyDarkTheme] = enabled }
    }

    suspend fun setSfxEnabled(enabled: Boolean) {
        context.dataStore.edit { it[keySfx] = enabled }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.dataStore.edit { it[keyMusic] = enabled }
    }
}
