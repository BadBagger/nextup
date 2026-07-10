package com.smithware.nextup

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smithware.nextup.data.ItemStatus
import com.smithware.nextup.data.MediaCollection
import com.smithware.nextup.data.MediaItem
import com.smithware.nextup.data.MediaList
import com.smithware.nextup.data.MediaListItem
import com.smithware.nextup.data.MediaNote
import com.smithware.nextup.data.MediaType
import com.smithware.nextup.data.NoteType
import com.smithware.nextup.data.PickerMood
import com.smithware.nextup.data.PickerPriorityMode
import com.smithware.nextup.data.PickerStatusMode
import com.smithware.nextup.data.PickerTime
import com.smithware.nextup.data.ProgressType
import com.smithware.nextup.data.Priority
import com.smithware.nextup.data.QueueSort
import com.smithware.nextup.data.RecommendationFilter
import com.smithware.nextup.data.RecommendationSourceType
import com.smithware.nextup.data.ReminderFrequency
import com.smithware.nextup.data.ReminderTone
import com.smithware.nextup.data.ReminderType
import com.smithware.nextup.data.SmartPick
import com.smithware.nextup.data.metadata.MediaMetadata
import com.smithware.nextup.ui.theme.NextUpTheme
import java.text.DateFormat
import java.util.Date
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class MainActivity : ComponentActivity() {
    private val viewModel: NextUpViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NextUpTheme {
                NextUpApp(viewModel)
            }
        }
    }
}

private enum class Screen(val label: String, val icon: ImageVector) {
    Home("Home", Icons.Default.Home),
    Add("Add", Icons.Default.Add),
    Queue("Queue", Icons.Default.Queue),
    Continue("Continue", Icons.Default.PlayArrow),
    Finished("Finished", Icons.Default.CheckCircle),
    Lists("Lists", Icons.Default.List),
    WhatsNext("What's Next?", Icons.Default.Shuffle),
    Stats("Stats", Icons.Default.BarChart),
    Settings("Settings", Icons.Default.Settings)
}

private enum class StatsTimeFilter(val label: String) {
    AllTime("All time"),
    ThisMonth("This month"),
    ThisYear("This year")
}

private enum class ItemDetailTab(val label: String) {
    Notes("Notes"),
    Review("Review")
}

private data class DisplayStats(
    val totalBacklog: Int,
    val inProgress: Int,
    val finishedThisWeek: Int,
    val finishedThisMonth: Int,
    val finishedThisYear: Int,
    val finishedByType: Map<MediaType, Int>,
    val mostCommonType: MediaType?,
    val oldestBacklog: MediaItem?,
    val oldestBacklogAgeDays: Long,
    val highPriorityBacklog: List<MediaItem>,
    val dropped: Int,
    val averageRating: Double?,
    val completionStreak: Int,
    val insights: List<String>
)

@Composable
private fun NextUpApp(viewModel: NextUpViewModel) {
    val state by viewModel.uiState.collectAsState()
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }

    Scaffold(
        floatingActionButton = {
            if (screen != Screen.Add) {
                FloatingActionButton(onClick = { screen = Screen.Add }) {
                    Icon(Icons.Default.Add, contentDescription = "Add item")
                }
            }
        },
        bottomBar = {
            NavigationBar {
                Screen.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = screen == destination,
                        onClick = { screen = destination },
                        icon = { Icon(destination.icon, contentDescription = destination.label) },
                        label = { Text(destination.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Header(screen)
            when (screen) {
                Screen.Home -> HomeScreen(state, onAdd = { screen = Screen.Add }, onNext = { screen = Screen.WhatsNext }, viewModel)
                Screen.Add -> AddItemScreen(state, viewModel, onSaved = { screen = Screen.Queue })
                Screen.Queue -> QueueScreen(state, viewModel)
                Screen.Continue -> ContinueScreen(state.continueItems, viewModel)
                Screen.Finished -> ItemList(state.finishedItems, viewModel, state, emptyText = "Finished items will land here.")
                Screen.Lists -> ListsScreen(state, viewModel)
                Screen.WhatsNext -> WhatsNextScreen(state, viewModel)
                Screen.Stats -> StatsScreen(state)
                Screen.Settings -> SettingsScreen(state, viewModel)
            }
        }
    }
}

@Composable
private fun Header(screen: Screen) {
    Column(Modifier.padding(top = 18.dp, bottom = 12.dp)) {
        Text("NextUp", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            if (screen == Screen.Home) "Save it now. Pick it later." else screen.label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HomeScreen(state: NextUpUiState, onAdd: () -> Unit, onNext: () -> Unit, viewModel: NextUpViewModel) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 88.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onAdd, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text("Quick add") }
                OutlinedButton(onClick = onNext, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Shuffle, null); Spacer(Modifier.width(6.dp)); Text("What's Next?") }
            }
        }
        item { StatsSummary(state.stats) }
        item { SectionTitle("Continue") }
        items(state.continueItems) { ItemCard(it, viewModel, state) }
        if (state.continueItems.isEmpty()) item { EmptyCard("Start an item and it will show up here.") }
        item { SectionTitle("Next Up") }
        item {
            state.nextRecommendation?.let { ItemCard(it, viewModel, state) } ?: EmptyCard("Your next recommendation appears after you add backlog or wishlist items.")
        }
        item { SectionTitle("Recently added") }
        items(state.recentlyAdded) { ItemCard(it, viewModel, state) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddItemScreen(state: NextUpUiState, viewModel: NextUpViewModel, onSaved: () -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var mediaType by rememberSaveable { mutableStateOf(MediaType.Movie) }
    var status by rememberSaveable { mutableStateOf(state.settings.defaultStatus) }
    var priority by rememberSaveable { mutableStateOf(state.settings.defaultPriority) }
    var source by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var genreTags by rememberSaveable { mutableStateOf("") }
    var moodTags by rememberSaveable { mutableStateOf("") }
    var length by rememberSaveable { mutableStateOf("") }
    var progress by rememberSaveable { mutableStateOf("") }
    var progressType by rememberSaveable { mutableStateOf(defaultProgressType(mediaType)) }
    var progressTotal by rememberSaveable { mutableStateOf("") }
    var progressLabel by rememberSaveable { mutableStateOf("") }
    var recommendedBy by rememberSaveable { mutableStateOf("") }
    var recommendationSourceType by rememberSaveable { mutableStateOf(RecommendationSourceType.PersonalFind) }
    var sourceLink by rememberSaveable { mutableStateOf("") }
    var sourceNote by rememberSaveable { mutableStateOf("") }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 88.dp)) {
        item { OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        item {
            EnumPicker("Media type", mediaType, MediaType.entries, { it.label }) {
                mediaType = it
                progressType = defaultProgressType(it)
            }
        }
        item { EnumPicker("Status", status, ItemStatus.entries, { it.label }) { status = it } }
        item { EnumPicker("Priority", priority, Priority.entries, { it.label }) { priority = it } }
        item { OutlinedTextField(source, { source = it }, label = { Text("Platform/source") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(genreTags, { genreTags = it }, label = { Text("Genre tags") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(moodTags, { moodTags = it }, label = { Text("Mood tags") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(recommendedBy, { recommendedBy = it }, label = { Text("Who or what recommended this?") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        item { EnumPicker("Recommendation source", recommendationSourceType, RecommendationSourceType.entries, { it.label }) { recommendationSourceType = it } }
        item { OutlinedTextField(sourceLink, { sourceLink = it }, label = { Text("Source link") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(sourceNote, { sourceNote = it }, label = { Text("Source note") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        item {
            OutlinedButton(onClick = { viewModel.searchMetadata(title, mediaType) }, enabled = title.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                Text("Search local demo metadata")
            }
        }
        if (state.metadataMessage.isNotBlank()) {
            item { EmptyCard(state.metadataMessage) }
        }
        items(state.metadataResults) { metadata ->
            MetadataResultCard(metadata)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(length, { length = it.filter(Char::isDigit) }, label = { Text("Length") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(progress, { progress = it.filter(Char::isDigit) }, label = { Text("Current progress") }, singleLine = true, modifier = Modifier.weight(1f))
            }
        }
        item { EnumPicker("Progress type", progressType, ProgressType.entries, { it.label }) { progressType = it } }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(progressTotal, { progressTotal = it.filter(Char::isDigit) }, label = { Text("Total") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(progressLabel, { progressLabel = it }, label = { Text("Label") }, singleLine = true, modifier = Modifier.weight(1f))
            }
        }
        item { OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, minLines = 3, modifier = Modifier.fillMaxWidth()) }
        item {
            Button(
                onClick = {
                    viewModel.addItem(
                        title,
                        mediaType,
                        status,
                        priority,
                        source,
                        notes,
                        genreTags,
                        moodTags,
                        length,
                        progress,
                        progressType,
                        progressTotal,
                        progressLabel,
                        recommendedBy,
                        recommendationSourceType,
                        sourceLink,
                        sourceNote
                    )
                    onSaved()
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Save") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueueScreen(state: NextUpUiState, viewModel: NextUpViewModel) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 88.dp)) {
        item {
            OutlinedTextField(
                value = state.filters.search,
                onValueChange = viewModel::setSearch,
                label = { Text("Search") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = state.filters.mediaType == null, onClick = { viewModel.setMediaType(null) }, label = { Text("All types") })
                MediaType.entries.forEach { FilterChip(selected = state.filters.mediaType == it, onClick = { viewModel.setMediaType(it) }, label = { Text(it.label) }) }
            }
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = state.filters.status == null, onClick = { viewModel.setStatus(null) }, label = { Text("All status") })
                ItemStatus.entries.forEach { FilterChip(selected = state.filters.status == it, onClick = { viewModel.setStatus(it) }, label = { Text(it.label) }) }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EnumPicker("Priority", state.filters.priority, listOf<Priority?>(null) + Priority.entries, { it?.label ?: "All" }, Modifier.weight(1f)) { viewModel.setPriority(it) }
                EnumPicker("Sort", state.filters.sort, QueueSort.entries, { it.label }, Modifier.weight(1f)) { viewModel.setSort(it) }
            }
        }
        item {
            if (state.settings.mockPremiumEnabled) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RecommendationFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = state.filters.recommendationFilter == filter,
                            onClick = { viewModel.setRecommendationFilter(filter) },
                            label = { Text(filter.label) }
                        )
                    }
                }
            } else {
                PremiumLockedCard("Advanced filters", "Recommendation-source and mood filters are premium power filters. Search, media type, status, priority, and sort stay free.")
            }
        }
        if (state.settings.mockPremiumEnabled) {
            item { OutlinedTextField(state.filters.mood, viewModel::setMood, label = { Text("Mood") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        }
        items(state.filteredItems) { ItemCard(it, viewModel, state) }
        if (state.filteredItems.isEmpty()) item { EmptyCard("No queue items match these filters.") }
    }
}

@Composable
private fun ListsScreen(state: NextUpUiState, viewModel: NextUpViewModel) {
    var listName by rememberSaveable { mutableStateOf("") }
    var listDescription by rememberSaveable { mutableStateOf("") }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 88.dp)) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Custom lists", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (state.freeListLimitReached) {
                        Text("Free version supports 12 active lists. Archive a list to create another, or unlock premium for unlimited lists.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else if (state.settings.mockPremiumEnabled) {
                        Text("Premium mock enabled: unlimited active lists are unlocked.", color = MaterialTheme.colorScheme.primary)
                    } else {
                        Text("Free includes 12 active custom lists. Existing media entries are never locked.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedTextField(listName, { listName = it }, label = { Text("List name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(listDescription, { listDescription = it }, label = { Text("Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            viewModel.createList(listName, listDescription)
                            listName = ""
                            listDescription = ""
                        },
                        enabled = listName.isNotBlank() && !state.freeListLimitReached,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Create list") }
                }
            }
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = state.selectedListId == null, onClick = { viewModel.selectList(null) }, label = { Text("All lists") })
                state.collections.forEach { collection ->
                    FilterChip(
                        selected = state.selectedListId == collection.list.id,
                        onClick = { viewModel.selectList(collection.list.id) },
                        label = { Text(if (collection.list.pinned) "Pinned: ${collection.list.name}" else collection.list.name) }
                    )
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EnumPicker("Media type", state.listFilters.mediaType, listOf<MediaType?>(null) + MediaType.entries, { it?.label ?: "All types" }, Modifier.weight(1f)) {
                    viewModel.setListMediaTypeFilter(it)
                }
                EnumPicker("Status", state.listFilters.status, listOf<ItemStatus?>(null) + ItemStatus.entries, { it?.label ?: "All status" }, Modifier.weight(1f)) {
                    viewModel.setListStatusFilter(it)
                }
            }
        }
        val selectedCollection = state.selectedCollection
        if (selectedCollection != null) {
            item { CollectionDetail(selectedCollection, state, viewModel) }
            items(selectedCollection.items) { (listItem, item) ->
                CollectionItemCard(selectedCollection, listItem, item, viewModel)
            }
            if (selectedCollection.items.isEmpty()) item { EmptyCard("No matching items in this list yet.") }
        } else {
            items(state.collections) { collection ->
                CollectionSummaryCard(collection, viewModel)
            }
            if (state.collections.isEmpty()) {
                item { EmptyCard("Create a list for date nights, yearly reading goals, cozy shows, horror watchlists, recommendations, or anything else.") }
            }
        }
    }
}

@Composable
private fun WhatsNextScreen(state: NextUpUiState, viewModel: NextUpViewModel) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 88.dp)) {
        item { Text("One queue for everything you want to watch, read, hear, or play.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (!state.settings.mockPremiumEnabled) {
            item { PremiumLockedCard("Advanced What's Next", "Free keeps a basic picker. Premium unlocks time, mood, priority mode, status mode, and deeper scoring controls.") }
        }
        item {
            EnumPicker(
                "Media type",
                state.pickerFilters.mediaType,
                listOf<MediaType?>(null) + MediaType.entries.filterNot { it == MediaType.Other },
                { it?.let(::pickerMediaLabel) ?: "Anything" }
            ) { viewModel.setPickerMediaType(it) }
        }
        if (state.settings.mockPremiumEnabled) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EnumPicker("Time available", state.pickerFilters.time, PickerTime.entries, { it.label }, Modifier.weight(1f)) {
                        viewModel.setPickerTime(it)
                    }
                    EnumPicker(
                        "Mood",
                        state.pickerFilters.mood,
                        listOf<PickerMood?>(null) + PickerMood.entries,
                        { it?.label ?: "Any mood" },
                        Modifier.weight(1f)
                    ) { viewModel.setPickerMood(it) }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EnumPicker("Priority", state.pickerFilters.priorityMode, PickerPriorityMode.entries, { it.label }, Modifier.weight(1f)) {
                        viewModel.setPickerPriorityMode(it)
                    }
                    EnumPicker("Status", state.pickerFilters.statusMode, PickerStatusMode.entries, { it.label }, Modifier.weight(1f)) {
                        viewModel.setPickerStatusMode(it)
                    }
                }
            }
        }
        item {
            state.smartPick?.let { SmartPickCard(it, viewModel) }
                ?: EmptyCard("No matching items yet. Try fewer filters or add more to your queue.")
        }
    }
}

@Composable
private fun StatsScreen(state: NextUpUiState) {
    var timeFilter by rememberSaveable { mutableStateOf(StatsTimeFilter.AllTime) }
    var mediaTypeFilter by rememberSaveable { mutableStateOf<MediaType?>(null) }
    val displayStats = buildDisplayStats(state.items, timeFilter, mediaTypeFilter)

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 88.dp)) {
        if (!state.settings.mockPremiumEnabled) {
            item { PremiumLockedCard("Stats and insights", "Free keeps the Home summary. Premium unlocks filtered trends, insight cards, ratings, streaks, and backlog analysis.") }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatCard("Backlog", state.stats.backlogCount.toString(), Modifier.weight(1f))
                    StatCard("In progress", state.stats.inProgressCount.toString(), Modifier.weight(1f))
                    StatCard("Finished month", state.stats.finishedThisMonth.toString(), Modifier.weight(1f))
                }
            }
        } else {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EnumPicker("Range", timeFilter, StatsTimeFilter.entries, { it.label }, Modifier.weight(1f)) { timeFilter = it }
                    EnumPicker("Media type", mediaTypeFilter, listOf<MediaType?>(null) + MediaType.entries, { it?.label ?: "All types" }, Modifier.weight(1f)) {
                        mediaTypeFilter = it
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatCard("Total backlog", displayStats.totalBacklog.toString(), Modifier.weight(1f))
                    StatCard("In progress", displayStats.inProgress.toString(), Modifier.weight(1f))
                    StatCard("Dropped", displayStats.dropped.toString(), Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatCard("Finished week", displayStats.finishedThisWeek.toString(), Modifier.weight(1f))
                    StatCard("Finished month", displayStats.finishedThisMonth.toString(), Modifier.weight(1f))
                    StatCard("Finished year", displayStats.finishedThisYear.toString(), Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatCard("Most common", displayStats.mostCommonType?.label ?: "None", Modifier.weight(1f))
                    StatCard("Avg rating", displayStats.averageRating?.let { "%.1f".format(it) } ?: "-", Modifier.weight(1f))
                    StatCard("Streak", if (displayStats.completionStreak > 0) "${displayStats.completionStreak} days" else "-", Modifier.weight(1f))
                }
            }
            item { SectionTitle("Insights") }
            items(displayStats.insights) { insight ->
                InsightCard(insight)
            }
            if (displayStats.insights.isEmpty()) item { EmptyCard("Add a few items and this page will start noticing patterns.") }
            item { SectionTitle("Finished by media type") }
            displayStats.finishedByType.entries.sortedBy { it.key.label }.forEach { (type, count) ->
                item { StatCard(type.label, count.toString()) }
            }
            if (displayStats.finishedByType.isEmpty()) item { EmptyCard("Finished items will show up here.") }
            item { SectionTitle("Oldest backlog") }
            item {
                displayStats.oldestBacklog?.let {
                    EmptyCard("${it.title} has been waiting for ${friendlyAge(displayStats.oldestBacklogAgeDays)}.")
                } ?: EmptyCard("No backlog yet.")
            }
            item { SectionTitle("High priority backlog") }
            items(displayStats.highPriorityBacklog) { item ->
                EmptyCard("${item.title} - ${item.mediaType.label} - ${item.priority.label}")
            }
            if (displayStats.highPriorityBacklog.isEmpty()) item { EmptyCard("No high-priority backlog shouting for attention. Nice and calm.") }
        }
    }
}

@Composable
private fun SettingsScreen(state: NextUpUiState, viewModel: NextUpViewModel) {
    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.updateRemindersEnabled(true)
    }
    val canPostNotifications = ReminderNotifier.canPostNotifications(context)

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 88.dp)) {
        item { Text("Local-first storage. No login, cloud, or paid metadata API is required for this MVP.") }
        item { EnumPicker("Default status", state.settings.defaultStatus, ItemStatus.entries, { it.label }) { viewModel.updateDefaultStatus(it) } }
        item { EnumPicker("Default priority", state.settings.defaultPriority, Priority.entries, { it.label }) { viewModel.updateDefaultPriority(it) } }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(state.settings.includeArchivedInStats, onCheckedChange = viewModel::updateIncludeArchived)
                Text("Include archived items in active views")
            }
        }
        item { PremiumSettingsCard(state, viewModel) }
        item { SectionTitle("Reminders") }
        item {
            ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = state.settings.remindersEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && !canPostNotifications && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.updateRemindersEnabled(enabled)
                                }
                            }
                        )
                        Column(Modifier.weight(1f)) {
                            Text("Enable optional reminders", fontWeight = FontWeight.SemiBold)
                            Text(
                                if (canPostNotifications) "Local notifications only. Weekly cap and quiet hours apply." else "Notification permission is needed before reminders can appear.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (!canPostNotifications && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        OutlinedButton(
                            onClick = { notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Allow notifications")
                        }
                    }
                    if (state.settings.mockPremiumEnabled) {
                        EnumPicker("Frequency", state.settings.reminderFrequency, ReminderFrequency.entries, { it.label }) {
                            viewModel.updateReminderFrequency(it)
                        }
                        EnumPicker("Tone", state.settings.reminderTone, ReminderTone.entries, { it.label }) {
                            viewModel.updateReminderTone(it)
                        }
                        ReminderNumberControl(
                            label = "Max per week",
                            value = state.settings.maxRemindersPerWeek,
                            range = 1..7,
                            onChange = viewModel::updateMaxRemindersPerWeek
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            ReminderNumberControl(
                                label = "Quiet start",
                                value = state.settings.quietHoursStart,
                                range = 0..23,
                                modifier = Modifier.weight(1f),
                                onChange = { viewModel.updateQuietHours(it, state.settings.quietHoursEnd) }
                            )
                            ReminderNumberControl(
                                label = "Quiet end",
                                value = state.settings.quietHoursEnd,
                                range = 0..23,
                                modifier = Modifier.weight(1f),
                                onChange = { viewModel.updateQuietHours(state.settings.quietHoursStart, it) }
                            )
                        }
                        Text("Reminder types", fontWeight = FontWeight.SemiBold)
                        ReminderType.entries.forEach { type ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = type in state.settings.reminderTypes,
                                    onCheckedChange = { viewModel.updateReminderType(type, it) }
                                )
                                Text(type.label)
                            }
                        }
                    } else {
                        PremiumLockedCard("Advanced reminders", "Free reminders use the default gentle cadence. Premium unlocks tone, frequency, quiet-hour tuning, weekly caps, and reminder type controls.")
                    }
                    Button(
                        onClick = {
                            if (!canPostNotifications && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                viewModel.sendTestReminder()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Send test notification")
                    }
                    Text(
                        "New episode reminders are a manual placeholder for MVP; no internet metadata checks run in the background.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PremiumSettingsCard(state: NextUpUiState, viewModel: NextUpViewModel) {
    ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Premium", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        if (state.settings.mockPremiumEnabled) "Mock premium is enabled for local testing." else "Free stays useful. Premium unlocks power features and personalization.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Checkbox(state.settings.mockPremiumEnabled, onCheckedChange = viewModel::updateMockPremium)
            }
            Text("Feature comparison", fontWeight = FontWeight.SemiBold)
            PremiumFeatureRow("Unlimited media entries", free = true, premium = true)
            PremiumFeatureRow("Basic statuses, queue, search, filters, and progress", free = true, premium = true)
            PremiumFeatureRow("Custom lists", freeLabel = "12 active", premiumLabel = "Unlimited")
            PremiumFeatureRow("What's Next picker", freeLabel = "Basic", premiumLabel = "Advanced")
            PremiumFeatureRow("Stats and insights", freeLabel = "Home summary", premiumLabel = "Full")
            PremiumFeatureRow("Reminders", freeLabel = "Basic", premiumLabel = "Advanced")
            PremiumFeatureRow("Widgets, themes, backup/export, CSV import", free = false, premium = true)
            PremiumFeatureRow("Shared lists, paid metadata lookup, future AI cleanup", free = false, premium = true)
            Text("Placeholder plans", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = { viewModel.updateMockPremium(true) }, modifier = Modifier.weight(1f)) { Text("Monthly") }
                Button(onClick = { viewModel.updateMockPremium(true) }, modifier = Modifier.weight(1f)) { Text("Yearly") }
                Button(onClick = { viewModel.updateMockPremium(true) }, modifier = Modifier.weight(1f)) { Text("Lifetime") }
            }
            OutlinedButton(onClick = { viewModel.updateMockPremium(true) }, modifier = Modifier.fillMaxWidth()) {
                Text("Restore purchase placeholder")
            }
            Text(
                "Google Play Billing is not implemented yet. These buttons only toggle the local mock premium flag.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PremiumFeatureRow(
    label: String,
    free: Boolean? = null,
    premium: Boolean? = null,
    freeLabel: String = if (free == true) "Included" else "Not included",
    premiumLabel: String = if (premium == false) "Not included" else "Included"
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
        Text(label, modifier = Modifier.weight(1.4f), style = MaterialTheme.typography.bodySmall)
        Text(freeLabel, modifier = Modifier.weight(0.8f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(premiumLabel, modifier = Modifier.weight(0.8f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun PremiumLockedCard(title: String, text: String) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("$title - Premium", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onTertiaryContainer)
            Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
        }
    }
}

@Composable
private fun ReminderNumberControl(
    label: String,
    value: Int,
    range: IntRange,
    modifier: Modifier = Modifier.fillMaxWidth(),
    onChange: (Int) -> Unit
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { onChange((value - 1).coerceIn(range)) }) { Text("-") }
            Text(value.toString().padStart(2, '0'), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = { onChange((value + 1).coerceIn(range)) }) { Text("+") }
        }
    }
}

@Composable
private fun ItemList(items: List<MediaItem>, viewModel: NextUpViewModel, state: NextUpUiState? = null, emptyText: String) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 88.dp)) {
        items(items) { ItemCard(it, viewModel, state) }
        if (items.isEmpty()) item { EmptyCard(emptyText) }
    }
}

@Composable
private fun ContinueScreen(items: List<MediaItem>, viewModel: NextUpViewModel) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 88.dp)) {
        items(items) { ContinueProgressCard(it, viewModel) }
        if (items.isEmpty()) item { EmptyCard("No active items yet.") }
    }
}

@Composable
private fun ContinueProgressCard(item: MediaItem, viewModel: NextUpViewModel) {
    var editing by rememberSaveable(item.id) { mutableStateOf(false) }
    var finishing by rememberSaveable(item.id) { mutableStateOf(false) }

    ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CoverPlaceholder(item.mediaType.label.first().toString())
                Column(Modifier.weight(1f)) {
                    Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("${item.mediaType.label} - ${item.status.label}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (item.source.isNotBlank()) Text(item.source, style = MaterialTheme.typography.bodySmall)
                }
            }
            Text(progressDisplay(item), fontWeight = FontWeight.SemiBold)
            LinearProgressIndicator(progress = { progressRatio(item) }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { viewModel.adjustProgress(item, -1) }) { Text("-") }
                OutlinedButton(onClick = { viewModel.adjustProgress(item, 1) }) { Text("+") }
                Button(onClick = { viewModel.updateStatus(item, ItemStatus.InProgress) }) { Text("Continue") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { editing = !editing }, modifier = Modifier.weight(1f)) { Text("Update progress") }
                OutlinedButton(onClick = { finishing = true }, modifier = Modifier.weight(1f)) { Text("Mark finished") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = { viewModel.updateStatus(item, ItemStatus.Paused) }) { Text("Pause") }
                TextButton(onClick = { viewModel.updateStatus(item, ItemStatus.Dropped) }) { Text("Drop") }
            }
            if (editing) ProgressEditor(item, viewModel, onDone = { editing = false })
        }
    }

    if (finishing) {
        FinishDialog(
            item = item,
            viewModel = viewModel,
            onDismiss = { finishing = false }
        )
    }
}

@Composable
private fun ProgressEditor(item: MediaItem, viewModel: NextUpViewModel, onDone: () -> Unit) {
    var progressType by rememberSaveable(item.id) { mutableStateOf(item.progressType) }
    var current by rememberSaveable(item.id) { mutableStateOf(item.currentProgress.toString()) }
    var total by rememberSaveable(item.id) { mutableStateOf(item.totalProgress.takeIf { it > 0 }?.toString() ?: "") }
    var label by rememberSaveable(item.id) { mutableStateOf(item.progressLabel) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        EnumPicker("Progress type", progressType, ProgressType.entries, { it.label }) { progressType = it }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(current, { current = it.filter(Char::isDigit) }, label = { Text(currentProgressLabel(progressType)) }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(total, { total = it.filter(Char::isDigit) }, label = { Text(totalProgressLabel(progressType)) }, singleLine = true, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(label, { label = it }, label = { Text("Progress label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { current = (current.toIntOrNull()?.minus(1) ?: 0).coerceAtLeast(0).toString() }) { Text("-") }
            OutlinedButton(onClick = { current = ((current.toIntOrNull() ?: 0) + 1).toString() }) { Text("+") }
            Button(
                onClick = {
                    viewModel.updateProgress(item, progressType, current.toIntOrNull() ?: 0, total.toIntOrNull() ?: 0, label)
                    onDone()
                },
                modifier = Modifier.weight(1f)
            ) { Text("Save progress") }
        }
    }
}

@Composable
private fun FinishDialog(item: MediaItem, viewModel: NextUpViewModel, onDismiss: () -> Unit) {
    var rating by rememberSaveable(item.id) { mutableStateOf(item.rating?.toString() ?: "") }
    var ratingScale by rememberSaveable(item.id) { mutableStateOf(item.ratingScale.takeIf { it == 5 } ?: 10) }
    var review by rememberSaveable(item.id) { mutableStateOf(item.reviewNote.ifBlank { item.notes }) }
    var spoiler by rememberSaveable(item.id) { mutableStateOf(item.reviewSpoiler) }
    var wouldRecommend by rememberSaveable(item.id) { mutableStateOf(item.wouldRecommend) }
    var rewatchReread by rememberSaveable(item.id) { mutableStateOf(item.rewatchRereadSomeday) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Finish ${item.title}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = ratingScale == 5, onClick = { ratingScale = 5; rating = rating.toIntOrNull()?.coerceIn(1, 5)?.toString().orEmpty() }, label = { Text("1-5") })
                FilterChip(selected = ratingScale == 10, onClick = { ratingScale = 10 }, label = { Text("1-10") })
            }
            OutlinedTextField(
                rating,
                { rating = it.filter(Char::isDigit).take(2) },
                label = { Text("Rating") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(review, { review = it }, label = { Text("Personal review note") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(spoiler, onCheckedChange = { spoiler = it })
                Text("Review includes spoilers")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(wouldRecommend, onCheckedChange = { wouldRecommend = it })
                Text("Would recommend")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(rewatchReread, onCheckedChange = { rewatchReread = it })
                Text("Rewatch/reread someday")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                Button(
                    onClick = {
                        viewModel.finishItem(
                            item,
                            rating.toIntOrNull()?.coerceIn(1, ratingScale),
                            ratingScale,
                            review,
                            spoiler,
                            wouldRecommend,
                            rewatchReread
                        )
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Move to Finished") }
            }
        }
    }
}

@Composable
private fun ItemCard(item: MediaItem, viewModel: NextUpViewModel, state: NextUpUiState? = null) {
    var finishing by rememberSaveable(item.id) { mutableStateOf(false) }

    ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CoverPlaceholder(item.mediaType.label.first().toString())
                Column(Modifier.weight(1f)) {
                    Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("${item.mediaType.label} - ${item.status.label} - ${item.priority.label}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (item.source.isNotBlank()) Text(item.source, style = MaterialTheme.typography.bodySmall)
                }
            }
            if (item.reviewNote.isNotBlank()) Text(item.reviewNote, maxLines = 2, overflow = TextOverflow.Ellipsis)
            else if (item.notes.isNotBlank()) Text(item.notes, maxLines = 2, overflow = TextOverflow.Ellipsis)
            ReviewSummaryLine(item)
            RecommendationLine(item)
            MetadataLine(item)
            TagLine(item.genreTags + item.moodTags)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = { viewModel.updateStatus(item, ItemStatus.InProgress) }) { Text("Continue") }
                TextButton(onClick = { finishing = true }) { Text("Finish") }
                TextButton(onClick = { viewModel.toggleFavorite(item) }) { Text(if (item.favorite) "Unfavorite" else "Favorite") }
                TextButton(onClick = { viewModel.archive(item) }) { Text("Archive") }
            }
            if (state != null) ItemNotesAndReviewPanel(item, state.notesByItem[item.id].orEmpty(), viewModel)
            if (state != null) ListMembershipPanel(item, state, viewModel)
            MetadataCorrectionPanel(item, viewModel)
        }
    }

    if (finishing) {
        FinishDialog(item, viewModel, onDismiss = { finishing = false })
    }
}

@Composable
private fun ReviewSummaryLine(item: MediaItem) {
    val parts = buildList {
        item.rating?.let { add("Rating $it/${item.ratingScale}") }
        if (item.favorite) add("Favorite")
        if (item.wouldRecommend) add("Would recommend")
        if (item.rewatchRereadSomeday) add("Rewatch/reread someday")
        item.dateFinished?.let { add("Finished ${DateFormat.getDateInstance().format(Date(it))}") }
    }
    if (parts.isNotEmpty()) {
        Text(parts.joinToString(" - "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ItemNotesAndReviewPanel(item: MediaItem, notes: List<MediaNote>, viewModel: NextUpViewModel) {
    var expanded by rememberSaveable(item.id) { mutableStateOf(false) }
    var tab by rememberSaveable(item.id) { mutableStateOf(ItemDetailTab.Notes) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = { expanded = !expanded }) { Text("Notes") }
        if (expanded) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ItemDetailTab.entries.forEach { target ->
                    FilterChip(selected = tab == target, onClick = { tab = target }, label = { Text(target.label) })
                }
            }
            when (tab) {
                ItemDetailTab.Notes -> NotesTab(item, notes, viewModel)
                ItemDetailTab.Review -> PersonalReviewTab(item, viewModel)
            }
        }
    }
}

@Composable
private fun NotesTab(item: MediaItem, notes: List<MediaNote>, viewModel: NextUpViewModel) {
    var adding by rememberSaveable(item.id) { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(onClick = { adding = !adding }, modifier = Modifier.fillMaxWidth()) {
            Text(if (adding) "Close note editor" else "Add note")
        }
        if (adding) {
            NewNoteEditor(item, viewModel, onSaved = { adding = false })
        }
        if (notes.isEmpty()) {
            EmptyCard("Private notes, quotes, thoughts, and where-you-left-off notes will show here.")
        } else {
            notes.sortedByDescending { it.updatedAt }.forEach { note ->
                NoteCard(note, viewModel)
            }
        }
    }
}

@Composable
private fun NewNoteEditor(item: MediaItem, viewModel: NextUpViewModel, onSaved: () -> Unit) {
    var type by rememberSaveable(item.id) { mutableStateOf(NoteType.PrivateNote) }
    var body by rememberSaveable(item.id) { mutableStateOf("") }
    var spoiler by rememberSaveable(item.id) { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            EnumPicker("Note type", type, NoteType.entries, { it.label }) { type = it }
            OutlinedTextField(body, { body = it }, label = { Text(type.label) }, minLines = 3, modifier = Modifier.fillMaxWidth())
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(spoiler, onCheckedChange = { spoiler = it })
                Text("Mark as spoiler")
            }
            Button(
                onClick = {
                    viewModel.addNote(item, type, body, spoiler)
                    body = ""
                    spoiler = false
                    onSaved()
                },
                enabled = body.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Save note") }
        }
    }
}

@Composable
private fun NoteCard(note: MediaNote, viewModel: NextUpViewModel) {
    var editing by rememberSaveable(note.id) { mutableStateOf(false) }
    var revealed by rememberSaveable(note.id) { mutableStateOf(false) }
    var type by rememberSaveable(note.id) { mutableStateOf(note.noteType) }
    var body by rememberSaveable(note.id) { mutableStateOf(note.body) }
    var spoiler by rememberSaveable(note.id) { mutableStateOf(note.spoiler) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(note.noteType.label, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                if (note.spoiler) Text("Spoiler", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
            }
            if (editing) {
                EnumPicker("Note type", type, NoteType.entries, { it.label }) { type = it }
                OutlinedTextField(body, { body = it }, label = { Text("Note") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(spoiler, onCheckedChange = { spoiler = it })
                    Text("Mark as spoiler")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { editing = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            viewModel.updateNote(note, type, body, spoiler)
                            editing = false
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Save") }
                }
            } else if (note.spoiler && !revealed) {
                EmptyCard("Spoiler note hidden.")
                OutlinedButton(onClick = { revealed = true }, modifier = Modifier.fillMaxWidth()) { Text("Reveal spoiler") }
            } else {
                Text(note.body)
                Text(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(note.updatedAt)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { editing = true }) { Text("Edit") }
                    TextButton(onClick = { viewModel.deleteNote(note) }) { Text("Delete") }
                    if (note.spoiler && revealed) TextButton(onClick = { revealed = false }) { Text("Hide") }
                }
            }
        }
    }
}

@Composable
private fun PersonalReviewTab(item: MediaItem, viewModel: NextUpViewModel) {
    var ratingScale by rememberSaveable(item.id) { mutableStateOf(item.ratingScale.takeIf { it == 5 } ?: 10) }
    var rating by rememberSaveable(item.id) { mutableStateOf(item.rating?.toString() ?: "") }
    var review by rememberSaveable(item.id) { mutableStateOf(item.reviewNote) }
    var spoiler by rememberSaveable(item.id) { mutableStateOf(item.reviewSpoiler) }
    var spoilerRevealed by rememberSaveable(item.id) { mutableStateOf(false) }
    var wouldRecommend by rememberSaveable(item.id) { mutableStateOf(item.wouldRecommend) }
    var rewatchReread by rememberSaveable(item.id) { mutableStateOf(item.rewatchRereadSomeday) }
    var finishedDate by rememberSaveable(item.id) { mutableStateOf(item.dateFinished ?: if (item.status == ItemStatus.Finished) System.currentTimeMillis() else 0L) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = ratingScale == 5, onClick = { ratingScale = 5; rating = rating.toIntOrNull()?.coerceIn(1, 5)?.toString().orEmpty() }, label = { Text("1-5") })
                FilterChip(selected = ratingScale == 10, onClick = { ratingScale = 10 }, label = { Text("1-10") })
            }
            OutlinedTextField(rating, { rating = it.filter(Char::isDigit).take(2) }, label = { Text("Rating") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            if (item.reviewSpoiler && !spoilerRevealed && review == item.reviewNote && item.reviewNote.isNotBlank()) {
                EmptyCard("Spoiler review hidden.")
                OutlinedButton(onClick = { spoilerRevealed = true }, modifier = Modifier.fillMaxWidth()) { Text("Reveal spoiler review") }
            } else {
                OutlinedTextField(review, { review = it }, label = { Text("Review note") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(spoiler, onCheckedChange = { spoiler = it })
                Text("Review includes spoilers")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(wouldRecommend, onCheckedChange = { wouldRecommend = it })
                Text("Would recommend")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(rewatchReread, onCheckedChange = { rewatchReread = it })
                Text("Rewatch/reread someday")
            }
            Text(
                if (finishedDate > 0) "Finished ${DateFormat.getDateInstance().format(Date(finishedDate))}" else "Finished date not set",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { finishedDate = System.currentTimeMillis() }, modifier = Modifier.weight(1f)) { Text("Set today") }
                OutlinedButton(onClick = { finishedDate = 0L }, modifier = Modifier.weight(1f)) { Text("Clear date") }
            }
            Button(
                onClick = {
                    viewModel.updatePersonalReview(
                        item,
                        rating.toIntOrNull()?.coerceIn(1, ratingScale),
                        ratingScale,
                        review,
                        spoiler,
                        wouldRecommend,
                        rewatchReread,
                        finishedDate.takeIf { it > 0 }
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Save personal review") }
        }
    }
}

@Composable
private fun MetadataResultCard(metadata: MediaMetadata) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(metadata.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                listOfNotNull(
                    metadata.year.takeIf { it > 0 }?.toString(),
                    metadata.creator.takeIf { it.isNotBlank() },
                    metadata.genre.takeIf { it.isNotBlank() }
                ).joinToString(" - "),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (metadata.description.isNotBlank()) Text(metadata.description, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun MetadataCorrectionPanel(item: MediaItem, viewModel: NextUpViewModel) {
    var expanded by rememberSaveable(item.id) { mutableStateOf(false) }
    var title by rememberSaveable(item.id) { mutableStateOf(item.metadataTitle) }
    var year by rememberSaveable(item.id) { mutableStateOf(item.metadataYear.takeIf { it > 0 }?.toString() ?: "") }
    var creator by rememberSaveable(item.id) { mutableStateOf(item.metadataCreator.ifBlank { item.creator }) }
    var description by rememberSaveable(item.id) { mutableStateOf(item.metadataDescription) }
    var poster by rememberSaveable(item.id) { mutableStateOf(item.metadataPosterImage.ifBlank { item.coverImage }) }
    var genre by rememberSaveable(item.id) { mutableStateOf(item.metadataGenre.ifBlank { item.genreTags.joinToString(", ") }) }
    var runtime by rememberSaveable(item.id) { mutableStateOf(item.metadataRuntime.takeIf { it > 0 }?.toString() ?: item.length?.toString().orEmpty()) }
    var externalIds by rememberSaveable(item.id) { mutableStateOf(item.metadataExternalIds.joinToString(", ")) }
    var provider by rememberSaveable(item.id) { mutableStateOf(item.metadataSourceProvider) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = { expanded = !expanded }) { Text("Metadata") }
        if (expanded) {
            OutlinedTextField(title, { title = it }, label = { Text("Metadata title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(year, { year = it.filter(Char::isDigit) }, label = { Text("Year") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(runtime, { runtime = it.filter(Char::isDigit) }, label = { Text("Runtime/pages/episodes") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(creator, { creator = it }, label = { Text("Creator/author/director") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(genre, { genre = it }, label = { Text("Genre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(poster, { poster = it }, label = { Text("Poster/cover image") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(externalIds, { externalIds = it }, label = { Text("External IDs") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(provider, { provider = it }, label = { Text("Source provider") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(description, { description = it }, label = { Text("Description") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    viewModel.updateManualMetadata(
                        item,
                        title,
                        year.toIntOrNull() ?: 0,
                        creator,
                        description,
                        poster,
                        genre,
                        runtime.toIntOrNull() ?: 0,
                        externalIds,
                        provider
                    )
                    expanded = false
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Save metadata") }
        }
    }
}

@Composable
private fun CollectionSummaryCard(collection: MediaCollection, viewModel: NextUpViewModel) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(collection.list.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${collection.items.size} items", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = { viewModel.selectList(collection.list.id) }) { Text("Open") }
            }
            if (collection.list.description.isNotBlank()) Text(collection.list.description)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { viewModel.toggleListPinned(collection.list) }) { Text(if (collection.list.pinned) "Unpin" else "Pin") }
                TextButton(onClick = { viewModel.archiveList(collection.list) }) { Text("Archive") }
            }
        }
    }
}

@Composable
private fun CollectionDetail(collection: MediaCollection, state: NextUpUiState, viewModel: NextUpViewModel) {
    var name by rememberSaveable(collection.list.id) { mutableStateOf(collection.list.name) }
    var description by rememberSaveable(collection.list.id) { mutableStateOf(collection.list.description) }
    var itemToAdd by remember(collection.list.id) { mutableStateOf<MediaItem?>(null) }
    var itemNote by rememberSaveable(collection.list.id) { mutableStateOf("") }
    val existingIds = collection.items.map { it.second.id }.toSet()
    val availableItems = state.items.filterNot { it.id in existingIds }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("List name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(description, { description = it }, label = { Text("List notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            Button(onClick = { viewModel.renameList(collection.list, name, description) }, enabled = name.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                Text("Save list")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { viewModel.toggleListPinned(collection.list) }) { Text(if (collection.list.pinned) "Unpin" else "Pin") }
                OutlinedButton(onClick = { viewModel.archiveList(collection.list) }) { Text("Archive list") }
            }
            if (availableItems.isNotEmpty()) {
                EnumPicker("Add item", itemToAdd, listOf<MediaItem?>(null) + availableItems, { it?.title ?: "Choose item" }) { itemToAdd = it }
                OutlinedTextField(itemNote, { itemNote = it }, label = { Text("Item note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        itemToAdd?.let { viewModel.addItemToList(it, collection.list, itemNote) }
                        itemToAdd = null
                        itemNote = ""
                    },
                    enabled = itemToAdd != null,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Add to list") }
            }
        }
    }
}

@Composable
private fun CollectionItemCard(collection: MediaCollection, listItem: MediaListItem, item: MediaItem, viewModel: NextUpViewModel) {
    var note by rememberSaveable(collection.list.id, item.id) { mutableStateOf(listItem.customNote) }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CoverPlaceholder(item.mediaType.label.first().toString())
                Column(Modifier.weight(1f)) {
                    Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("${item.mediaType.label} - ${item.status.label}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (item.source.isNotBlank()) Text(item.source, style = MaterialTheme.typography.bodySmall)
                }
            }
            OutlinedTextField(note, { note = it }, label = { Text("List item note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { viewModel.moveListItem(collection, listItem, -1) }) { Text("Up") }
                OutlinedButton(onClick = { viewModel.moveListItem(collection, listItem, 1) }) { Text("Down") }
                Button(onClick = { viewModel.updateListItemNote(listItem, note) }, modifier = Modifier.weight(1f)) { Text("Save note") }
            }
            TextButton(onClick = { viewModel.removeItemFromList(item, collection.list) }) { Text("Remove from list") }
        }
    }
}

@Composable
private fun ListMembershipPanel(item: MediaItem, state: NextUpUiState, viewModel: NextUpViewModel) {
    var expanded by rememberSaveable(item.id) { mutableStateOf(false) }
    var targetList by remember(item.id) { mutableStateOf<MediaList?>(null) }
    val activeLists = state.mediaLists.filterNot { it.archived }
    val itemListIds = state.itemListIds[item.id].orEmpty()
    val itemLists = activeLists.filter { it.id in itemListIds }
    val availableLists = activeLists.filterNot { it.id in itemListIds }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = { expanded = !expanded }) {
            Text("Lists (${itemLists.size})")
        }
        if (expanded) {
            if (itemLists.isEmpty()) {
                Text("Not in any custom lists.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemLists.forEach { list ->
                        OutlinedButton(onClick = { viewModel.removeItemFromList(item, list) }) {
                            Text("Remove ${list.name}")
                        }
                    }
                }
            }
            if (availableLists.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    EnumPicker("Add to list", targetList, listOf<MediaList?>(null) + availableLists, { it?.name ?: "Choose list" }, Modifier.weight(1f)) {
                        targetList = it
                    }
                    Button(onClick = {
                        targetList?.let { viewModel.addItemToList(item, it) }
                        targetList = null
                    }, enabled = targetList != null) { Text("Add") }
                }
            }
        }
    }
}

@Composable
private fun SmartPickCard(pick: SmartPick, viewModel: NextUpViewModel) {
    val item = pick.item
    ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CoverPlaceholder(item.mediaType.label.first().toString())
                Column(Modifier.weight(1f)) {
                    Text(item.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(item.mediaType.label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(pick.whyPicked)
            TagLine(item.genreTags + item.moodTags)
            if (item.source.isNotBlank()) {
                Text("Platform/source: ${item.source}", style = MaterialTheme.typography.bodyMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = { viewModel.startItem(item) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Start")
                }
                OutlinedButton(onClick = { viewModel.pickAnother(item) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Shuffle, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Pick another")
                }
            }
            TextButton(onClick = { viewModel.saveForLater(item) }, modifier = Modifier.align(Alignment.End)) {
                Text("Save for later")
            }
        }
    }
}

@Composable
private fun CoverPlaceholder(text: String) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.width(54.dp).height(72.dp)) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TagLine(tags: List<String>) {
    if (tags.isNotEmpty()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            tags.take(6).forEach { tag ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Text(tag, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun RecommendationLine(item: MediaItem) {
    val line = recommendationText(item)
    if (line.isNotBlank()) {
        Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (item.sourceNote.isNotBlank()) {
            Text(item.sourceNote, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun MetadataLine(item: MediaItem) {
    val title = item.metadataTitle
    val details = listOfNotNull(
        item.metadataYear.takeIf { it > 0 }?.toString(),
        item.metadataCreator.takeIf { it.isNotBlank() },
        item.metadataGenre.takeIf { it.isNotBlank() },
        item.metadataRuntime.takeIf { it > 0 }?.let { "$it runtime/pages/episodes" }
    ).joinToString(" - ")
    if (title.isNotBlank() || details.isNotBlank() || item.metadataDescription.isNotBlank()) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (title.isNotBlank()) Text("Metadata: $title", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            if (details.isNotBlank()) Text(details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (item.metadataDescription.isNotBlank()) Text(item.metadataDescription, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
            if (item.metadataSourceProvider.isNotBlank()) Text("Source: ${item.metadataSourceProvider}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StatsSummary(stats: NextUpStats) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        StatCard("Backlog", stats.backlogCount.toString(), Modifier.weight(1f))
        StatCard("In progress", stats.inProgressCount.toString(), Modifier.weight(1f))
        StatCard("Finished month", stats.finishedThisMonth.toString(), Modifier.weight(1f))
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier.fillMaxWidth()) {
    Card(modifier = modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun InsightCard(text: String) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer), modifier = Modifier.fillMaxWidth()) {
        Text(text, modifier = Modifier.padding(14.dp), color = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun EmptyCard(text: String) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
        Text(text, modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> EnumPicker(
    label: String,
    selected: T,
    values: List<T>,
    itemLabel: (T) -> String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    onSelected: (T) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }, modifier = modifier) {
        OutlinedTextField(
            value = itemLabel(selected),
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            values.forEach { value ->
                DropdownMenuItem(text = { Text(itemLabel(value)) }, onClick = {
                    onSelected(value)
                    expanded = false
                })
            }
        }
    }
}

private fun MediaItem.dateAddedText(): String = DateFormat.getDateInstance().format(Date(dateAdded))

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

private fun currentProgressLabel(type: ProgressType): String =
    when (type) {
        ProgressType.Percent -> "Percent"
        ProgressType.EpisodeCount -> "Episode"
        ProgressType.SeasonEpisode -> "Episode"
        ProgressType.PageNumber -> "Page"
        ProgressType.ChapterNumber -> "Chapter"
        ProgressType.VolumeNumber -> "Volume"
        ProgressType.HoursMinutes -> "Minutes"
        ProgressType.Custom -> "Current"
    }

private fun totalProgressLabel(type: ProgressType): String =
    when (type) {
        ProgressType.Percent -> "Total"
        ProgressType.SeasonEpisode -> "Season"
        ProgressType.HoursMinutes -> "Total minutes"
        else -> "Total"
    }

private fun recommendationText(item: MediaItem): String {
    val name = item.recommendedBy.ifBlank { item.recommendationSource.ifBlank { item.recommendationSourceType.label } }
    return when (item.recommendationSourceType) {
        RecommendationSourceType.Friend,
        RecommendationSourceType.Family,
        RecommendationSourceType.Coworker -> if (name.isNotBlank()) "Recommended by: $name" else ""
        RecommendationSourceType.PersonalFind -> "Personal find"
        RecommendationSourceType.TikTok,
        RecommendationSourceType.YouTube,
        RecommendationSourceType.Reddit,
        RecommendationSourceType.Podcast,
        RecommendationSourceType.Article,
        RecommendationSourceType.AppWebsite -> "Found on: ${name.ifBlank { item.recommendationSourceType.label }}"
        RecommendationSourceType.Other -> if (name.isNotBlank()) "Recommended by: $name" else ""
    }
}

private fun buildDisplayStats(items: List<MediaItem>, timeFilter: StatsTimeFilter, mediaType: MediaType?): DisplayStats {
    val zone = ZoneId.systemDefault()
    val scopedItems = items.filter { mediaType == null || it.mediaType == mediaType }
    val backlogItems = scopedItems.filter {
        it.status == ItemStatus.Backlog || it.status == ItemStatus.Wishlist || it.status == ItemStatus.RewatchReread
    }
    val finishedItems = scopedItems.filter { it.status == ItemStatus.Finished }
    val finishedInRange = finishedItems.filter { isInStatsRange(it, timeFilter, zone) }
    val oldestBacklog = backlogItems.minByOrNull { it.dateAdded }
    val oldestAge = oldestBacklog?.let { ageDays(it) } ?: 0
    val inProgress = scopedItems.count { it.status == ItemStatus.InProgress || it.status == ItemStatus.Paused }
    val moviesWaiting = backlogItems.count { it.mediaType == MediaType.Movie }
    val booksThisMonth = scopedItems.count {
        it.status == ItemStatus.Finished &&
            it.mediaType == MediaType.Book &&
            isOnOrAfter(it, LocalDate.now(zone).withDayOfMonth(1), zone)
    }
    val insights = buildList {
        if (moviesWaiting > 0) add("You have $moviesWaiting movies waiting.")
        oldestBacklog?.let { add("Your oldest saved item is from ${friendlyAge(oldestAge)} ago.") }
        if (booksThisMonth > 0) add("You finished $booksThisMonth books this month.")
        if (inProgress > 0) add("You have $inProgress in-progress items.")
        if (inProgress >= 6) add("Maybe finish something before adding more.")
        if (backlogItems.count { it.priority == Priority.High || it.priority == Priority.Urgent } > 0) {
            add("A few top-priority picks are ready when you are.")
        }
    }
    val ratings = finishedInRange.mapNotNull { it.rating }
    return DisplayStats(
        totalBacklog = backlogItems.count { it.status == ItemStatus.Backlog },
        inProgress = inProgress,
        finishedThisWeek = finishedItems.count { isOnOrAfter(it, LocalDate.now(zone).minusDays(6), zone) },
        finishedThisMonth = finishedItems.count { isOnOrAfter(it, LocalDate.now(zone).withDayOfMonth(1), zone) },
        finishedThisYear = finishedItems.count { isOnOrAfter(it, LocalDate.now(zone).withDayOfYear(1), zone) },
        finishedByType = finishedInRange.groupingBy { it.mediaType }.eachCount(),
        mostCommonType = scopedItems.groupingBy { it.mediaType }.eachCount().maxByOrNull { it.value }?.key,
        oldestBacklog = oldestBacklog,
        oldestBacklogAgeDays = oldestAge,
        highPriorityBacklog = backlogItems
            .filter { it.priority == Priority.High || it.priority == Priority.Urgent }
            .sortedWith(compareByDescending<MediaItem> { it.priority.weight }.thenBy { it.dateAdded })
            .take(5),
        dropped = scopedItems.count { it.status == ItemStatus.Dropped },
        averageRating = ratings.takeIf { it.isNotEmpty() }?.average(),
        completionStreak = completionStreak(finishedItems, zone),
        insights = insights
    )
}

private fun isInStatsRange(item: MediaItem, filter: StatsTimeFilter, zone: ZoneId): Boolean =
    when (filter) {
        StatsTimeFilter.AllTime -> true
        StatsTimeFilter.ThisMonth -> isOnOrAfter(item, LocalDate.now(zone).withDayOfMonth(1), zone)
        StatsTimeFilter.ThisYear -> isOnOrAfter(item, LocalDate.now(zone).withDayOfYear(1), zone)
    }

private fun isOnOrAfter(item: MediaItem, start: LocalDate, zone: ZoneId): Boolean =
    Instant.ofEpochMilli(item.dateFinished ?: item.dateAdded).atZone(zone).toLocalDate() >= start

private fun completionStreak(finishedItems: List<MediaItem>, zone: ZoneId): Int {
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

private fun ageDays(item: MediaItem): Long {
    val oneDayMillis = 24L * 60L * 60L * 1000L
    return (System.currentTimeMillis() - item.dateAdded).coerceAtLeast(0L) / oneDayMillis
}

private fun friendlyAge(days: Long): String =
    when {
        days >= 365 -> "${days / 365} years"
        days >= 30 -> "${days / 30} months"
        days >= 7 -> "${days / 7} weeks"
        days == 1L -> "1 day"
        else -> "$days days"
    }
