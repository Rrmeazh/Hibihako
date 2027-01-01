package io.hibihako.app.ui.components.pickers

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import io.hibihako.app.R
import io.hibihako.app.ui.components.controls.AppDialog
import io.hibihako.app.ui.components.controls.AppOutlinedButton
import io.hibihako.app.ui.components.controls.AppText
import io.hibihako.app.ui.components.controls.AppTextButton
import io.hibihako.app.ui.components.controls.verticalScrollWithScrollbar
import io.hibihako.app.ui.layout.spacingExtraSmall
import io.hibihako.app.ui.layout.spacingLarge
import io.hibihako.app.ui.layout.spacingSmall
import io.hibihako.app.ui.layout.titleControlHeight
import io.hibihako.app.ui.text.dateFormatter
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs
import kotlinx.coroutines.launch

private val DefaultDateWheelYears = 1900..2100
private const val LoopItemCount = 1_000_001
private const val LoopStartIndex = LoopItemCount / 2

internal data class DayWheelCycle(val dayCount: Int, val firstDayIndex: Int = LoopStartIndex) {
    fun dayAt(index: Int): Int = Math.floorMod(index - firstDayIndex, dayCount) + 1

    fun withDayCount(count: Int, centeredIndex: Int): DayWheelCycle {
        val selectedDay = dayAt(centeredIndex).coerceAtMost(count)
        return DayWheelCycle(count, centeredIndex - selectedDay + 1)
    }
}

private val DayWheelCycleSaver = listSaver<DayWheelCycle, Int>(
    save = { listOf(it.dayCount, it.firstDayIndex) },
    restore = { DayWheelCycle(it[0], it[1]) },
)

@Composable
internal fun DateField(
    @StringRes label: Int,
    date: LocalDate,
    onSelect: (LocalDate) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val fieldName = stringResource(label)
    val value = date.format(dateFormatter())
    val description = stringResource(R.string.date_field_description, fieldName, value)
    var choosingDate by rememberSaveable { mutableStateOf(false) }
    AppOutlinedButton(
        onClick = {
            focusManager.clearFocus()
            keyboard?.hide()
            choosingDate = true
        },
        modifier = Modifier.fillMaxWidth().heightIn(min = OutlinedTextFieldDefaults.MinHeight)
            .semantics { contentDescription = description },
        shape = RectangleShape,
        border = null,
        contentPadding = PaddingValues(horizontal = spacingLarge),
    ) {
        val style = MaterialTheme.typography.bodyLarge
        AppText(fieldName, color = MaterialTheme.colorScheme.onSurface, style = style)
        AppText(value, Modifier.weight(1f).padding(start = spacingSmall), style = style, textAlign = TextAlign.End)
    }
    if (choosingDate) {
        DateSelectionDialog(
            date = date,
            onSelect = {
                onSelect(it)
                choosingDate = false
            },
            onDismiss = { choosingDate = false },
        )
    }
}

@Composable
private fun DateSelectionDialog(date: LocalDate, onSelect: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val wheels = rememberDateWheelState(date)
    AppDialog(
        onDismissRequest = onDismiss,
        title = { AppText(stringResource(R.string.edit_anniversary_date)) },
        text = { DateWheels(wheels, Modifier.verticalScrollWithScrollbar(inOuterPadding = true)) },
        confirmButton = {
            AppTextButton(
                enabled = wheels.selectedDate != null,
                onClick = { wheels.selectedDate?.let(onSelect) },
            ) {
                AppText(stringResource(R.string.confirm))
            }
        },
        dismissButton = { AppTextButton(onClick = onDismiss) { AppText(stringResource(R.string.cancel)) } },
    )
}

internal class DateWheelState(
    val years: IntRange,
    val year: LazyListState,
    val month: LazyListState,
    val day: LazyListState,
    val dayCycle: DayWheelCycle,
    val selectedDate: LocalDate?,
)

@Composable
internal fun rememberDateWheelState(date: LocalDate): DateWheelState {
    val years = minOf(date.year, DefaultDateWheelYears.first)..maxOf(date.year, DefaultDateWheelYears.last)
    val year = rememberLazyListState(date.year - years.first)
    val month = rememberLazyListState(LoopStartIndex + date.monthValue - 1)
    val day = rememberLazyListState(LoopStartIndex + date.dayOfMonth - 1)
    val settledMonth = remember(years, year, month) {
        derivedStateOf {
            if (year.isScrollInProgress || month.isScrollInProgress) {
                null
            } else {
                YearMonth.of(years.first + year.centeredIndex(), monthAt(month.centeredIndex()))
            }
        }
    }.value
    var savedDayCycle by rememberSaveable(stateSaver = DayWheelCycleSaver) {
        mutableStateOf(DayWheelCycle(date.lengthOfMonth()))
    }
    val dayCount = settledMonth?.lengthOfMonth() ?: savedDayCycle.dayCount
    // Anchor the new cycle at the selected day after the month stops moving.
    val dayCycle = if (dayCount != savedDayCycle.dayCount) {
        savedDayCycle.withDayCount(dayCount, day.centeredIndex())
    } else savedDayCycle
    SideEffect { savedDayCycle = dayCycle }

    val selectedDate by remember(settledMonth, day, dayCycle) {
        derivedStateOf {
            if (day.isScrollInProgress) null else settledMonth?.atDay(dayCycle.dayAt(day.centeredIndex()))
        }
    }
    return DateWheelState(years, year, month, day, dayCycle, selectedDate)
}

@Composable
internal fun DateWheels(
    state: DateWheelState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val rowHeight = titleControlHeight()
    val yearLabel = stringResource(R.string.date_wheel_year)
    val monthLabel = stringResource(R.string.date_wheel_month)
    val dayLabel = stringResource(R.string.date_wheel_day)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(spacingExtraSmall),
    ) {
        Row(Modifier.fillMaxWidth()) {
            for (label in listOf(yearLabel, monthLabel, dayLabel)) {
                AppText(label, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge)
            }
        }
        Box(Modifier.fillMaxWidth()) {
            Box(
                Modifier.align(Alignment.Center).fillMaxWidth().height(rowHeight)
                    .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium),
            )
            Row(Modifier.fillMaxWidth()) {
                val years = state.years
                DateWheel(Modifier.weight(1f), state.year, years.last - years.first + 1, yearLabel, rowHeight, enabled) {
                    years.first + it
                }
                DateWheel(Modifier.weight(1f), state.month, LoopItemCount, monthLabel, rowHeight, enabled, ::monthAt)
                DateWheel(Modifier.weight(1f), state.day, LoopItemCount, dayLabel, rowHeight, enabled, state.dayCycle::dayAt)
            }
        }
    }
}

@Composable
private fun DateWheel(
    modifier: Modifier,
    state: LazyListState,
    itemCount: Int,
    unit: String,
    rowHeight: Dp,
    enabled: Boolean,
    valueAt: (Int) -> Int,
) {
    val scope = rememberCoroutineScope()
    val selectedIndex by remember(state) { derivedStateOf { state.centeredIndex() } }
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    LazyColumn(
        modifier = modifier.height(rowHeight * 3),
        state = state,
        userScrollEnabled = enabled,
        contentPadding = PaddingValues(vertical = rowHeight),
        flingBehavior = rememberSnapFlingBehavior(state, snapPosition = SnapPosition.Center),
    ) {
        items(itemCount) { index ->
            val value = valueAt(index)
            val isSelected = index == selectedIndex
            val description = stringResource(R.string.date_wheel_value, value, unit)
            Box(
                modifier = Modifier.fillMaxWidth().height(rowHeight)
                    .clickable(enabled = enabled) { scope.launch { state.animateScrollToItem(index) } }
                    .semantics {
                        selected = isSelected
                        contentDescription = description
                    },
                contentAlignment = Alignment.Center,
            ) {
                AppText(
                    value.toString(),
                    modifier = Modifier.clearAndSetSemantics {},
                    color = if (isSelected) colors.onPrimary else colors.onSurfaceVariant,
                    style = if (isSelected) typography.titleLarge else typography.bodyMedium,
                    maxLines = 1,
                )
            }
        }
    }
}

private fun monthAt(index: Int): Int = Math.floorMod(index - LoopStartIndex, 12) + 1

private fun LazyListState.centeredIndex(): Int {
    val layout = layoutInfo
    val center = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
    return layout.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - center) }?.index
        ?: firstVisibleItemIndex
}
