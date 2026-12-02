package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.midadDataStore: DataStore<Preferences> by preferencesDataStore(name = "midad_prefs")

data class UserPreferences(
    val language: AppLanguage = AppLanguage.AR,
    val themeMode: AppThemeMode = AppThemeMode.PAPER,
    val streamingEnabled: Boolean = true
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val STREAMING_ENABLED = booleanPreferencesKey("streaming_enabled")
    }

    val preferences: Flow<UserPreferences> = context.midadDataStore.data.map { prefs ->
        val lang = when (prefs[Keys.LANGUAGE]) {
            AppLanguage.EN.code -> AppLanguage.EN
            else -> AppLanguage.AR
        }
        val theme = when (prefs[Keys.THEME_MODE]) {
            AppThemeMode.INK.id -> AppThemeMode.INK
            else -> AppThemeMode.PAPER
        }
        val streaming = prefs[Keys.STREAMING_ENABLED] ?: true
        UserPreferences(
            language = lang,
            themeMode = theme,
            streamingEnabled = streaming
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.midadDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(themeMode: AppThemeMode) {
        context.midadDataStore.edit { it[Keys.THEME_MODE] = themeMode.id }
    }

    suspend fun setStreamingEnabled(enabled: Boolean) {
        context.midadDataStore.edit { it[Keys.STREAMING_ENABLED] = enabled }
    }
}
