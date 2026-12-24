package io.hibihako.app.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hibihako.app.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun AppearanceEditor(
    @StringRes title: Int,
    @StringRes hint: Int,
    @StringRes resetLabel: Int,
    canReset: Boolean,
    canSave: Boolean,
    onReset: () -> Unit,
    onSave: suspend () -> Unit,
    onBack: () -> Unit,
    onCancel: () -> Unit = onBack,
    busy: Boolean = false,
    content: @Composable (enabled: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    val enabled = !busy && !saving
    BackHandler { if (enabled) onCancel() }

    SettingsLayout(
        title,
        onBack = onCancel,
        backEnabled = enabled,
        bottomBar = {
            AppearanceActions(enabled, canSave, onCancel) {
                saving = true
                scope.launch {
                    try {
                        onSave()
                        onBack()
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        Toast.makeText(context, R.string.save_failed, Toast.LENGTH_SHORT).show()
                    } finally {
                        saving = false
                    }
                }
            }
        },
    ) {
        val width = Modifier.widthIn(max = 440.dp).fillMaxWidth()
        Text(
            stringResource(hint),
            modifier = width.padding(horizontal = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content(enabled)
        OutlinedButton(
            modifier = width,
            enabled = enabled && canReset,
            onClick = onReset,
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) { Text(stringResource(resetLabel)) }
    }
}

@Composable
internal fun AppearanceActions(
    enabled: Boolean,
    canSave: Boolean,
    onCancel: () -> Unit,
    onSave: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedButton(onClick = onCancel, enabled = enabled, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.cancel))
        }
        Button(onClick = onSave, enabled = enabled && canSave, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.save))
        }
    }
}
