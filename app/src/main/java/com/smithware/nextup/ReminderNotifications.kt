package com.smithware.nextup

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.smithware.nextup.data.AppSettings
import com.smithware.nextup.data.ItemStatus
import com.smithware.nextup.data.MediaItem
import com.smithware.nextup.data.MediaType
import com.smithware.nextup.data.NextUpDatabase
import com.smithware.nextup.data.Priority
import com.smithware.nextup.data.ReminderTone
import com.smithware.nextup.data.ReminderType
import com.smithware.nextup.data.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

private const val REMINDER_CHANNEL_ID = "nextup_reminders"
private const val REMINDER_REQUEST_CODE = 4107
private const val REMINDER_NOTIFICATION_ID = 7104
private const val ACTION_REMINDER_CHECK = "com.smithware.nextup.REMINDER_CHECK"

object ReminderScheduler {
    fun scheduleNext(context: Context, settings: AppSettings) {
        if (!settings.remindersEnabled) {
            cancel(context)
            return
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = System.currentTimeMillis() + settings.reminderFrequency.hoursBetweenChecks * 60L * 60L * 1000L
        alarmManager.set(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            reminderPendingIntent(context)
        )
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(reminderPendingIntent(context))
    }

    private fun reminderPendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REMINDER_REQUEST_CODE,
            Intent(context, ReminderReceiver::class.java).setAction(ACTION_REMINDER_CHECK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settingsStore = SettingsStore(context.applicationContext)
                val settings = settingsStore.settings.first()
                if (settings.remindersEnabled) {
                    if (intent.action == ACTION_REMINDER_CHECK) {
                        val items = NextUpDatabase.get(context.applicationContext).dao().itemsSnapshot()
                        ReminderNotifier.sendScheduledReminder(context.applicationContext, items, settings, settingsStore)
                    }
                    ReminderScheduler.scheduleNext(context.applicationContext, settings)
                } else {
                    ReminderScheduler.cancel(context.applicationContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

object ReminderNotifier {
    fun canPostNotifications(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun sendTestReminder(context: Context, items: List<MediaItem>, settings: AppSettings) {
        if (!canPostNotifications(context)) return
        createChannel(context)
        val candidate = pickCandidate(items, settings) ?: ReminderCandidate(
            ReminderType.WeeklyReset,
            null,
            "NextUp reminder",
            when (settings.reminderTone) {
                ReminderTone.Gentle -> "Still want to pick something from your queue?"
                ReminderTone.Direct -> "Open NextUp and choose one item."
                ReminderTone.Minimal -> "1 queue waiting."
            }
        )
        show(context, candidate)
    }

    suspend fun sendScheduledReminder(
        context: Context,
        items: List<MediaItem>,
        settings: AppSettings,
        settingsStore: SettingsStore
    ) {
        if (!settings.remindersEnabled || !canPostNotifications(context) || isQuietHours(settings)) return
        val weekStart = currentWeekStartMillis()
        val sentThisWeek = if (settings.reminderWeekStartedAt < weekStart) 0 else settings.remindersSentThisWeek
        if (sentThisWeek >= settings.maxRemindersPerWeek) return
        val candidate = pickCandidate(items, settings) ?: return
        createChannel(context)
        show(context, candidate)
        settingsStore.recordReminderSent(System.currentTimeMillis(), weekStart, sentThisWeek + 1)
    }

    private fun show(context: Context, candidate: ReminderCandidate) {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: Intent(context, MainActivity::class.java)
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, REMINDER_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(candidate.title)
            .setContentText(candidate.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(candidate.message))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        NotificationManagerCompat.from(context).notify(REMINDER_NOTIFICATION_ID, notification)
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            REMINDER_CHANNEL_ID,
            "NextUp reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Optional nudges for continuing or starting saved media."
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun pickCandidate(items: List<MediaItem>, settings: AppSettings): ReminderCandidate? {
        val visible = items.filterNot { it.archived }
        val allowed = settings.reminderTypes
        val typeAndItem = when {
            ReminderType.ContinueInProgress in allowed -> visible
                .filter { it.status == ItemStatus.InProgress || it.status == ItemStatus.Paused }
                .minByOrNull { it.lastUpdated.takeIf { updated -> updated > 0 } ?: it.dateStarted ?: it.dateAdded }
                ?.let { ReminderType.ContinueInProgress to it }
            else -> null
        } ?: when {
            ReminderType.StartHighPriority in allowed -> visible
                .filter { it.status == ItemStatus.Backlog || it.status == ItemStatus.Wishlist }
                .filter { it.priority == Priority.High || it.priority == Priority.Urgent }
                .sortedWith(compareByDescending<MediaItem> { it.priority.weight }.thenBy { it.dateAdded })
                .firstOrNull()
                ?.let { ReminderType.StartHighPriority to it }
            else -> null
        } ?: when {
            ReminderType.ReadingReminder in allowed -> visible
                .filter { it.mediaType in readingTypes && it.status in activeStatuses }
                .minByOrNull { it.dateAdded }
                ?.let { ReminderType.ReadingReminder to it }
            else -> null
        } ?: when {
            ReminderType.WatchlistReminder in allowed -> visible
                .filter { it.mediaType in watchlistTypes && it.status in activeStatuses }
                .minByOrNull { it.dateAdded }
                ?.let { ReminderType.WatchlistReminder to it }
            else -> null
        } ?: when {
            ReminderType.SubscriptionExpiry in allowed -> visible
                .filter { it.source.isNotBlank() && it.status in activeStatuses }
                .minByOrNull { it.dateAdded }
                ?.let { ReminderType.SubscriptionExpiry to it }
            else -> null
        } ?: when {
            ReminderType.NewEpisodePlaceholder in allowed -> visible
                .filter { it.mediaType in episodeTypes && it.status == ItemStatus.InProgress }
                .minByOrNull { it.lastUpdated.takeIf { updated -> updated > 0 } ?: it.dateAdded }
                ?.let { ReminderType.NewEpisodePlaceholder to it }
            else -> null
        }

        if (typeAndItem != null) {
            val (type, item) = typeAndItem
            return ReminderCandidate(type, item, "NextUp", copyFor(type, item, settings.reminderTone))
        }

        val waitingCount = visible.count { it.status in activeStatuses }
        return if (ReminderType.WeeklyReset in allowed && waitingCount > 0) {
            ReminderCandidate(
                ReminderType.WeeklyReset,
                null,
                "Weekly media reset",
                when (settings.reminderTone) {
                    ReminderTone.Gentle -> "Want to pick one thing for the week?"
                    ReminderTone.Direct -> "Review your queue and choose what stays next."
                    ReminderTone.Minimal -> "$waitingCount items waiting."
                }
            )
        } else {
            null
        }
    }

    private fun copyFor(type: ReminderType, item: MediaItem, tone: ReminderTone): String =
        when (tone) {
            ReminderTone.Gentle -> when (type) {
                ReminderType.ContinueInProgress -> "Still want to continue ${gentleObject(item)}?"
                ReminderType.StartHighPriority -> "${item.title} is still high priority when you are ready."
                ReminderType.SubscriptionExpiry -> "Still want to finish something on ${item.source}?"
                ReminderType.ReadingReminder -> "Still want to continue that ${readingLabel(item)}?"
                ReminderType.WatchlistReminder -> "Still want to watch ${item.title}?"
                ReminderType.NewEpisodePlaceholder -> "Want to check manually for a new episode of ${item.title}?"
                ReminderType.WeeklyReset -> "Want to pick one thing for the week?"
            }
            ReminderTone.Direct -> when (type) {
                ReminderType.ContinueInProgress -> "Continue ${item.title}${progressSuffix(item)}."
                ReminderType.StartHighPriority -> "Start ${item.title}."
                ReminderType.SubscriptionExpiry -> "Finish ${item.title} before you lose track of ${item.source}."
                ReminderType.ReadingReminder -> "Continue ${item.title}${progressSuffix(item)}."
                ReminderType.WatchlistReminder -> "Watch ${item.title}."
                ReminderType.NewEpisodePlaceholder -> "Check manually for new episodes of ${item.title}."
                ReminderType.WeeklyReset -> "Review your NextUp queue."
            }
            ReminderTone.Minimal -> "1 item waiting."
        }

    private fun isQuietHours(settings: AppSettings): Boolean {
        val hour = LocalTime.now().hour
        val start = settings.quietHoursStart
        val end = settings.quietHoursEnd
        return if (start == end) false else if (start < end) {
            hour in start until end
        } else {
            hour >= start || hour < end
        }
    }

    private fun currentWeekStartMillis(): Long {
        val zone = ZoneId.systemDefault()
        val monday = LocalDate.now(zone)
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return LocalDateTime.of(monday, LocalTime.MIDNIGHT)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
    }

    private fun gentleObject(item: MediaItem): String =
        if (item.mediaType in readingTypes) "that ${readingLabel(item)}" else item.title

    private fun readingLabel(item: MediaItem): String =
        when (item.mediaType) {
            MediaType.Manga -> "manga"
            MediaType.Comic -> "comic"
            MediaType.Audiobook -> "audiobook"
            else -> "book"
        }

    private fun progressSuffix(item: MediaItem): String =
        progressDisplay(item)
            .takeIf { item.currentProgress > 0 || item.progressLabel.isNotBlank() || item.progress.isNotBlank() }
            ?.let { ", $it" }
            ?: ""

    private val activeStatuses = setOf(ItemStatus.Backlog, ItemStatus.Wishlist, ItemStatus.InProgress, ItemStatus.Paused, ItemStatus.RewatchReread)
    private val readingTypes = setOf(MediaType.Book, MediaType.Manga, MediaType.Comic, MediaType.Audiobook, MediaType.Article)
    private val watchlistTypes = setOf(MediaType.Movie, MediaType.TvShow, MediaType.Anime, MediaType.Documentary, MediaType.YouTube)
    private val episodeTypes = setOf(MediaType.TvShow, MediaType.Anime, MediaType.Podcast, MediaType.YouTube)
}

private data class ReminderCandidate(
    val type: ReminderType,
    val item: MediaItem?,
    val title: String,
    val message: String
)
