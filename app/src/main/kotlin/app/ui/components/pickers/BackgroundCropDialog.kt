package io.hibihako.app.ui.components.pickers

import android.net.Uri
import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.hibihako.app.R
import io.hibihako.app.data.storage.BackgroundImage
import io.hibihako.app.data.storage.BackgroundPhoto
import io.hibihako.app.data.storage.LoadedBackgroundPhoto
import io.hibihako.app.data.storage.SquarePhotoCrop
import io.hibihako.app.ui.components.controls.AppDialog
import io.hibihako.app.ui.components.controls.AppText
import io.hibihako.app.ui.components.controls.AppTextButton
import io.hibihako.app.ui.layout.outlineWidth
import io.hibihako.app.ui.layout.spacingSmall
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException

internal val squarePhotoCropSaver = listSaver<SquarePhotoCrop, Float>(
    save = { listOf(it.centerX, it.centerY, it.zoom) },
    restore = { SquarePhotoCrop(it[0], it[1], it[2]) },
)

private data class CropPhoto(val uri: Uri, val photo: LoadedBackgroundPhoto?)

@Composable
internal fun BackgroundCropDialog(
    uri: Uri,
    onCrop: (BackgroundImage) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current.applicationContext
    var crop by rememberSaveable(uri.toString(), stateSaver = squarePhotoCropSaver) {
        mutableStateOf(SquarePhotoCrop())
    }
    val source by produceState<CropPhoto?>(null, context, uri) {
        val bitmap = try {
            BackgroundPhoto.load(context, uri)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e("Hibihako", "Could not open background for cropping", error)
            null
        }
        value = CropPhoto(uri, bitmap)
    }
    val currentPhoto = source?.takeIf { it.uri == uri }
    val photo = currentPhoto?.photo
    val bitmap = photo?.bitmap
    val previewLabel = stringResource(R.string.crop_background_preview)
    AppDialog(
        onDismissRequest = onDismiss,
        title = { AppText(stringResource(R.string.crop_background)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacingSmall),
            ) {
                val preview = Modifier.weight(1f, fill = false).aspectRatio(1f)
                if (bitmap != null) {
                    val photo = remember(bitmap) { bitmap.asImageBitmap() }
                    Canvas(
                        preview.semantics { contentDescription = previewLabel }
                            .pointerInput(bitmap) {
                                detectTransformGestures { centroid, pan, zoomChange, _ ->
                                    val viewport = size.width.toFloat()
                                    if (viewport > 0f) {
                                        crop = crop.transform(
                                            bitmap.width, bitmap.height,
                                            centroid.x / viewport - 0.5f, centroid.y / viewport - 0.5f,
                                            pan.x / viewport, pan.y / viewport,
                                            zoomChange,
                                        )
                                    }
                                }
                            },
                    ) {
                        val bounds = crop.bounds(bitmap.width, bitmap.height)
                        drawImage(
                            image = photo,
                            srcOffset = IntOffset(bounds.left, bounds.top),
                            srcSize = IntSize(bounds.side, bounds.side),
                            dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                            filterQuality = FilterQuality.Medium,
                        )
                        val gridColor = Color.White.copy(alpha = 0.45f)
                        for (division in 1..2) {
                            val x = size.width * division / 3f
                            val y = size.height * division / 3f
                            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), outlineWidth.toPx())
                            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), outlineWidth.toPx())
                        }
                    }
                    AppText(
                        stringResource(R.string.crop_background_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Box(modifier = preview, contentAlignment = Alignment.Center) {
                        if (currentPhoto == null) CircularProgressIndicator()
                        else AppText(stringResource(R.string.photo_load_failed), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            AppTextButton(
                enabled = bitmap != null,
                onClick = {
                    if (photo != null) {
                        onCrop(
                            BackgroundImage(
                                preview = BackgroundPhoto.crop(photo.bitmap, crop),
                                pixelSize = crop.pixelSize(photo.originalShortSide),
                                uri = uri,
                                selection = crop,
                            ),
                        )
                    }
                },
            ) {
                AppText(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            AppTextButton(onClick = onDismiss) { AppText(stringResource(R.string.cancel)) }
        },
    )
}
