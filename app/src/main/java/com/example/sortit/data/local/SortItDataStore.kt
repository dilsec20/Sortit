package com.example.sortit.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.sortit.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sortItDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sortit_preferences"
)

class SortItDataStore(private val context: Context) {

    private object Keys {
        val SELECTED_CAMPUS_ID = stringPreferencesKey("selected_campus_id")
        val LANGUAGE = stringPreferencesKey("language")
        val KEEP_LOCAL_HISTORY = booleanPreferencesKey("keep_local_history")
        val ON_DEVICE_ONLY_MODE = booleanPreferencesKey("on_device_only_mode")
        val HAS_SEEN_PRIVACY_NOTICE = booleanPreferencesKey("has_seen_privacy_notice")
    }

    val preferencesFlow: Flow<UserPreferences> = context.sortItDataStore.data.map { prefs ->
        UserPreferences(
            selectedCampusId = prefs[Keys.SELECTED_CAMPUS_ID] ?: "main_campus",
            language = prefs[Keys.LANGUAGE] ?: "English",
            keepLocalHistory = prefs[Keys.KEEP_LOCAL_HISTORY] ?: true,
            onDeviceOnlyMode = prefs[Keys.ON_DEVICE_ONLY_MODE] ?: false,
            hasSeenPrivacyNotice = prefs[Keys.HAS_SEEN_PRIVACY_NOTICE] ?: false
        )
    }

    suspend fun setSelectedCampus(campusId: String) {
        context.sortItDataStore.edit { it[Keys.SELECTED_CAMPUS_ID] = campusId }
    }

    suspend fun setLanguage(language: String) {
        context.sortItDataStore.edit { it[Keys.LANGUAGE] = language }
    }

    suspend fun setKeepLocalHistory(enabled: Boolean) {
        context.sortItDataStore.edit { it[Keys.KEEP_LOCAL_HISTORY] = enabled }
    }

    suspend fun setOnDeviceOnlyMode(enabled: Boolean) {
        context.sortItDataStore.edit { it[Keys.ON_DEVICE_ONLY_MODE] = enabled }
    }

    suspend fun markPrivacyNoticeSeen() {
        context.sortItDataStore.edit { it[Keys.HAS_SEEN_PRIVACY_NOTICE] = true }
    }
}
