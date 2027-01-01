package io.hibihako.app.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.hibihako.app.R
import io.hibihako.app.data.backup.BackupSection
import io.hibihako.app.data.backup.BackupSummary
import io.hibihako.app.data.database.TagEntity
import io.hibihako.app.data.history.HistoryLanguage
import io.hibihako.app.data.preferences.Appearance
import io.hibihako.app.data.preferences.HomeView
import io.hibihako.app.data.preferences.SavedFonts
import io.hibihako.app.data.storage.AppFonts
import io.hibihako.app.rendering.card.AnniversaryBackground
import io.hibihako.app.ui.components.controls.LocalAppIcon
import io.hibihako.app.ui.components.updates.UpdateAvailableDialog
import io.hibihako.app.ui.components.updates.UpdateDownloadDialog
import io.hibihako.app.ui.screens.detail.AnniversaryDetailScreen
import io.hibihako.app.ui.screens.editor.AnniversaryEditorDialog
import io.hibihako.app.ui.screens.home.HomeScreen
import io.hibihako.app.ui.screens.home.ToolPage
import io.hibihako.app.ui.screens.settings.AboutScreen
import io.hibihako.app.ui.screens.settings.BackupSettings
import io.hibihako.app.ui.screens.settings.CacheSettings
import io.hibihako.app.ui.screens.settings.FontSettingsScreen
import io.hibihako.app.ui.screens.settings.IconSettingsScreen
import io.hibihako.app.ui.screens.settings.SettingsPage
import io.hibihako.app.ui.screens.settings.SettingsScreen
import io.hibihako.app.ui.screens.settings.TagManagementScreen
import io.hibihako.app.ui.screens.settings.ThemeColorScreen
import io.hibihako.app.ui.screens.settings.ThemeSettings
import io.hibihako.app.ui.screens.share.AnniversaryShareScreen
import io.hibihako.app.ui.screens.tools.DateCalculatorSheet
import io.hibihako.app.ui.screens.tools.HistoryOnThisDayScreen
import io.hibihako.app.ui.state.BackupStatus
import io.hibihako.app.ui.state.CalendarSelection
import io.hibihako.app.ui.state.EditStatus
import io.hibihako.app.ui.state.activeTagFilter
import io.hibihako.app.ui.text.AppLanguage
import io.hibihako.app.ui.text.LocalUserText
import io.hibihako.app.ui.text.UserText
import io.hibihako.app.ui.text.userText
import java.time.LocalDate
import kotlinx.coroutines.flow.flowOf

private enum class CardPage { Style, Share }

private val selectedTagIdsSaver = Saver<Set<Long>, LongArray>(
    save = { it.toLongArray() },
    restore = { it.toSet() },
)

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
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    val tagNames = remember(tags) { tags.map { it.name } }
    val localeTag = stringResource(R.string.resource_locale)
    val converter = if (appearance.convertChinese && localeTag != AppLanguage.English.tag) {
        viewModel.chineseConverter.collectAsStateWithLifecycle().value
    } else null
    val display = remember(converter, localeTag, tagNames) {
        when {
            converter == null -> UserText.original
            localeTag == AppLanguage.TraditionalChinese.tag -> UserText(converter::toTraditional, tagNames)
            localeTag == AppLanguage.SimplifiedChinese.tag -> UserText(converter::toSimplified, tagNames)
            else -> UserText.original
        }
    }
    CompositionLocalProvider(LocalUserText provides display) {
        AnniversaryScreens(viewModel, appearance, fonts, tags, tagNames)
    }
}

@Composable
private fun AnniversaryScreens(
    viewModel: AnniversaryViewModel,
    appearance: Appearance,
    fonts: AppFonts?,
    tags: List<TagEntity>,
    tagNames: List<String>,
) {
    val context = LocalContext.current
    val today = rememberCalendarDate()
    val records by viewModel.records.collectAsStateWithLifecycle()
    val editStatus by viewModel.editStatus.collectAsStateWithLifecycle()
    val defaultStyle by viewModel.defaultStyle.collectAsStateWithLifecycle()
    val exportResolution by viewModel.exportResolution.collectAsStateWithLifecycle()
    val selectedSources by viewModel.historySources.collectAsStateWithLifecycle()
    val localeTag = stringResource(R.string.resource_locale)
    val historyLanguage = remember(localeTag) { HistoryLanguage.fromLocale(localeTag) }
    val historySource = selectedSources?.get(historyLanguage)
    val backups = viewModel.backups
    val updates = viewModel.updates
    val backupStatus by backups.status.collectAsStateWithLifecycle()
    val homeView by viewModel.homeView.collectAsStateWithLifecycle()
    val eventOrder by viewModel.eventOrder.collectAsStateWithLifecycle()
    val listState = rememberLazyGridState()
    val searchListState = rememberLazyGridState()
    var selectedTagIds by rememberSaveable(stateSaver = selectedTagIdsSaver) { mutableStateOf(emptySet()) }
    val activeTagIds = remember(selectedTagIds, tags) { activeTagFilter(selectedTagIds, tags) }
    var detailId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editorDate by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var cardPage by rememberSaveable { mutableStateOf<CardPage?>(null) }
    var appearanceExpanded by rememberSaveable { mutableStateOf(false) }
    var settingsPage by rememberSaveable { mutableStateOf<SettingsPage?>(null) }
    var showingSearch by rememberSaveable { mutableStateOf(false) }
    var toolPage by rememberSaveable { mutableStateOf<ToolPage?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var calendarSelection by rememberSaveable(selectedTagIds, searchQuery) {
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

    LaunchedEffect(settingsPage, cardPage) {
        if (settingsPage != SettingsPage.AppIcon && cardPage == null) viewModel.camera.clear()
    }
    val reminderTarget by viewModel.reminderTarget.collectAsStateWithLifecycle()
    LaunchedEffect(reminderTarget, records) {
        val target = reminderTarget ?: return@LaunchedEffect
        val loaded = records ?: return@LaunchedEffect
        viewModel.reminderTarget.value = null
        if (loaded.any { it.id == target }) {
            settingsPage = null
            toolPage = null
            editorDate = null
            cardPage = null
            closeSearch()
            detailId = target
        }
    }
    LaunchedEffect(backupStatus) {
        val message = backupStatus as? BackupStatus.Message ?: return@LaunchedEffect
        if (message.restored) {
            selectedTagIds = emptySet()
            listState.requestScrollToItem(0)
        }
        Toast.makeText(context, message.text, Toast.LENGTH_SHORT).show()
        backups.clearMessage()
    }
    LaunchedEffect(editStatus) {
        if (editStatus == EditStatus.Saved || editStatus == EditStatus.Deleted) {
            if (editStatus == EditStatus.Saved && detailId == null) selectedTagIds = emptySet()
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
    UpdateDownloadDialog(updates.download, updates::startDownload, updates::cancelDownload)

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
                onBack = { settingsPage = SettingsPage.Main },
            )
        }
    } else if (settingsPage == SettingsPage.AppIcon) {
        IconSettingsScreen(
            camera = viewModel.camera,
            onSave = viewModel::saveIcon,
            onBack = { settingsPage = SettingsPage.Main },
        )
    } else if (settingsPage == SettingsPage.About) {
        val updateSettings by updates.settings.collectAsStateWithLifecycle()
        AboutScreen(
            version = updates.installedVersion,
            autoCheck = updateSettings?.enabled,
            onAutoCheckChange = updates::setAutoCheck,
            checkForUpdates = updates::checkForUpdates,
            onDownload = updates::startDownload,
            onBack = { settingsPage = SettingsPage.Main },
        )
    } else if (settingsPage == SettingsPage.Main) {
        SettingsScreen(
            homeTitle = appearance.homeTitle,
            onHomeTitleChange = viewModel::setHomeTitle,
            eventOrder = eventOrder,
            onEventOrderChange = {
                listState.requestScrollToItem(0)
                searchListState.requestScrollToItem(0)
                viewModel.setEventOrder(it)
            },
            futureArrow = appearance.futureArrow,
            onFutureArrowChange = viewModel::setFutureArrow,
            convertChinese = appearance.convertChinese,
            onConvertChineseChange = viewModel::setConvertChinese,
            exportResolution = exportResolution,
            onResolutionChange = viewModel::setExportResolution,
            defaultStyle = defaultStyle,
            onDefaultStyleChange = viewModel::setDefaultStyle,
            historySources = historyLanguage.sources,
            historySource = historySource,
            onHistorySourceChange = { viewModel.setHistorySource(historyLanguage, it) },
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
                    onModeChange = viewModel::setThemeMode,
                )
            },
            cacheSettings = { CacheSettings(viewModel.cache) },
            backupSettings = {
                val presets by viewModel.fontStore.presets.collectAsStateWithLifecycle(initialValue = emptyList())
                val fontFiles = remember(fonts, presets) {
                    fonts?.let { SavedFonts(it.selection, presets.orEmpty()).files.size } ?: 0
                }
                BackupSettings(
                    status = backupStatus,
                    exportSummary = BackupSummary(
                        sections = BackupSection.entries.toSet(),
                        events = records.orEmpty().size,
                        tags = tags.size,
                        customIcon = LocalAppIcon.current != null,
                        fontFiles = fontFiles,
                        presets = presets?.size,
                    ),
                    estimate = backups::estimate,
                    onExport = backups::export,
                    onRead = backups::read,
                    onRestore = backups::confirmRestore,
                    onCancelRestore = backups::cancelRestore,
                )
            },
        )
    } else if (toolPage == ToolPage.History) {
        HistoryOnThisDayScreen(
            date = today,
            language = historyLanguage,
            source = historySource,
            load = viewModel::historyOn,
            onBack = { toolPage = null },
        )
    } else if (currentId == null) {
        HomeScreen(
            homeTitle = appearance.homeTitle?.let { userText(it) } ?: stringResource(R.string.home_title),
            records = records.orEmpty(),
            tags = tags,
            selectedTagIds = activeTagIds,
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
            chineseSearch = if (showingSearch) viewModel.chineseSearch.collectAsStateWithLifecycle().value else null,
            searchQuery = searchQuery,
            onSearchQueryChange = {
                searchQuery = it
                searchListState.requestScrollToItem(0)
            },
            onSelectTags = { ids ->
                selectedTagIds = ids
                listState.requestScrollToItem(0)
                searchListState.requestScrollToItem(0)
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
            val update by updates.available.collectAsStateWithLifecycle()
            update?.let { release ->
                UpdateAvailableDialog(
                    tag = release.tag,
                    installedVersion = updates.installedVersion,
                    onDownload = { updates.startDownload(release) },
                    onDisable = { updates.setAutoCheck(false) },
                    onIgnore = { updates.ignore(release.tag) },
                    onDismiss = updates::dismiss,
                )
            }
        }
    } else if (cardPage != null && currentRecord != null) {
        AnniversaryShareScreen(
            camera = viewModel.camera,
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
            onSave = { name, date, tag, reminder -> viewModel.save(currentId, name, date, tag, reminder) },
            onDelete = currentId?.let { id -> { viewModel.delete(id) } },
            onClearError = viewModel::clearEditStatus,
            onDismiss = {
                editorDate = null
                viewModel.clearEditStatus()
            },
        )
    }
}
