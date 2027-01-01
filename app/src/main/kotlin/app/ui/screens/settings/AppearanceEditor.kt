package io.hibihako.app.ui.screens.settings

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.hibihako.app.R
import io.hibihako.app.ui.components.controls.AppButton
import io.hibihako.app.ui.components.controls.AppOutlinedButton
import io.hibihako.app.ui.components.controls.AppText
import io.hibihako.app.ui.layout.contentHorizontalPadding
import io.hibihako.app.ui.layout.contentWidth
import io.hibihako.app.ui.layout.spacingMedium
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
            AppearanceActions(
                enabled, canSave, onCancel,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().imePadding()
                    .padding(horizontal = contentHorizontalPadding, vertical = spacingMedium)
                    .wrapContentWidth().contentWidth(),
            ) {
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
        AppText(
            stringResource(hint),
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content(enabled)
        AppButton(
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled && canReset,
            onClick = onReset,
        ) { AppText(stringResource(resetLabel)) }
    }
}

@Composable
internal fun AppearanceActions(
    enabled: Boolean,
    canSave: Boolean,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    onSave: () -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacingMedium),
    ) {
        AppOutlinedButton(
            onClick = onCancel,
            enabled = enabled,
            modifier = Modifier.weight(1f),
        ) {
            AppText(stringResource(R.string.cancel))
        }
        AppButton(onClick = onSave, enabled = enabled && canSave, modifier = Modifier.weight(1f)) {
            AppText(stringResource(R.string.save))
        }
    }
}
