package com.smithware.nextup.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore("nextup_settings")

class SettingsStore(private val context: Context) {
    private val defaultStatusKey = stringPreferencesKey("default_status")
    private val defaultPriorityKey = stringPreferencesKey("default_priority")
    private val includeArchivedKey = booleanPreferencesKey("include_archived_stats")

    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            defaultStatus = prefs[defaultStatusKey]?.let { runCatching { enumValueOf<ItemStatus>(it) }.getOrNull() }
                ?: ItemStatus.Backlog,
            defaultPriority = prefs[defaultPriorityKey]?.let { runCatching { enumValueOf<Priority>(it) }.getOrNull() }
                ?: Priority.Normal,
            includeArchivedInStats = prefs[includeArchivedKey] ?: false
        )
    }

    suspend fun setDefaultStatus(status: ItemStatus) {
        context.settingsDataStore.edit { it[defaultStatusKey] = status.name }
    }

    suspend fun setDefaultPriority(priority: Priority) {
        context.settingsDataStore.edit { it[defaultPriorityKey] = priority.name }
    }

    suspend fun setIncludeArchivedInStats(include: Boolean) {
        context.settingsDataStore.edit { it[includeArchivedKey] = include }
    }
}
