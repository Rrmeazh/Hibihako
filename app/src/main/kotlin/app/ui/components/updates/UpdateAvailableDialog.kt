package io.hibihako.app.ui.components.updates

import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import io.hibihako.app.R
import io.hibihako.app.ui.components.controls.AppButton
import io.hibihako.app.ui.components.controls.AppDialog
import io.hibihako.app.ui.components.controls.AppOutlinedButton
import io.hibihako.app.ui.components.controls.AppText
import io.hibihako.app.ui.components.controls.OptionLabel
import io.hibihako.app.ui.layout.controlHeight
import io.hibihako.app.ui.layout.spacingLarge
import io.hibihako.app.ui.layout.spacingMedium
import io.hibihako.app.ui.layout.spacingSmall

@Composable
internal fun UpdateAvailableDialog(
    tag: String,
    installedVersion: String,
    onDownload: () -> Unit,
    onDismiss: () -> Unit,
    onDisable: (() -> Unit)? = null,
    onIgnore: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    AppDialog(
        onDismissRequest = onDismiss,
        outlined = true,
        title = { AppText(stringResource(R.string.update_available), modifier = Modifier.fillMaxWidth()) },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacingLarge, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                @Composable
                fun Version(value: String, color: Color) {
                    AppText(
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
            @Composable
            fun DownloadButton(modifier: Modifier) {
                AppButton(
                    onClick = {
                        onDismiss()
                        onDownload()
                    },
                    modifier = modifier,
                    contentPadding = padding,
                ) { OptionLabel(R.string.download_update) }
            }
            val spacing = Arrangement.spacedBy(spacingMedium)
            if (onDisable == null || onIgnore == null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = spacing) {
                    val capsule = Modifier.weight(1f).height(controlHeight)
                    AppOutlinedButton(onClick = onDismiss, modifier = capsule, contentPadding = padding) {
                        OptionLabel(R.string.cancel)
                    }
                    DownloadButton(capsule)
                }
            } else {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacingSmall)) {
                    DownloadButton(Modifier.fillMaxWidth().height(controlHeight))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = spacing) {
                        val capsule = Modifier.weight(1f).height(controlHeight)
                        AppOutlinedButton(onClick = onDisable, modifier = capsule, contentPadding = padding) {
                            OptionLabel(R.string.disable_update_reminders)
                        }
                        AppOutlinedButton(onClick = onIgnore, modifier = capsule, contentPadding = padding) {
                            OptionLabel(R.string.ignore_update)
                        }
                    }
                }
            }
        },
    )
}
