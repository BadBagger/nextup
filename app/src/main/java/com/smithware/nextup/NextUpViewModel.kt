package com.smithware.nextup

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smithware.nextup.data.AppSettings
import com.smithware.nextup.data.ItemStatus
import com.smithware.nextup.data.ListFilters
import com.smithware.nextup.data.MediaItem
import com.smithware.nextup.data.MediaCollection
import com.smithware.nextup.data.MediaList
import com.smithware.nextup.data.MediaListItem
import com.smithware.nextup.data.MediaNote
import com.smithware.nextup.data.MediaType
import com.smithware.nextup.data.NextUpDatabase
import com.smithware.nextup.data.NoteType
import com.smithware.nextup.data.NextUpRepository
import com.smithware.nextup.data.PickerFilters
import com.smithware.nextup.data.PickerMood
import com.smithware.nextup.data.PickerPriorityMode
import com.smithware.nextup.data.PickerStatusMode
import com.smithware.nextup.data.PickerTime
import com.smithware.nextup.data.ProgressType
import com.smithware.nextup.data.Priority
import com.smithware.nextup.data.QueueFilters
import com.smithware.nextup.data.QueueSort
import com.smithware.nextup.data.RecommendationFilter
import com.smithware.nextup.data.RecommendationSourceType
import com.smithware.nextup.data.ReminderFrequency
import com.smithware.nextup.data.ReminderTone
import com.smithware.nextup.data.ReminderType
import com.smithware.nextup.data.SettingsStore
import com.smithware.nextup.data.SmartPick
import com.smithware.nextup.data.metadata.LocalManualMetadataProvider
import com.smithware.nextup.data.metadata.MediaMetadata
import com.smithware.nextup.data.metadata.MediaMetadataRepository
import com.smithware.nextup.data.metadata.MetadataSearchQuery
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.min
import kotlin.random.Random

data class NextUpStats(
    val backlogCount: Int = 0,
    val inProgressCount: Int = 0,
    val finishedThisWeek: Int = 0,
    val finishedThisMonth: Int = 0,
    val finishedThisYear: Int = 0,
    val totalCount: Int = 0,
    val favorites: Int = 0,
    val finishedByMediaType: Map<MediaType, Int> = emptyMap(),
    val mostCommonMediaType: MediaType? = null,
    val oldestBacklogItem: MediaItem? = null,
    val oldestBacklogAgeDays: Long = 0,
    val highPriorityBacklogItems: List<MediaItem> = emptyList(),
    val droppedCount: Int = 0,
    val averageRating: Double? = null,
    val completionStreakDays: Int = 0,
    val insightCards: List<String> = emptyList()
)

data class NextUpUiState(
    val items: List<MediaItem> = emptyList(),
    val filters: QueueFilters = QueueFilters(),
    val settings: AppSettings = AppSettings(),
    val filteredItems: List<MediaItem> = emptyList(),
    val continueItems: List<MediaItem> = emptyList(),
    val recentlyAdded: List<MediaItem> = emptyList(),
    val finishedItems: List<MediaItem> = emptyList(),
    val lists: Map<MediaType, List<MediaItem>> = emptyMap(),
    val nextRecommendation: MediaItem? = null,
    val pickerFilters: PickerFilters = PickerFilters(),
    val smartPick: SmartPick? = null,
    val mediaLists: List<MediaList> = emptyList(),
    val collections: List<MediaCollection> = emptyList(),
    val selectedListId: Long? = null,
    val selectedCollection: MediaCollection? = null,
    val listFilters: ListFilters = ListFilters(),
    val itemListIds: Map<Long, Set<Long>> = emptyMap(),
    val notesByItem: Map<Long, List<MediaNote>> = emptyMap(),
    val freeListLimitReached: Boolean = false,
    val metadataResults: List<MediaMetadata> = emptyList(),
    val metadataMessage: String = "",
    val stats: NextUpStats = NextUpStats()
)

private data class LibraryState(
    val items: List<MediaItem> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val mediaLists: List<MediaList> = emptyList(),
    val listItems: List<MediaListItem> = emptyList(),
    val notes: List<MediaNote> = emptyList()
)

private data class ListScreenState(
    val selectedListId: Long? = null,
    val filters: ListFilters = ListFilters()
)

private data class ScreenSupportState(
    val listScreen: ListScreenState = ListScreenState(),
    val metadataResults: List<MediaMetadata> = emptyList(),
    val metadataMessage: String = ""
)

class NextUpViewModel(application: Application) : AndroidViewModel(application) {
    private val freeListLimit = 12
    private val metadataRepository: MediaMetadataRepository = LocalManualMetadataProvider()
    private val repository = NextUpRepository(
        NextUpDatabase.get(application).dao(),
        SettingsStore(application)
    )

    private val filters = MutableStateFlow(QueueFilters())
    private val pickerFilters = MutableStateFlow(PickerFilters())
    private val pickerSpin = MutableStateFlow(0)
    private val selectedListId = MutableStateFlow<Long?>(null)
    private val listFilters = MutableStateFlow(ListFilters())
    private val metadataResults = MutableStateFlow<List<MediaMetadata>>(emptyList())
    private val metadataMessage = MutableStateFlow("")

    private val libraryState = combine(
        repository.items,
        repository.settings,
        repository.mediaLists,
        repository.listItems,
        repository.notes
    ) { items, settings, mediaLists, listItems, notes ->
        LibraryState(items, settings, mediaLists, listItems, notes)
    }

    private val listScreenState = combine(selectedListId, listFilters) { selected, filters ->
        ListScreenState(selected, filters)
    }

    private val screenSupportState = combine(
        listScreenState,
        metadataResults,
        metadataMessage
    ) { listScreen, metadataMatches, metadataStatus ->
        ScreenSupportState(listScreen, metadataMatches, metadataStatus)
    }

    val uiState: StateFlow<NextUpUiState> = combine(
        libraryState,
        filters,
        pickerFilters,
        pickerSpin,
        screenSupportState
    ) { library, activeFilters, activePickerFilters, spin, support ->
        val items = library.items
        val settings = library.settings
        val visibleItems = if (settings.includeArchivedInStats) items else items.filterNot { it.archived }
        val effectiveFilters = if (settings.mockPremiumEnabled) {
            activeFilters
        } else {
            activeFilters.copy(recommendationFilter = RecommendationFilter.Anything, mood = "")
        }
        val filtered = applyFilters(visibleItems, effectiveFilters)
        val collections = buildCollections(library.mediaLists, library.listItems, visibleItems, support.listScreen.filters)
        val selectedCollection = collections.firstOrNull { it.list.id == support.listScreen.selectedListId }
        val effectivePickerFilters = if (settings.mockPremiumEnabled) {
            activePickerFilters
        } else {
            activePickerFilters.copy(
                time = PickerTime.NoLimit,
                mood = null,
                priorityMode = PickerPriorityMode.Anything,
                statusMode = PickerStatusMode.Backlog
            )
        }
        NextUpUiState(
            items = visibleItems,
            filters = activeFilters,
            settings = settings,
            filteredItems = filtered,
            continueItems = visibleItems
                .filter { it.status == ItemStatus.InProgress || it.status == ItemStatus.Paused }
                .sortedWith(compareByDescending<MediaItem> { it.favorite }.thenByDescending { it.priority.weight })
                .take(6),
            recentlyAdded = visibleItems.sortedByDescending { it.dateAdded }.take(6),
            finishedItems = visibleItems.filter { it.status == ItemStatus.Finished }.sortedByDescending { it.dateFinished ?: it.dateAdded },
            lists = visibleItems.groupBy { it.mediaType }.toSortedMap(compareBy { it.label }),
            nextRecommendation = chooseNext(visibleItems),
            pickerFilters = activePickerFilters,
            smartPick = chooseSmartPick(visibleItems, effectivePickerFilters, spin),
            mediaLists = library.mediaLists,
            collections = collections,
            selectedListId = support.listScreen.selectedListId,
            selectedCollection = selectedCollection,
            listFilters = support.listScreen.filters,
            itemListIds = library.listItems.groupBy { it.mediaItemId }.mapValues { entry -> entry.value.map { it.listId }.toSet() },
            notesByItem = library.notes.groupBy { it.mediaItemId },
            freeListLimitReached = !settings.mockPremiumEnabled && library.mediaLists.count { !it.archived } >= freeListLimit,
            metadataResults = support.metadataResults,
            metadataMessage = support.metadataMessage,
            stats = buildStats(visibleItems)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NextUpUiState())

    init {
        viewModelScope.launch {
            repository.settings.collect { settings ->
                if (settings.remindersEnabled) {
                    ReminderScheduler.scheduleNext(getApplication(), settings)
                } else {
                    ReminderScheduler.cancel(getApplication())
                }
            }
        }
    }

    fun addItem(
        title: String,
        mediaType: MediaType,
        status: ItemStatus,
        priority: Priority,
        source: String,
        notes: String,
        genreTags: String,
        moodTags: String,
        length: String,
        progress: String,
        progressType: ProgressType,
        totalProgress: String,
        progressLabel: String,
        recommendedBy: String,
        recommendationSourceType: RecommendationSourceType,
        sourceLink: String,
        sourceNote: String
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        viewModelScope.launch {
            repository.add(
                MediaItem(
                    title = cleanTitle,
                    mediaType = mediaType,
                    status = status,
                    priority = priority,
                    source = source.trim(),
                    notes = notes.trim(),
                    genreTags = splitTags(genreTags),
                    moodTags = splitTags(moodTags),
                    recommendationSource = recommendedBy.trim(),
                    recommendedBy = recommendedBy.trim(),
                    recommendationSourceType = recommendationSourceType,
                    sourceLink = sourceLink.trim(),
                    sourceNote = sourceNote.trim(),
                    length = length.toIntOrNull(),
                    progress = progress.trim(),
                    progressType = progressType,
                    currentProgress = progress.toIntOrNull() ?: 0,
                    totalProgress = totalProgress.toIntOrNull() ?: 0,
                    progressLabel = progressLabel.trim(),
                    lastUpdated = if (progress.isNotBlank() || progressLabel.isNotBlank()) System.currentTimeMillis() else 0,
                    dateStarted = if (status == ItemStatus.InProgress) System.currentTimeMillis() else null,
                    dateFinished = if (status == ItemStatus.Finished) System.currentTimeMillis() else null
                )
            )
        }
    }

    fun updateStatus(item: MediaItem, status: ItemStatus) {
        viewModelScope.launch {
            repository.update(
                item.copy(
                    status = status,
                    dateStarted = item.dateStarted ?: if (status == ItemStatus.InProgress) System.currentTimeMillis() else null,
                    dateFinished = if (status == ItemStatus.Finished) System.currentTimeMillis() else item.dateFinished
                )
            )
        }
    }

    fun toggleFavorite(item: MediaItem) {
        viewModelScope.launch { repository.update(item.copy(favorite = !item.favorite)) }
    }

    fun archive(item: MediaItem) {
        viewModelScope.launch { repository.update(item.copy(archived = true)) }
    }

    fun createList(name: String, description: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty() || uiState.value.freeListLimitReached) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val activeCount = uiState.value.mediaLists.count { !it.archived }
            val id = repository.addList(
                MediaList(
                    name = cleanName,
                    description = description.trim(),
                    createdAt = now,
                    updatedAt = now,
                    sortOrder = activeCount
                )
            )
            selectedListId.value = id
        }
    }

    fun selectList(listId: Long?) {
        selectedListId.value = listId
    }

    fun renameList(list: MediaList, name: String, description: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        viewModelScope.launch {
            repository.updateList(list.copy(name = cleanName, description = description.trim(), updatedAt = System.currentTimeMillis()))
        }
    }

    fun toggleListPinned(list: MediaList) {
        viewModelScope.launch { repository.updateList(list.copy(pinned = !list.pinned, updatedAt = System.currentTimeMillis())) }
    }

    fun archiveList(list: MediaList) {
        viewModelScope.launch {
            repository.updateList(list.copy(archived = true, updatedAt = System.currentTimeMillis()))
            if (selectedListId.value == list.id) selectedListId.value = null
        }
    }

    fun setListMediaTypeFilter(mediaType: MediaType?) {
        listFilters.value = listFilters.value.copy(mediaType = mediaType)
    }

    fun setListStatusFilter(status: ItemStatus?) {
        listFilters.value = listFilters.value.copy(status = status)
    }

    fun addItemToList(item: MediaItem, list: MediaList, note: String = "") {
        viewModelScope.launch { repository.addToList(list.id, item.id, note.trim()) }
    }

    fun removeItemFromList(item: MediaItem, list: MediaList) {
        viewModelScope.launch { repository.removeFromList(list.id, item.id) }
    }

    fun updateListItemNote(listItem: MediaListItem, note: String) {
        viewModelScope.launch { repository.updateListItem(listItem.copy(customNote = note.trim())) }
    }

    fun moveListItem(collection: MediaCollection, listItem: MediaListItem, delta: Int) {
        val ordered = collection.items.map { it.first }.sortedBy { it.position }
        val index = ordered.indexOfFirst { it.mediaItemId == listItem.mediaItemId }
        val targetIndex = (index + delta).coerceIn(0, ordered.lastIndex)
        if (index < 0 || index == targetIndex) return
        val target = ordered[targetIndex]
        viewModelScope.launch {
            repository.updateListItem(listItem.copy(position = target.position))
            repository.updateListItem(target.copy(position = listItem.position))
        }
    }

    fun startItem(item: MediaItem) {
        updateStatus(item, ItemStatus.InProgress)
    }

    fun saveForLater(item: MediaItem) {
        viewModelScope.launch { repository.update(item.copy(lastIgnoredAt = System.currentTimeMillis())) }
    }

    fun pickAnother(item: MediaItem) {
        saveForLater(item)
        pickerSpin.value = pickerSpin.value + 1
    }

    fun setSearch(search: String) {
        filters.value = filters.value.copy(search = search)
    }

    fun setMediaType(mediaType: MediaType?) {
        filters.value = filters.value.copy(mediaType = mediaType)
    }

    fun setStatus(status: ItemStatus?) {
        filters.value = filters.value.copy(status = status)
    }

    fun setPriority(priority: Priority?) {
        filters.value = filters.value.copy(priority = priority)
    }

    fun setRecommendationFilter(filter: RecommendationFilter) {
        filters.value = filters.value.copy(recommendationFilter = filter)
    }

    fun setMood(mood: String) {
        filters.value = filters.value.copy(mood = mood)
    }

    fun setSort(sort: QueueSort) {
        filters.value = filters.value.copy(sort = sort)
    }

    fun setPickerMediaType(mediaType: MediaType?) {
        pickerFilters.value = pickerFilters.value.copy(mediaType = mediaType)
    }

    fun setPickerTime(time: PickerTime) {
        pickerFilters.value = pickerFilters.value.copy(time = time)
    }

    fun setPickerMood(mood: PickerMood?) {
        pickerFilters.value = pickerFilters.value.copy(mood = mood)
    }

    fun setPickerPriorityMode(mode: PickerPriorityMode) {
        pickerFilters.value = pickerFilters.value.copy(priorityMode = mode)
    }

    fun setPickerStatusMode(mode: PickerStatusMode) {
        pickerFilters.value = pickerFilters.value.copy(statusMode = mode)
    }

    fun updateDefaultStatus(status: ItemStatus) {
        viewModelScope.launch { repository.setDefaultStatus(status) }
    }

    fun updateDefaultPriority(priority: Priority) {
        viewModelScope.launch { repository.setDefaultPriority(priority) }
    }

    fun updateIncludeArchived(include: Boolean) {
        viewModelScope.launch { repository.setIncludeArchivedInStats(include) }
    }

    fun updateMockPremium(enabled: Boolean) {
        viewModelScope.launch { repository.setMockPremiumEnabled(enabled) }
    }

    fun updateRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setRemindersEnabled(enabled) }
    }

    fun updateReminderFrequency(frequency: ReminderFrequency) {
        viewModelScope.launch { repository.setReminderFrequency(frequency) }
    }

    fun updateMaxRemindersPerWeek(max: Int) {
        viewModelScope.launch { repository.setMaxRemindersPerWeek(max) }
    }

    fun updateQuietHours(start: Int, end: Int) {
        viewModelScope.launch { repository.setQuietHours(start, end) }
    }

    fun updateReminderTone(tone: ReminderTone) {
        viewModelScope.launch { repository.setReminderTone(tone) }
    }

    fun updateReminderType(type: ReminderType, enabled: Boolean) {
        viewModelScope.launch { repository.setReminderTypeEnabled(type, enabled) }
    }

    fun sendTestReminder() {
        ReminderNotifier.sendTestReminder(getApplication(), uiState.value.items, uiState.value.settings)
    }

    fun searchMetadata(title: String, mediaType: MediaType) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            metadataResults.value = emptyList()
            metadataMessage.value = "Enter a title first. Manual entry still works."
            return
        }
        viewModelScope.launch {
            val results = runCatching {
                metadataRepository.search(MetadataSearchQuery(cleanTitle, mediaType))
            }.getOrElse {
                emptyList()
            }
            metadataResults.value = results
            metadataMessage.value = if (results.isEmpty()) {
                "No local metadata match. Save manually or edit fields yourself."
            } else {
                "Local metadata ready. You can edit any imported field later."
            }
        }
    }

    fun clearMetadataResults() {
        metadataResults.value = emptyList()
        metadataMessage.value = ""
    }

    fun applyMetadata(item: MediaItem, metadata: MediaMetadata) {
        viewModelScope.launch {
            repository.update(item.withMetadata(metadata))
        }
    }

    fun updateManualMetadata(
        item: MediaItem,
        title: String,
        year: Int,
        creator: String,
        description: String,
        posterImage: String,
        genre: String,
        runtime: Int,
        externalIds: String,
        sourceProvider: String
    ) {
        viewModelScope.launch {
            repository.update(
                item.copy(
                    metadataTitle = title.trim(),
                    metadataYear = year.coerceAtLeast(0),
                    metadataCreator = creator.trim(),
                    metadataDescription = description.trim(),
                    metadataPosterImage = posterImage.trim(),
                    metadataGenre = genre.trim(),
                    metadataRuntime = runtime.coerceAtLeast(0),
                    metadataExternalIds = splitTags(externalIds),
                    metadataSourceProvider = sourceProvider.trim().ifBlank { "Manual correction" },
                    metadataLastRefreshed = System.currentTimeMillis()
                )
            )
        }
    }

    private fun applyFilters(items: List<MediaItem>, filters: QueueFilters): List<MediaItem> {
        val searched = filters.search.trim().lowercase()
        val mood = filters.mood.trim().lowercase()
        return items
            .asSequence()
            .filter { filters.mediaType == null || it.mediaType == filters.mediaType }
            .filter { filters.status == null || it.status == filters.status }
            .filter { filters.priority == null || it.priority == filters.priority }
            .filter { matchesRecommendationFilter(it, filters.recommendationFilter) }
            .filter { mood.isEmpty() || it.moodTags.any { tag -> tag.lowercase().contains(mood) } }
            .filter {
                searched.isEmpty() ||
                    it.title.lowercase().contains(searched) ||
                    it.source.lowercase().contains(searched) ||
                    it.recommendedBy.lowercase().contains(searched) ||
                    it.sourceNote.lowercase().contains(searched) ||
                    it.notes.lowercase().contains(searched) ||
                    it.genreTags.any { tag -> tag.lowercase().contains(searched) }
            }
            .toList()
            .let { sorted ->
                when (filters.sort) {
                    QueueSort.DateAdded -> sorted.sortedByDescending { it.dateAdded }
                    QueueSort.Priority -> sorted.sortedWith(compareByDescending<MediaItem> { it.priority.weight }.thenByDescending { it.dateAdded })
                    QueueSort.Title -> sorted.sortedBy { it.title.lowercase() }
                    QueueSort.MediaType -> sorted.sortedWith(compareBy<MediaItem> { it.mediaType.label }.thenBy { it.title.lowercase() })
                    QueueSort.Shortest -> sorted.sortedWith(compareBy<MediaItem> { it.length ?: Int.MAX_VALUE }.thenBy { it.title.lowercase() })
                    QueueSort.Longest -> sorted.sortedWith(compareByDescending<MediaItem> { it.length ?: -1 }.thenBy { it.title.lowercase() })
                }
            }
    }

    private fun chooseNext(items: List<MediaItem>): MediaItem? =
        items.filter { it.status == ItemStatus.Backlog || it.status == ItemStatus.Wishlist || it.status == ItemStatus.RewatchReread }
            .sortedWith(compareByDescending<MediaItem> { it.favorite }.thenByDescending { it.priority.weight }.thenBy { it.dateAdded })
            .firstOrNull()

    private fun buildCollections(
        lists: List<MediaList>,
        memberships: List<MediaListItem>,
        items: List<MediaItem>,
        filters: ListFilters
    ): List<MediaCollection> {
        val itemsById = items.associateBy { it.id }
        val membershipByList = memberships.groupBy { it.listId }
        return lists
            .filterNot { it.archived }
            .map { list ->
                val collectionItems = membershipByList[list.id].orEmpty()
                    .mapNotNull { membership -> itemsById[membership.mediaItemId]?.let { membership to it } }
                    .filter { (_, item) -> filters.mediaType == null || item.mediaType == filters.mediaType }
                    .filter { (_, item) -> filters.status == null || item.status == filters.status }
                    .sortedWith(compareBy<Pair<MediaListItem, MediaItem>> { it.first.position }.thenBy { it.first.addedAt })
                MediaCollection(list, collectionItems)
            }
            .sortedWith(compareByDescending<MediaCollection> { it.list.pinned }.thenBy { it.list.sortOrder }.thenByDescending { it.list.updatedAt })
    }

    private fun chooseSmartPick(items: List<MediaItem>, filters: PickerFilters, spin: Int): SmartPick? {
        val candidates = items
            .filterNot { it.archived }
            .filter { filters.mediaType == null || it.mediaType == filters.mediaType }
            .filter { matchesPickerStatus(it, filters.statusMode) }
            .filter { filters.priorityMode != PickerPriorityMode.HighOnly || it.priority == Priority.High || it.priority == Priority.Urgent }
            .filter { fitsHardTimeLimit(it, filters.time) }

        if (candidates.isEmpty()) return null

        if (filters.priorityMode == PickerPriorityMode.Random) {
            val random = Random(System.currentTimeMillis() + spin)
            return scorePick(candidates.random(random), filters)
        }

        val scored = candidates.map { scorePick(it, filters) }
        return when (filters.priorityMode) {
            PickerPriorityMode.OldestSaved -> scored.maxWithOrNull(compareBy<SmartPick> { ageDays(it.item) }.thenBy { it.score })
            else -> scored.maxByOrNull { it.score }
        }
    }

    private fun scorePick(item: MediaItem, filters: PickerFilters): SmartPick {
        val reasons = mutableListOf<String>()
        var score = 0

        val priorityPoints = item.priority.weight * 12
        score += priorityPoints
        if (item.priority == Priority.High || item.priority == Priority.Urgent) reasons += "high priority"

        val agePoints = min(ageDays(item).toInt(), 45)
        score += agePoints
        if (agePoints >= 14) reasons += "saved for a while"

        if (filters.mediaType == item.mediaType) {
            score += 18
            reasons += "matches your ${pickerMediaLabel(item.mediaType).lowercase()} preference"
        }

        filters.mood?.let { mood ->
            val matchesMood = item.moodTags.any { it.equals(mood.label, ignoreCase = true) } ||
                item.genreTags.any { it.equals(mood.label, ignoreCase = true) } ||
                item.notes.contains(mood.label, ignoreCase = true)
            if (matchesMood) {
                score += 24
                reasons += "matches your ${mood.label.lowercase()} mood"
            } else {
                score -= 8
            }
        }

        timeFitReason(item, filters.time)?.let {
            score += it.first
            reasons += it.second
        }

        if (item.status == ItemStatus.InProgress || item.status == ItemStatus.Paused) {
            score += 20
            reasons += "already in progress"
        }

        if (ignoredRecently(item)) {
            score -= 35
        }

        if (item.favorite) {
            score += 8
            reasons += "marked favorite"
        }

        val why = if (reasons.isEmpty()) {
            "Picked because it is a good fit for your current filters."
        } else {
            "Picked because it is ${reasons.distinct().joinToString(", ")}."
        }

        return SmartPick(item, why, score)
    }

    private fun matchesPickerStatus(item: MediaItem, mode: PickerStatusMode): Boolean =
        when (mode) {
            PickerStatusMode.Backlog -> item.status == ItemStatus.Backlog || item.status == ItemStatus.Wishlist
            PickerStatusMode.ContinueInProgress -> item.status == ItemStatus.InProgress || item.status == ItemStatus.Paused
            PickerStatusMode.RewatchReread -> item.status == ItemStatus.RewatchReread
        }

    private fun fitsHardTimeLimit(item: MediaItem, time: PickerTime): Boolean {
        val length = item.length ?: return true
        return when (time) {
            PickerTime.TenMinutes, PickerTime.ThirtyMinutes, PickerTime.OneHour, PickerTime.TwoHours ->
                length <= (time.maxMinutes ?: Int.MAX_VALUE)
            PickerTime.WeekendBinge, PickerTime.NoLimit -> true
        }
    }

    private fun timeFitReason(item: MediaItem, time: PickerTime): Pair<Int, String>? {
        val length = item.length
        return when (time) {
            PickerTime.TenMinutes, PickerTime.ThirtyMinutes, PickerTime.OneHour, PickerTime.TwoHours -> {
                if (length == null) 2 to "can fit your time window"
                else 18 to "short enough for ${time.label}"
            }
            PickerTime.WeekendBinge -> if ((length ?: 0) >= 120 || item.mediaType in listOf(MediaType.TvShow, MediaType.Anime, MediaType.Manga, MediaType.Podcast)) {
                14 to "good for a weekend binge"
            } else {
                4 to "easy to queue for later"
            }
            PickerTime.NoLimit -> null
        }
    }

    private fun ignoredRecently(item: MediaItem): Boolean {
        if (item.lastIgnoredAt == 0L) return false
        val threeDaysMillis = 3L * 24L * 60L * 60L * 1000L
        return System.currentTimeMillis() - item.lastIgnoredAt < threeDaysMillis
    }

    private fun ageDays(item: MediaItem): Long {
        val oneDayMillis = 24L * 60L * 60L * 1000L
        return (System.currentTimeMillis() - item.dateAdded).coerceAtLeast(0L) / oneDayMillis
    }

    private fun buildStats(items: List<MediaItem>): NextUpStats {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val weekStart = today.minusDays(6)
        val monthStart = LocalDate.now(zone).withDayOfMonth(1)
        val yearStart = LocalDate.now(zone).withDayOfYear(1)
        val finishedItems = items.filter { it.status == ItemStatus.Finished }
        val backlogItems = items.filter { it.status == ItemStatus.Backlog || it.status == ItemStatus.Wishlist || it.status == ItemStatus.RewatchReread }
        val oldestBacklog = backlogItems.minByOrNull { it.dateAdded }
        val oldestAgeDays = oldestBacklog?.let { ageDays(it) } ?: 0
        val finishedByType = finishedItems.groupingBy { it.mediaType }.eachCount()
        val mostCommonType = items.groupingBy { it.mediaType }.eachCount().maxByOrNull { it.value }?.key
        val ratings = finishedItems.mapNotNull { it.rating }
        val finishedThisMonth = finishedItems.count { finishedOnOrAfter(it, monthStart, zone) }
        val inProgressCount = items.count { it.status == ItemStatus.InProgress }
        val insights = buildList {
            val moviesWaiting = backlogItems.count { it.mediaType == MediaType.Movie }
            if (moviesWaiting > 0) add("You have $moviesWaiting movies waiting.")
            oldestBacklog?.let {
                add("Your oldest saved item is from ${friendlyAge(oldestAgeDays)} ago.")
            }
            val booksThisMonth = finishedItems.count { it.mediaType == MediaType.Book && finishedOnOrAfter(it, monthStart, zone) }
            if (booksThisMonth > 0) add("You finished $booksThisMonth books this month.")
            if (inProgressCount > 0) add("You have $inProgressCount in-progress items.")
            if (inProgressCount >= 6) add("Maybe finish something before adding more.")
        }
        return NextUpStats(
            backlogCount = items.count { it.status == ItemStatus.Backlog },
            inProgressCount = inProgressCount,
            finishedThisWeek = finishedItems.count { finishedOnOrAfter(it, weekStart, zone) },
            finishedThisMonth = finishedThisMonth,
            finishedThisYear = finishedItems.count { finishedOnOrAfter(it, yearStart, zone) },
            totalCount = items.size,
            favorites = items.count { it.favorite },
            finishedByMediaType = finishedByType,
            mostCommonMediaType = mostCommonType,
            oldestBacklogItem = oldestBacklog,
            oldestBacklogAgeDays = oldestAgeDays,
            highPriorityBacklogItems = backlogItems
                .filter { it.priority == Priority.High || it.priority == Priority.Urgent }
                .sortedWith(compareByDescending<MediaItem> { it.priority.weight }.thenBy { it.dateAdded })
                .take(5),
            droppedCount = items.count { it.status == ItemStatus.Dropped },
            averageRating = ratings.takeIf { it.isNotEmpty() }?.average(),
            completionStreakDays = completionStreakDays(finishedItems, zone),
            insightCards = insights
        )
    }

    private fun finishedOnOrAfter(item: MediaItem, date: LocalDate, zone: ZoneId): Boolean =
        (item.dateFinished ?: item.dateAdded).let { millis ->
            Instant.ofEpochMilli(millis).atZone(zone).toLocalDate() >= date
        }

    private fun completionStreakDays(finishedItems: List<MediaItem>, zone: ZoneId): Int {
        val finishedDates = finishedItems
            .map { Instant.ofEpochMilli(it.dateFinished ?: it.dateAdded).atZone(zone).toLocalDate() }
            .toSet()
        var streak = 0
        var cursor = LocalDate.now(zone)
        while (cursor in finishedDates) {
            streak += 1
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    private fun friendlyAge(days: Long): String =
        when {
            days >= 365 -> "${days / 365} years"
            days >= 30 -> "${days / 30} months"
            days >= 7 -> "${days / 7} weeks"
            else -> "$days days"
        }

    fun updateProgress(
        item: MediaItem,
        progressType: ProgressType,
        currentProgress: Int,
        totalProgress: Int,
        progressLabel: String
    ) {
        val safeCurrent = currentProgress.coerceAtLeast(0)
        val safeTotal = totalProgress.coerceAtLeast(0)
        viewModelScope.launch {
            repository.update(
                item.copy(
                    progressType = progressType,
                    currentProgress = if (safeTotal > 0) safeCurrent.coerceAtMost(safeTotal) else safeCurrent,
                    totalProgress = safeTotal,
                    progressLabel = progressLabel.trim(),
                    progress = progressDisplay(
                        item.copy(
                            progressType = progressType,
                            currentProgress = if (safeTotal > 0) safeCurrent.coerceAtMost(safeTotal) else safeCurrent,
                            totalProgress = safeTotal,
                            progressLabel = progressLabel.trim()
                        )
                    ),
                    lastUpdated = System.currentTimeMillis(),
                    status = if (item.status == ItemStatus.Backlog || item.status == ItemStatus.Wishlist) ItemStatus.InProgress else item.status,
                    dateStarted = item.dateStarted ?: System.currentTimeMillis()
                )
            )
        }
    }

    fun adjustProgress(item: MediaItem, delta: Int) {
        val next = (item.currentProgress + delta).coerceAtLeast(0)
        updateProgress(item, item.progressType, next, item.totalProgress, item.progressLabel)
    }

    fun finishItem(
        item: MediaItem,
        rating: Int?,
        ratingScale: Int,
        reviewNote: String,
        reviewSpoiler: Boolean,
        wouldRecommend: Boolean,
        rewatchRereadSomeday: Boolean
    ) {
        val cleanReview = reviewNote.trim()
        viewModelScope.launch {
            repository.update(
                item.copy(
                    status = ItemStatus.Finished,
                    dateFinished = System.currentTimeMillis(),
                    rating = rating,
                    ratingScale = ratingScale.coerceIn(5, 10),
                    reviewNote = cleanReview,
                    notes = cleanReview.takeIf { it.isNotBlank() } ?: item.notes,
                    reviewSpoiler = reviewSpoiler,
                    wouldRecommend = wouldRecommend,
                    rewatchRereadSomeday = rewatchRereadSomeday,
                    currentProgress = if (item.totalProgress > 0) item.totalProgress else item.currentProgress,
                    lastUpdated = System.currentTimeMillis()
                )
            )
        }
    }

    fun updatePersonalReview(
        item: MediaItem,
        rating: Int?,
        ratingScale: Int,
        reviewNote: String,
        reviewSpoiler: Boolean,
        wouldRecommend: Boolean,
        rewatchRereadSomeday: Boolean,
        finishedDate: Long?
    ) {
        viewModelScope.launch {
            repository.update(
                item.copy(
                    rating = rating,
                    ratingScale = ratingScale.coerceIn(5, 10),
                    reviewNote = reviewNote.trim(),
                    reviewSpoiler = reviewSpoiler,
                    wouldRecommend = wouldRecommend,
                    rewatchRereadSomeday = rewatchRereadSomeday,
                    dateFinished = finishedDate
                )
            )
        }
    }

    fun addNote(item: MediaItem, type: NoteType, body: String, spoiler: Boolean) {
        val cleanBody = body.trim()
        if (cleanBody.isEmpty()) return
        viewModelScope.launch {
            repository.addNote(
                MediaNote(
                    mediaItemId = item.id,
                    noteType = type,
                    body = cleanBody,
                    spoiler = spoiler
                )
            )
        }
    }

    fun updateNote(note: MediaNote, type: NoteType, body: String, spoiler: Boolean) {
        val cleanBody = body.trim()
        if (cleanBody.isEmpty()) {
            deleteNote(note)
            return
        }
        viewModelScope.launch {
            repository.updateNote(
                note.copy(
                    noteType = type,
                    body = cleanBody,
                    spoiler = spoiler,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteNote(note: MediaNote) {
        viewModelScope.launch { repository.deleteNote(note) }
    }

    private fun splitTags(value: String): List<String> =
        value.split(",", "#").map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    private fun matchesRecommendationFilter(item: MediaItem, filter: RecommendationFilter): Boolean =
        when (filter) {
            RecommendationFilter.Anything -> true
            RecommendationFilter.Friend -> item.recommendationSourceType == RecommendationSourceType.Friend
            RecommendationFilter.Online -> item.recommendationSourceType in listOf(
                RecommendationSourceType.TikTok,
                RecommendationSourceType.YouTube,
                RecommendationSourceType.Reddit,
                RecommendationSourceType.Podcast,
                RecommendationSourceType.Article,
                RecommendationSourceType.AppWebsite
            )
            RecommendationFilter.PersonalFind -> item.recommendationSourceType == RecommendationSourceType.PersonalFind
        }

    private fun pickerMediaLabel(type: MediaType): String =
        if (type == MediaType.TvShow) "Show" else type.label

    private fun defaultProgressType(mediaType: MediaType): ProgressType =
        when (mediaType) {
            MediaType.TvShow, MediaType.Anime, MediaType.Podcast, MediaType.YouTube -> ProgressType.EpisodeCount
            MediaType.Book, MediaType.Audiobook, MediaType.Article -> ProgressType.PageNumber
            MediaType.Manga, MediaType.Comic -> ProgressType.ChapterNumber
            MediaType.Game -> ProgressType.Percent
            else -> ProgressType.Custom
        }
}

private fun MediaItem.withMetadata(metadata: MediaMetadata): MediaItem =
    copy(
        metadataTitle = metadata.title,
        metadataYear = metadata.year,
        metadataCreator = metadata.creator,
        metadataDescription = metadata.description,
        metadataPosterImage = metadata.posterImage,
        metadataGenre = metadata.genre,
        metadataRuntime = metadata.runtime,
        metadataExternalIds = metadata.externalIds,
        metadataSourceProvider = metadata.sourceProvider,
        metadataLastRefreshed = metadata.lastRefreshed,
        creator = creator.ifBlank { metadata.creator },
        genreTags = if (genreTags.isEmpty() && metadata.genre.isNotBlank()) {
            metadata.genre.split(",", "|").map { it.trim() }.filter { it.isNotEmpty() }
        } else {
            genreTags
        },
        length = length ?: metadata.runtime.takeIf { it > 0 },
        coverImage = coverImage.ifBlank { metadata.posterImage }
    )

fun progressRatio(item: MediaItem): Float =
    when {
        item.progressType == ProgressType.Percent -> item.currentProgress.coerceIn(0, 100) / 100f
        item.totalProgress > 0 -> (item.currentProgress.toFloat() / item.totalProgress.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }

fun progressDisplay(item: MediaItem): String =
    when (item.progressType) {
        ProgressType.Percent -> "${item.currentProgress.coerceIn(0, 100)} percent complete"
        ProgressType.EpisodeCount -> progressOf("Episode", item)
        ProgressType.SeasonEpisode -> item.progressLabel.ifBlank {
            val season = item.totalProgress.takeIf { it > 0 } ?: 1
            "Season $season, Episode ${item.currentProgress}"
        }
        ProgressType.PageNumber -> progressOf("Page", item)
        ProgressType.ChapterNumber -> progressOf("Chapter", item)
        ProgressType.VolumeNumber -> progressOf("Volume", item)
        ProgressType.HoursMinutes -> {
            val hours = item.currentProgress / 60
            val minutes = item.currentProgress % 60
            val current = if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
            if (item.totalProgress > 0) "$current of ${item.totalProgress / 60}h ${item.totalProgress % 60}m" else current
        }
        ProgressType.Custom -> item.progressLabel.ifBlank { item.progress.ifBlank { "Progress not set" } }
    }

private fun progressOf(label: String, item: MediaItem): String =
    if (item.totalProgress > 0) "$label ${item.currentProgress} of ${item.totalProgress}" else "$label ${item.currentProgress}"
