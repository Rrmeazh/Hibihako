package io.hibihako.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.hibihako.app.R
import io.hibihako.app.data.BackgroundImage
import java.time.LocalDate
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AnniversaryDetailScreen(
    record: AnniversaryCardData?,
    today: LocalDate,
    background: AnniversaryBackground,
    backgroundSaving: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onBackgroundColor: (Int?) -> Unit,
    onBackgroundPhoto: (BackgroundImage) -> Unit,
    onShare: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    var showBackgroundPicker by rememberSaveable { mutableStateOf(false) }
    var cropUri by rememberSaveable { mutableStateOf<String?>(null) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) cropUri = uri.toString()
    }
    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {},
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = onEdit, enabled = record != null) {
                        Icon(Icons.Default.Edit, stringResource(R.string.edit_anniversary))
                    }
                },
            )
        },
    ) { insets ->
        if (record == null) {
            Box(Modifier.fillMaxSize().padding(insets), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            val distance = record.daysFrom(today)
            val direction = if (distance == 0L) null else {
                stringResource(if (distance > 0) R.string.date_future else R.string.date_past)
            }
            val foreground = background.foreground(colors.onSurface)
            val secondary = if (background.isCustom) foreground.copy(alpha = 0.83f) else colors.onSurfaceVariant
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(insets)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            ) {
                Surface(
                    modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth().aspectRatio(1f),
                    shape = RoundedCornerShape(28.dp),
                    color = background.color?.let(::Color) ?: colors.surface,
                    contentColor = foreground,
                    border = BorderStroke(1.dp, colors.outlineVariant),
                ) {
                    Box {
                        background.photo?.let { photo ->
                            Image(
                                bitmap = photo.preview.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.matchParentSize(),
                                contentScale = ContentScale.Crop,
                            )
                            Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.55f)))
                        }
                        Column(
                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                        ) {
                            Text(
                                buildAnnotatedString {
                                    append(record.name)
                                    if (direction != null) {
                                        append(' ')
                                        withStyle(type.titleMedium.toSpanStyle().copy(color = secondary)) {
                                            append(direction)
                                        }
                                    }
                                },
                                style = type.headlineMedium,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                            )
                            DetailCountdown(distance, foreground.takeIf { background.isCustom })
                            Text(
                                record.date.format(anniversaryDateFormatter),
                                style = type.bodyLarge,
                                color = secondary,
                                textAlign = TextAlign.Center,
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (background.isCustom) foreground.copy(alpha = 0.14f) else colors.secondaryContainer,
                                contentColor = if (background.isCustom) foreground else colors.onSecondaryContainer,
                            ) {
                                Text(
                                    record.tag ?: stringResource(R.string.untagged),
                                    Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    style = type.labelMedium,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = { showBackgroundPicker = true },
                        enabled = !backgroundSaving,
                    ) {
                        Text(stringResource(R.string.change_background))
                    }
                    Button(
                        modifier = Modifier.weight(1f),
                        onClick = onShare,
                        enabled = !backgroundSaving,
                    ) {
                        Text(stringResource(R.string.share_image))
                    }
                }
            }
        }
    }
    if (showBackgroundPicker && record != null) {
        AnniversaryBackgroundPicker(
            currentColor = background.color,
            onColor = {
                showBackgroundPicker = false
                onBackgroundColor(it)
            },
            onPhoto = {
                showBackgroundPicker = false
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onDismiss = { showBackgroundPicker = false },
        )
    }
    cropUri?.takeIf { record != null }?.let { uri ->
        BackgroundCropDialog(
            uri = Uri.parse(uri),
            onCrop = { photo ->
                cropUri = null
                onBackgroundPhoto(photo)
            },
            onDismiss = { cropUri = null },
        )
    }
}

@Composable
private fun DetailCountdown(distance: Long, customForeground: Color?) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = customForeground?.copy(alpha = 0.14f)
            ?: if (distance >= 0) colors.primaryContainer else colors.secondaryContainer,
        contentColor = customForeground
            ?: if (distance >= 0) colors.onPrimaryContainer else colors.onSecondaryContainer,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 26.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (distance == 0L) {
                Text(stringResource(R.string.date_today), style = type.displayMedium, fontWeight = FontWeight.SemiBold)
            } else {
                BasicText(
                    text = abs(distance).toString(),
                    modifier = Modifier.fillMaxWidth(),
                    style = type.displayLarge.copy(
                        color = LocalContentColor.current,
                        lineHeight = TextUnit.Unspecified,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    ),
                    softWrap = false,
                    maxLines = 1,
                    autoSize = CountdownAutoSize,
                )
            }
        }
    }
}

private data object CountdownAutoSize : TextAutoSize {
    private val maximumFontSize = 108.sp
    private val fitToWidth = TextAutoSize.StepBased(
        minFontSize = 1.sp,
        maxFontSize = maximumFontSize,
        stepSize = 0.125.sp,
    )

    override fun TextAutoSizeLayoutScope.getFontSize(
        constraints: Constraints,
        text: AnnotatedString,
    ): TextUnit {
        if (!performLayout(constraints, text, maximumFontSize).hasVisualOverflow) {
            return maximumFontSize
        }
        return with(fitToWidth) { getFontSize(constraints, text) }
    }
}
