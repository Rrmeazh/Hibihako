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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.materialkolor.hct.Hct
import com.materialkolor.ktx.toColor
import com.materialkolor.ktx.toHct
import io.hibihako.app.R
import java.io.Serializable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

internal data class CalendarSelection(val month: YearMonth, val day: Int? = null) : Serializable

@Composable
internal fun AnniversaryCalendar(
    records: List<AnniversaryCardData>,
    sideBySide: Boolean,
    today: LocalDate,
    selection: CalendarSelection?,
    onSelect: (CalendarSelection) -> Unit,
    listState: LazyGridState,
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val month = selection?.month ?: YearMonth.from(today)
    // The displayed year determines the grid, while events span all years.
    val byMonth = remember(records) { records.groupBy { it.date.month } }
    val events = byMonth[month.month].orEmpty()
    val byDay = remember(events) { events.groupBy { it.date.dayOfMonth } }
    val selectedDay = selection?.day?.takeIf { it in byDay }
    val visible = byDay[selectedDay] ?: events

    val calendar: @Composable (Modifier) -> Unit = { panelModifier ->
        BoxWithConstraints(panelModifier) {
            // Only the stacked layout needs to reserve height for the event list.
            val eventSpace = if (sideBySide) 0.dp else minOf(calendarEventSpace, maxHeight * calendarEventFraction)
            val availableHeight = maxHeight - eventSpace
            // In short windows, scroll the square instead of flattening it.
            val viewport = if (availableHeight < maxWidth) {
                Modifier.heightIn(max = availableHeight).verticalScroll(rememberScrollState())
            } else Modifier
            MonthPanel(
                month = month,
                side = maxWidth,
                today = today,
                byDay = byDay,
                selectedDay = selectedDay,
                onSelect = {
                    listState.requestScrollToItem(0)
                    onSelect(it)
                },
                modifier = viewport.fillMaxWidth().aspectRatio(1f),
            )
        }
    }
    val eventList: @Composable (Modifier) -> Unit = { listModifier ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(1),
            state = listState,
            modifier = listModifier,
            contentPadding = PaddingValues(bottom = spacingExtraLarge),
            verticalArrangement = Arrangement.spacedBy(cardGap),
        ) {
            if (events.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.calendar_no_events),
                        modifier = Modifier.padding(top = cardGap),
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

    val layout = modifier.padding(top = cardGap)
    if (sideBySide) {
        Row(layout, horizontalArrangement = Arrangement.spacedBy(cardGap)) {
            calendar(Modifier.weight(1f))
            eventList(Modifier.weight(1f))
        }
    } else {
        Column(layout, verticalArrangement = Arrangement.spacedBy(cardGap)) {
            calendar(Modifier.fillMaxWidth())
            eventList(Modifier.weight(1f).fillMaxWidth())
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthPanel(
    month: YearMonth,
    side: Dp,
    today: LocalDate,
    byDay: Map<Int, List<AnniversaryCardData>>,
    selectedDay: Int?,
    onSelect: (CalendarSelection) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val dayHeight = side / calendarRowDivisor
    val yearsByDay = remember(byDay) {
        byDay.mapValues { (_, events) -> events.map { it.date.year }.distinct() }
    }
    val years = remember(yearsByDay) { yearsByDay.values.flatten().distinct().sortedDescending() }
    val dark = colors.surface.luminance() < 0.5f
    val yearColors = remember(years, colors.primaryContainer, dark) {
        val baseHue = colors.primaryContainer.toHct().hue
        years.associateWith { year ->
            // Anchor the golden-angle rotation to a fixed year so new events never shift other colors.
            val hue = baseHue + (year - 2000) * 137.507764
            Hct.from(hue, if (dark) 48.0 else 56.0, if (dark) 76.0 else 44.0).toColor()
        }
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cardCornerRadius),
        border = BorderStroke(outlineWidth, colors.outlineVariant),
    ) {
        val scroll = rememberScrollState()
        Column(
            Modifier.verticalScroll(scroll, enabled = scroll.maxValue > 0)
                .heightIn(min = side)
                .padding(horizontal = calendarHorizontalPadding, vertical = spacingSmall),
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onSelect(CalendarSelection(month.minusMonths(1))) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.calendar_previous))
                }
                Text(
                    stringResource(R.string.calendar_month, month.year, month.monthValue),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
                IconButton(onClick = { onSelect(CalendarSelection(month.plusMonths(1))) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.calendar_next))
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = spacingExtraSmall)) {
                DayOfWeek.values().forEach { weekday ->
                    Text(
                        weekday.getDisplayName(TextStyle.NARROW, Locale.SIMPLIFIED_CHINESE),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleMedium,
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
                                isToday = month.atDay(day) == today,
                                isSelected = selectedDay == day,
                                dots = yearsByDay[day].orEmpty().map(yearColors::getValue),
                                modifier = cell.heightIn(min = dayHeight),
                                onClick = {
                                    onSelect(CalendarSelection(month, day.takeUnless { it == selectedDay }))
                                },
                            )
                        } else Spacer(cell)
                    }
                }
            }
            if (years.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = yearLegendTopPadding),
                    horizontalArrangement = Arrangement.spacedBy(yearLegendGap, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(spacingExtraSmall),
                ) {
                    years.forEach { year ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            YearDot(yearColors.getValue(year))
                            Text(
                                year.toString(),
                                modifier = Modifier.padding(start = yearLabelGap),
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
        modifier = modifier.clip(RoundedCornerShape(calendarDayRadius))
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
            modifier = Modifier.size(todayDiameter)
                .background(if (isToday) colors.primaryContainer else Color.Transparent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                day.toString(),
                style = MaterialTheme.typography.bodyLarge,
                color = when {
                    isToday -> colors.onPrimaryContainer
                    isSelected -> colors.onSecondaryContainer
                    else -> colors.onSurface
                },
            )
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth().heightIn(min = yearDotMinHeight)
                .padding(start = yearDotGap, end = yearDotGap, top = yearDotVerticalGap),
            horizontalArrangement = Arrangement.spacedBy(yearDotGap, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(yearDotVerticalGap),
        ) {
            dots.forEach { YearDot(it) }
        }
    }
}

@Composable
private fun YearDot(color: Color) {
    Spacer(Modifier.size(yearDotSize).background(color, CircleShape))
}
