package io.hibihako.app.ui.screens.settings

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import io.hibihako.app.R
import io.hibihako.app.data.update.UpdateResult
import io.hibihako.app.data.update.hibihakoProjectUrl
import io.hibihako.app.platform.link.openLink
import io.hibihako.app.ui.components.controls.AppCard
import io.hibihako.app.ui.components.controls.AppIcon
import io.hibihako.app.ui.components.controls.AppText
import io.hibihako.app.ui.components.controls.SettingsToggle
import io.hibihako.app.ui.components.updates.UpdateAvailableDialog
import io.hibihako.app.ui.layout.appIconSize
import kotlinx.coroutines.launch

@Composable
internal fun AboutScreen(
    version: String,
    autoCheck: Boolean?,
    onAutoCheckChange: (Boolean) -> Unit,
    checkForUpdates: suspend () -> UpdateResult,
    onDownload: (UpdateResult.Available) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var available by remember { mutableStateOf<UpdateResult.Available?>(null) }

    fun showToast(@StringRes message: Int) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    SettingsLayout(R.string.about, onBack) {
        AppIcon(Modifier.size(appIconSize * 3))
        AppText(stringResource(R.string.about_app_name), style = MaterialTheme.typography.headlineSmall)
        AppText(
            stringResource(R.string.app_version, version),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        AppCard(Modifier.fillMaxWidth()) {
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
                            is UpdateResult.Available -> available = result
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
                AppText(stringResource(R.string.checking_for_updates))
            }
        }
        SettingsLink(
            R.string.project_link,
            enabled = true,
            leadingIcon = painterResource(R.drawable.ic_link),
        ) { context.openLink(hibihakoProjectUrl) }
    }

    available?.let { release ->
        UpdateAvailableDialog(
            tag = release.tag,
            installedVersion = version,
            onDownload = { onDownload(release) },
            onDismiss = { available = null },
        )
    }
}
