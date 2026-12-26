package io.hibihako.app.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import io.hibihako.app.R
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
        CalculationOptions(CalculationMode.entries, mode, CalculationMode::label) {
            focusManager.clearFocus()
            mode = it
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
                    DateField(R.string.date_calculator_base_date, baseDate, grouped = true) { baseDate = it }
                    HorizontalDivider()
                    DirectionRow(direction) { direction = it }
                    HorizontalDivider()
                    OutlinedTextField(
                        value = daysInput,
                        onValueChange = { daysInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = {
                            Text(stringResource(R.string.date_calculator_days), Modifier.padding(start = spacingLarge))
                        },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.End),
                        placeholder = {
                            Text(stringResource(R.string.date_calculator_enter_days), Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            errorBorderColor = Color.Transparent,
                        ),
                        isError = error != null,
                        supportingText = if (error != null) { { Text(stringResource(error)) } } else null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    )
                }
                if (result != null) {
                    CalculationResult(result.format(anniversaryDateFormatter))
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            onAdd(result)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.date_calculator_add))
                    }
                }
            }
            CalculationMode.Difference -> {
                CalculationInputs {
                    DateField(R.string.date_calculator_first_date, firstDate, grouped = true) { firstDate = it }
                    HorizontalDivider()
                    DateField(R.string.date_calculator_second_date, secondDate, grouped = true) { secondDate = it }
                }
                val days = abs(ChronoUnit.DAYS.between(firstDate, secondDate))
                CalculationResult(stringResource(R.string.date_calculator_day_result, days))
            }
        }
    }
}

@Composable
private fun CalculationInputs(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cardCornerRadius),
        border = BorderStroke(outlineWidth, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column { content() }
    }
}

@Composable
private fun DirectionRow(selected: DateDirection, onSelect: (DateDirection) -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectableGroup().padding(horizontal = spacingLarge),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.date_calculator_direction), Modifier.weight(1f))
        DateDirection.entries.forEach { option ->
            Row(
                Modifier.heightIn(min = OutlinedTextFieldDefaults.MinHeight)
                    .selectable(selected == option, role = Role.RadioButton) { onSelect(option) }
                    .padding(start = spacingLarge),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = selected == option, onClick = null)
                Text(stringResource(option.label), Modifier.padding(start = spacingSmall))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> CalculationOptions(options: List<T>, selected: T, label: (T) -> Int, onSelect: (T) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index, count = options.size),
                colors = selectionSegmentColors(),
            ) { Text(stringResource(label(option)), textAlign = TextAlign.Center) }
        }
    }
}

@Composable
private fun CalculationResult(text: String) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(smallCardCornerRadius),
        color = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer,
    ) {
        Text(
            text,
            modifier = Modifier.fillMaxWidth().padding(dateResultPadding),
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
