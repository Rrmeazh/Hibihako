package io.hibihako.app.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MultiChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.hibihako.app.ui.OptionLabel
import io.hibihako.app.ui.selectionSegmentColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingSegments(
    labels: List<Int>,
    selected: Int?,
    modifier: Modifier,
    enabled: Boolean = true,
    onSelect: (Int) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(modifier) {
        labels.forEachIndexed { index, label ->
            SegmentedButton(
                selected = selected == index,
                onClick = { onSelect(index) },
                enabled = enabled,
                shape = SegmentedButtonDefaults.itemShape(index, labels.size),
                colors = selectionSegmentColors(),
                icon = {},
            ) {
                OptionLabel(label)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T> MultiChoiceSettingSegments(
    options: List<T>,
    selected: Set<T>,
    modifier: Modifier,
    enabled: (T) -> Boolean,
    onCheckedChange: (T, Boolean) -> Unit,
    label: @Composable (T) -> Unit,
) {
    MultiChoiceSegmentedButtonRow(modifier) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                checked = option in selected,
                onCheckedChange = { onCheckedChange(option, it) },
                enabled = enabled(option),
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                colors = selectionSegmentColors(),
                icon = {},
            ) {
                label(option)
            }
        }
    }
}
