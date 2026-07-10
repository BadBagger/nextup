package com.smithware.nextup.data

import androidx.room.Entity
import androidx.room.Index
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

enum class ProgressType(val label: String) {
    Percent("Percent complete"),
    EpisodeCount("Episode count"),
    SeasonEpisode("Season/episode"),
    PageNumber("Page number"),
    ChapterNumber("Chapter number"),
    VolumeNumber("Volume number"),
    HoursMinutes("Hours/minutes"),
    Custom("Custom")
}

enum class RecommendationSourceType(val label: String) {
    Friend("Friend"),
    Family("Family"),
    Coworker("Coworker"),
    TikTok("TikTok"),
    YouTube("YouTube"),
    Reddit("Reddit"),
    Podcast("Podcast"),
    Article("Article"),
    AppWebsite("App/website"),
    PersonalFind("Personal find"),
    Other("Other")
}

enum class RecommendationFilter(val label: String) {
    Anything("Any recommendation"),
    Friend("Recommended by friend"),
    Online("Recommended online"),
    PersonalFind("Personal finds")
}

enum class ReminderType(val label: String) {
    ContinueInProgress("Continue in-progress item"),
    StartHighPriority("Start high-priority backlog item"),
    WeeklyReset("Weekly media reset"),
    SubscriptionExpiry("Finish before subscription expires"),
    ReadingReminder("Reading reminder"),
    WatchlistReminder("Watchlist reminder"),
    NewEpisodePlaceholder("New episode reminder")
}

enum class ReminderFrequency(val label: String, val hoursBetweenChecks: Long) {
    Daily("Daily", 24),
    TwiceWeekly("Twice weekly", 84),
    Weekly("Weekly", 168)
}

enum class ReminderTone(val label: String) {
    Gentle("Gentle"),
    Direct("Direct"),
    Minimal("Minimal")
}

enum class NoteType(val label: String) {
    PrivateNote("Private note"),
    Quote("Quote"),
    Thought("Thought"),
    WhereLeftOff("Where I left off")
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
    val recommendedBy: String = "",
    val recommendationSourceType: RecommendationSourceType = RecommendationSourceType.PersonalFind,
    val sourceLink: String = "",
    val sourceNote: String = "",
    val metadataTitle: String = "",
    @ColumnInfo(defaultValue = "0")
    val metadataYear: Int = 0,
    val metadataCreator: String = "",
    val metadataDescription: String = "",
    val metadataPosterImage: String = "",
    val metadataGenre: String = "",
    @ColumnInfo(defaultValue = "0")
    val metadataRuntime: Int = 0,
    val metadataExternalIds: List<String> = emptyList(),
    val metadataSourceProvider: String = "",
    @ColumnInfo(defaultValue = "0")
    val metadataLastRefreshed: Long = 0,
    val dateAdded: Long = System.currentTimeMillis(),
    val dateStarted: Long? = null,
    val dateFinished: Long? = null,
    val progress: String = "",
    val progressType: ProgressType = ProgressType.Custom,
    @ColumnInfo(defaultValue = "0")
    val currentProgress: Int = 0,
    @ColumnInfo(defaultValue = "0")
    val totalProgress: Int = 0,
    val progressLabel: String = "",
    @ColumnInfo(defaultValue = "0")
    val lastUpdated: Long = 0,
    val rating: Int? = null,
    @ColumnInfo(defaultValue = "10")
    val ratingScale: Int = 10,
    val reviewNote: String = "",
    @ColumnInfo(defaultValue = "0")
    val reviewSpoiler: Boolean = false,
    @ColumnInfo(defaultValue = "0")
    val wouldRecommend: Boolean = false,
    @ColumnInfo(defaultValue = "0")
    val rewatchRereadSomeday: Boolean = false,
    val length: Int? = null,
    val coverImage: String = "",
    val favorite: Boolean = false,
    val archived: Boolean = false,
    @ColumnInfo(defaultValue = "0")
    val lastIgnoredAt: Long = 0
)

@Entity(tableName = "media_lists")
data class MediaList(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "media_notes",
    indices = [Index("mediaItemId")]
)
data class MediaNote(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mediaItemId: Long,
    val noteType: NoteType = NoteType.PrivateNote,
    val body: String,
    val spoiler: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "media_list_items",
    primaryKeys = ["listId", "mediaItemId"],
    indices = [Index("mediaItemId")]
)
data class MediaListItem(
    val listId: Long,
    val mediaItemId: Long,
    val addedAt: Long = System.currentTimeMillis(),
    val customNote: String = "",
    val position: Int = 0
)

data class ListFilters(
    val mediaType: MediaType? = null,
    val status: ItemStatus? = null
)

data class QueueFilters(
    val mediaType: MediaType? = null,
    val status: ItemStatus? = null,
    val priority: Priority? = null,
    val recommendationFilter: RecommendationFilter = RecommendationFilter.Anything,
    val mood: String = "",
    val search: String = "",
    val sort: QueueSort = QueueSort.DateAdded
)

data class AppSettings(
    val defaultStatus: ItemStatus = ItemStatus.Backlog,
    val defaultPriority: Priority = Priority.Normal,
    val includeArchivedInStats: Boolean = false,
    val mockPremiumEnabled: Boolean = false,
    val remindersEnabled: Boolean = false,
    val reminderFrequency: ReminderFrequency = ReminderFrequency.TwiceWeekly,
    val maxRemindersPerWeek: Int = 2,
    val quietHoursStart: Int = 21,
    val quietHoursEnd: Int = 8,
    val reminderTone: ReminderTone = ReminderTone.Gentle,
    val reminderTypes: Set<ReminderType> = setOf(
        ReminderType.ContinueInProgress,
        ReminderType.StartHighPriority,
        ReminderType.WeeklyReset,
        ReminderType.ReadingReminder,
        ReminderType.WatchlistReminder
    ),
    val remindersSentThisWeek: Int = 0,
    val reminderWeekStartedAt: Long = 0,
    val lastReminderAt: Long = 0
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

data class MediaCollection(
    val list: MediaList,
    val items: List<Pair<MediaListItem, MediaItem>>
)
