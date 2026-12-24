package io.hibihako.app.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.hibihako.app.R
import io.hibihako.app.data.AnniversaryStyle
import io.hibihako.app.data.BackgroundImage
import io.hibihako.app.data.BackgroundPhoto
import io.hibihako.app.data.ShareImageExporter
import io.hibihako.app.data.SquarePhotoCrop
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class PreviewPhoto(val uri: String, val crop: SquarePhotoCrop, val image: BackgroundImage?)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AnniversaryShareScreen(
    record: AnniversaryCardData,
    today: LocalDate,
    background: AnniversaryBackground,
    backgroundPhotoFailed: Boolean,
    defaultResolution: Int,
    onSaveStyle: (suspend (AnniversaryStyle, AnniversaryBackground?) -> Unit)?,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val application = context.applicationContext
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val editingStyle = onSaveStyle != null
    var rounded by rememberSaveable { mutableStateOf(record.style.roundedCountdown) }
    var showTag by rememberSaveable { mutableStateOf(record.style.showTag) }
    var showBrand by rememberSaveable { mutableStateOf(record.style.showBrand) }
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

    val style = AnniversaryStyle(rounded, showTag, showBrand)
    val options = anniversaryCardOptions(record, today, shareBackground, style)
    val exportResolution = maxOf(defaultResolution, shareBackground.photo?.pixelSize ?: 0)
    val invalidPhoto = overrideBackground && photoFailed
    val ready = !loadingPhoto && !invalidPhoto
    val busy = exporting || waitingForDocument || documentUri != null
    BackHandler(enabled = busy) {}

    LaunchedEffect(documentUri, loadingPhoto) {
        val uri = documentUri ?: return@LaunchedEffect
        if (loadingPhoto) return@LaunchedEffect
        if (invalidPhoto) {
            documentUri = null
            return@LaunchedEffect
        }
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
                title = { Text(stringResource(if (editingStyle) R.string.change_style else R.string.share_image)) },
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
                            enabled = !busy && (editingStyle || ready),
                            onClick = {
                                if (editingStyle) {
                                    onBack()
                                    return@OutlinedButton
                                }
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
                        ) { Text(stringResource(if (editingStyle) R.string.cancel else R.string.share)) }
                        Button(
                            modifier = Modifier.weight(1f),
                            enabled = ready && !busy,
                            onClick = {
                                if (onSaveStyle != null) {
                                    exporting = true
                                    scope.launch {
                                        try {
                                            onSaveStyle(style, shareBackground.takeIf { overrideBackground })
                                            onBack()
                                        } catch (error: CancellationException) {
                                            throw error
                                        } catch (error: Exception) {
                                            Log.e("Hibihako", "Could not save style", error)
                                            Toast.makeText(context, R.string.save_failed, Toast.LENGTH_SHORT).show()
                                        } finally {
                                            exporting = false
                                        }
                                    }
                                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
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
                        ) { Text(stringResource(if (editingStyle) R.string.save else R.string.save_as_image)) }
                    }
                }
            }
        },
    ) { insets ->
        Layout(
            modifier = Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp),
            content = {
                val shape = RoundedCornerShape(16.dp)
                val settingsBorder = BorderStroke(1.dp, colors.outlineVariant)
                val previewBorder = if (editingStyle) settingsBorder else {
                    BorderStroke(1.dp, colors.onSurface.copy(alpha = 0.38f).compositeOver(colors.background))
                }
                AnniversaryCardPreview(
                    options = options,
                    loadingPhoto = loadingPhoto,
                    description = stringResource(if (editingStyle) R.string.style_preview else R.string.share_preview),
                    modifier = Modifier.border(previewBorder, shape).clip(shape),
                )
                Column(
                    modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (!editingStyle) {
                        Text(
                            stringResource(R.string.export_resolution_value, exportResolution),
                            color = colors.onSurfaceVariant,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    if (photoFailed) {
                        Text(
                            stringResource(if (invalidPhoto) R.string.background_failed else R.string.background_unavailable),
                            color = if (invalidPhoto) colors.error else colors.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = shape,
                        color = colors.surface,
                        border = settingsBorder,
                    ) {
                        Column {
                            BackgroundActions(
                                enabled = !busy,
                                onColor = { showColorPicker = true },
                                onPhoto = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                            )
                            HorizontalDivider()
                            CountdownShapeRow(rounded, !busy) { rounded = it }
                            HorizontalDivider()
                            ShareToggle(stringResource(R.string.show_tag), showTag, !busy) { showTag = it }
                            HorizontalDivider()
                            ShareToggle(stringResource(R.string.show_app_brand), showBrand, !busy) { showBrand = it }
                        }
                    }
                }
            },
        ) { (preview, settings), constraints ->
            // The scroll container preserves the viewport as minHeight. Measure controls first.
            val controls = settings.measure(constraints.copy(minWidth = 0, minHeight = 0))
            val gap = 14.dp.roundToPx()
            val available = constraints.minHeight - controls.height - gap
            val side = available.coerceIn(minOf(240.dp.roundToPx(), controls.width), controls.width)
            val image = preview.measure(Constraints.fixed(side, side))
            val contentHeight = side + gap + controls.height
            val height = maxOf(constraints.minHeight, contentHeight)
            val width = constraints.maxWidth
            layout(width, height) {
                val top = (height - contentHeight) / 2
                image.placeRelative((width - side) / 2, top)
                controls.placeRelative((width - controls.width) / 2, top + side + gap)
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

private val optionPairModifier = Modifier.fillMaxWidth(0.66f)

@Composable
private fun BackgroundActions(
    enabled: Boolean,
    onColor: () -> Unit,
    onPhoto: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    ShareSettingRow(stringResource(R.string.change_background)) {
        Row(optionPairModifier) {
            listOf(R.string.use_solid_background, R.string.use_photo_background).forEachIndexed { index, option ->
                val isPhoto = index == 1
                // Take the gap from the inner edges while keeping both labels centered on their columns.
                val start = if (isPhoto) 4.dp else 0.dp
                val end = if (isPhoto) 0.dp else 4.dp
                OutlinedButton(
                    onClick = if (isPhoto) onPhoto else onColor,
                    modifier = Modifier.weight(1f).padding(start = start, end = end),
                    enabled = enabled,
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = colors.surfaceContainer),
                    border = BorderStroke(1.dp, colors.primary),
                    contentPadding = PaddingValues(start = 12.dp - start, end = 12.dp - end, top = 8.dp, bottom = 8.dp),
                ) { OptionLabel(option) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CountdownShapeRow(rounded: Boolean, enabled: Boolean, onSelect: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    ShareSettingRow(stringResource(R.string.countdown_shape)) {
        SingleChoiceSegmentedButtonRow(optionPairModifier) {
            listOf(R.string.countdown_strip, R.string.countdown_rounded).forEachIndexed { index, option ->
                SegmentedButton(
                    selected = rounded == (index == 1),
                    onClick = { onSelect(index == 1) },
                    enabled = enabled,
                    shape = SegmentedButtonDefaults.itemShape(index, count = 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = colors.primaryContainer,
                        activeContentColor = colors.onPrimaryContainer,
                        inactiveContainerColor = Color.Transparent,
                        inactiveContentColor = colors.primary,
                    ),
                    icon = {},
                ) { OptionLabel(option) }
            }
        }
    }
}

@Composable
private fun OptionLabel(@StringRes label: Int) {
    BasicText(
        text = stringResource(label),
        style = MaterialTheme.typography.labelLarge.copy(color = LocalContentColor.current),
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 14.sp),
    )
}

@Composable
private fun ShareToggle(label: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    ShareSettingRow(
        label,
        Modifier.toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange),
    ) {
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
private fun ShareSettingRow(label: String, modifier: Modifier = Modifier, control: @Composable () -> Unit) {
    Row(
        modifier = modifier.fillMaxWidth().height(64.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        control()
    }
}
