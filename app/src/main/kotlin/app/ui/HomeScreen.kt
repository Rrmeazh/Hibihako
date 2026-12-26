package io.hibihako.app.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.hibihako.app.R
import io.hibihako.app.data.AnniversaryStyle
import io.hibihako.app.data.AppFonts
import io.hibihako.app.data.Appearance
import io.hibihako.app.data.HomeView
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
    val style: AnniversaryStyle = AnniversaryStyle(),
) {
    fun daysFrom(today: LocalDate): Long = ChronoUnit.DAYS.between(today, date)
}

internal val anniversaryDateFormatter =
    DateTimeFormatter.ofPattern("uuuu年M月d日 EEEE", Locale.SIMPLIFIED_CHINESE)

private const val untaggedFilterId = 0L

private enum class CardPage { Style, Share }

internal enum class ToolPage { History, DateCalculator }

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
internal fun AnniversariesApp(viewModel: AnniversaryViewModel, appearance: Appearance, fonts: AppFonts?) {
    val context = LocalContext.current
    val today = rememberCalendarDate()
    val records by viewModel.records.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    val editStatus by viewModel.editStatus.collectAsStateWithLifecycle()
    val defaultStyle by viewModel.defaultStyle.collectAsStateWithLifecycle()
    val exportResolution by viewModel.exportResolution.collectAsStateWithLifecycle()
    val historySource by viewModel.historySource.collectAsStateWithLifecycle()
    val backupStatus by viewModel.backupStatus.collectAsStateWithLifecycle()
    val homeView by viewModel.homeView.collectAsStateWithLifecycle()
    val listState = rememberLazyGridState()
    val searchListState = rememberLazyGridState()
    val tagNames = remember(tags) { tags.map { it.name } }
    val untagged = stringResource(R.string.untagged)
    var selectedTagId by rememberSaveable { mutableStateOf<Long?>(null) }
    val selectedTag = if (selectedTagId == untaggedFilterId) untagged
    else tags.firstOrNull { it.id == selectedTagId }?.name
    var detailId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editorDate by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var cardPage by rememberSaveable { mutableStateOf<CardPage?>(null) }
    var appearanceExpanded by rememberSaveable { mutableStateOf(false) }
    var settingsPage by rememberSaveable { mutableStateOf<SettingsPage?>(null) }
    var showingSearch by rememberSaveable { mutableStateOf(false) }
    var toolPage by rememberSaveable { mutableStateOf<ToolPage?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var calendarSelection by rememberSaveable(selectedTagId, searchQuery) {
        mutableStateOf<CalendarSelection?>(null)
    }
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

    fun closeSearch() {
        showingSearch = false
        searchQuery = ""
    }

    BackHandler(enabled = editorDate == null && (settingsPage != null || toolPage != null || showingSearch || currentId != null)) {
        when {
            settingsPage == SettingsPage.Main && backupStatus == BackupStatus.Restoring -> Unit
            settingsPage == SettingsPage.Main -> settingsPage = null
            settingsPage != null -> settingsPage = SettingsPage.Main
            cardPage != null -> cardPage = null
            detailId != null -> detailId = null
            toolPage != null -> toolPage = null
            showingSearch -> closeSearch()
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
                cardPage = null
            }
            editorDate = null
            viewModel.clearEditStatus()
        }
    }
    LaunchedEffect(currentId, records) {
        if (currentId != null && records != null && currentRecord == null) {
            detailId = null
            editorDate = null
            cardPage = null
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
    } else if (settingsPage == SettingsPage.ThemeColor) {
        ThemeColorScreen(
            appearance = appearance,
            today = today,
            onColorChange = viewModel::setCustomThemeColor,
            onWallpaperColor = viewModel::useWallpaperColor,
            onBack = { settingsPage = SettingsPage.Main },
        )
    } else if (settingsPage == SettingsPage.Fonts) {
        fonts?.let { saved ->
            FontSettingsScreen(
                saved = saved,
                store = viewModel.fontStore,
                today = today,
                onSave = viewModel::saveFonts,
                onBack = { settingsPage = SettingsPage.Main },
            )
        }
    } else if (settingsPage == SettingsPage.AppIcon) {
        IconSettingsScreen(
            onSave = viewModel.iconStore::save,
            onBack = { settingsPage = SettingsPage.Main },
        )
    } else if (settingsPage == SettingsPage.About) {
        val updates by viewModel.updateSettings.collectAsStateWithLifecycle()
        AboutScreen(
            version = viewModel.installedVersion,
            autoCheck = updates?.enabled,
            onAutoCheckChange = viewModel::setAutoCheck,
            checkForUpdates = viewModel::checkForUpdates,
            onBack = { settingsPage = SettingsPage.Main },
        )
    } else if (settingsPage == SettingsPage.Main) {
        SettingsScreen(
            exportResolution = exportResolution,
            defaultStyle = defaultStyle,
            onDefaultStyleChange = viewModel::setDefaultStyle,
            onResolutionChange = viewModel::setExportResolution,
            historySource = historySource,
            onHistorySourceChange = viewModel::setHistorySource,
            onOpen = { settingsPage = it },
            onBack = { settingsPage = null },
            navigationEnabled = backupStatus != BackupStatus.Restoring,
            themeSettings = {
                ThemeSettings(
                    appearance = appearance,
                    expanded = appearanceExpanded,
                    onToggle = { appearanceExpanded = !appearanceExpanded },
                    onThemeColor = { settingsPage = SettingsPage.ThemeColor },
                    fontName = fonts?.selection?.primary?.name,
                    onFonts = { settingsPage = SettingsPage.Fonts },
                    onAppIcon = { settingsPage = SettingsPage.AppIcon },
                    onHomeTitleChange = viewModel::setHomeTitle,
                    onModeChange = viewModel::setThemeMode,
                )
            },
            cacheSettings = { CacheSettings(viewModel.cache) },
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
    } else if (toolPage == ToolPage.History) {
        HistoryOnThisDayScreen(
            date = today,
            source = historySource,
            load = viewModel::historyOn,
            onBack = { toolPage = null },
        )
    } else if (currentId == null) {
        HomeScreen(
            homeTitle = appearance.homeTitle ?: stringResource(R.string.home_title),
            records = records.orEmpty(),
            tags = tagNames,
            selectedTag = selectedTag,
            today = today,
            listState = if (showingSearch) searchListState else listState,
            homeView = homeView,
            calendarSelection = calendarSelection,
            onCalendarSelect = { calendarSelection = it },
            onChangeView = { view ->
                if (view == HomeView.Calendar) calendarSelection = null
                listState.requestScrollToItem(0)
                searchListState.requestScrollToItem(0)
                viewModel.setHomeView(view)
            },
            showingSearch = showingSearch,
            searchQuery = searchQuery,
            onSearchQueryChange = {
                searchQuery = it
                searchListState.requestScrollToItem(0)
            },
            onSelectTag = { name ->
                selectedTagId = if (name == untagged) untaggedFilterId
                else tags.firstOrNull { it.name == name }?.id
                if (showingSearch) searchListState.requestScrollToItem(0) else listState.requestScrollToItem(0)
            },
            onOpen = { detailId = it },
            onOpenToolPage = { toolPage = it },
            onSettings = {
                appearanceExpanded = false
                settingsPage = SettingsPage.Main
            },
            onSearch = {
                if (showingSearch) {
                    closeSearch()
                } else {
                    searchListState.requestScrollToItem(0)
                    showingSearch = true
                }
            },
            onAdd = { editorDate = today },
        )
        if (toolPage == ToolPage.DateCalculator) {
            DateCalculatorSheet(
                today = today,
                onAdd = { date ->
                    toolPage = null
                    editorDate = date
                },
                onDismiss = { toolPage = null },
            )
        } else if (editorDate == null && !showingSearch) {
            val update by viewModel.availableUpdate.collectAsStateWithLifecycle()
            update?.let { tag ->
                UpdateAvailableDialog(
                    tag = tag,
                    installedVersion = viewModel.installedVersion,
                    onDisable = { viewModel.setAutoCheck(false) },
                    onIgnore = { viewModel.ignoreUpdate(tag) },
                    onDismiss = viewModel::dismissUpdate,
                )
            }
        }
    } else if (cardPage != null && currentRecord != null) {
        AnniversaryShareScreen(
            record = currentRecord,
            today = today,
            background = background,
            backgroundPhotoFailed = backgroundPhotoFailed,
            defaultResolution = exportResolution,
            onSaveStyle = if (cardPage == CardPage.Style) { style, newBackground ->
                viewModel.saveStyle(currentId, style, newBackground)
            } else null,
            onBack = { cardPage = null },
        )
    } else {
        key(currentId) {
            AnniversaryDetailScreen(
                record = currentRecord,
                today = today,
                background = background,
                backgroundPhotoFailed = backgroundPhotoFailed,
                onBack = { detailId = null },
                onEdit = { editorDate = currentRecord?.date },
                onStyle = { cardPage = CardPage.Style },
                onSaveNote = { viewModel.saveNote(currentId, it) },
                onShare = { cardPage = CardPage.Share },
            )
        }
    }
    val initialDate = editorDate
    if (initialDate != null && (currentId == null || currentRecord != null)) {
        AnniversaryEditorDialog(
            record = currentRecord,
            initialDate = initialDate,
            tags = tagNames,
            editStatus = editStatus,
            onSave = { name, date, tag -> viewModel.save(currentId, name, date, tag) },
            onDelete = currentId?.let { id -> { viewModel.delete(id) } },
            onClearError = viewModel::clearEditStatus,
            onDismiss = {
                editorDate = null
                viewModel.clearEditStatus()
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeScreen(
    homeTitle: String,
    records: List<AnniversaryCardData>,
    tags: List<String>,
    selectedTag: String?,
    today: LocalDate,
    listState: LazyGridState,
    homeView: HomeView,
    calendarSelection: CalendarSelection?,
    onCalendarSelect: (CalendarSelection) -> Unit,
    onChangeView: (HomeView) -> Unit,
    showingSearch: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSelectTag: (String?) -> Unit,
    onOpen: (Long) -> Unit,
    onOpenToolPage: (ToolPage) -> Unit,
    onSearch: () -> Unit,
    onSettings: (() -> Unit)? = null,
    onAdd: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val untagged = stringResource(R.string.untagged)
    val keyword = if (showingSearch) searchQuery.trim() else ""
    val tagCounts = remember(records) { records.groupingBy { it.tag }.eachCount() }
    val filteredRecords = remember(records, selectedTag, untagged, keyword) {
        filterAnniversaryCards(records, selectedTag, untagged, keyword)
    }
    val openRecord: (Long) -> Unit = { id ->
        focusManager.clearFocus()
        onOpen(id)
    }
    Scaffold(
        containerColor = colors.background,
        topBar = {
            BoxWithConstraints(Modifier.windowInsetsPadding(TopAppBarDefaults.windowInsets).homeBarWidth()) {
                val tagMaxWidth = minOf(maxWidth, contentMaxWidth) * tagWidthFraction
                TopAppBar(
                    expandedHeight = titleControlHeight(),
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacingSmall),
                        ) {
                            AppIcon(Modifier.size(appIconSize))
                            Text(
                                text = homeTitle,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    actions = {
                        TagSelector(
                            tags, tagCounts, records.size, selectedTag, onSelectTag,
                            modifier = Modifier.widthIn(max = tagMaxWidth),
                        )
                        IconButton(onClick = {
                            if (showingSearch) {
                                focusManager.clearFocus()
                                keyboard?.hide()
                            }
                            onSearch()
                        }) {
                            // Account for the inset around the magnifying glass in the vector.
                            val labelSize = MaterialTheme.typography.titleLarge.fontSize
                            val iconSize = with(LocalDensity.current) { labelSize.toDp() * searchIconScale }
                            Icon(
                                Icons.Default.Search,
                                stringResource(R.string.search),
                                Modifier.size(iconSize).offset(y = searchIconOffset),
                            )
                        }
                    },
                )
            }
        },
        bottomBar = {
            Surface(modifier = Modifier.imePadding(), color = colors.surfaceContainer) {
                Row(
                    modifier = Modifier.windowInsetsPadding(BottomAppBarDefaults.windowInsets).homeBarWidth()
                        .height(controlHeight).padding(horizontal = spacingExtraSmall),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HomeActionButton(R.string.add_anniversary, rememberVectorPainter(Icons.Default.Add)) {
                        focusManager.clearFocus()
                        onAdd()
                    }
                    HomeActionButton(R.string.date_calculator, painterResource(R.drawable.ic_calculator)) {
                        focusManager.clearFocus()
                        onOpenToolPage(ToolPage.DateCalculator)
                    }
                    ViewMenu(homeView, onChangeView)
                    HomeActionButton(R.string.history_on_this_day, painterResource(R.drawable.ic_history)) {
                        onOpenToolPage(ToolPage.History)
                    }
                    HomeActionButton(R.string.settings, rememberVectorPainter(Icons.Default.Settings), onSettings)
                }
            }
        },
    ) { insets ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(insets)) {
            val layout = HomeLayout(maxWidth, squares = homeView == HomeView.Grid)
            Column(Modifier.fillMaxSize()) {
                AnimatedVisibility(visible = showingSearch) {
                    AnniversarySearchField(
                        query = searchQuery,
                        active = showingSearch,
                        onQueryChange = onSearchQueryChange,
                        modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = layout.sidePadding, vertical = spacingSmall),
                    )
                }
                val listModifier = Modifier.fillMaxWidth().weight(1f)
                if (filteredRecords.isEmpty() && (homeView != HomeView.Calendar || keyword.isNotEmpty())) {
                    Box(listModifier, contentAlignment = Alignment.Center) {
                        val message = if (keyword.isEmpty()) R.string.no_anniversaries else R.string.no_search_results
                        Text(stringResource(message), color = colors.onSurfaceVariant)
                    }
                } else if (homeView == HomeView.Calendar) {
                    AnniversaryCalendar(
                        records = filteredRecords,
                        sideBySide = layout.columns == 2,
                        today = today,
                        selection = calendarSelection,
                        onSelect = onCalendarSelect,
                        listState = listState,
                        onOpen = openRecord,
                        modifier = listModifier.padding(horizontal = layout.sidePadding),
                    )
                } else {
                    AnniversaryCards(
                        records = filteredRecords,
                        layout = layout,
                        today = today,
                        listState = listState,
                        onOpen = openRecord,
                        modifier = listModifier,
                    )
                }
            }
        }
    }
}

internal fun filterAnniversaryCards(
    records: List<AnniversaryCardData>,
    selectedTag: String?,
    untagged: String,
    keyword: String,
): List<AnniversaryCardData> = records.filter { record ->
    (selectedTag == null || (record.tag ?: untagged) == selectedTag) && record.name.contains(keyword, ignoreCase = true)
}

@Composable
private fun HomeActionButton(@StringRes label: Int, icon: Painter, onClick: (() -> Unit)?) {
    IconButton(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        modifier = Modifier.size(controlHeight),
    ) {
        Icon(icon, contentDescription = stringResource(label), modifier = Modifier.size(actionIconSize))
    }
}

@Composable
private fun HomeView.icon(): Painter = when (this) {
    HomeView.List -> rememberVectorPainter(Icons.AutoMirrored.Filled.List)
    HomeView.Grid -> painterResource(R.drawable.ic_view_grid)
    HomeView.Calendar -> rememberVectorPainter(Icons.Default.DateRange)
}

@Composable
private fun ViewMenu(selected: HomeView, onChangeView: (HomeView) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        HomeActionButton(R.string.switch_view, selected.icon()) { expanded = true }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            HomeView.entries.forEach { view ->
                val label = when (view) {
                    HomeView.List -> R.string.view_list
                    HomeView.Grid -> R.string.view_grid
                    HomeView.Calendar -> R.string.view_calendar
                }
                DropdownMenuItem(
                    text = { Text(stringResource(label)) },
                    leadingIcon = { Icon(view.icon(), contentDescription = null) },
                    trailingIcon = {
                        if (view == selected) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    },
                    onClick = {
                        expanded = false
                        if (view != selected) onChangeView(view)
                    },
                )
            }
        }
    }
}

@Composable
private fun AnniversaryCards(
    records: List<AnniversaryCardData>,
    layout: HomeLayout,
    today: LocalDate,
    listState: LazyGridState,
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(layout.columns),
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(cardGap),
        modifier = modifier,
        contentPadding = PaddingValues(
            start = layout.sidePadding, end = layout.sidePadding, top = cardGap, bottom = spacingExtraLarge,
        ),
        verticalArrangement = Arrangement.spacedBy(cardGap),
    ) {
        items(records, key = { it.id }) { record ->
            if (layout.squares) {
                AnniversarySquare(record, today, onClick = { onOpen(record.id) })
            } else {
                AnniversaryCard(record, today, onClick = { onOpen(record.id) })
            }
        }
    }
}

@Composable
private fun TagSelector(
    tags: List<String>,
    tagCounts: Map<String?, Int>,
    total: Int,
    selectedTag: String?,
    onSelectTag: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val all = stringResource(R.string.all_tags)
    val untagged = stringResource(R.string.untagged)
    Box(modifier) {
        TextButton(
            onClick = { expanded = true },
            contentPadding = PaddingValues(horizontal = spacingMedium, vertical = spacingExtraSmall),
        ) {
            Text(
                text = selectedTag ?: all,
                modifier = Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Normal,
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
                        Text(count.toString(), Modifier.widthIn(min = tagCountMinWidth), textAlign = TextAlign.End)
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
internal fun AnniversaryCard(record: AnniversaryCardData, today: LocalDate, onClick: (() -> Unit)? = null) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val distance = record.daysFrom(today)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cardCornerRadius),
        border = BorderStroke(outlineWidth, colors.outlineVariant),
    ) {
        Column(
            modifier = (if (onClick == null) Modifier else Modifier.clickable(onClick = onClick))
                .padding(horizontal = spacingLarge, vertical = rowVerticalPadding),
            verticalArrangement = Arrangement.spacedBy(eventRowGap),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacingMedium),
            ) {
                Text(
                    record.name,
                    modifier = Modifier.weight(1f).alignByBaseline(),
                    style = type.headlineSmall,
                    fontSize = homeEventNameSize,
                    lineHeight = eventLineHeight,
                    fontWeight = FontWeight.Normal,
                )
                CountdownSurface(ListCountdownShape(distance), Modifier.alignByBaseline()) {
                    val countdownPadding = Modifier.padding(
                        horizontal = spacingMedium,
                        vertical = badgeVerticalPadding,
                    )
                    if (distance == 0L) {
                        Text(
                            stringResource(R.string.date_today),
                            modifier = countdownPadding,
                            style = type.titleMedium,
                            fontSize = homeEventNameSize,
                            lineHeight = eventLineHeight,
                        )
                    } else {
                        Row(
                            modifier = countdownPadding,
                            horizontalArrangement = Arrangement.spacedBy(spacingExtraSmall),
                        ) {
                            Text(
                                stringResource(if (distance > 0) R.string.date_future else R.string.date_past),
                                modifier = Modifier.alignByBaseline(),
                                style = type.labelMedium,
                                fontSize = homeEventDateSize,
                                maxLines = 1,
                            )
                            Text(
                                abs(distance).toString(),
                                modifier = Modifier.alignByBaseline(),
                                style = type.headlineSmall,
                                fontSize = homeEventNameSize,
                                lineHeight = eventLineHeight,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                            Text(
                                stringResource(R.string.day_unit),
                                modifier = Modifier.alignByBaseline(),
                                style = type.labelMedium,
                                fontSize = homeEventDateSize,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacingMedium),
            ) {
                Text(
                    record.date.format(anniversaryDateFormatter),
                    modifier = Modifier.weight(1f).alignByBaseline(),
                    style = type.bodyMedium,
                    fontSize = homeEventDateSize,
                    lineHeight = type.labelMedium.lineHeight,
                    color = colors.onSurfaceVariant,
                )
                AnniversaryTag(record.tag, Modifier.alignByBaseline())
            }
        }
    }
}

@Composable
private fun CountdownSurface(
    shape: Shape,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = shape,
        color = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer,
        content = content,
    )
}

@Composable
private fun AnniversaryTag(tag: String?, modifier: Modifier = Modifier) {
    val colors = anniversaryTagColors(tag)
    Text(
        tag ?: stringResource(R.string.untagged),
        modifier = modifier.widthIn(max = listCardMinWidth * tagWidthFraction)
            .background(colors.fill, RoundedCornerShape(eventTagRadius))
            .padding(horizontal = eventTagPadding, vertical = badgeVerticalPadding),
        color = colors.text,
        style = MaterialTheme.typography.labelMedium,
        fontSize = homeEventDateSize,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun AnniversarySquare(record: AnniversaryCardData, today: LocalDate, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier.aspectRatio(1f),
        shape = RoundedCornerShape(cardCornerRadius),
        border = BorderStroke(outlineWidth, colors.outlineVariant),
    ) {
        AnniversaryCardPreview(
            options = anniversaryCardOptions(record, today, mode = CardMode.Compact),
            modifier = Modifier.fillMaxSize(),
        )
    }
}
