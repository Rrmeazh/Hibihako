package io.hibihako.app.ui.screens.home

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import io.hibihako.app.R
import io.hibihako.app.data.database.TagEntity
import io.hibihako.app.data.preferences.HomeView
import io.hibihako.app.rendering.card.CardMode
import io.hibihako.app.ui.components.anniversary.AnniversaryCard
import io.hibihako.app.ui.components.anniversary.AnniversaryCardPreview
import io.hibihako.app.ui.components.anniversary.anniversaryCardOptions
import io.hibihako.app.ui.components.controls.AppCard
import io.hibihako.app.ui.components.controls.AppIcon
import io.hibihako.app.ui.components.controls.AppIconButton
import io.hibihako.app.ui.components.controls.AppScaffold
import io.hibihako.app.ui.components.controls.AppText
import io.hibihako.app.ui.components.controls.AppTextButton
import io.hibihako.app.ui.components.controls.AutoSizeText
import io.hibihako.app.ui.components.controls.verticalScrollbar
import io.hibihako.app.ui.layout.HomeLayout
import io.hibihako.app.ui.layout.actionIconSize
import io.hibihako.app.ui.layout.appIconSize
import io.hibihako.app.ui.layout.cardGap
import io.hibihako.app.ui.layout.contentMaxWidth
import io.hibihako.app.ui.layout.controlHeight
import io.hibihako.app.ui.layout.homeBarWidth
import io.hibihako.app.ui.layout.searchIconOffset
import io.hibihako.app.ui.layout.searchIconScale
import io.hibihako.app.ui.layout.spacingExtraLarge
import io.hibihako.app.ui.layout.spacingExtraSmall
import io.hibihako.app.ui.layout.spacingMedium
import io.hibihako.app.ui.layout.spacingSmall
import io.hibihako.app.ui.layout.tagCountMinWidth
import io.hibihako.app.ui.layout.tagWidthFraction
import io.hibihako.app.ui.layout.titleControlHeight
import io.hibihako.app.ui.state.AnniversaryCardData
import io.hibihako.app.ui.state.CalendarSelection
import io.hibihako.app.ui.state.filterAnniversaryCards
import io.hibihako.app.ui.state.toggleTag
import io.hibihako.app.ui.state.untaggedFilterId
import io.hibihako.app.ui.text.ChineseSearch
import io.hibihako.app.ui.text.tagLabel
import java.time.LocalDate

internal enum class ToolPage { History, DateCalculator }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeScreen(
    homeTitle: String,
    records: List<AnniversaryCardData>,
    tags: List<TagEntity>,
    selectedTagIds: Set<Long>,
    today: LocalDate,
    listState: LazyGridState,
    homeView: HomeView,
    calendarSelection: CalendarSelection?,
    onCalendarSelect: (CalendarSelection) -> Unit,
    onChangeView: (HomeView) -> Unit,
    showingSearch: Boolean,
    chineseSearch: ChineseSearch?,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSelectTags: (Set<Long>) -> Unit,
    onOpen: (Long) -> Unit,
    onOpenToolPage: (ToolPage) -> Unit,
    onSearch: () -> Unit,
    onSettings: (() -> Unit)? = null,
    onAdd: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val keyword = if (showingSearch) searchQuery.trim() else ""
    val tagCounts = remember(records) { records.groupingBy { it.tagId }.eachCount() }
    val filteredRecords = remember(records, selectedTagIds, keyword, chineseSearch) {
        filterAnniversaryCards(records, selectedTagIds, keyword, chineseSearch)
    }
    val openRecord: (Long) -> Unit = { id ->
        focusManager.clearFocus()
        onOpen(id)
    }
    AppScaffold(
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
                            AppText(
                                text = homeTitle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    actions = {
                        TagSelector(
                            tags, tagCounts, records.size, selectedTagIds, onSelectTags,
                            modifier = Modifier.widthIn(max = tagMaxWidth),
                        )
                        AppIconButton(onClick = {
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
                            .padding(start = layout.sidePadding, top = spacingSmall, end = layout.sidePadding),
                    )
                }
                val listModifier = Modifier.fillMaxWidth().weight(1f)
                if (filteredRecords.isEmpty() && (homeView != HomeView.Calendar || keyword.isNotEmpty())) {
                    Box(listModifier, contentAlignment = Alignment.Center) {
                        val message = if (keyword.isEmpty()) R.string.no_anniversaries else R.string.no_search_results
                        AppText(stringResource(message), color = colors.onSurfaceVariant)
                    }
                } else if (homeView == HomeView.Calendar) {
                    AnniversaryCalendar(
                        records = filteredRecords,
                        layout = layout,
                        today = today,
                        selection = calendarSelection,
                        onSelect = onCalendarSelect,
                        listState = listState,
                        onOpen = openRecord,
                        modifier = listModifier,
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

@Composable
private fun HomeActionButton(@StringRes label: Int, icon: Painter, onClick: (() -> Unit)?) {
    AppIconButton(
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
                    text = { AppText(stringResource(label)) },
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
        modifier = modifier.padding(top = cardGap).verticalScrollbar(listState, layout.columns),
        contentPadding = PaddingValues(
            start = layout.sidePadding, end = layout.sidePadding, bottom = spacingExtraLarge,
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
    tags: List<TagEntity>,
    tagCounts: Map<Long?, Int>,
    total: Int,
    selectedTagIds: Set<Long>,
    onSelectTags: (Set<Long>) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val all = stringResource(R.string.all_tags)
    val selected = selectedTagIds.singleOrNull()
    val title = when (val count = selectedTagIds.size) {
        0 -> all
        1 -> tagLabel(tags.firstOrNull { it.id == selected }?.name, distinguishDuplicates = true)
        else -> pluralStringResource(R.plurals.selected_tag_count, count, count)
    }
    Box(modifier) {
        AppTextButton(
            onClick = { expanded = true },
            contentPadding = PaddingValues(horizontal = spacingMedium, vertical = spacingExtraSmall),
        ) {
            Box(Modifier.weight(1f, fill = false)) {
                val style = MaterialTheme.typography.titleLarge
                if (selected == null || selected == untaggedFilterId) {
                    AutoSizeText(title, style)
                } else {
                    AppText(title, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Icon(Icons.Default.ArrowDropDown, stringResource(R.string.filter_tags))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            @Composable
            fun TagOption(id: Long?, label: String, count: Int) {
                val checked = if (id == null) selectedTagIds.isEmpty() else id in selectedTagIds
                DropdownMenuItem(
                    modifier = Modifier.semantics {
                        role = Role.Checkbox
                        toggleableState = ToggleableState(checked)
                    },
                    text = { AppText(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Checkbox(checked = checked, onCheckedChange = null) },
                    trailingIcon = {
                        AppText(count.toString(), Modifier.widthIn(min = tagCountMinWidth), textAlign = TextAlign.End)
                    },
                    onClick = {
                        if (id == null) {
                            onSelectTags(emptySet())
                            expanded = false
                        } else {
                            onSelectTags(selectedTagIds.toggleTag(id))
                        }
                    },
                )
            }
            TagOption(null, all, total)
            HorizontalDivider()
            TagOption(untaggedFilterId, tagLabel(null), tagCounts[null] ?: 0)
            tags.forEach { tag ->
                TagOption(tag.id, tagLabel(tag.name, distinguishDuplicates = true), tagCounts[tag.id] ?: 0)
            }
        }
    }
}

@Composable
private fun AnniversarySquare(record: AnniversaryCardData, today: LocalDate, onClick: () -> Unit) {
    AppCard(onClick = onClick, modifier = Modifier.aspectRatio(1f)) {
        AnniversaryCardPreview(
            options = anniversaryCardOptions(record, today, mode = CardMode.Compact),
            modifier = Modifier.fillMaxSize(),
        )
    }
}
