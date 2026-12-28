package io.hibihako.app.ui

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.hibihako.app.R
import io.hibihako.app.data.UpdateDownload
import io.hibihako.app.data.UpdateResult
import java.io.File
import kotlinx.coroutines.flow.StateFlow

@Composable
internal fun UpdateDownloadDialog(
    download: StateFlow<UpdateDownload?>,
    onRetry: (UpdateResult.Available) -> Unit,
    onCancel: () -> Unit,
) {
    val state = download.collectAsStateWithLifecycle().value ?: return
    val context = LocalContext.current
    val title = when (state) {
        is UpdateDownload.Progress -> R.string.downloading_update
        is UpdateDownload.Failed -> if (state.invalid) R.string.update_invalid else R.string.download_failed
        is UpdateDownload.Ready -> R.string.update_ready
    }
    AlertDialog(
        onDismissRequest = onCancel,
        modifier = Modifier.border(cardBorder(), AlertDialogDefaults.shape),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(stringResource(title)) },
        text = {
            when (state) {
                is UpdateDownload.Progress -> Column(verticalArrangement = Arrangement.spacedBy(spacingMedium)) {
                    val percent = state.percent
                    if (percent == null) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    } else {
                        LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth())
                        Text(stringResource(R.string.download_percent, percent))
                    }
                }
                is UpdateDownload.Failed -> TextButton(onClick = {
                    context.openLink(state.release.pageUrl)
                }) { Text(stringResource(R.string.open_release)) }
                is UpdateDownload.Ready -> Text(stringResource(R.string.install_update_hint))
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) }
        },
        confirmButton = {
            when (state) {
                is UpdateDownload.Progress -> Unit
                is UpdateDownload.Failed -> Button(onClick = { onRetry(state.release) }) {
                    Text(stringResource(R.string.retry))
                }
                is UpdateDownload.Ready -> InstallUpdateButton(state.apk)
            }
        },
    )
}

@Composable
private fun InstallUpdateButton(apk: File) {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(context.packageManager.canRequestPackageInstalls()) }
    var launched by rememberSaveable(apk.name) { mutableStateOf(false) }

    fun openInstaller() {
        try {
            val intent = if (allowed) {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.share", apk)
                Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else {
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${context.packageName}".toUri())
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, R.string.install_failed, Toast.LENGTH_LONG).show()
        }
    }

    LifecycleResumeEffect(apk) {
        allowed = context.packageManager.canRequestPackageInstalls()
        if (allowed && !launched) {
            launched = true
            openInstaller()
        }
        onPauseOrDispose {}
    }
    Button(onClick = ::openInstaller) {
        Text(stringResource(if (allowed) R.string.install_update else R.string.allow_install))
    }
}
