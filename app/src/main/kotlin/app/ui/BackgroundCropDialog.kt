package io.hibihako.app.ui

import android.net.Uri
import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.hibihako.app.R
import io.hibihako.app.data.BackgroundImage
import io.hibihako.app.data.BackgroundPhoto
import io.hibihako.app.data.LoadedBackgroundPhoto
import io.hibihako.app.data.SquarePhotoCrop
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
    val maxPreviewSize = minOf(cropPreviewMaxSize, LocalConfiguration.current.screenHeightDp.dp * cropPreviewHeightFraction)
    val previewLabel = stringResource(R.string.crop_background_preview)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.crop_background)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacingSmall),
            ) {
                if (bitmap != null) {
                    val photo = remember(bitmap) { bitmap.asImageBitmap() }
                    Canvas(
                        Modifier.widthIn(max = maxPreviewSize).fillMaxWidth().aspectRatio(1f)
                            .semantics { contentDescription = previewLabel }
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
                    Text(
                        stringResource(R.string.crop_background_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Box(
                        modifier = Modifier.widthIn(max = maxPreviewSize).fillMaxWidth().aspectRatio(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (currentPhoto == null) CircularProgressIndicator()
                        else Text(stringResource(R.string.background_failed), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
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
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
