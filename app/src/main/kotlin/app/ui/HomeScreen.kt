package io.hibihako.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.hibihako.app.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

internal data class AnniversaryCardData(
    val id: Long,
    val name: String,
    val date: LocalDate,
    val tag: String?,
)

internal val anniversaryDateFormatter =
    DateTimeFormatter.ofPattern("uuuu年M月d日 EEEE", Locale.SIMPLIFIED_CHINESE)

@Composable
internal fun AnniversariesApp(viewModel: AnniversaryViewModel) {
    val today = LocalDate.now()
    val records by viewModel.records.collectAsStateWithLifecycle()
    val saveStatus by viewModel.saveStatus.collectAsStateWithLifecycle()
    val examples = remember(today) {
        listOf(
            AnniversaryCardData(-1, "第一次见面", today.minusDays(128), "纪念"),
            AnniversaryCardData(-2, "去看海", today.plusDays(12), "旅行"),
            AnniversaryCardData(-3, "家人生日", today, null),
            AnniversaryCardData(-4, "毕业那天", today.minusDays(365), "纪念"),
        )
    }
    var selectedTag by rememberSaveable { mutableStateOf<String?>(null) }
    var editing by rememberSaveable { mutableStateOf(false) }
    val visibleRecords = records?.ifEmpty { examples }.orEmpty()
    val tags = remember(visibleRecords) { visibleRecords.mapNotNull { it.tag }.distinct().sorted() }

    LaunchedEffect(saveStatus) {
        if (saveStatus == SaveStatus.Saved) {
            selectedTag = null
            editing = false
            viewModel.clearSaveStatus()
        }
    }
    HomeScreen(
        records = visibleRecords,
        tags = tags,
        selectedTag = selectedTag,
        today = today,
        onSelectTag = { selectedTag = it },
        onAdd = { editing = true },
    )
    if (editing) {
        AddAnniversaryDialog(
            today = today,
            tags = tags,
            saveStatus = saveStatus,
            onSave = viewModel::add,
            onDismiss = {
                editing = false
                viewModel.clearSaveStatus()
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
    onSelectTag: (String?) -> Unit,
    onSettings: (() -> Unit)? = null,
    onSearch: (() -> Unit)? = null,
    onAdd: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val untagged = stringResource(R.string.untagged)
    val tagCounts = remember(records) { records.groupingBy { it.tag }.eachCount() }
    val orderedRecords = remember(records, today, selectedTag, untagged) {
        records.filter { selectedTag == null || (it.tag ?: untagged) == selectedTag }.sortedWith(
            compareBy<AnniversaryCardData> { abs(ChronoUnit.DAYS.between(today, it.date)) }
                .thenBy { it.date }
                .thenBy { it.id },
        )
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
        if (orderedRecords.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(insets), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.no_anniversaries), color = colors.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(insets),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(orderedRecords, key = { it.id }) { record ->
                    AnniversaryCard(record, today)
                }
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
private fun AnniversaryCard(record: AnniversaryCardData, today: LocalDate) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val distance = ChronoUnit.DAYS.between(today, record.date)
    Surface(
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
