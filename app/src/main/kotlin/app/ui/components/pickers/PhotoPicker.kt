package io.hibihako.app.ui.components.pickers

import android.content.ActivityNotFoundException
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import io.hibihako.app.R
import io.hibihako.app.data.storage.BackgroundImage
import io.hibihako.app.platform.camera.CameraCapture
import io.hibihako.app.ui.components.controls.AppDialog
import io.hibihako.app.ui.components.controls.AppText
import io.hibihako.app.ui.components.controls.AppTextButton
import io.hibihako.app.ui.components.controls.SettingsItem
import io.hibihako.app.ui.components.controls.verticalScrollWithScrollbar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun rememberPhotoPicker(camera: CameraCapture, onCrop: (Uri, BackgroundImage) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var choosing by rememberSaveable { mutableStateOf(false) }
    var preparing by remember { mutableStateOf(false) }
    var cropUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { cropUri = it }
    val capture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        if (saved) cropUri = camera.pendingUri else camera.cancel()
    }

    fun takePhoto() {
        if (preparing) return
        preparing = true
        scope.launch {
            try {
                capture.launch(camera.prepare())
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                camera.cancel()
                Log.w("Hibihako", "Could not start the camera", error)
                Toast.makeText(context, R.string.camera_failed, Toast.LENGTH_SHORT).show()
            } finally {
                preparing = false
                choosing = false
            }
        }
    }

    if (choosing) {
        val dismiss = { if (!preparing) choosing = false }
        AppDialog(
            onDismissRequest = dismiss,
            title = { AppText(stringResource(R.string.use_photo_background)) },
            text = {
                Column(Modifier.verticalScrollWithScrollbar(inOuterPadding = true)) {
                    SettingsItem(
                        label = stringResource(R.string.take_photo),
                        leadingIcon = painterResource(R.drawable.ic_camera),
                        enabled = !preparing,
                        onClick = ::takePhoto,
                    )
                    SettingsItem(
                        label = stringResource(R.string.choose_from_gallery),
                        leadingIcon = painterResource(R.drawable.ic_gallery),
                        enabled = !preparing,
                        onClick = {
                            choosing = false
                            try {
                                gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            } catch (_: ActivityNotFoundException) {
                                Toast.makeText(context, R.string.photo_load_failed, Toast.LENGTH_SHORT).show()
                            }
                        },
                    )
                }
            },
            confirmButton = {
                AppTextButton(onClick = dismiss, enabled = !preparing) { AppText(stringResource(R.string.cancel)) }
            },
        )
    }
    cropUri?.let { uri ->
        BackgroundCropDialog(
            uri = uri,
            onCrop = { image ->
                onCrop(uri, image)
                camera.accept()
                cropUri = null
            },
            onDismiss = {
                camera.cancel()
                cropUri = null
            },
        )
    }
    return {
        camera.cancel()
        choosing = true
    }
}
