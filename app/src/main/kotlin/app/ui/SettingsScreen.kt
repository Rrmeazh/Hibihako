package io.hibihako.app.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import io.hibihako.app.R
import io.hibihako.app.data.Appearance
import io.hibihako.app.data.HistorySource
import io.hibihako.app.data.ThemeColorSource
import io.hibihako.app.data.ThemeMode
import io.hibihako.app.data.compareReleaseVersions
import io.hibihako.app.data.exportResolutions
import io.hibihako.app.data.hibihakoProjectUrl
import io.hibihako.app.data.latestReleaseTag
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal enum class SettingsPage { Main, Tags, About }

private val settingsIconSize = 22.dp
private val settingsIconGap = 12.dp

@Composable
internal fun SettingsScreen(
    exportResolution: Int,
    onResolutionChange: (Int) -> Unit,
    historySource: HistorySource?,
    onHistorySourceChange: (HistorySource) -> Unit,
    onOpen: (SettingsPage) -> Unit,
    onBack: () -> Unit,
    navigationEnabled: Boolean,
    themeSettings: @Composable () -> Unit,
    backupSettings: @Composable () -> Unit,
) {
    var choosingResolution by rememberSaveable { mutableStateOf(false) }
    var choosingHistorySource by rememberSaveable { mutableStateOf(false) }
    SettingsLayout(R.string.settings, onBack, backEnabled = navigationEnabled) {
        themeSettings()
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
        SettingsLink(
            R.string.about,
            enabled = navigationEnabled,
            leadingIcon = rememberVectorPainter(Icons.Outlined.Info),
        ) { onOpen(SettingsPage.About) }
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
            options = HistorySource.entries,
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
internal fun ThemeSettings(
    appearance: Appearance,
    onModeChange: (ThemeMode) -> Unit,
    onColorChange: (Int) -> Unit,
    onWallpaperColor: () -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var choosingMode by rememberSaveable { mutableStateOf(false) }
    var choosingColor by rememberSaveable { mutableStateOf(false) }
    var editingColor by rememberSaveable { mutableStateOf(false) }
    val wallpaperAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colorSource = if (wallpaperAvailable) appearance.colorSource else ThemeColorSource.Custom
    SettingsSection(
        label = R.string.theme_settings,
        leadingIcon = painterResource(R.drawable.ic_settings_palette),
        expanded = expanded,
        onToggle = { expanded = !expanded },
    ) {
        SettingsItem(stringResource(R.string.dark_mode), onClick = { choosingMode = true }) {
            Text(stringResource(appearance.mode.label), color = MaterialTheme.colorScheme.primary)
        }
        val wallpaper = colorSource == ThemeColorSource.Wallpaper
        SettingsItem(
            label = stringResource(R.string.theme_color),
            onClick = { choosingColor = true },
            selectedValue = if (wallpaper) {
                stringResource(R.string.theme_color_wallpaper)
            } else {
                formatHexColor(appearance.customColor)
            },
            swatch = if (wallpaper) MaterialTheme.colorScheme.primary else Color(appearance.customColor),
        )
    }

    if (choosingMode) {
        SettingsChoices(
            title = R.string.dark_mode,
            options = ThemeMode.entries,
            selected = appearance.mode,
            label = { stringResource(it.label) },
            onSelect = {
                onModeChange(it)
                choosingMode = false
            },
            onDismiss = { choosingMode = false },
        )
    }
    if (choosingColor) {
        SettingsChoices(
            title = R.string.theme_color,
            options = ThemeColorSource.entries,
            selected = colorSource,
            label = {
                stringResource(
                    when (it) {
                        ThemeColorSource.Custom -> R.string.choose_theme_color
                        ThemeColorSource.Wallpaper -> if (wallpaperAvailable) {
                            R.string.theme_color_wallpaper
                        } else {
                            R.string.theme_color_wallpaper_unavailable
                        }
                    },
                )
            },
            enabled = { wallpaperAvailable || it == ThemeColorSource.Custom },
            onSelect = {
                choosingColor = false
                when (it) {
                    ThemeColorSource.Custom -> editingColor = true
                    ThemeColorSource.Wallpaper -> onWallpaperColor()
                }
            },
            onDismiss = { choosingColor = false },
        )
    }
    if (editingColor) {
        ColorPickerDialog(
            title = R.string.choose_theme_color,
            initialColor = appearance.customColor,
            onConfirm = {
                onColorChange(it)
                editingColor = false
            },
            onDismiss = { editingColor = false },
        )
    }
}

@Composable
internal fun SettingsSection(
    @StringRes label: Int,
    leadingIcon: Painter,
    expanded: Boolean,
    onToggle: () -> Unit,
    toggleEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val description = stringResource(if (expanded) R.string.settings_expanded else R.string.settings_collapsed)
    SettingsCard {
        Column {
            SettingsItem(
                label = stringResource(label),
                enabled = toggleEnabled,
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
                Column(Modifier.fillMaxWidth().padding(start = settingsIconSize + settingsIconGap, bottom = 6.dp)) {
                    content()
                }
            }
        }
    }
}

private val ThemeMode.label: Int
    @StringRes get() = when (this) {
        ThemeMode.System -> R.string.follow_system
        ThemeMode.Light -> R.string.light_mode
        ThemeMode.Dark -> R.string.dark_mode_on
    }

@Composable
internal fun AppIcon(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val icon = remember(context) {
        context.applicationInfo.loadIcon(context.packageManager).toBitmap(width = 192, height = 192)
            .asImageBitmap()
    }
    Image(icon, contentDescription = null, modifier = modifier)
}

@Composable
internal fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf<UpdateResult?>(null) }
    val version = remember(context) {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }
    fun openLink(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, R.string.cannot_open_link, Toast.LENGTH_SHORT).show()
        }
    }

    SettingsLayout(R.string.about, onBack) {
        AppIcon(Modifier.size(96.dp).clip(RoundedCornerShape(24.dp)))
        Text(stringResource(R.string.about_app_name), style = MaterialTheme.typography.headlineSmall)
        Text(
            stringResource(R.string.app_version, version),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        SettingRow(
            label = stringResource(R.string.check_for_updates),
            enabled = !checking,
            leadingIcon = rememberVectorPainter(Icons.Outlined.Refresh),
            onClick = {
                checking = true
                scope.launch {
                    try {
                        val tag = latestReleaseTag()
                        updateResult = if (tag == null) UpdateResult.NoPublicRelease else UpdateResult.Published(tag)
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        updateResult = UpdateResult.Failed
                    } finally {
                        checking = false
                    }
                }
            },
        ) {
            if (checking) {
                Text(stringResource(R.string.checking_for_updates), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        SettingsLink(
            R.string.project_link,
            enabled = true,
            leadingIcon = painterResource(R.drawable.ic_link),
        ) { openLink(hibihakoProjectUrl) }
    }

    updateResult?.let { result ->
        UpdateResultDialog(
            result = result,
            installedVersion = version,
            openRelease = { tag ->
                updateResult = null
                openLink("$hibihakoProjectUrl/releases/tag/${Uri.encode(tag)}")
            },
            onDismiss = { updateResult = null },
        )
    }
}

private sealed interface UpdateResult {
    data object NoPublicRelease : UpdateResult
    data object Failed : UpdateResult
    data class Published(val tag: String) : UpdateResult
}

@Composable
private fun UpdateResultDialog(
    result: UpdateResult,
    installedVersion: String,
    openRelease: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val tag = (result as? UpdateResult.Published)?.tag
    val comparison = tag?.let { compareReleaseVersions(it, installedVersion) }
    val releaseToOpen = tag?.takeIf { comparison == null || comparison > 0 }
    val message = when (result) {
        UpdateResult.NoPublicRelease -> stringResource(R.string.no_github_release)
        UpdateResult.Failed -> stringResource(R.string.update_check_failed)
        is UpdateResult.Published -> when {
            comparison == null -> stringResource(R.string.github_latest_release, result.tag, installedVersion)
            comparison > 0 -> stringResource(R.string.github_update_available, result.tag, installedVersion)
            else -> stringResource(R.string.github_no_update, installedVersion)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.check_for_updates)) },
        text = { Text(message) },
        confirmButton = {
            if (releaseToOpen == null) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.confirm)) }
            } else {
                TextButton(onClick = { openRelease(releaseToOpen) }) { Text(stringResource(R.string.view_release_page)) }
            }
        },
        dismissButton = if (releaseToOpen != null) {
            { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
        } else null,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsLayout(
    @StringRes title: Int,
    onBack: () -> Unit,
    backEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(title)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background),
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = backEnabled) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                },
            )
        },
    ) { insets ->
        Column(
            modifier = Modifier.fillMaxWidth().padding(insets).verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            Column(Modifier.selectableGroup().verticalScroll(rememberScrollState())) {
                options.forEach { option ->
                    val optionEnabled = enabled(option)
                    Row(
                        modifier = Modifier.fillMaxWidth().selectable(
                            selected = option == selected,
                            enabled = optionEnabled,
                            role = Role.RadioButton,
                            onClick = { onSelect(option) },
                        ).padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RadioButton(selected = option == selected, onClick = null, enabled = optionEnabled)
                        Text(
                            label(option),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (optionEnabled) 1f else 0.38f),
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
private fun SettingsCard(content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
        color = colors.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colors.outlineVariant),
        content = content,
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
    val labelColor = if (enabled) colors.onSurface else colors.onSurface.copy(alpha = 0.38f)
    Row(
        modifier = modifier.fillMaxWidth().clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(settingsIconGap),
    ) {
        if (leadingIcon != null) {
            Icon(
                painter = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(settingsIconSize),
                tint = if (enabled) colors.onSurfaceVariant else colors.onSurface.copy(alpha = 0.38f),
            )
        }
        if (selectedValue == null) {
            SettingsItemLabel(label, labelColor, Modifier.weight(1f), singleLineLabel)
            trailing()
        } else {
            BoxWithConstraints(Modifier.weight(1f)) {
                val labelMaxWidth = maxWidth * 0.7f
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SettingsItemLabel(label, labelColor, Modifier.widthIn(max = labelMaxWidth), singleLine = true)
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (swatch != null) {
                            Spacer(
                                Modifier.size(16.dp).background(swatch, CircleShape)
                                    .border(1.dp, colors.onSurface.copy(alpha = 0.25f), CircleShape),
                            )
                        }
                        Text(
                            selectedValue,
                            modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                            color = colors.primary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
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
