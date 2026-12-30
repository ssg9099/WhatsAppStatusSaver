package com.statussaver.whatsapp.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class PreferencesManager(private val context: Context) {

    companion object {
        private val STATUS_FOLDER_URI_KEY = stringPreferencesKey("status_folder_uri")
        private val LANGUAGE_CONFIRMED = booleanPreferencesKey("language_confirmed")
        private val DARK_THEME_KEY = booleanPreferencesKey("dark_theme")
    }

    suspend fun needsLanguageSelection(): Boolean {
        val preferences = context.dataStore.data.first()
        // Older versions only stored the folder and theme.
        return preferences[LANGUAGE_CONFIRMED] != true &&
            preferences[STATUS_FOLDER_URI_KEY] == null && preferences[DARK_THEME_KEY] == null
    }

    suspend fun confirmLanguage() {
        context.dataStore.edit { it[LANGUAGE_CONFIRMED] = true }
    }

    val statusFolderUriFlow: Flow<String?> = context.dataStore.data
        .map { preferences ->
            preferences[STATUS_FOLDER_URI_KEY]
        }

    suspend fun saveStatusFolderUri(uriString: String) {
        context.dataStore.edit { preferences ->
            preferences[STATUS_FOLDER_URI_KEY] = uriString
        }
    }

    val darkThemeFlow: Flow<Boolean> = context.dataStore.data
        .map { preferences -> preferences[DARK_THEME_KEY] ?: true }

    suspend fun saveDarkTheme(enabled: Boolean) {
        context.dataStore.edit { preferences -> preferences[DARK_THEME_KEY] = enabled }
    }

    suspend fun clearStatusFolderUri() {
        context.dataStore.edit { preferences ->
            preferences.remove(STATUS_FOLDER_URI_KEY)
        }
    }
}
