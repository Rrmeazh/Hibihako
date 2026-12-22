package io.hibihako.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.hibihako.app.R
import java.io.Serializable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

internal data class CalendarSelection(val month: Month, val day: Int? = null) : Serializable

@Composable
internal fun AnniversaryCalendar(
    records: List<AnniversaryCardData>,
    allRecords: List<AnniversaryCardData>,
    today: LocalDate,
    selection: CalendarSelection?,
    onSelect: (CalendarSelection) -> Unit,
    listState: LazyGridState,
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    // Assign hues across the whole collection so filtering never changes a year's color.
    val yearColors = remember(allRecords, dark) {
        val years = allRecords.map { it.date.year }.distinct().sortedDescending()
        years.mapIndexed { index, year ->
            val hue = ((210 + index * 137.508) % 360).toFloat()
            year to Color.hsl(hue, 0.70f, if (dark) 0.70f else 0.40f)
        }.toMap()
    }
    val byMonth = remember(records) { records.groupBy { it.date.month } }
    val month = selection?.month ?: today.month.takeIf { it in byMonth }
        ?: byMonth.keys.firstOrNull() ?: today.month
    val events = byMonth[month].orEmpty()
    val byDay = remember(events) { events.groupBy { it.date.dayOfMonth } }
    val selectedDay = selection?.day?.takeIf { it in byDay }
    val visible = byDay[selectedDay] ?: events

    // A leap-day anniversary needs a real 29th even when this year is a common year.
    val leapDay = byDay[29]?.firstOrNull()?.date
    val referenceYear = if (month == Month.FEBRUARY && !today.isLeapYear && leapDay != null) {
        leapDay.year
    } else today.year

    Column(modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp)) {
        BoxWithConstraints {
            // Leave room for events even with the keyboard open or in landscape.
            val eventSpace = minOf(104.dp, maxHeight * 0.4f)
            MonthPanel(
                month = YearMonth.of(referenceYear, month),
                today = today,
                byDay = byDay,
                yearColors = yearColors,
                selectedDay = selectedDay,
                onSelect = {
                    listState.requestScrollToItem(0)
                    onSelect(it)
                },
                modifier = Modifier.heightIn(max = maxHeight - eventSpace),
            )
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(1),
            state = listState,
            modifier = Modifier.weight(1f).padding(top = 12.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (events.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.calendar_no_events),
                        modifier = Modifier.padding(top = 12.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            items(visible, key = { it.id }) { record ->
                AnniversaryCard(record, today, onClick = { onOpen(record.id) })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthPanel(
    month: YearMonth,
    today: LocalDate,
    byDay: Map<Int, List<AnniversaryCardData>>,
    yearColors: Map<Int, Color>,
    selectedDay: Int?,
    onSelect: (CalendarSelection) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val yearsByDay = remember(byDay) {
        byDay.mapValues { (_, events) -> events.map { it.date.year }.distinct() }
    }
    val years = remember(yearsByDay) { yearsByDay.values.flatten().distinct().sortedDescending() }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        val scroll = rememberScrollState()
        Column(
            Modifier.verticalScroll(scroll, enabled = scroll.maxValue > 0)
                .padding(horizontal = 10.dp, vertical = 12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onSelect(CalendarSelection(month.month.minus(1))) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.calendar_previous))
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.calendar_month, month.monthValue), style = MaterialTheme.typography.titleLarge)
                    Text(
                        stringResource(R.string.calendar_year_reference, month.year),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { onSelect(CalendarSelection(month.month.plus(1))) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.calendar_next))
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                DayOfWeek.values().forEach { weekday ->
                    Text(
                        weekday.getDisplayName(TextStyle.NARROW, Locale.SIMPLIFIED_CHINESE),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            val offset = month.atDay(1).dayOfWeek.value - 1
            val lastCell = offset + month.lengthOfMonth()
            for (weekStart in 0 until lastCell step 7) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    repeat(7) { column ->
                        val day = weekStart + column - offset + 1
                        val cell = Modifier.weight(1f)
                        if (day in 1..month.lengthOfMonth()) {
                            CalendarDay(
                                day = day,
                                description = stringResource(
                                    R.string.calendar_day_events, month.monthValue, day, byDay[day].orEmpty().size,
                                ),
                                isToday = month.month == today.month && day == today.dayOfMonth,
                                isSelected = selectedDay == day,
                                dots = yearsByDay[day].orEmpty().map(yearColors::getValue),
                                modifier = cell,
                                onClick = {
                                    onSelect(CalendarSelection(month.month, day.takeUnless { it == selectedDay }))
                                },
                            )
                        } else Spacer(cell)
                    }
                }
            }
            if (years.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    years.forEach { year ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            YearDot(yearColors.getValue(year))
                            Text(
                                year.toString(),
                                modifier = Modifier.padding(start = 5.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarDay(
    day: Int,
    description: String,
    isToday: Boolean,
    isSelected: Boolean,
    dots: List<Color>,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier.heightIn(min = 46.dp).clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) colors.secondaryContainer else Color.Transparent)
            .then(if (dots.isNotEmpty()) Modifier.clickable(onClick = onClick) else Modifier)
            .clearAndSetSemantics {
                contentDescription = description
                selected = isSelected
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(30.dp).background(if (isToday) colors.primary else Color.Transparent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                day.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = when {
                    isToday -> colors.onPrimary
                    isSelected -> colors.onSecondaryContainer
                    else -> colors.onSurface
                },
            )
        }
        FlowRow(
            modifier = Modifier.heightIn(min = 8.dp).fillMaxWidth().padding(horizontal = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            dots.forEach { YearDot(it) }
        }
    }
}

@Composable
private fun YearDot(color: Color) {
    Spacer(Modifier.size(7.dp).background(color, CircleShape))
}
