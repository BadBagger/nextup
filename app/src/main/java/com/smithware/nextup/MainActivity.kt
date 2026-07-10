package com.smithware.nextup

import android.os.Bundle
import androidx.activity.ComponentActivity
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smithware.nextup.data.ItemStatus
import com.smithware.nextup.data.MediaItem
import com.smithware.nextup.data.MediaType
import com.smithware.nextup.data.PickerMood
import com.smithware.nextup.data.PickerPriorityMode
import com.smithware.nextup.data.PickerStatusMode
import com.smithware.nextup.data.PickerTime
import com.smithware.nextup.data.Priority
import com.smithware.nextup.data.QueueSort
import com.smithware.nextup.data.SmartPick
import com.smithware.nextup.ui.theme.NextUpTheme
import java.text.DateFormat
import java.util.Date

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
                Screen.Continue -> ItemList(state.continueItems, viewModel, emptyText = "No active items yet.")
                Screen.Finished -> ItemList(state.finishedItems, viewModel, emptyText = "Finished items will land here.")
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
        items(state.continueItems) { ItemCard(it, viewModel) }
        if (state.continueItems.isEmpty()) item { EmptyCard("Start an item and it will show up here.") }
        item { SectionTitle("Next Up") }
        item {
            state.nextRecommendation?.let { ItemCard(it, viewModel) } ?: EmptyCard("Your next recommendation appears after you add backlog or wishlist items.")
        }
        item { SectionTitle("Recently added") }
        items(state.recentlyAdded) { ItemCard(it, viewModel) }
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

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 88.dp)) {
        item { OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        item { EnumPicker("Media type", mediaType, MediaType.entries, { it.label }) { mediaType = it } }
        item { EnumPicker("Status", status, ItemStatus.entries, { it.label }) { status = it } }
        item { EnumPicker("Priority", priority, Priority.entries, { it.label }) { priority = it } }
        item { OutlinedTextField(source, { source = it }, label = { Text("Platform/source") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(genreTags, { genreTags = it }, label = { Text("Genre tags") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(moodTags, { moodTags = it }, label = { Text("Mood tags") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(length, { length = it.filter(Char::isDigit) }, label = { Text("Length") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(progress, { progress = it }, label = { Text("Progress") }, singleLine = true, modifier = Modifier.weight(1f))
            }
        }
        item { OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, minLines = 3, modifier = Modifier.fillMaxWidth()) }
        item {
            Button(
                onClick = {
                    viewModel.addItem(title, mediaType, status, priority, source, notes, genreTags, moodTags, length, progress)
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
        item { OutlinedTextField(state.filters.mood, viewModel::setMood, label = { Text("Mood") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        items(state.filteredItems) { ItemCard(it, viewModel) }
        if (state.filteredItems.isEmpty()) item { EmptyCard("No queue items match these filters.") }
    }
}

@Composable
private fun ListsScreen(state: NextUpUiState, viewModel: NextUpViewModel) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 88.dp)) {
        state.lists.forEach { (type, itemsForType) ->
            item { SectionTitle("${type.label} (${itemsForType.size})") }
            items(itemsForType.take(4)) { ItemCard(it, viewModel) }
        }
        if (state.lists.isEmpty()) item { EmptyCard("Your media-type lists appear after adding items.") }
    }
}

@Composable
private fun WhatsNextScreen(state: NextUpUiState, viewModel: NextUpViewModel) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 88.dp)) {
        item { Text("One queue for everything you want to watch, read, hear, or play.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item {
            EnumPicker(
                "Media type",
                state.pickerFilters.mediaType,
                listOf<MediaType?>(null) + MediaType.entries.filterNot { it == MediaType.Other },
                { it?.let(::pickerMediaLabel) ?: "Anything" }
            ) { viewModel.setPickerMediaType(it) }
        }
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
        item {
            state.smartPick?.let { SmartPickCard(it, viewModel) }
                ?: EmptyCard("No matching items yet. Try fewer filters or add more to your queue.")
        }
    }
}

@Composable
private fun StatsScreen(state: NextUpUiState) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 88.dp)) {
        item { StatsSummary(state.stats) }
        item { StatCard("Total saved", state.stats.totalCount.toString()) }
        item { StatCard("Favorites", state.stats.favorites.toString()) }
        MediaType.entries.forEach { type ->
            val count = state.items.count { it.mediaType == type }
            if (count > 0) item { StatCard(type.label, count.toString()) }
        }
    }
}

@Composable
private fun SettingsScreen(state: NextUpUiState, viewModel: NextUpViewModel) {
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
    }
}

@Composable
private fun ItemList(items: List<MediaItem>, viewModel: NextUpViewModel, emptyText: String) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 88.dp)) {
        items(items) { ItemCard(it, viewModel) }
        if (items.isEmpty()) item { EmptyCard(emptyText) }
    }
}

@Composable
private fun ItemCard(item: MediaItem, viewModel: NextUpViewModel) {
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
            if (item.notes.isNotBlank()) Text(item.notes, maxLines = 2, overflow = TextOverflow.Ellipsis)
            TagLine(item.genreTags + item.moodTags)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = { viewModel.updateStatus(item, ItemStatus.InProgress) }) { Text("Continue") }
                TextButton(onClick = { viewModel.updateStatus(item, ItemStatus.Finished) }) { Text("Finish") }
                TextButton(onClick = { viewModel.toggleFavorite(item) }) { Text(if (item.favorite) "Unfavorite" else "Favorite") }
                TextButton(onClick = { viewModel.archive(item) }) { Text("Archive") }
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
