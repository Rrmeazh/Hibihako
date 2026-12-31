package io.hibihako.app.ui

import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.progressSemantics
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MultiChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Text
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
import io.hibihako.app.data.AppCache
import io.hibihako.app.data.CacheKind
import io.hibihako.app.data.CacheUsage
import kotlinx.coroutines.launch

private val CacheKind.label get() = when (this) {
    CacheKind.Shares -> R.string.cache_shares
    CacheKind.History -> R.string.history_on_this_day
    CacheKind.Other -> R.string.cache_other
}

@OptIn(ExperimentalMaterial3Api::class)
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
        val targets = selected.filterTo(mutableSetOf()) { (sizes?.get(it) ?: 0L) > 0 }
        MultiChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = spacingLarge)) {
            CacheKind.entries.forEachIndexed { index, kind ->
                val bytes = sizes?.get(kind) ?: 0L
                SegmentedButton(
                    checked = kind in targets,
                    onCheckedChange = { selected = if (it) selected + kind else selected - kind },
                    enabled = !clearing && bytes > 0,
                    shape = SegmentedButtonDefaults.itemShape(index, CacheKind.entries.size),
                    colors = selectionSegmentColors(),
                    icon = {},
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        OptionLabel(kind.label)
                        Text(size(bytes), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
            }
        }
        if (usage?.incomplete == true) {
            Text(
                stringResource(R.string.cache_incomplete),
                modifier = Modifier.padding(horizontal = spacingLarge, vertical = spacingExtraSmall),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        Button(
            modifier = Modifier.fillMaxWidth()
                .padding(start = spacingLarge, top = spacingSmall, end = spacingLarge)
                .then(if (clearing) Modifier.progressSemantics() else Modifier),
            enabled = !clearing && targets.isNotEmpty(),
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
            Text(stringResource(if (clearing) R.string.cache_clearing else R.string.cache_clear))
        }
    }
}
