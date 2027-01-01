package io.hibihako.app.ui.screens.settings

import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hibihako.app.R
import io.hibihako.app.data.storage.AppCache
import io.hibihako.app.data.storage.CacheKind
import io.hibihako.app.data.storage.CacheUsage
import io.hibihako.app.ui.components.controls.AppButton
import io.hibihako.app.ui.components.controls.AppText
import io.hibihako.app.ui.components.controls.MultiChoiceSettingSegments
import io.hibihako.app.ui.components.controls.OptionLabel
import io.hibihako.app.ui.components.controls.SettingsSection
import io.hibihako.app.ui.layout.spacingExtraSmall
import io.hibihako.app.ui.layout.spacingLarge
import io.hibihako.app.ui.layout.spacingSmall
import kotlinx.coroutines.launch

private val CacheKind.label get() = when (this) {
    CacheKind.Shares -> R.string.cache_shares
    CacheKind.History -> R.string.history_on_this_day
    CacheKind.Other -> R.string.cache_other
}

@Composable
internal fun CacheSettings(cache: AppCache) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var expanded by rememberSaveable { mutableStateOf(false) }
    var usage by remember { mutableStateOf<CacheUsage?>(null) }
    var selected by rememberSaveable { mutableStateOf(CacheKind.entries.toSet()) }
    var clearing by remember { mutableStateOf(false) }
    fun size(bytes: Long) = Formatter.formatShortFileSize(context, bytes)

    LaunchedEffect(cache, expanded) {
        usage = cache.scan()
    }
    val sizes = usage?.sizes
    SettingsSection(
        label = R.string.cache_management,
        leadingIcon = painterResource(R.drawable.ic_settings_cache),
        expanded = expanded,
        selectedValue = sizes?.let { size(it.values.sum()) },
        contentIndent = 0.dp,
        toggleEnabled = !clearing,
        onToggle = { expanded = !expanded },
    ) {
        val colors = MaterialTheme.colorScheme
        fun bytes(kind: CacheKind) = sizes?.get(kind) ?: 0L
        val targets = selected.filterTo(mutableSetOf()) { bytes(it) > 0 }
        MultiChoiceSettingSegments(
            options = CacheKind.entries,
            selected = targets,
            modifier = Modifier.fillMaxWidth().padding(horizontal = spacingLarge),
            enabled = { !clearing && bytes(it) > 0 },
            onCheckedChange = { kind, checked -> selected = if (checked) selected + kind else selected - kind },
        ) { kind ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                OptionLabel(kind.label)
                AppText(size(bytes(kind)), style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
        }
        if (usage?.incomplete == true) {
            AppText(
                stringResource(R.string.cache_incomplete),
                modifier = Modifier.padding(horizontal = spacingLarge, vertical = spacingExtraSmall),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        AppButton(
            modifier = Modifier.fillMaxWidth()
                .padding(start = spacingLarge, top = spacingSmall, end = spacingLarge),
            enabled = targets.isNotEmpty(),
            loading = clearing,
            onClick = {
                clearing = true
                scope.launch {
                    try {
                        val result = cache.scan(clear = targets)
                        usage = result
                        val message = context.getString(R.string.cache_cleared, size(result.removed))
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    } finally {
                        clearing = false
                    }
                }
            },
        ) {
            AppText(stringResource(if (clearing) R.string.cache_clearing else R.string.cache_clear))
        }
    }
}
