package io.hibihako.app.ui.screens.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.hibihako.app.R
import io.hibihako.app.ui.components.controls.AppCard
import io.hibihako.app.ui.components.controls.AppDialog
import io.hibihako.app.ui.components.controls.AppScaffold
import io.hibihako.app.ui.components.controls.AppText
import io.hibihako.app.ui.components.controls.AppTextButton
import io.hibihako.app.ui.components.controls.ContentTopBar
import io.hibihako.app.ui.components.controls.SettingsItem
import io.hibihako.app.ui.components.controls.verticalScrollWithScrollbar
import io.hibihako.app.ui.layout.contentHorizontalPadding
import io.hibihako.app.ui.layout.contentWidth
import io.hibihako.app.ui.layout.spacingLarge
import io.hibihako.app.ui.layout.spacingMedium
import io.hibihako.app.ui.theme.disabledContentColor

@Composable
internal fun SettingsLayout(
    @StringRes title: Int,
    onBack: () -> Unit,
    backEnabled: Boolean = true,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    AppScaffold(
        bottomBar = { bottomBar?.invoke() },
        topBar = { ContentTopBar(title, onBack, backEnabled) },
    ) { insets ->
        Column(
            modifier = Modifier.fillMaxWidth().padding(insets).verticalScrollWithScrollbar()
                .padding(horizontal = contentHorizontalPadding)
                .padding(top = spacingLarge, bottom = if (bottomBar == null) spacingLarge else 0.dp)
                .wrapContentWidth().contentWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacingMedium),
        ) {
            content()
        }
    }
}

@Composable
internal fun <T> SettingChoice(
    @StringRes title: Int,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onChange: (T) -> Unit,
) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    SettingsItem(
        label = stringResource(title),
        selectedValue = label(selected),
        onClick = { choosing = true },
    ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
    if (choosing) {
        SettingsChoices(
            title = title,
            options = options,
            selected = selected,
            label = label,
            onSelect = {
                choosing = false
                if (it != selected) onChange(it)
            },
            onDismiss = { choosing = false },
        )
    }
}

@Composable
internal fun <T> SettingsChoices(
    @StringRes title: Int,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    enabled: (T) -> Boolean = { true },
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    AppDialog(
        onDismissRequest = onDismiss,
        title = { AppText(stringResource(title)) },
        text = {
            Column(Modifier.selectableGroup().verticalScrollWithScrollbar(inOuterPadding = true)) {
                options.forEach { option ->
                    val optionEnabled = enabled(option)
                    Row(
                        modifier = Modifier.fillMaxWidth().selectable(
                            selected = option == selected,
                            enabled = optionEnabled,
                            role = Role.RadioButton,
                            onClick = { onSelect(option) },
                        ).padding(vertical = spacingMedium),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacingMedium),
                    ) {
                        RadioButton(selected = option == selected, onClick = null, enabled = optionEnabled)
                        AppText(
                            label(option),
                            color = if (optionEnabled) colors.onSurface else colors.disabledContentColor,
                        )
                    }
                }
            }
        },
        confirmButton = {
            AppTextButton(onClick = onDismiss) { AppText(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
internal fun SettingsLink(@StringRes label: Int, enabled: Boolean, leadingIcon: Painter? = null, onClick: () -> Unit) {
    SettingRow(stringResource(label), enabled = enabled, onClick = onClick, leadingIcon = leadingIcon) {
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
    }
}

@Composable
internal fun SettingRow(
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
    leadingIcon: Painter? = null,
    selectedValue: String? = null,
    trailing: @Composable () -> Unit = {},
) {
    AppCard(Modifier.fillMaxWidth()) {
        SettingsItem(
            label = label,
            enabled = enabled,
            onClick = onClick,
            leadingIcon = leadingIcon,
            selectedValue = selectedValue,
            trailing = trailing,
        )
    }
}
