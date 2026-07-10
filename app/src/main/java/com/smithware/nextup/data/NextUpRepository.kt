package com.smithware.nextup.data

import kotlinx.coroutines.flow.Flow

class NextUpRepository(
    private val dao: NextUpDao,
    private val settingsStore: SettingsStore
) {
    val items: Flow<List<MediaItem>> = dao.observeItems()
    val mediaLists: Flow<List<MediaList>> = dao.observeLists()
    val listItems: Flow<List<MediaListItem>> = dao.observeListItems()
    val notes: Flow<List<MediaNote>> = dao.observeNotes()
    val settings: Flow<AppSettings> = settingsStore.settings

    suspend fun itemsSnapshot(): List<MediaItem> = dao.itemsSnapshot()
    suspend fun add(item: MediaItem) = dao.insert(item)
    suspend fun update(item: MediaItem) = dao.update(item)
    suspend fun delete(item: MediaItem) = dao.delete(item)
    suspend fun addList(list: MediaList) = dao.insertList(list)
    suspend fun updateList(list: MediaList) = dao.updateList(list)
    suspend fun addToList(listId: Long, mediaItemId: Long, note: String = "") =
        dao.insertListItem(MediaListItem(listId = listId, mediaItemId = mediaItemId, customNote = note, position = dao.nextListPosition(listId)))
    suspend fun updateListItem(item: MediaListItem) = dao.updateListItem(item)
    suspend fun removeFromList(listId: Long, mediaItemId: Long) = dao.removeListItem(listId, mediaItemId)
    suspend fun addNote(note: MediaNote) = dao.insertNote(note)
    suspend fun updateNote(note: MediaNote) = dao.updateNote(note)
    suspend fun deleteNote(note: MediaNote) = dao.deleteNote(note)
    suspend fun setDefaultStatus(status: ItemStatus) = settingsStore.setDefaultStatus(status)
    suspend fun setDefaultPriority(priority: Priority) = settingsStore.setDefaultPriority(priority)
    suspend fun setIncludeArchivedInStats(include: Boolean) = settingsStore.setIncludeArchivedInStats(include)
    suspend fun setMockPremiumEnabled(enabled: Boolean) = settingsStore.setMockPremiumEnabled(enabled)
    suspend fun setRemindersEnabled(enabled: Boolean) = settingsStore.setRemindersEnabled(enabled)
    suspend fun setReminderFrequency(frequency: ReminderFrequency) = settingsStore.setReminderFrequency(frequency)
    suspend fun setMaxRemindersPerWeek(max: Int) = settingsStore.setMaxRemindersPerWeek(max)
    suspend fun setQuietHours(start: Int, end: Int) = settingsStore.setQuietHours(start, end)
    suspend fun setReminderTone(tone: ReminderTone) = settingsStore.setReminderTone(tone)
    suspend fun setReminderTypeEnabled(type: ReminderType, enabled: Boolean) = settingsStore.setReminderTypeEnabled(type, enabled)
    suspend fun recordReminderSent(now: Long, weekStartedAt: Long, count: Int) = settingsStore.recordReminderSent(now, weekStartedAt, count)
}
