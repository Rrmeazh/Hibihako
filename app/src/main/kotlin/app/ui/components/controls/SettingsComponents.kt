package io.hibihako.app.ui.components.controls

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.hibihako.app.R
import io.hibihako.app.ui.layout.actionIconSize
import io.hibihako.app.ui.layout.colorSwatchSize
import io.hibihako.app.ui.layout.settingsLabelWidthFraction
import io.hibihako.app.ui.layout.spacingLarge
import io.hibihako.app.ui.layout.spacingMedium
import io.hibihako.app.ui.layout.spacingSmall
import io.hibihako.app.ui.theme.disabledContentColor

@Composable
internal fun SettingsSection(
    @StringRes label: Int,
    leadingIcon: Painter,
    expanded: Boolean,
    onToggle: () -> Unit,
    toggleEnabled: Boolean = true,
    selectedValue: String? = null,
    contentIndent: Dp = actionIconSize + spacingMedium,
    content: @Composable () -> Unit,
) {
    val description = stringResource(if (expanded) R.string.settings_expanded else R.string.settings_collapsed)
    AppCard(Modifier.fillMaxWidth()) {
        Column {
            SettingsItem(
                label = stringResource(label),
                enabled = toggleEnabled,
                selectedValue = selectedValue,
                onClick = onToggle,
                modifier = Modifier.semantics { stateDescription = description },
                leadingIcon = leadingIcon,
            ) {
                Icon(
                    if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(Modifier.fillMaxWidth().padding(start = contentIndent, bottom = spacingSmall)) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun SettingLeadingIcon(icon: Painter?, enabled: Boolean) {
    if (icon == null) return
    val colors = MaterialTheme.colorScheme
    Icon(
        painter = icon,
        contentDescription = null,
        modifier = Modifier.size(actionIconSize),
        tint = if (enabled) colors.onSurfaceVariant else colors.disabledContentColor,
    )
}

@Composable
internal fun SettingsItem(
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: Painter? = null,
    selectedValue: String? = null,
    swatch: Color? = null,
    trailing: @Composable () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val labelColor = if (enabled) colors.onSurface else colors.disabledContentColor
    Row(
        modifier = modifier.fillMaxWidth().clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(spacingLarge),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacingMedium),
    ) {
        SettingLeadingIcon(leadingIcon, enabled)
        if (selectedValue == null) {
            Text(label, Modifier.weight(1f), color = labelColor, style = MaterialTheme.typography.bodyLarge)
        } else {
            BoxWithConstraints(Modifier.weight(1f)) {
                val swatchWidth = if (swatch == null) 0.dp else colorSwatchSize + spacingSmall
                val textWidth = (maxWidth - spacingMedium - swatchWidth).coerceAtLeast(0.dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacingMedium),
                ) {
                    Text(
                        label,
                        modifier = Modifier.widthIn(max = textWidth * settingsLabelWidthFraction),
                        color = labelColor,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacingSmall, Alignment.End),
                    ) {
                        if (swatch != null) ColorSwatch(swatch)
                        Text(
                            selectedValue,
                            modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                            color = if (enabled) colors.primary else colors.disabledContentColor,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
        CompositionLocalProvider(LocalContentColor provides labelColor, content = trailing)
    }
}

@Composable
internal fun SettingsToggle(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    leadingIcon: Painter? = null,
    onChange: (Boolean) -> Unit,
) {
    SettingControlRow(
        label,
        enabled,
        Modifier.toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange),
        leadingIcon = leadingIcon,
    ) {
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
internal fun SettingControlRow(
    label: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    leadingIcon: Painter? = null,
    control: @Composable () -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = OutlinedTextFieldDefaults.MinHeight)
            .padding(horizontal = spacingLarge),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (leadingIcon == null) spacingSmall else spacingMedium),
    ) {
        SettingLeadingIcon(leadingIcon, enabled)
        Text(
            label,
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) LocalContentColor.current else MaterialTheme.colorScheme.disabledContentColor,
        )
        control()
    }
}
