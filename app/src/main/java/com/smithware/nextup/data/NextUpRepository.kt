package com.smithware.nextup.data

import kotlinx.coroutines.flow.Flow

class NextUpRepository(
    private val dao: NextUpDao,
    private val settingsStore: SettingsStore
) {
    val items: Flow<List<MediaItem>> = dao.observeItems()
    val settings: Flow<AppSettings> = settingsStore.settings

    suspend fun add(item: MediaItem) = dao.insert(item)
    suspend fun update(item: MediaItem) = dao.update(item)
    suspend fun delete(item: MediaItem) = dao.delete(item)
    suspend fun setDefaultStatus(status: ItemStatus) = settingsStore.setDefaultStatus(status)
    suspend fun setDefaultPriority(priority: Priority) = settingsStore.setDefaultPriority(priority)
    suspend fun setIncludeArchivedInStats(include: Boolean) = settingsStore.setIncludeArchivedInStats(include)
}
