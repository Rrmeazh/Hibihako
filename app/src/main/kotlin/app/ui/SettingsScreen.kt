package io.hibihako.app.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.hibihako.app.R
import io.hibihako.app.data.AnniversaryStyle
import io.hibihako.app.data.Appearance
import io.hibihako.app.data.ArrowDirection
import io.hibihako.app.data.EventOrder
import io.hibihako.app.data.HistorySource
import io.hibihako.app.data.ThemeColorSource
import io.hibihako.app.data.ThemeMode
import io.hibihako.app.data.UpdateResult
import io.hibihako.app.data.exportResolutions
import io.hibihako.app.data.hibihakoProjectUrl
import io.hibihako.app.data.latestReleaseUrl
import java.time.LocalDate
import kotlinx.coroutines.launch

internal enum class SettingsPage { Main, ThemeColor, Fonts, AppIcon, Tags, About }

@Composable
internal fun SettingsScreen(
    exportResolution: Int,
    defaultStyle: AnniversaryStyle,
    onDefaultStyleChange: (AnniversaryStyle) -> Unit,
    eventOrder: EventOrder,
    onEventOrderChange: (EventOrder) -> Unit,
    onResolutionChange: (Int) -> Unit,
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
    var styleExpanded by rememberSaveable { mutableStateOf(false) }
    var choosingOrder by rememberSaveable { mutableStateOf(false) }
    var choosingResolution by rememberSaveable { mutableStateOf(false) }
    var choosingHistorySource by rememberSaveable { mutableStateOf(false) }
    SettingsLayout(R.string.settings, onBack, backEnabled = navigationEnabled) {
        themeSettings()
        LanguageSetting(enabled = navigationEnabled)
        SettingsSection(
            label = R.string.default_detail_style,
            leadingIcon = painterResource(R.drawable.ic_settings_detail),
            expanded = styleExpanded,
            onToggle = { styleExpanded = !styleExpanded },
        ) {
            DetailStyleOptions(defaultStyle, onChange = onDefaultStyleChange)
        }
        SettingRow(
            label = stringResource(R.string.event_order),
            onClick = { choosingOrder = true },
            leadingIcon = painterResource(R.drawable.ic_settings_sort),
            selectedValue = stringResource(eventOrder.label),
        )
        SettingsLink(
            R.string.tag_management,
            enabled = navigationEnabled,
            leadingIcon = painterResource(R.drawable.ic_settings_tag),
        ) { onOpen(SettingsPage.Tags) }
        SettingRow(
            label = stringResource(R.string.default_export_resolution),
            onClick = { choosingResolution = true },
            leadingIcon = painterResource(R.drawable.ic_settings_resolution),
            selectedValue = stringResource(R.string.export_resolution_value, exportResolution),
        )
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

    if (choosingOrder) {
        SettingsChoices(
            title = R.string.event_order,
            options = EventOrder.entries,
            selected = eventOrder,
            label = { stringResource(it.label) },
            onSelect = {
                choosingOrder = false
                if (it != eventOrder) onEventOrderChange(it)
            },
            onDismiss = { choosingOrder = false },
        )
    }
    if (choosingResolution) {
        SettingsChoices(
            title = R.string.default_export_resolution,
            options = exportResolutions,
            selected = exportResolution,
            label = { stringResource(R.string.export_resolution_value, it) },
            onSelect = {
                onResolutionChange(it)
                choosingResolution = false
            },
            onDismiss = { choosingResolution = false },
        )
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

@Composable
internal fun ThemeSettings(
    appearance: Appearance,
    expanded: Boolean,
    onToggle: () -> Unit,
    onThemeColor: () -> Unit,
    fontName: String?,
    onFonts: () -> Unit,
    onAppIcon: () -> Unit,
    onHomeTitleChange: (String) -> Unit,
    onFutureArrowChange: (ArrowDirection) -> Unit,
    onModeChange: (ThemeMode) -> Unit,
) {
    SettingsSection(
        label = R.string.appearance_settings,
        leadingIcon = painterResource(R.drawable.ic_settings_palette),
        expanded = expanded,
        onToggle = onToggle,
    ) {
        AppearanceChoice(
            title = R.string.dark_mode,
            options = ThemeMode.entries,
            selected = appearance.mode,
            label = { stringResource(it.label) },
            onChange = onModeChange,
        )
        val wallpaper = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && appearance.colorSource == ThemeColorSource.Wallpaper
        SettingsItem(
            label = stringResource(R.string.theme_color),
            onClick = onThemeColor,
            selectedValue = if (wallpaper) {
                stringResource(R.string.theme_color_wallpaper)
            } else {
                formatHexColor(appearance.customColor)
            },
            swatch = if (wallpaper) MaterialTheme.colorScheme.primary else Color(appearance.customColor),
        ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
        SettingsItem(
            label = stringResource(R.string.app_fonts),
            onClick = onFonts,
            selectedValue = fontName ?: stringResource(R.string.system_default),
        ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
        HomeTitleSetting(appearance.homeTitle, onHomeTitleChange)
        SettingsItem(stringResource(R.string.app_icon), onClick = onAppIcon) {
            AppIcon(Modifier.size(appIconSize))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
        AppearanceChoice(
            title = R.string.arrow_direction,
            options = ArrowDirection.entries,
            selected = appearance.futureArrow,
            label = { stringResource(it.label) },
            onChange = onFutureArrowChange,
        )
    }
}

@Composable
private fun HomeTitleSetting(title: String?, onSave: (String) -> Unit) {
    val label = stringResource(R.string.home_title_setting)
    val default = stringResource(R.string.home_title)
    val current = title ?: default
    var editing by rememberSaveable { mutableStateOf(false) }
    SettingsItem(label, onClick = { editing = true }, selectedValue = current) {
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
    }
    if (!editing) return
    var name by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(current, selection = TextRange(current.length)))
    }
    val focus = remember { FocusRequester() }
    AlertDialog(
        onDismissRequest = { editing = false },
        title = { Text(label) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.copy(text = it.text.replace('\n', ' ').replace('\r', ' ')) },
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                textStyle = MaterialTheme.typography.bodyLarge,
                singleLine = true,
                placeholder = { Text(default) },
                supportingText = { Text(stringResource(R.string.home_title_hint, default)) },
            )
            LaunchedEffect(Unit) { focus.requestFocus() }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.text != current) onSave(name.text)
                editing = false
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = { editing = false }) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun <T> AppearanceChoice(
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingSegments(
    labels: List<Int>,
    selected: Int,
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

@Composable
internal fun ExampleAnniversaryCard(today: LocalDate) {
    val example = AnniversaryCardData(
        id = 0L,
        name = stringResource(R.string.theme_preview_event),
        date = today.plusDays(64),
        tag = stringResource(R.string.theme_preview_tag),
    )
    AnniversaryCard(example, today)
}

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
    SettingsCard {
        Column {
            SettingsItem(
                label = stringResource(label),
                enabled = toggleEnabled,
                selectedValue = selectedValue,
                onClick = onToggle,
                modifier = Modifier.semantics { stateDescription = description },
                leadingIcon = leadingIcon,
                singleLineLabel = true,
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

private val EventOrder.label: Int
    @StringRes get() = when (this) {
        EventOrder.LatestFirst -> R.string.latest_first
        EventOrder.EarliestFirst -> R.string.earliest_first
    }

private val ArrowDirection.label: Int
    @StringRes get() = when (this) {
        ArrowDirection.Right -> R.string.arrow_future_right
        ArrowDirection.Left -> R.string.arrow_future_left
    }

private val ThemeMode.label: Int
    @StringRes get() = when (this) {
        ThemeMode.System -> R.string.follow_system
        ThemeMode.Light -> R.string.light_mode
        ThemeMode.Dark -> R.string.dark_mode_on
    }

internal val LocalAppIcon = staticCompositionLocalOf<Bitmap?> { null }

@Composable
internal fun AppIcon(modifier: Modifier = Modifier, custom: Bitmap? = LocalAppIcon.current) {
    val context = LocalContext.current
    val icon = remember(context, custom) {
        val bitmap = custom ?: context.applicationInfo.loadIcon(context.packageManager)
            .toBitmap(appIconBitmapSizePx, appIconBitmapSizePx)
        bitmap.asImageBitmap()
    }
    Image(icon, contentDescription = null, modifier = modifier.clip(RoundedCornerShape(appIconCornerPercent)))
}

internal fun Context.openLink(url: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, R.string.cannot_open_link, Toast.LENGTH_SHORT).show()
    }
}

@Composable
internal fun UpdateAvailableDialog(
    tag: String,
    installedVersion: String,
    onDismiss: () -> Unit,
    onDisable: (() -> Unit)? = null,
    onIgnore: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.border(cardBorder(), AlertDialogDefaults.shape),
        containerColor = colors.surface,
        title = { Text(stringResource(R.string.update_available), modifier = Modifier.fillMaxWidth()) },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacingLarge, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                @Composable
                fun Version(value: String, color: Color) {
                    Text(
                        stringResource(R.string.release_version, value.trimStart('v', 'V')),
                        modifier = Modifier.weight(1f, fill = false).basicMarquee(),
                        style = MaterialTheme.typography.titleLarge,
                        color = color,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                Version(installedVersion, colors.onSurfaceVariant)
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                Version(tag, colors.primary)
            }
        },
        confirmButton = {
            val padding = PaddingValues(horizontal = spacingSmall)
            val border = primaryButtonBorder()
            @Composable
            fun DownloadButton(modifier: Modifier) {
                Button(
                    onClick = {
                        onDismiss()
                        context.openLink(latestReleaseUrl)
                    },
                    modifier = modifier,
                    contentPadding = padding,
                ) { OptionLabel(R.string.download_update) }
            }
            val spacing = Arrangement.spacedBy(spacingMedium)
            if (onDisable == null || onIgnore == null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = spacing) {
                    val capsule = Modifier.weight(1f).height(controlHeight)
                    OutlinedButton(onClick = onDismiss, modifier = capsule, border = border, contentPadding = padding) {
                        OptionLabel(R.string.cancel)
                    }
                    DownloadButton(capsule)
                }
            } else {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacingSmall)) {
                    DownloadButton(Modifier.fillMaxWidth().height(controlHeight))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = spacing) {
                        val capsule = Modifier.weight(1f).height(controlHeight)
                        OutlinedButton(onClick = onDisable, modifier = capsule, border = border, contentPadding = padding) {
                            OptionLabel(R.string.disable_update_reminders)
                        }
                        OutlinedButton(onClick = onIgnore, modifier = capsule, border = border, contentPadding = padding) {
                            OptionLabel(R.string.ignore_update)
                        }
                    }
                }
            }
        },
    )
}

@Composable
internal fun AboutScreen(
    version: String,
    autoCheck: Boolean?,
    onAutoCheckChange: (Boolean) -> Unit,
    checkForUpdates: suspend () -> UpdateResult,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var availableTag by remember { mutableStateOf<String?>(null) }

    fun showToast(@StringRes message: Int) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    SettingsLayout(R.string.about, onBack) {
        AppIcon(Modifier.size(appIconSize * 3))
        Text(stringResource(R.string.about_app_name), style = MaterialTheme.typography.headlineSmall)
        Text(
            stringResource(R.string.app_version, version),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        SettingsCard {
            SettingsToggle(
                label = stringResource(R.string.auto_check_updates),
                checked = autoCheck == true,
                enabled = autoCheck != null,
                leadingIcon = rememberVectorPainter(Icons.Outlined.Notifications),
                onChange = onAutoCheckChange,
            )
        }
        SettingRow(
            label = stringResource(R.string.check_for_updates),
            enabled = !checking,
            leadingIcon = rememberVectorPainter(Icons.Outlined.Refresh),
            onClick = {
                checking = true
                scope.launch {
                    try {
                        when (val result = checkForUpdates()) {
                            is UpdateResult.Available -> availableTag = result.tag
                            UpdateResult.UpToDate -> showToast(R.string.github_no_update)
                            UpdateResult.NoPublicRelease -> showToast(R.string.no_github_release)
                            UpdateResult.UnknownVersion -> showToast(R.string.unknown_release_version)
                            UpdateResult.Failed -> showToast(R.string.update_check_failed)
                        }
                    } finally {
                        checking = false
                    }
                }
            },
        ) {
            if (checking) {
                Text(stringResource(R.string.checking_for_updates))
            }
        }
        SettingsLink(
            R.string.project_link,
            enabled = true,
            leadingIcon = painterResource(R.drawable.ic_link),
        ) { context.openLink(hibihakoProjectUrl) }
    }

    availableTag?.let { tag ->
        UpdateAvailableDialog(
            tag = tag,
            installedVersion = version,
            onDismiss = { availableTag = null },
        )
    }
}

@Composable
internal fun SettingsLayout(
    @StringRes title: Int,
    onBack: () -> Unit,
    backEnabled: Boolean = true,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Scaffold(
        containerColor = colors.background,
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
private fun <T> SettingsChoices(
    @StringRes title: Int,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    enabled: (T) -> Boolean = { true },
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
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
                        Text(
                            label(option),
                            color = if (optionEnabled) colors.onSurface else colors.disabledContentColor,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun SettingsLink(@StringRes label: Int, enabled: Boolean, leadingIcon: Painter? = null, onClick: () -> Unit) {
    SettingRow(stringResource(label), enabled = enabled, onClick = onClick, leadingIcon = leadingIcon) {
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
    }
}

@Composable
private fun SettingRow(
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
    leadingIcon: Painter? = null,
    selectedValue: String? = null,
    trailing: @Composable () -> Unit = {},
) {
    SettingsCard {
        SettingsItem(
            label = label,
            enabled = enabled,
            onClick = onClick,
            leadingIcon = leadingIcon,
            singleLineLabel = true,
            selectedValue = selectedValue,
            trailing = trailing,
        )
    }
}

@Composable
internal fun SettingsCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = cardBorder(),
        content = content,
    )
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
    singleLineLabel: Boolean = false,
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
            SettingsItemLabel(label, labelColor, Modifier.weight(1f), singleLineLabel)
        } else {
            BoxWithConstraints(Modifier.weight(1f)) {
                val labelMaxWidth = maxWidth * settingsLabelWidthFraction
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacingMedium),
                ) {
                    SettingsItemLabel(label, labelColor, Modifier.widthIn(max = labelMaxWidth), singleLine = true)
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(spacingSmall, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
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
private fun SettingsItemLabel(label: String, color: Color, modifier: Modifier, singleLine: Boolean) {
    Text(
        label,
        modifier = modifier,
        color = color,
        style = MaterialTheme.typography.bodyLarge,
        maxLines = if (singleLine) 1 else Int.MAX_VALUE,
        overflow = TextOverflow.Ellipsis,
    )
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
