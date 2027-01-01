package io.hibihako.app.ui.screens.tools

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import io.hibihako.app.R
import io.hibihako.app.ui.components.controls.AppButton
import io.hibihako.app.ui.components.controls.AppCard
import io.hibihako.app.ui.components.controls.AppText
import io.hibihako.app.ui.components.controls.HomeBottomSheet
import io.hibihako.app.ui.components.controls.InlineNumberField
import io.hibihako.app.ui.components.controls.SettingSegments
import io.hibihako.app.ui.components.pickers.DateField
import io.hibihako.app.ui.layout.spacingLarge
import io.hibihako.app.ui.layout.spacingSmall
import io.hibihako.app.ui.text.dateFormatter
import io.hibihako.app.ui.text.dayQuantity
import java.time.DateTimeException
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

private enum class CalculationMode(@StringRes val label: Int) {
    Offset(R.string.date_calculator_offset),
    Difference(R.string.date_calculator_difference),
}

private enum class DateDirection(@StringRes val label: Int) {
    Before(R.string.date_calculator_before),
    After(R.string.date_calculator_after),
}

@Composable
internal fun DateCalculatorSheet(today: LocalDate, onAdd: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    var mode by rememberSaveable { mutableStateOf(CalculationMode.Offset) }
    var baseDate by rememberSaveable { mutableStateOf(today) }
    var firstDate by rememberSaveable { mutableStateOf(today) }
    var secondDate by rememberSaveable { mutableStateOf(today) }
    var direction by rememberSaveable { mutableStateOf(DateDirection.After) }
    var daysInput by rememberSaveable { mutableStateOf("") }

    HomeBottomSheet(R.string.date_calculator, onDismiss) {
        val focusManager = LocalFocusManager.current
        SettingSegments(
            labels = CalculationMode.entries.map { it.label },
            selected = mode.ordinal,
            modifier = Modifier.fillMaxWidth(),
        ) {
            focusManager.clearFocus()
            mode = CalculationMode.entries[it]
        }
        when (mode) {
            CalculationMode.Offset -> {
                val days = daysInput.trim().toLongOrNull()?.takeIf { it >= 0 }
                val result = days?.let { shiftDate(baseDate, if (direction == DateDirection.Before) -it else it) }
                val error = when {
                    daysInput.isNotBlank() && days == null -> R.string.date_calculator_invalid_days
                    days != null && result == null -> R.string.date_calculator_out_of_range
                    else -> null
                }

                CalculationInputs {
                    DateField(R.string.date_calculator_base_date, baseDate) { baseDate = it }
                    HorizontalDivider()
                    DirectionRow(direction) { direction = it }
                    HorizontalDivider()
                    InlineNumberField(
                        value = daysInput,
                        onValueChange = { daysInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = stringResource(R.string.date_calculator_days),
                        placeholder = stringResource(R.string.date_calculator_enter_days),
                        error = error?.let { stringResource(it) },
                    )
                }
                if (result != null) {
                    CalculationResult(result.format(dateFormatter()))
                    AppButton(
                        onClick = {
                            focusManager.clearFocus()
                            onAdd(result)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        AppText(stringResource(R.string.date_calculator_add))
                    }
                }
            }
            CalculationMode.Difference -> {
                CalculationInputs {
                    DateField(R.string.date_calculator_first_date, firstDate) { firstDate = it }
                    HorizontalDivider()
                    DateField(R.string.date_calculator_second_date, secondDate) { secondDate = it }
                }
                val days = abs(ChronoUnit.DAYS.between(firstDate, secondDate))
                CalculationResult(pluralStringResource(R.plurals.date_calculator_day_result, days.dayQuantity(), days))
            }
        }
    }
}

@Composable
private fun CalculationInputs(content: @Composable () -> Unit) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column { content() }
    }
}

@Composable
private fun DirectionRow(selected: DateDirection, onSelect: (DateDirection) -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectableGroup().padding(horizontal = spacingLarge),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppText(stringResource(R.string.date_calculator_direction), Modifier.weight(1f))
        DateDirection.entries.forEach { option ->
            Row(
                Modifier.heightIn(min = OutlinedTextFieldDefaults.MinHeight)
                    .selectable(selected == option, role = Role.RadioButton) { onSelect(option) }
                    .padding(start = spacingLarge),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = selected == option, onClick = null)
                AppText(stringResource(option.label), Modifier.padding(start = spacingSmall))
            }
        }
    }
}

@Composable
private fun CalculationResult(text: String) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer,
    ) {
        AppText(
            text,
            modifier = Modifier.fillMaxWidth().padding(spacingLarge),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
    }
}

private fun shiftDate(base: LocalDate, days: Long): LocalDate? = try {
    base.plusDays(days)
} catch (_: DateTimeException) {
    null
} catch (_: ArithmeticException) {
    null
}
