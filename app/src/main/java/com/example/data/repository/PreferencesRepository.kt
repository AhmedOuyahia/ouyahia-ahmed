package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.AppLanguage
import com.example.core.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.raedPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "raed_user_prefs")

class PreferencesRepository(private val context: Context) {

    private val KEY_LANGUAGE = stringPreferencesKey("preferred_language")
    private val KEY_THEME = stringPreferencesKey("preferred_theme")
    private val KEY_ACTIVE_ORG = stringPreferencesKey("active_org_id")

    val languageFlow: Flow<AppLanguage> = context.raedPrefsDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[KEY_LANGUAGE])
    }

    val themeModeFlow: Flow<AppThemeMode> = context.raedPrefsDataStore.data.map { prefs ->
        AppThemeMode.fromCode(prefs[KEY_THEME])
    }

    val activeOrgIdFlow: Flow<String?> = context.raedPrefsDataStore.data.map { prefs ->
        prefs[KEY_ACTIVE_ORG]
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.raedPrefsDataStore.edit { prefs ->
            prefs[KEY_LANGUAGE] = language.code
        }
    }

    suspend fun setThemeMode(themeMode: AppThemeMode) {
        context.raedPrefsDataStore.edit { prefs ->
            prefs[KEY_THEME] = themeMode.code
        }
    }

    suspend fun setActiveOrgId(orgId: String?) {
        context.raedPrefsDataStore.edit { prefs ->
            if (orgId.isNullOrBlank()) prefs.remove(KEY_ACTIVE_ORG)
            else prefs[KEY_ACTIVE_ORG] = orgId
        }
    }
}
