package com.smithware.nextup.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore("nextup_settings")

class SettingsStore(private val context: Context) {
    private val defaultStatusKey = stringPreferencesKey("default_status")
    private val defaultPriorityKey = stringPreferencesKey("default_priority")
    private val includeArchivedKey = booleanPreferencesKey("include_archived_stats")
    private val mockPremiumEnabledKey = booleanPreferencesKey("mock_premium_enabled")
    private val remindersEnabledKey = booleanPreferencesKey("reminders_enabled")
    private val reminderFrequencyKey = stringPreferencesKey("reminder_frequency")
    private val maxRemindersPerWeekKey = intPreferencesKey("max_reminders_per_week")
    private val quietHoursStartKey = intPreferencesKey("quiet_hours_start")
    private val quietHoursEndKey = intPreferencesKey("quiet_hours_end")
    private val reminderToneKey = stringPreferencesKey("reminder_tone")
    private val reminderTypesKey = stringPreferencesKey("reminder_types")
    private val remindersSentThisWeekKey = intPreferencesKey("reminders_sent_this_week")
    private val reminderWeekStartedAtKey = longPreferencesKey("reminder_week_started_at")
    private val lastReminderAtKey = longPreferencesKey("last_reminder_at")

    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            defaultStatus = prefs[defaultStatusKey]?.let { runCatching { enumValueOf<ItemStatus>(it) }.getOrNull() }
                ?: ItemStatus.Backlog,
            defaultPriority = prefs[defaultPriorityKey]?.let { runCatching { enumValueOf<Priority>(it) }.getOrNull() }
                ?: Priority.Normal,
            includeArchivedInStats = prefs[includeArchivedKey] ?: false,
            mockPremiumEnabled = prefs[mockPremiumEnabledKey] ?: false,
            remindersEnabled = prefs[remindersEnabledKey] ?: false,
            reminderFrequency = prefs[reminderFrequencyKey]?.let { runCatching { enumValueOf<ReminderFrequency>(it) }.getOrNull() }
                ?: ReminderFrequency.TwiceWeekly,
            maxRemindersPerWeek = (prefs[maxRemindersPerWeekKey] ?: 2).coerceIn(1, 7),
            quietHoursStart = (prefs[quietHoursStartKey] ?: 21).coerceIn(0, 23),
            quietHoursEnd = (prefs[quietHoursEndKey] ?: 8).coerceIn(0, 23),
            reminderTone = prefs[reminderToneKey]?.let { runCatching { enumValueOf<ReminderTone>(it) }.getOrNull() }
                ?: ReminderTone.Gentle,
            reminderTypes = prefs[reminderTypesKey]
                ?.split(",")
                ?.mapNotNull { runCatching { enumValueOf<ReminderType>(it) }.getOrNull() }
                ?.toSet()
                ?.takeIf { it.isNotEmpty() }
                ?: AppSettings().reminderTypes,
            remindersSentThisWeek = (prefs[remindersSentThisWeekKey] ?: 0).coerceAtLeast(0),
            reminderWeekStartedAt = prefs[reminderWeekStartedAtKey] ?: 0,
            lastReminderAt = prefs[lastReminderAtKey] ?: 0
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

    suspend fun setMockPremiumEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[mockPremiumEnabledKey] = enabled }
    }

    suspend fun setRemindersEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[remindersEnabledKey] = enabled }
    }

    suspend fun setReminderFrequency(frequency: ReminderFrequency) {
        context.settingsDataStore.edit { it[reminderFrequencyKey] = frequency.name }
    }

    suspend fun setMaxRemindersPerWeek(max: Int) {
        context.settingsDataStore.edit { it[maxRemindersPerWeekKey] = max.coerceIn(1, 7) }
    }

    suspend fun setQuietHours(start: Int, end: Int) {
        context.settingsDataStore.edit {
            it[quietHoursStartKey] = start.coerceIn(0, 23)
            it[quietHoursEndKey] = end.coerceIn(0, 23)
        }
    }

    suspend fun setReminderTone(tone: ReminderTone) {
        context.settingsDataStore.edit { it[reminderToneKey] = tone.name }
    }

    suspend fun setReminderTypeEnabled(type: ReminderType, enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            val current = prefs[reminderTypesKey]
                ?.split(",")
                ?.mapNotNull { runCatching { enumValueOf<ReminderType>(it) }.getOrNull() }
                ?.toMutableSet()
                ?: AppSettings().reminderTypes.toMutableSet()
            if (enabled) current += type else current -= type
            prefs[reminderTypesKey] = current.joinToString(",") { it.name }
        }
    }

    suspend fun recordReminderSent(now: Long, weekStartedAt: Long, count: Int) {
        context.settingsDataStore.edit {
            it[lastReminderAtKey] = now
            it[reminderWeekStartedAtKey] = weekStartedAt
            it[remindersSentThisWeekKey] = count.coerceAtLeast(0)
        }
    }
}
