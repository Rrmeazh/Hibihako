package io.hibihako.app.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
internal fun DateCalculatorScreen(today: LocalDate, onBack: () -> Unit) {
    var mode by rememberSaveable { mutableStateOf(CalculationMode.Offset) }
    var baseDate by rememberSaveable { mutableStateOf(today.toString()) }
    var firstDate by rememberSaveable { mutableStateOf(today.toString()) }
    var secondDate by rememberSaveable { mutableStateOf(today.toString()) }
    var direction by rememberSaveable { mutableStateOf(DateDirection.After) }
    var daysInput by rememberSaveable { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    SettingsLayout(R.string.date_calculator, onBack) {
        Column(
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth().imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CalculationOptions(CalculationMode.entries, mode, CalculationMode::label) {
                focusManager.clearFocus()
                mode = it
            }
            when (mode) {
                CalculationMode.Offset -> {
                    val base = parseIsoDate(baseDate)
                    val days = daysInput.trim().toLongOrNull()?.takeIf { it >= 0 }
                    val result = if (base != null && days != null) {
                        shiftDate(base, if (direction == DateDirection.Before) -days else days)
                    } else null
                    val error = when {
                        daysInput.isNotBlank() && days == null -> R.string.date_calculator_invalid_days
                        base != null && days != null && result == null -> R.string.date_calculator_out_of_range
                        else -> null
                    }

                    CalculatorDateField(R.string.date_calculator_base_date, baseDate, base, today) { baseDate = it }
                    CalculationOptions(DateDirection.entries, direction, DateDirection::label) { direction = it }
                    OutlinedTextField(
                        value = daysInput,
                        onValueChange = { daysInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.date_calculator_days)) },
                        isError = error != null,
                        supportingText = if (error != null) { { Text(stringResource(error)) } } else null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    )
                    result?.let { CalculationResult(it.format(anniversaryDateFormatter)) }
                }
                CalculationMode.Difference -> {
                    val first = parseIsoDate(firstDate)
                    val second = parseIsoDate(secondDate)
                    CalculatorDateField(R.string.date_calculator_first_date, firstDate, first, today) { firstDate = it }
                    CalculatorDateField(R.string.date_calculator_second_date, secondDate, second, today) { secondDate = it }
                    if (first != null && second != null) {
                        val days = abs(ChronoUnit.DAYS.between(first, second))
                        CalculationResult(stringResource(R.string.date_calculator_day_result, days))
                    }
                }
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
            ) { Text(stringResource(label(option)), textAlign = TextAlign.Center) }
        }
    }
}

@Composable
private fun CalculatorDateField(
    @StringRes label: Int,
    input: String,
    parsedDate: LocalDate?,
    today: LocalDate,
    onChange: (String) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val fieldName = stringResource(label)
    var choosingDate by rememberSaveable { mutableStateOf(false) }
    val invalidDate = input.isNotBlank() && parsedDate == null
    OutlinedTextField(
        value = input,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(fieldName) },
        placeholder = { Text(stringResource(R.string.date_calculator_date_format)) },
        trailingIcon = {
            IconButton(onClick = {
                focusManager.clearFocus()
                choosingDate = true
            }) {
                Icon(Icons.Default.DateRange, contentDescription = stringResource(R.string.date_calculator_choose_date, fieldName))
            }
        },
        isError = invalidDate,
        supportingText = if (invalidDate) { { Text(stringResource(R.string.date_calculator_invalid_date)) } } else null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Done),
    )
    if (choosingDate) {
        DateSelectionDialog(
            date = parsedDate ?: today,
            onSelect = {
                onChange(it.toString())
                choosingDate = false
            },
            onDismiss = { choosingDate = false },
        )
    }
}

@Composable
private fun CalculationResult(text: String) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.secondaryContainer,
        contentColor = colors.onSecondaryContainer,
    ) {
        Text(
            text,
            modifier = Modifier.fillMaxWidth().padding(20.dp),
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
