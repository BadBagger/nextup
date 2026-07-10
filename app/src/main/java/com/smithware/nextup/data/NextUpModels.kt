package com.smithware.nextup.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo

enum class MediaType(val label: String) {
    Movie("Movie"),
    TvShow("TV Show"),
    Anime("Anime"),
    Book("Book"),
    Manga("Manga"),
    Comic("Comic"),
    Podcast("Podcast"),
    Audiobook("Audiobook"),
    YouTube("YouTube"),
    Documentary("Documentary"),
    Article("Article"),
    Game("Game"),
    Other("Other")
}

enum class ItemStatus(val label: String) {
    Backlog("Backlog"),
    InProgress("In Progress"),
    Paused("Paused"),
    Finished("Finished"),
    Dropped("Dropped"),
    RewatchReread("Rewatch/Reread"),
    Wishlist("Wishlist")
}

enum class Priority(val label: String, val weight: Int) {
    Low("Low", 1),
    Normal("Normal", 2),
    High("High", 3),
    Urgent("Urgent", 4)
}

enum class QueueSort(val label: String) {
    DateAdded("Date added"),
    Priority("Priority"),
    Title("Title"),
    MediaType("Media type"),
    Shortest("Shortest"),
    Longest("Longest")
}

enum class PickerTime(val label: String, val maxMinutes: Int?) {
    TenMinutes("10 minutes", 10),
    ThirtyMinutes("30 minutes", 30),
    OneHour("1 hour", 60),
    TwoHours("2 hours", 120),
    WeekendBinge("Weekend binge", null),
    NoLimit("No limit", null)
}

enum class PickerMood(val label: String) {
    Funny("Funny"),
    Cozy("Cozy"),
    Dark("Dark"),
    Action("Action"),
    Relaxing("Relaxing"),
    Educational("Educational"),
    Background("Background"),
    Serious("Serious"),
    Light("Light")
}

enum class PickerPriorityMode(val label: String) {
    Anything("Anything"),
    HighOnly("High priority only"),
    OldestSaved("Oldest saved"),
    Random("Random")
}

enum class PickerStatusMode(val label: String) {
    Backlog("Backlog"),
    ContinueInProgress("Continue in progress"),
    RewatchReread("Rewatch/reread")
}

@Entity(tableName = "media_items")
data class MediaItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val mediaType: MediaType,
    val status: ItemStatus = ItemStatus.Backlog,
    val priority: Priority = Priority.Normal,
    val source: String = "",
    val creator: String = "",
    val genreTags: List<String> = emptyList(),
    val moodTags: List<String> = emptyList(),
    val notes: String = "",
    val recommendationSource: String = "",
    val dateAdded: Long = System.currentTimeMillis(),
    val dateStarted: Long? = null,
    val dateFinished: Long? = null,
    val progress: String = "",
    val rating: Int? = null,
    val length: Int? = null,
    val coverImage: String = "",
    val favorite: Boolean = false,
    val archived: Boolean = false,
    @ColumnInfo(defaultValue = "0")
    val lastIgnoredAt: Long = 0
)

data class QueueFilters(
    val mediaType: MediaType? = null,
    val status: ItemStatus? = null,
    val priority: Priority? = null,
    val mood: String = "",
    val search: String = "",
    val sort: QueueSort = QueueSort.DateAdded
)

data class AppSettings(
    val defaultStatus: ItemStatus = ItemStatus.Backlog,
    val defaultPriority: Priority = Priority.Normal,
    val includeArchivedInStats: Boolean = false
)

data class PickerFilters(
    val mediaType: MediaType? = null,
    val time: PickerTime = PickerTime.NoLimit,
    val mood: PickerMood? = null,
    val priorityMode: PickerPriorityMode = PickerPriorityMode.Anything,
    val statusMode: PickerStatusMode = PickerStatusMode.Backlog
)

data class SmartPick(
    val item: MediaItem,
    val whyPicked: String,
    val score: Int
)
