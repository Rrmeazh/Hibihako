package io.hibihako.app.ui

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.hibihako.app.R
import io.hibihako.app.data.BackgroundImage
import io.hibihako.app.data.BackgroundPhoto
import io.hibihako.app.data.ShareImageExporter
import io.hibihako.app.data.SquarePhotoCrop
import java.time.LocalDate
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class PreviewPhoto(val uri: String, val crop: SquarePhotoCrop, val image: BackgroundImage?)
private data class RenderedImage(val options: AnniversaryShareImage, val bitmap: Bitmap?)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AnniversaryShareScreen(
    record: AnniversaryCardData,
    today: LocalDate,
    background: AnniversaryBackground,
    backgroundPhotoFailed: Boolean,
    defaultResolution: Int,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val application = context.applicationContext
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var showTag by rememberSaveable { mutableStateOf(true) }
    var showBrand by rememberSaveable { mutableStateOf(true) }
    var showColorPicker by rememberSaveable { mutableStateOf(false) }
    var overrideBackground by rememberSaveable { mutableStateOf(false) }
    var customColor by rememberSaveable { mutableStateOf<Int?>(null) }
    var customUri by rememberSaveable { mutableStateOf<String?>(null) }
    var customCrop by rememberSaveable(stateSaver = squarePhotoCropSaver) { mutableStateOf(SquarePhotoCrop()) }
    var cropUri by rememberSaveable { mutableStateOf<String?>(null) }
    var pickedPhoto by remember { mutableStateOf<PreviewPhoto?>(null) }
    var waitingForDocument by rememberSaveable { mutableStateOf(false) }
    var documentUri by rememberSaveable { mutableStateOf<String?>(null) }
    var exporting by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) cropUri = uri.toString()
    }
    val createDocument = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        documentUri = uri?.toString()
        waitingForDocument = false
    }
    LaunchedEffect(application, customUri, customCrop) {
        val uri = customUri
        if (uri == null) {
            pickedPhoto = null
            return@LaunchedEffect
        }
        val selection = customCrop
        if (pickedPhoto?.let { it.uri == uri && it.crop == selection } == true) return@LaunchedEffect
        val image = try {
            val photo = BackgroundPhoto.load(application, Uri.parse(uri))
            withContext(Dispatchers.Default) {
                BackgroundImage(
                    preview = BackgroundPhoto.crop(photo.bitmap, selection),
                    pixelSize = selection.pixelSize(photo.originalShortSide),
                    uri = Uri.parse(uri),
                    selection = selection,
                )
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e("Hibihako", "Could not load share background", error)
            null
        }
        pickedPhoto = PreviewPhoto(uri, selection, image)
    }
    val matchingPhoto = pickedPhoto?.takeIf { it.uri == customUri && it.crop == customCrop }
    val shareBackground = if (overrideBackground) {
        AnniversaryBackground(customColor, matchingPhoto?.image)
    } else {
        background
    }
    val loadingPhoto = if (overrideBackground) {
        customUri != null && matchingPhoto == null
    } else {
        record.hasBackgroundPhoto && background.photo == null && !backgroundPhotoFailed
    }
    val photoFailed = if (overrideBackground) {
        matchingPhoto != null && matchingPhoto.image == null
    } else {
        backgroundPhotoFailed
    }

    val distance = record.daysFrom(today)
    val direction = if (distance == 0L) null else {
        stringResource(if (distance > 0) R.string.date_future else R.string.date_past)
    }
    val options = AnniversaryShareImage(
        title = if (direction == null) record.name else "${record.name} $direction",
        countdown = if (distance == 0L) stringResource(R.string.date_today) else abs(distance).toString(),
        date = record.date.format(anniversaryDateFormatter),
        tag = if (showTag) record.tag ?: stringResource(R.string.untagged) else null,
        brandName = if (showBrand) stringResource(R.string.app_name) else null,
        background = shareBackground,
        surfaceColor = colors.surface.toArgb(),
        textColor = colors.onSurface.toArgb(),
        panelColor = (if (distance >= 0) colors.primaryContainer else colors.secondaryContainer).toArgb(),
        panelTextColor = (if (distance >= 0) colors.onPrimaryContainer else colors.onSecondaryContainer).toArgb(),
    )
    val exportResolution = maxOf(defaultResolution, shareBackground.photo?.pixelSize ?: 0)
    val rendered by produceState<RenderedImage?>(null, options, loadingPhoto, exportResolution) {
        if (loadingPhoto) return@produceState
        val bitmap = try {
            withContext(Dispatchers.Default) { renderSharePreview(application, options, exportResolution) }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e("Hibihako", "Could not render share image", error)
            null
        }
        value = RenderedImage(options, bitmap)
    }
    val currentImage = rendered?.takeIf { !loadingPhoto && it.options == options }
    val preview = currentImage?.bitmap
    val busy = exporting || waitingForDocument || documentUri != null
    BackHandler(enabled = busy) {}

    LaunchedEffect(documentUri, preview) {
        val uri = documentUri ?: return@LaunchedEffect
        if (preview == null) return@LaunchedEffect
        try {
            val bitmap = renderShareExport(application, options, exportResolution)
            ShareImageExporter.saveToDocument(application, Uri.parse(uri), bitmap)
            Toast.makeText(context, R.string.image_saved, Toast.LENGTH_SHORT).show()
            documentUri = null
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e("Hibihako", "Could not save share image", error)
            Toast.makeText(context, R.string.image_export_failed, Toast.LENGTH_SHORT).show()
            documentUri = null
        }
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.share_image)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background),
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = !busy) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                },
            )
        },
        bottomBar = {
            Surface(color = colors.background) {
                Box(
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            enabled = preview != null && !busy,
                            onClick = {
                                if (preview == null) return@OutlinedButton
                                exporting = true
                                scope.launch {
                                    try {
                                        val bitmap = renderShareExport(application, options, exportResolution)
                                        val intent = ShareImageExporter.shareIntent(application, bitmap)
                                        context.startActivity(Intent.createChooser(intent, null))
                                    } catch (error: CancellationException) {
                                        throw error
                                    } catch (error: Exception) {
                                        Log.e("Hibihako", "Could not share image", error)
                                        Toast.makeText(context, R.string.image_export_failed, Toast.LENGTH_SHORT).show()
                                    } finally {
                                        exporting = false
                                    }
                                }
                            },
                        ) { Text(stringResource(R.string.share)) }
                        Button(
                            modifier = Modifier.weight(1f),
                            enabled = preview != null && !busy,
                            onClick = {
                                if (preview == null) return@Button
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    exporting = true
                                    scope.launch {
                                        try {
                                            val bitmap = renderShareExport(application, options, exportResolution)
                                            ShareImageExporter.saveToGallery(application, bitmap)
                                            Toast.makeText(context, R.string.image_saved, Toast.LENGTH_SHORT).show()
                                        } catch (error: CancellationException) {
                                            throw error
                                        } catch (error: Exception) {
                                            Log.e("Hibihako", "Could not save image", error)
                                            Toast.makeText(context, R.string.image_export_failed, Toast.LENGTH_SHORT).show()
                                        } finally {
                                            exporting = false
                                        }
                                    }
                                } else {
                                    waitingForDocument = true
                                    createDocument.launch(ShareImageExporter.fileName())
                                }
                            },
                        ) { Text(stringResource(R.string.save_as_image)) }
                    }
                }
            }
        },
    ) { insets ->
        Column(
            modifier = Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val previewModifier = Modifier.widthIn(max = 300.dp).fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
            if (preview != null) {
                Image(
                    bitmap = preview.asImageBitmap(),
                    contentDescription = stringResource(R.string.share_preview),
                    modifier = previewModifier,
                )
            } else {
                Surface(modifier = previewModifier, color = colors.surface) {
                    Box(contentAlignment = Alignment.Center) {
                        if (currentImage == null) CircularProgressIndicator()
                        else Text(stringResource(R.string.image_preview_failed))
                    }
                }
            }
            Text(
                stringResource(R.string.export_resolution_value, exportResolution),
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium,
            )
            if (photoFailed) {
                Text(stringResource(R.string.background_unavailable), color = colors.onSurfaceVariant)
            }
            Column(
                modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ShareSettingSurface {
                    Row(
                        modifier = Modifier.padding(start = 16.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(R.string.change_background),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        TextButton(enabled = !busy, onClick = { showColorPicker = true }) {
                            Text(stringResource(R.string.solid_background))
                        }
                        TextButton(
                            enabled = !busy,
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                        ) {
                            Text(stringResource(R.string.photo_background))
                        }
                    }
                }
                if (customUri != null && matchingPhoto?.image == null && matchingPhoto != null) {
                    Text(stringResource(R.string.background_failed), color = colors.error)
                }
                ShareToggle(stringResource(R.string.show_tag), showTag, !busy) { showTag = it }
                ShareToggle(stringResource(R.string.show_app_brand), showBrand, !busy) { showBrand = it }
            }
        }
    }

    if (showColorPicker) {
        AnniversaryColorPicker(
            currentColor = shareBackground.color,
            onColor = {
                overrideBackground = true
                customColor = it
                customUri = null
                showColorPicker = false
            },
            onDismiss = { showColorPicker = false },
        )
    }
    cropUri?.let { uri ->
        BackgroundCropDialog(
            uri = Uri.parse(uri),
            onCrop = { photo ->
                val selection = photo.selection ?: SquarePhotoCrop()
                pickedPhoto = PreviewPhoto(uri, selection, photo)
                customCrop = selection
                customUri = uri
                customColor = null
                overrideBackground = true
                cropUri = null
            },
            onDismiss = { cropUri = null },
        )
    }
}

@Composable
private fun ShareToggle(label: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    ShareSettingSurface {
        Row(
            Modifier.fillMaxWidth().toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onChange,
            ).padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Switch(checked = checked, onCheckedChange = null, enabled = enabled)
        }
    }
}

@Composable
private fun ShareSettingSurface(content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = colors.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colors.outlineVariant),
        content = content,
    )
}
