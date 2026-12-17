package io.hibihako.app.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.hibihako.app.R
import io.hibihako.app.data.Appearance
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.flow.flowOf

internal data class AnniversaryCardData(
    val id: Long,
    val name: String,
    val date: LocalDate,
    val tag: String?,
    val backgroundColor: Int? = null,
    val hasBackgroundPhoto: Boolean = false,
    val note: String = "",
) {
    fun daysFrom(today: LocalDate): Long = ChronoUnit.DAYS.between(today, date)
}

internal val anniversaryDateFormatter =
    DateTimeFormatter.ofPattern("uuuu年M月d日 EEEE", Locale.SIMPLIFIED_CHINESE)

private const val untaggedFilterId = 0L
private val anniversaryCardSidePadding = 20.dp

internal enum class ToolboxPage(@StringRes val label: Int) {
    History(R.string.history_on_this_day),
    DateCalculator(R.string.date_calculator),
}

@Composable
private fun rememberCalendarDate(): LocalDate {
    val context = LocalContext.current
    var date by remember { mutableStateOf(LocalDate.now()) }
    LifecycleStartEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                date = LocalDate.now()
            }
        }
        val filter = IntentFilter(Intent.ACTION_DATE_CHANGED).apply {
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        date = LocalDate.now()
        onStopOrDispose { context.unregisterReceiver(receiver) }
    }
    return date
}

@Composable
internal fun AnniversariesApp(viewModel: AnniversaryViewModel, appearance: Appearance) {
    val context = LocalContext.current
    val today = rememberCalendarDate()
    val records by viewModel.records.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    val editStatus by viewModel.editStatus.collectAsStateWithLifecycle()
    val backgroundStatus by viewModel.backgroundStatus.collectAsStateWithLifecycle()
    val exportResolution by viewModel.exportResolution.collectAsStateWithLifecycle()
    val historySource by viewModel.historySource.collectAsStateWithLifecycle()
    val backupStatus by viewModel.backupStatus.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val searchListState = rememberLazyListState()
    val tagNames = remember(tags) { tags.map { it.name } }
    val untagged = stringResource(R.string.untagged)
    var selectedTagId by rememberSaveable { mutableStateOf<Long?>(null) }
    val selectedTag = if (selectedTagId == untaggedFilterId) untagged
    else tags.firstOrNull { it.id == selectedTagId }?.name
    var detailId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var sharing by rememberSaveable { mutableStateOf(false) }
    var settingsPage by rememberSaveable { mutableStateOf<SettingsPage?>(null) }
    var showingSearch by rememberSaveable { mutableStateOf(false) }
    var toolboxPage by rememberSaveable { mutableStateOf<ToolboxPage?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val currentId = detailId
    val currentRecord = records?.firstOrNull { it.id == currentId }
    val photoFlow = remember(viewModel, currentId) {
        currentId?.let(viewModel::backgroundPhoto) ?: flowOf(null)
    }
    val photo = key(currentId) { photoFlow.collectAsStateWithLifecycle(initialValue = null).value }
        .takeIf { currentRecord?.hasBackgroundPhoto == true }
    val background = AnniversaryBackground(
        currentRecord?.backgroundColor,
        photo?.getOrNull(),
    )
    val backgroundPhotoFailed = photo?.isFailure == true

    BackHandler(enabled = !editing && (settingsPage != null || toolboxPage != null || showingSearch || currentId != null)) {
        when {
            settingsPage == SettingsPage.Main && backupStatus == BackupStatus.Restoring -> Unit
            settingsPage == SettingsPage.Main -> settingsPage = null
            settingsPage != null -> settingsPage = SettingsPage.Main
            sharing -> sharing = false
            detailId != null -> detailId = null
            toolboxPage != null -> toolboxPage = null
            showingSearch -> showingSearch = false
        }
    }

    LaunchedEffect(backgroundStatus) {
        if (backgroundStatus == BackgroundStatus.Failed) {
            Toast.makeText(context, R.string.background_failed, Toast.LENGTH_SHORT).show()
            viewModel.clearBackgroundError()
        }
    }
    LaunchedEffect(backupStatus) {
        val message = backupStatus as? BackupStatus.Message ?: return@LaunchedEffect
        if (message.restored) {
            selectedTagId = null
            listState.requestScrollToItem(0)
        }
        Toast.makeText(context, message.text, Toast.LENGTH_SHORT).show()
        viewModel.clearBackupMessage()
    }
    LaunchedEffect(editStatus) {
        if (editStatus == EditStatus.Saved || editStatus == EditStatus.Deleted) {
            if (editStatus == EditStatus.Saved && detailId == null) selectedTagId = null
            if (editStatus == EditStatus.Deleted) {
                detailId = null
                sharing = false
            }
            editing = false
            viewModel.clearEditStatus()
        }
    }
    LaunchedEffect(currentId, records) {
        if (currentId != null && records != null && currentRecord == null) {
            detailId = null
            editing = false
            sharing = false
        }
    }
    if (settingsPage == SettingsPage.Tags) {
        val tagEditStatus by viewModel.tagEditStatus.collectAsStateWithLifecycle()
        TagManagementScreen(
            tags = tags,
            records = records.orEmpty(),
            status = tagEditStatus,
            onSave = viewModel::saveTag,
            onDelete = viewModel::deleteTag,
            onClearStatus = viewModel::clearTagEditStatus,
            onBack = { settingsPage = SettingsPage.Main },
        )
    } else if (settingsPage == SettingsPage.About) {
        AboutScreen(onBack = { settingsPage = SettingsPage.Main })
    } else if (settingsPage == SettingsPage.Main) {
        SettingsScreen(
            exportResolution = exportResolution,
            onResolutionChange = viewModel::setExportResolution,
            historySource = historySource,
            onHistorySourceChange = viewModel::setHistorySource,
            onOpen = { settingsPage = it },
            onBack = { settingsPage = null },
            navigationEnabled = backupStatus != BackupStatus.Restoring,
            themeSettings = {
                ThemeSettings(
                    appearance = appearance,
                    onModeChange = viewModel::setThemeMode,
                    onColorChange = viewModel::setCustomThemeColor,
                    onWallpaperColor = viewModel::useWallpaperColor,
                )
            },
            backupSettings = {
                BackupSettings(
                    status = backupStatus,
                    onExport = viewModel::exportBackup,
                    onRead = viewModel::readBackup,
                    onRestore = viewModel::confirmRestore,
                    onCancelRestore = viewModel::cancelRestore,
                )
            },
        )
    } else if (toolboxPage == ToolboxPage.History) {
        HistoryOnThisDayScreen(
            date = today,
            source = historySource,
            load = viewModel::historyOn,
            onBack = { toolboxPage = null },
        )
    } else if (toolboxPage == ToolboxPage.DateCalculator) {
        DateCalculatorScreen(today = today, onBack = { toolboxPage = null })
    } else if (currentId == null && showingSearch) {
        AnniversarySearchScreen(
            records = records.orEmpty(),
            query = searchQuery,
            today = today,
            listState = searchListState,
            onQueryChange = {
                searchQuery = it
                searchListState.requestScrollToItem(0)
            },
            onOpen = { detailId = it },
            onBack = { showingSearch = false },
        )
    } else if (currentId == null) {
        HomeScreen(
            records = records.orEmpty(),
            tags = tagNames,
            selectedTag = selectedTag,
            today = today,
            listState = listState,
            onSelectTag = { name ->
                selectedTagId = if (name == untagged) untaggedFilterId
                else tags.firstOrNull { it.name == name }?.id
            },
            onOpen = { detailId = it },
            onOpenToolboxPage = { toolboxPage = it },
            onSettings = { settingsPage = SettingsPage.Main },
            onSearch = {
                searchQuery = ""
                showingSearch = true
            },
            onAdd = { editing = true },
        )
    } else if (sharing && currentRecord != null) {
        AnniversaryShareScreen(
            record = currentRecord,
            today = today,
            background = background,
            backgroundPhotoFailed = backgroundPhotoFailed,
            defaultResolution = exportResolution,
            onBack = { sharing = false },
        )
    } else {
        key(currentId) {
            AnniversaryDetailScreen(
                record = currentRecord,
                today = today,
                background = background,
                backgroundPhotoFailed = backgroundPhotoFailed,
                backgroundSaving = backgroundStatus == BackgroundStatus.Saving,
                onBack = { detailId = null },
                onEdit = { editing = true },
                onBackgroundColor = { viewModel.setBackgroundColor(currentId, it) },
                onBackgroundPhoto = { viewModel.setBackgroundPhoto(currentId, it) },
                onSaveNote = { viewModel.saveNote(currentId, it) },
                onShare = { sharing = true },
            )
        }
    }
    if (editing && (currentId == null || currentRecord != null)) {
        AnniversaryEditorDialog(
            record = currentRecord,
            today = today,
            tags = tagNames,
            editStatus = editStatus,
            onSave = { name, date, tag -> viewModel.save(currentId, name, date, tag) },
            onDelete = currentId?.let { id -> { viewModel.delete(id) } },
            onClearError = viewModel::clearEditStatus,
            onDismiss = {
                editing = false
                viewModel.clearEditStatus()
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeScreen(
    records: List<AnniversaryCardData>,
    tags: List<String>,
    selectedTag: String?,
    today: LocalDate,
    listState: LazyListState,
    onSelectTag: (String?) -> Unit,
    onOpen: (Long) -> Unit,
    onOpenToolboxPage: (ToolboxPage) -> Unit,
    onSettings: (() -> Unit)? = null,
    onSearch: (() -> Unit)? = null,
    onAdd: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val untagged = stringResource(R.string.untagged)
    val tagCounts = remember(records) { records.groupingBy { it.tag }.eachCount() }
    val filteredRecords = remember(records, selectedTag, untagged) {
        records.filter { selectedTag == null || (it.tag ?: untagged) == selectedTag }
    }
    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background),
                title = {
                    TagSelector(tags, tagCounts, records.size, selectedTag, onSelectTag)
                },
                actions = {
                    IconButton(onClick = { onSettings?.invoke() }, enabled = onSettings != null) {
                        Icon(Icons.Default.Settings, stringResource(R.string.settings))
                    }
                    IconButton(onClick = { onSearch?.invoke() }, enabled = onSearch != null) {
                        Icon(Icons.Default.Search, stringResource(R.string.search))
                    }
                    IconButton(onClick = { onAdd?.invoke() }, enabled = onAdd != null) {
                        Icon(Icons.Default.Add, stringResource(R.string.add_anniversary))
                    }
                },
            )
        },
    ) { insets ->
        Box(Modifier.fillMaxSize().padding(insets)) {
            if (filteredRecords.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.no_anniversaries), color = colors.onSurfaceVariant)
                }
            } else {
                AnniversaryCards(
                    records = filteredRecords,
                    today = today,
                    listState = listState,
                    onOpen = onOpen,
                    modifier = Modifier.fillMaxSize(),
                    bottomPadding = 96.dp,
                )
            }
            ToolboxButton(
                onOpenPage = onOpenToolboxPage,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = anniversaryCardSidePadding, bottom = 24.dp),
            )
        }
    }
}

@Composable
private fun ToolboxButton(onOpenPage: (ToolboxPage) -> Unit, modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        FloatingActionButton(onClick = { expanded = true }, shape = CircleShape) {
            Icon(painterResource(R.drawable.ic_toolbox), contentDescription = stringResource(R.string.toolbox))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = Color.Transparent,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ToolboxPage.entries.forEach { page ->
                    FilledTonalButton(
                        onClick = {
                            expanded = false
                            onOpenPage(page)
                        },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        val icon = when (page) {
                            ToolboxPage.History -> rememberVectorPainter(Icons.Default.DateRange)
                            ToolboxPage.DateCalculator -> painterResource(R.drawable.ic_calculator)
                        }
                        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(page.label))
                    }
                }
            }
        }
    }
}

@Composable
internal fun AnniversaryCards(
    records: List<AnniversaryCardData>,
    today: LocalDate,
    listState: LazyListState,
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 24.dp,
) {
    val ordered = remember(records, today) { sortAnniversaryCards(records, today) }
    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(
            start = anniversaryCardSidePadding, end = anniversaryCardSidePadding, top = 12.dp, bottom = bottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(ordered, key = { it.id }) { record ->
            AnniversaryCard(record, today, onClick = { onOpen(record.id) })
        }
    }
}

private data class AnniversarySortEntry(val record: AnniversaryCardData, val distance: Long)

internal fun sortAnniversaryCards(records: List<AnniversaryCardData>, today: LocalDate): List<AnniversaryCardData> =
    records.map { AnniversarySortEntry(it, abs(it.daysFrom(today))) }
        .sortedWith(compareBy<AnniversarySortEntry> { it.distance }.thenBy { it.record.date }.thenBy { it.record.id })
        .map { it.record }

@Composable
private fun TagSelector(
    tags: List<String>,
    tagCounts: Map<String?, Int>,
    total: Int,
    selectedTag: String?,
    onSelectTag: (String?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val all = stringResource(R.string.all_tags)
    val untagged = stringResource(R.string.untagged)
    Box {
        TextButton(onClick = { expanded = true }) {
            Text(
                text = selectedTag ?: all,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(Icons.Default.ArrowDropDown, stringResource(R.string.filter_tags))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            val options = listOf(null, untagged) + tags
            options.forEach { tag ->
                val count = when (tag) {
                    null -> total
                    untagged -> tagCounts[null] ?: 0
                    else -> tagCounts[tag] ?: 0
                }
                DropdownMenuItem(
                    text = { Text(tag ?: all, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    trailingIcon = {
                        Text(count.toString(), Modifier.widthIn(min = 24.dp), textAlign = TextAlign.End)
                    },
                    onClick = {
                        onSelectTag(tag)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun AnniversaryCard(record: AnniversaryCardData, today: LocalDate, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val distance = record.daysFrom(today)
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    record.name,
                    modifier = Modifier.weight(1f),
                    style = type.headlineSmall,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (distance >= 0) colors.primaryContainer else colors.secondaryContainer,
                    contentColor = if (distance >= 0) colors.onPrimaryContainer else colors.onSecondaryContainer,
                ) {
                    if (distance == 0L) {
                        Text(
                            stringResource(R.string.date_today),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            style = type.titleMedium,
                        )
                    } else {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                stringResource(if (distance > 0) R.string.date_future else R.string.date_past),
                                modifier = Modifier.alignByBaseline(),
                                style = type.labelMedium,
                                maxLines = 1,
                            )
                            Text(
                                abs(distance).toString(),
                                modifier = Modifier.alignByBaseline(),
                                style = type.headlineSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                            Text(
                                stringResource(R.string.day_unit),
                                modifier = Modifier.alignByBaseline(),
                                style = type.labelMedium,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    record.date.format(anniversaryDateFormatter),
                    modifier = Modifier.weight(1f),
                    style = type.bodyMedium,
                    fontSize = 14.sp,
                    color = colors.onSurfaceVariant,
                )
                Surface(
                    modifier = Modifier.widthIn(max = 128.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = colors.secondaryContainer,
                    contentColor = colors.onSecondaryContainer,
                ) {
                    Text(
                        record.tag ?: stringResource(R.string.untagged),
                        Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                        style = type.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
