package io.hibihako.app.ui.screens.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.hibihako.app.R
import io.hibihako.app.data.database.AnniversaryStyle
import io.hibihako.app.data.history.HistorySource
import io.hibihako.app.data.preferences.ArrowDirection
import io.hibihako.app.data.preferences.EventOrder
import io.hibihako.app.data.preferences.exportResolutions
import io.hibihako.app.ui.components.anniversary.DetailStyleOptions
import io.hibihako.app.ui.components.controls.SettingsSection
import io.hibihako.app.ui.text.AppLanguage
import io.hibihako.app.ui.text.label

internal enum class SettingsPage { Main, ThemeColor, Fonts, AppIcon, Tags, About }

@Composable
internal fun SettingsScreen(
    homeTitle: String?,
    onHomeTitleChange: (String) -> Unit,
    eventOrder: EventOrder,
    onEventOrderChange: (EventOrder) -> Unit,
    futureArrow: ArrowDirection,
    onFutureArrowChange: (ArrowDirection) -> Unit,
    convertChinese: Boolean,
    onConvertChineseChange: (Boolean) -> Unit,
    exportResolution: Int,
    onResolutionChange: (Int) -> Unit,
    defaultStyle: AnniversaryStyle,
    onDefaultStyleChange: (AnniversaryStyle) -> Unit,
    historySources: List<HistorySource>,
    historySource: HistorySource?,
    onHistorySourceChange: (HistorySource) -> Unit,
    onOpen: (SettingsPage) -> Unit,
    onBack: () -> Unit,
    navigationEnabled: Boolean,
    themeSettings: @Composable () -> Unit,
    cacheSettings: @Composable () -> Unit,
    backupSettings: @Composable () -> Unit,
) {
    var choosingHistorySource by rememberSaveable { mutableStateOf(false) }
    SettingsLayout(R.string.settings, onBack, backEnabled = navigationEnabled) {
        themeSettings()
        HomeSettings(
            homeTitle, onHomeTitleChange,
            eventOrder, onEventOrderChange,
            futureArrow, onFutureArrowChange,
            convertChinese, onConvertChineseChange,
        )
        CardSettings(exportResolution, onResolutionChange, defaultStyle, onDefaultStyleChange)
        LanguageSetting(enabled = navigationEnabled)
        SettingsLink(
            R.string.tag_management,
            enabled = navigationEnabled,
            leadingIcon = painterResource(R.drawable.ic_settings_tag),
        ) { onOpen(SettingsPage.Tags) }
        SettingRow(
            label = stringResource(R.string.history_source_setting),
            enabled = historySource != null && navigationEnabled,
            onClick = { choosingHistorySource = true },
            leadingIcon = painterResource(R.drawable.ic_history),
            selectedValue = historySource?.let { stringResource(it.label) },
        )
        backupSettings()
        cacheSettings()
        SettingsLink(
            R.string.about,
            enabled = navigationEnabled,
            leadingIcon = rememberVectorPainter(Icons.Outlined.Info),
        ) { onOpen(SettingsPage.About) }
    }

    if (choosingHistorySource && historySource != null) {
        SettingsChoices(
            title = R.string.history_source_setting,
            options = historySources,
            selected = historySource,
            label = { stringResource(it.label) },
            onSelect = {
                onHistorySourceChange(it)
                choosingHistorySource = false
            },
            onDismiss = { choosingHistorySource = false },
        )
    }
}

@Composable
private fun CardSettings(
    exportResolution: Int,
    onResolutionChange: (Int) -> Unit,
    defaultStyle: AnniversaryStyle,
    onDefaultStyleChange: (AnniversaryStyle) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    SettingsSection(
        label = R.string.card_settings,
        leadingIcon = painterResource(R.drawable.ic_settings_detail),
        expanded = expanded,
        onToggle = { expanded = !expanded },
    ) {
        SettingChoice(
            title = R.string.default_export_resolution,
            options = exportResolutions,
            selected = exportResolution,
            label = { stringResource(R.string.export_resolution_value, it) },
            onChange = onResolutionChange,
        )
        DetailStyleOptions(defaultStyle, onChange = onDefaultStyleChange)
    }
}

@Composable
private fun LanguageSetting(enabled: Boolean) {
    // An empty app locale list means "follow system", even when the device uses a supported language.
    fun currentLanguage() = AppLanguage.fromLocale(AppCompatDelegate.getApplicationLocales()[0])

    var selected by remember { mutableStateOf(currentLanguage()) }
    var choosing by rememberSaveable { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { selected = currentLanguage() }
    SettingRow(
        label = stringResource(R.string.language),
        enabled = enabled,
        onClick = { choosing = true },
        leadingIcon = painterResource(R.drawable.ic_settings_language),
        selectedValue = stringResource(selected.label),
    )
    if (choosing) {
        SettingsChoices(
            title = R.string.language,
            options = AppLanguage.entries,
            selected = selected,
            label = { stringResource(it.label) },
            onSelect = { language ->
                choosing = false
                if (language != selected) {
                    selected = language
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))
                }
            },
            onDismiss = { choosing = false },
        )
    }
}
