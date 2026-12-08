package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.SyncStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.syncPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "weiss_catalogue_prefs",
)

class SyncPrefsStore(private val context: Context) {
    private object Keys {
        val LAST_EXPORTED_AT = longPreferencesKey("last_exported_at_millis")
        val DIRTY_SINCE_EXPORT = booleanPreferencesKey("dirty_since_export")
        val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
    }

    val syncStatus: Flow<SyncStatus> = context.syncPrefsDataStore.data.map { prefs ->
        SyncStatus(
            lastExportedAtMillis = prefs[Keys.LAST_EXPORTED_AT],
            dirtySinceExport = prefs[Keys.DIRTY_SINCE_EXPORT] ?: false,
            isDarkTheme = prefs[Keys.IS_DARK_THEME] ?: true,
        )
    }

    suspend fun markDirty() {
        context.syncPrefsDataStore.edit { prefs ->
            prefs[Keys.DIRTY_SINCE_EXPORT] = true
        }
    }

    suspend fun markExported(timestampMillis: Long = System.currentTimeMillis()) {
        context.syncPrefsDataStore.edit { prefs ->
            prefs[Keys.LAST_EXPORTED_AT] = timestampMillis
            prefs[Keys.DIRTY_SINCE_EXPORT] = false
        }
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        context.syncPrefsDataStore.edit { prefs ->
            prefs[Keys.IS_DARK_THEME] = isDark
        }
    }
}
