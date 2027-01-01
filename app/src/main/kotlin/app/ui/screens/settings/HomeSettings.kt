package io.hibihako.app.ui.screens.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import io.hibihako.app.R
import io.hibihako.app.data.preferences.ArrowDirection
import io.hibihako.app.data.preferences.EventOrder
import io.hibihako.app.ui.components.controls.AppDialog
import io.hibihako.app.ui.components.controls.AppText
import io.hibihako.app.ui.components.controls.AppTextButton
import io.hibihako.app.ui.components.controls.AppTextField
import io.hibihako.app.ui.components.controls.SegmentedSetting
import io.hibihako.app.ui.components.controls.SettingsItem
import io.hibihako.app.ui.components.controls.SettingsSection
import io.hibihako.app.ui.components.controls.SettingsToggle
import io.hibihako.app.ui.text.userText

@Composable
internal fun HomeSettings(
    homeTitle: String?,
    onHomeTitleChange: (String) -> Unit,
    eventOrder: EventOrder,
    onEventOrderChange: (EventOrder) -> Unit,
    futureArrow: ArrowDirection,
    onFutureArrowChange: (ArrowDirection) -> Unit,
    convertChinese: Boolean,
    onConvertChineseChange: (Boolean) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    SettingsSection(
        label = R.string.home_settings,
        leadingIcon = rememberVectorPainter(Icons.Outlined.Home),
        expanded = expanded,
        onToggle = { expanded = !expanded },
    ) {
        HomeTitleSetting(homeTitle, onHomeTitleChange)
        SegmentedSetting(
            title = R.string.event_order,
            labels = EventOrder.entries.map { it.label },
            selected = EventOrder.entries.indexOf(eventOrder),
        ) { index ->
            val order = EventOrder.entries[index]
            if (order != eventOrder) onEventOrderChange(order)
        }
        SettingsToggle(
            label = stringResource(R.string.arrow_direction),
            checked = futureArrow == ArrowDirection.Left,
            enabled = true,
        ) { reversed ->
            onFutureArrowChange(if (reversed) ArrowDirection.Left else ArrowDirection.Right)
        }
        SettingsToggle(
            label = stringResource(R.string.convert_chinese),
            checked = convertChinese,
            enabled = true,
            onChange = onConvertChineseChange,
        )
    }
}

@Composable
private fun HomeTitleSetting(title: String?, onSave: (String) -> Unit) {
    val label = stringResource(R.string.home_title_setting)
    val default = stringResource(R.string.home_title)
    val current = title ?: default
    var editing by rememberSaveable { mutableStateOf(false) }
    SettingsItem(label, onClick = { editing = true }, selectedValue = title?.let { userText(it) } ?: default) {
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
    }
    if (!editing) return
    var name by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(current, selection = TextRange(current.length)))
    }
    val focus = remember { FocusRequester() }
    AppDialog(
        onDismissRequest = { editing = false },
        title = { AppText(label) },
        text = {
            AppTextField(
                value = name,
                onValueChange = { name = it.copy(text = it.text.replace('\n', ' ').replace('\r', ' ')) },
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                placeholder = { AppText(default) },
                supportingText = { AppText(stringResource(R.string.home_title_hint, default)) },
            )
            LaunchedEffect(Unit) { focus.requestFocus() }
        },
        confirmButton = {
            AppTextButton(onClick = {
                if (name.text != current) onSave(name.text)
                editing = false
            }) { AppText(stringResource(R.string.save)) }
        },
        dismissButton = {
            AppTextButton(onClick = { editing = false }) { AppText(stringResource(R.string.cancel)) }
        },
    )
}

private val EventOrder.label: Int
    @StringRes get() = when (this) {
        EventOrder.LatestFirst -> R.string.latest_first
        EventOrder.EarliestFirst -> R.string.earliest_first
    }
