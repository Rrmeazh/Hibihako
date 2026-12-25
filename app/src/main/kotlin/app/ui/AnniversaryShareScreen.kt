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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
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
    var style by rememberSaveable(record.id) { mutableStateOf(record.style) }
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
            ContentTopBar(
                title = if (editingStyle) R.string.change_style else R.string.share_image,
                onBack = onBack,
                backEnabled = !busy,
            )
        },
        bottomBar = {
            Surface(color = colors.background) {
                Box(
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding()
                        .padding(horizontal = contentHorizontalPadding, vertical = spacingMedium),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier.contentWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacingMedium),
                    ) {
                        val canCancelOrShare = !busy && (editingStyle || ready)
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            enabled = canCancelOrShare,
                            border = primaryButtonBorder(canCancelOrShare),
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
        Column(
            modifier = Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState())
                .padding(horizontal = contentHorizontalPadding, vertical = spacingMedium)
                .wrapContentWidth().contentWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(appearancePreviewGap, Alignment.CenterVertically),
        ) {
            val shape = RoundedCornerShape(smallCardCornerRadius)
            val border = BorderStroke(outlineWidth, colors.outlineVariant)
            AnniversaryCardPreview(
                options = options,
                loadingPhoto = loadingPhoto,
                description = stringResource(if (editingStyle) R.string.style_preview else R.string.share_preview),
                modifier = Modifier.fillMaxWidth().aspectRatio(1f).border(border, shape).clip(shape),
            )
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
                border = border,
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
                    DetailStyleOptions(style, enabled = !busy, dividers = true) { style = it }
                }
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
internal fun DetailStyleOptions(
    style: AnniversaryStyle,
    enabled: Boolean = true,
    dividers: Boolean = false,
    onChange: (AnniversaryStyle) -> Unit,
) {
    SettingControlRow(stringResource(R.string.countdown_shape), enabled) {
        SettingSegments(
            labels = listOf(R.string.countdown_strip, R.string.countdown_rounded),
            selected = if (style.roundedCountdown) 1 else 0,
            modifier = optionPairModifier,
            enabled = enabled,
        ) { index ->
            val rounded = index == 1
            if (rounded != style.roundedCountdown) onChange(style.copy(roundedCountdown = rounded))
        }
    }
    if (dividers) HorizontalDivider()
    SettingsToggle(stringResource(R.string.show_tag), style.showTag, enabled) { onChange(style.copy(showTag = it)) }
    if (dividers) HorizontalDivider()
    SettingsToggle(stringResource(R.string.show_app_brand), style.showBrand, enabled) { onChange(style.copy(showBrand = it)) }
}

private val optionPairModifier = Modifier.fillMaxWidth(appearanceOptionsFraction)

@Composable
private fun BackgroundActions(
    enabled: Boolean,
    onColor: () -> Unit,
    onPhoto: () -> Unit,
) {
    SettingControlRow(stringResource(R.string.change_background), enabled) {
        Row(optionPairModifier) {
            listOf(R.string.use_solid_background, R.string.use_photo_background).forEachIndexed { index, option ->
                val isPhoto = index == 1
                // Take the gap from the inner edges while keeping both labels centered on their columns.
                val start = if (isPhoto) spacingSmall / 2 else 0.dp
                val end = if (isPhoto) 0.dp else spacingSmall / 2
                OutlinedButton(
                    onClick = if (isPhoto) onPhoto else onColor,
                    modifier = Modifier.weight(1f).padding(start = start, end = end),
                    enabled = enabled,
                    border = primaryButtonBorder(enabled),
                    contentPadding = PaddingValues(
                        start = spacingMedium - start,
                        end = spacingMedium - end,
                        top = spacingSmall,
                        bottom = spacingSmall,
                    ),
                ) { OptionLabel(option) }
            }
        }
    }
}

@Composable
internal fun OptionLabel(@StringRes label: Int) {
    BasicText(
        text = stringResource(label),
        style = MaterialTheme.typography.labelLarge.copy(color = LocalContentColor.current),
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = optionMinFontSize, maxFontSize = optionMaxFontSize),
    )
}
