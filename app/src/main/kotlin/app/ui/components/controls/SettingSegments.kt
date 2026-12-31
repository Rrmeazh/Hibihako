package io.hibihako.app.ui.components.controls

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MultiChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import io.hibihako.app.ui.layout.appearanceOptionsFraction
import io.hibihako.app.ui.layout.spacingLarge
import io.hibihako.app.ui.layout.spacingSmall
import io.hibihako.app.ui.theme.disabledContentColor
import io.hibihako.app.ui.theme.selectionSegmentColors

@Composable
internal fun SegmentedSetting(
    @StringRes title: Int,
    labels: List<Int>,
    selected: Int,
    enabled: Boolean = true,
    onSelect: (Int) -> Unit,
) {
    val label = stringResource(title)
    val style = MaterialTheme.typography.bodyLarge
    val measurer = rememberTextMeasurer()
    val labelWidth = with(LocalDensity.current) { measurer.measure(label, style).size.width.toDp() }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val contentWidth = maxWidth - spacingLarge * 2
        val available = contentWidth * (1 - appearanceOptionsFraction) - spacingSmall
        if (labelWidth <= available) {
            SettingControlRow(label, enabled) {
                SettingSegments(labels, selected, Modifier.fillMaxWidth(appearanceOptionsFraction), enabled, onSelect)
            }
        } else {
            Column(Modifier.padding(horizontal = spacingLarge, vertical = spacingSmall)) {
                Text(
                    label,
                    style = style,
                    color = if (enabled) LocalContentColor.current else MaterialTheme.colorScheme.disabledContentColor,
                )
                SettingSegments(labels, selected, Modifier.fillMaxWidth(), enabled, onSelect)
            }
        }
    }
}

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
