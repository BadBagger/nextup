package com.smithware.nextup

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smithware.nextup.data.AppSettings
import com.smithware.nextup.data.ItemStatus
import com.smithware.nextup.data.MediaItem
import com.smithware.nextup.data.MediaType
import com.smithware.nextup.data.NextUpDatabase
import com.smithware.nextup.data.NextUpRepository
import com.smithware.nextup.data.PickerFilters
import com.smithware.nextup.data.PickerMood
import com.smithware.nextup.data.PickerPriorityMode
import com.smithware.nextup.data.PickerStatusMode
import com.smithware.nextup.data.PickerTime
import com.smithware.nextup.data.Priority
import com.smithware.nextup.data.QueueFilters
import com.smithware.nextup.data.QueueSort
import com.smithware.nextup.data.SettingsStore
import com.smithware.nextup.data.SmartPick
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.min
import kotlin.random.Random

data class NextUpStats(
    val backlogCount: Int = 0,
    val inProgressCount: Int = 0,
    val finishedThisMonth: Int = 0,
    val totalCount: Int = 0,
    val favorites: Int = 0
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
    val stats: NextUpStats = NextUpStats()
)

class NextUpViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = NextUpRepository(
        NextUpDatabase.get(application).dao(),
        SettingsStore(application)
    )

    private val filters = MutableStateFlow(QueueFilters())
    private val pickerFilters = MutableStateFlow(PickerFilters())
    private val pickerSpin = MutableStateFlow(0)

    val uiState: StateFlow<NextUpUiState> = combine(
        repository.items,
        filters,
        repository.settings,
        pickerFilters,
        pickerSpin
    ) { items, activeFilters, settings, activePickerFilters, spin ->
        val visibleItems = if (settings.includeArchivedInStats) items else items.filterNot { it.archived }
        val filtered = applyFilters(visibleItems, activeFilters)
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
            smartPick = chooseSmartPick(visibleItems, activePickerFilters, spin),
            stats = buildStats(visibleItems)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NextUpUiState())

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
        progress: String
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
                    length = length.toIntOrNull(),
                    progress = progress.trim(),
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

    private fun applyFilters(items: List<MediaItem>, filters: QueueFilters): List<MediaItem> {
        val searched = filters.search.trim().lowercase()
        val mood = filters.mood.trim().lowercase()
        return items
            .asSequence()
            .filter { filters.mediaType == null || it.mediaType == filters.mediaType }
            .filter { filters.status == null || it.status == filters.status }
            .filter { filters.priority == null || it.priority == filters.priority }
            .filter { mood.isEmpty() || it.moodTags.any { tag -> tag.lowercase().contains(mood) } }
            .filter {
                searched.isEmpty() ||
                    it.title.lowercase().contains(searched) ||
                    it.source.lowercase().contains(searched) ||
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
        val monthStart = LocalDate.now(zone).withDayOfMonth(1)
        return NextUpStats(
            backlogCount = items.count { it.status == ItemStatus.Backlog },
            inProgressCount = items.count { it.status == ItemStatus.InProgress },
            finishedThisMonth = items.count {
                it.status == ItemStatus.Finished &&
                    (it.dateFinished ?: it.dateAdded).let { millis ->
                        Instant.ofEpochMilli(millis).atZone(zone).toLocalDate() >= monthStart
                    }
            },
            totalCount = items.size,
            favorites = items.count { it.favorite }
        )
    }

    private fun splitTags(value: String): List<String> =
        value.split(",", "#").map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    private fun pickerMediaLabel(type: MediaType): String =
        if (type == MediaType.TvShow) "Show" else type.label
}
