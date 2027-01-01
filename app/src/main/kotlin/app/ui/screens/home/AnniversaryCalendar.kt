package io.hibihako.app.ui.screens.home

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.materialkolor.hct.Hct
import com.materialkolor.ktx.toColor
import com.materialkolor.ktx.toHct
import io.hibihako.app.R
import io.hibihako.app.ui.components.anniversary.AnniversaryCard
import io.hibihako.app.ui.components.controls.AppCard
import io.hibihako.app.ui.components.controls.AppIconButton
import io.hibihako.app.ui.components.controls.AppText
import io.hibihako.app.ui.components.controls.fontText
import io.hibihako.app.ui.components.controls.verticalScrollbar
import io.hibihako.app.ui.layout.HomeLayout
import io.hibihako.app.ui.layout.calendarHorizontalPadding
import io.hibihako.app.ui.layout.cardGap
import io.hibihako.app.ui.layout.spacingExtraLarge
import io.hibihako.app.ui.layout.spacingExtraSmall
import io.hibihako.app.ui.layout.spacingSmall
import io.hibihako.app.ui.layout.yearDotGap
import io.hibihako.app.ui.layout.yearDotMaxRows
import io.hibihako.app.ui.layout.yearDotSize
import io.hibihako.app.ui.layout.yearDotVerticalGap
import io.hibihako.app.ui.layout.yearLabelGap
import io.hibihako.app.ui.layout.yearLegendGap
import io.hibihako.app.ui.state.AnniversaryCardData
import io.hibihako.app.ui.state.CalendarSelection
import io.hibihako.app.ui.text.anniversaryCount
import io.hibihako.app.ui.text.dateFormatter
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

@Composable
internal fun AnniversaryCalendar(
    records: List<AnniversaryCardData>,
    layout: HomeLayout,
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
        MonthPanel(month, today, byDay, selectedDay, modifier = panelModifier) {
            listState.requestScrollToItem(0)
            onSelect(it)
        }
    }
    // A short window scrolls the month and its events as one list.
    val sideBySide = layout.columns == 2
    var viewportHeight by remember { mutableIntStateOf(0) }
    var headerHeight by remember { mutableIntStateOf(0) }
    var firstHeight by remember { mutableIntStateOf(0) }
    val pinMonth = !sideBySide && headerHeight + firstHeight <= viewportHeight
    Row(
        modifier.padding(top = cardGap)
            .verticalScrollbar(listState, pinnedHeight = if (pinMonth) headerHeight else 0)
            .padding(horizontal = layout.sidePadding),
        horizontalArrangement = Arrangement.spacedBy(cardGap),
    ) {
        if (sideBySide) {
            calendar(Modifier.weight(1f).verticalScroll(rememberScrollState()))
        }
        val firstRow = if (sideBySide) Modifier else Modifier.onSizeChanged { firstHeight = it.height }
        val header: @Composable () -> Unit = {
            calendar(
                Modifier.onSizeChanged { headerHeight = it.height }
                    .background(MaterialTheme.colorScheme.background).padding(bottom = cardGap),
            )
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(1),
            state = listState,
            modifier = Modifier.weight(1f).onSizeChanged { viewportHeight = it.height },
            contentPadding = PaddingValues(bottom = spacingExtraLarge),
        ) {
            if (!sideBySide) {
                if (pinMonth) {
                    stickyHeader(key = "month") { header() }
                } else {
                    item(key = "month") { header() }
                }
            }
            if (events.isEmpty()) {
                item {
                    AppText(
                        stringResource(R.string.calendar_no_events),
                        modifier = firstRow,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            itemsIndexed(visible, key = { _, record -> record.id }) { index, record ->
                Box(if (index == 0) firstRow else Modifier.padding(top = cardGap)) {
                    AnniversaryCard(record, today, onClick = { onOpen(record.id) })
                }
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
    selectedDay: Int?,
    modifier: Modifier = Modifier,
    onSelect: (CalendarSelection) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val yearsByDay = remember(byDay) {
        byDay.mapValues { (_, events) -> events.map { it.date.year }.distinct().sortedDescending() }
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
    AppCard(modifier = modifier) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = calendarHorizontalPadding, vertical = spacingSmall),
            verticalArrangement = Arrangement.spacedBy(spacingSmall),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                AppIconButton(onClick = { onSelect(CalendarSelection(month.minusMonths(1))) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.calendar_previous))
                }
                AppText(
                    month.format(dateFormatter(R.string.calendar_month)),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
                AppIconButton(onClick = { onSelect(CalendarSelection(month.plusMonths(1))) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.calendar_next))
                }
            }
            Row(Modifier.fillMaxWidth()) {
                val weekdayFormat = dateFormatter(R.string.calendar_weekday)
                DayOfWeek.values().forEach { weekday ->
                    AppText(
                        weekdayFormat.format(weekday),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            CalendarDays(month, today, selectedDay, byDay, yearsByDay, yearColors, onSelect)
            if (years.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(yearLegendGap, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(spacingExtraSmall),
                ) {
                    years.forEach { year ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            YearDot(yearColors.getValue(year))
                            AppText(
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

@Composable
private fun CalendarDays(
    month: YearMonth,
    today: LocalDate,
    selectedDay: Int?,
    byDay: Map<Int, List<AnniversaryCardData>>,
    yearsByDay: Map<Int, List<Int>>,
    yearColors: Map<Int, Color>,
    onSelect: (CalendarSelection) -> Unit,
) {
    val style = MaterialTheme.typography.bodyLarge
    val monthDay = dateFormatter(R.string.calendar_month_day)
    val measurer = rememberTextMeasurer()
    // Measure once for all cells so one- and two-digit dates always use the same size.
    val sample = fontText(remember { (10..31).joinToString("\n") })
    val widest = remember(measurer, style, sample) {
        measurer.measure(sample, style).size.width
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val cellWidth = constraints.maxWidth / 7
        val lineHeight = with(density) { style.lineHeight.toPx() }
        val inset = with(density) { (spacingExtraSmall / 2).toPx() }
        val contentSize = maxOf(lineHeight, widest.toFloat())
        val scale = ((cellWidth - inset) / contentSize).coerceIn(0f, 1f)
        val diameter = with(density) { minOf(cellWidth.toFloat(), contentSize + inset).toDp() }
        val dayStyle = if (scale == 1f) style else with(density) {
            style.copy(fontSize = (style.fontSize.toPx() * scale).toSp(), lineHeight = (lineHeight * scale).toSp())
        }
        val offset = month.atDay(1).dayOfWeek.value - 1
        Column(verticalArrangement = Arrangement.spacedBy(spacingExtraSmall)) {
            for (weekStart in 0 until offset + month.lengthOfMonth() step 7) {
                Row(Modifier.fillMaxWidth()) {
                    repeat(7) { column ->
                        val day = weekStart + column - offset + 1
                        val cell = Modifier.weight(1f)
                        if (day in 1..month.lengthOfMonth()) {
                            CalendarDay(
                                day = day,
                                description = stringResource(
                                    R.string.calendar_day_events, month.atDay(day).format(monthDay),
                                    anniversaryCount(byDay[day].orEmpty().size),
                                ),
                                isToday = month.atDay(day) == today,
                                isSelected = selectedDay == day,
                                dots = yearsByDay[day].orEmpty().map(yearColors::getValue),
                                diameter = diameter,
                                style = dayStyle,
                                modifier = cell,
                                onClick = { onSelect(CalendarSelection(month, day.takeUnless { it == selectedDay })) },
                            )
                        } else Spacer(cell)
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDay(
    day: Int,
    description: String,
    isToday: Boolean,
    isSelected: Boolean,
    dots: List<Color>,
    diameter: Dp,
    style: TextStyle,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    Box(modifier.background(if (isSelected) colors.secondaryContainer else Color.Transparent, shape)) {
        Column(
            modifier = Modifier.clearAndSetSemantics {},
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier.size(diameter)
                    .background(if (isToday) colors.primaryContainer else Color.Transparent, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                AppText(
                    day.toString(),
                    style = style,
                    maxLines = 1,
                    softWrap = false,
                    color = when {
                        isToday -> colors.onPrimaryContainer
                        isSelected -> colors.onSecondaryContainer
                        else -> colors.onSurface
                    },
                )
            }
            YearDots(dots)
        }
        // Clip only the ripple so the bottom row of year dots stays intact.
        val feedback = if (dots.isNotEmpty()) Modifier.clip(shape).clickable(onClick = onClick) else Modifier
        Spacer(
            Modifier.matchParentSize().then(feedback).clearAndSetSemantics {
                contentDescription = description
                selected = isSelected
            },
        )
    }
}

@Composable
private fun YearDots(dots: List<Color>) {
    val overflowColor = MaterialTheme.colorScheme.onSurfaceVariant
    val height = yearDotSize * yearDotMaxRows + yearDotVerticalGap * (yearDotMaxRows - 1)
    Canvas(
        Modifier.fillMaxWidth().padding(horizontal = yearDotGap).padding(top = yearDotVerticalGap).height(height),
    ) {
        val diameter = yearDotSize.toPx()
        layoutYearDots(size.width.toDp(), dots.size) { index, dx, dy ->
            val point = center + Offset(dx.toPx(), dy.toPx())
            if (index != null) {
                drawCircle(dots[index], diameter / 2, point)
            } else {
                // Keep the ellipsis within one dot even at large font scales.
                for (i in -1..1) drawCircle(overflowColor, diameter / 8, point + Offset(i * diameter / 3, 0f))
            }
        }
    }
}

// Offsets are relative to the center of the reserved area. A null index represents overflow.
internal inline fun layoutYearDots(width: Dp, years: Int, place: (Int?, Dp, Dp) -> Unit) {
    val step = yearDotSize + yearDotGap
    val perRow = ((width + yearDotGap) / step).toInt().coerceAtLeast(1)
    val count = minOf(years, perRow * yearDotMaxRows)
    val rows = (count + perRow - 1) / perRow
    repeat(rows) { row ->
        val dy = (yearDotSize + yearDotVerticalGap) * (row - (rows - 1) / 2f)
        val columns = minOf(perRow, count - row * perRow)
        repeat(columns) { column ->
            val dx = step * (column - (columns - 1) / 2f)
            val index = row * perRow + column
            place(if (index == count - 1 && count < years) null else index, dx, dy)
        }
    }
}

@Composable
private fun YearDot(color: Color) {
    Spacer(Modifier.size(yearDotSize).background(color, CircleShape))
}
