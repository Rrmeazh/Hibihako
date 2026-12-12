package io.hibihako.app.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalFocusManager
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
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AnniversaryDetailScreen(
    record: AnniversaryCardData?,
    today: LocalDate,
    background: AnniversaryBackground,
    backgroundPhotoFailed: Boolean,
    backgroundSaving: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onBackgroundColor: (Int?) -> Unit,
    onBackgroundPhoto: (BackgroundImage) -> Unit,
    onSaveNote: suspend (String) -> Boolean,
    onShare: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    var editingNote by rememberSaveable { mutableStateOf(false) }
    var noteDraft by rememberSaveable { mutableStateOf<String?>(null) }
    var savingNote by remember { mutableStateOf(false) }
    var noteSaveFailed by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (editingNote) 180f else 0f,
        animationSpec = tween(durationMillis = 400),
        label = "Detail card rotation",
    )
    val showingNoteFace by remember { derivedStateOf { rotation >= 90f } }
    var showBackgroundPicker by rememberSaveable { mutableStateOf(false) }
    var cropUri by rememberSaveable { mutableStateOf<String?>(null) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) cropUri = uri.toString()
    }
    LaunchedEffect(record?.note, editingNote) {
        if (!editingNote && noteDraft == record?.note) noteDraft = null
    }

    fun leaveNote(onSaved: () -> Unit = {}) {
        if (savingNote) return
        fun close() {
            focusManager.clearFocus()
            noteSaveFailed = false
            editingNote = false
            onSaved()
        }

        val note = noteDraft
        if (note == null || note == record?.note) {
            close()
            return
        }
        savingNote = true
        scope.launch {
            try {
                if (onSaveNote(note)) close() else noteSaveFailed = true
            } finally {
                savingNote = false
            }
        }
    }

    BackHandler(enabled = editingNote) { leaveNote() }
    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {},
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background),
                navigationIcon = {
                    IconButton(
                        onClick = { if (editingNote) leaveNote() else onBack() },
                        enabled = !savingNote,
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = onEdit, enabled = record != null && !savingNote) {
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
            val foreground = background.foreground(colors.onSurface)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(insets)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            ) {
                Surface(
                    modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth().aspectRatio(1f)
                        .graphicsLayer {
                            rotationY = rotation - if (showingNoteFace) 180f else 0f
                            cameraDistance = (size.width * 2f).coerceAtLeast(1f)
                        },
                    shape = RoundedCornerShape(28.dp),
                    color = if (showingNoteFace) colors.surface else background.color?.let(::Color) ?: colors.surface,
                    contentColor = if (showingNoteFace) colors.onSurface else foreground,
                    border = BorderStroke(1.dp, colors.outlineVariant),
                ) {
                    if (showingNoteFace) {
                        AnniversaryNoteEditor(
                            note = noteDraft ?: record.note,
                            onNoteChange = {
                                noteDraft = it
                                noteSaveFailed = false
                            },
                            enabled = editingNote && !savingNote,
                            saveFailed = noteSaveFailed,
                        )
                    } else {
                        AnniversaryDetailFront(record, today, background, foreground)
                    }
                }
                if (backgroundPhotoFailed && !showingNoteFace) {
                    Text(stringResource(R.string.background_unavailable), color = colors.onSurfaceVariant)
                }
                val buttonPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                Row(
                    modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            focusManager.clearFocus()
                            showBackgroundPicker = true
                        },
                        enabled = !backgroundSaving && !savingNote,
                        contentPadding = buttonPadding,
                    ) {
                        Text(stringResource(R.string.change_background), textAlign = TextAlign.Center)
                    }
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = { if (editingNote) leaveNote() else editingNote = true },
                        enabled = !savingNote,
                        contentPadding = buttonPadding,
                    ) {
                        Text(
                            stringResource(if (editingNote) R.string.exit_anniversary_note else R.string.anniversary_note),
                            textAlign = TextAlign.Center,
                        )
                    }
                    Button(
                        modifier = Modifier.weight(1f),
                        onClick = { if (editingNote) leaveNote(onShare) else onShare() },
                        enabled = !backgroundSaving && !savingNote,
                        contentPadding = buttonPadding,
                    ) {
                        Text(stringResource(R.string.share_image), textAlign = TextAlign.Center)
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
private fun AnniversaryDetailFront(
    record: AnniversaryCardData,
    today: LocalDate,
    background: AnniversaryBackground,
    foreground: Color,
) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val distance = record.daysFrom(today)
    val direction = if (distance == 0L) null else {
        stringResource(if (distance > 0) R.string.date_future else R.string.date_past)
    }
    val secondary = if (background.isCustom) foreground.copy(alpha = 0.83f) else colors.onSurfaceVariant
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
        DetailCardContent {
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnniversaryNoteEditor(
    note: String,
    onNoteChange: (String) -> Unit,
    enabled: Boolean,
    saveFailed: Boolean,
) {
    val focusManager = LocalFocusManager.current
    val imeVisible = WindowInsets.isImeVisible
    var focused by remember { mutableStateOf(false) }
    var keyboardWasVisible by remember { mutableStateOf(false) }
    LaunchedEffect(focused, imeVisible) {
        if (focused && keyboardWasVisible && !imeVisible) focusManager.clearFocus()
        keyboardWasVisible = focused && imeVisible
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.anniversary_note), fontSize = 16.sp, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = note,
            onValueChange = onNoteChange,
            modifier = Modifier.fillMaxWidth().weight(1f).onFocusChanged { focused = it.isFocused },
            placeholder = { Text(stringResource(R.string.anniversary_note_placeholder)) },
            enabled = enabled,
            isError = saveFailed,
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = Color.Transparent,
                disabledBorderColor = Color.Transparent,
                errorBorderColor = if (focused) MaterialTheme.colorScheme.error else Color.Transparent,
            ),
            supportingText = if (saveFailed) {
                { Text(stringResource(R.string.anniversary_note_save_failed)) }
            } else null,
        )
    }
}

@Composable
private fun DetailCardContent(content: @Composable () -> Unit) {
    val verticalPadding = 24.dp
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val cardHeight = maxHeight
        Layout(
            content = content,
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = verticalPadding),
        ) { (title, countdown, date, tag), constraints ->
            val width = constraints.maxWidth
            val textConstraints = Constraints(maxWidth = width)
            val titlePlaceable = title.measure(textConstraints)
            val datePlaceable = date.measure(textConstraints)
            val tagPlaceable = tag.measure(textConstraints)

            val gap = 16.dp.roundToPx()
            val reservedHeight = titlePlaceable.height + datePlaceable.height + tagPlaceable.height + 3 * gap
            val cardContentHeight = cardHeight.roundToPx() - 2 * verticalPadding.roundToPx()
            // Keep the countdown readable when the fixed content already needs scrolling.
            val countdownMaxHeight = (cardContentHeight - reservedHeight).coerceAtLeast(32.dp.roundToPx())
            val countdownPlaceable = countdown.measure(
                Constraints(minWidth = width, maxWidth = width, maxHeight = countdownMaxHeight),
            )

            val contentHeight = reservedHeight + countdownPlaceable.height
            val layoutHeight = maxOf(cardContentHeight, contentHeight)
            layout(width, layoutHeight) {
                var y = (layoutHeight - contentHeight) / 2
                for (item in listOf(titlePlaceable, countdownPlaceable, datePlaceable, tagPlaceable)) {
                    item.placeRelative((width - item.width) / 2, y)
                    y += item.height + gap
                }
            }
        }
    }
}

@Composable
private fun DetailCountdown(distance: Long, customForeground: Color?) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = customForeground?.copy(alpha = 0.14f)
            ?: if (distance >= 0) colors.primaryContainer else colors.secondaryContainer,
        contentColor = customForeground
            ?: if (distance >= 0) colors.onPrimaryContainer else colors.onSecondaryContainer,
    ) {
        SubcomposeLayout { constraints ->
            val naturalSize = subcompose("natural") {
                DetailCountdownLabel(distance, compact = false)
            }.single().measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
            val label = if (naturalSize.height <= constraints.maxHeight) {
                naturalSize
            } else {
                subcompose("compact") {
                    DetailCountdownLabel(distance, compact = true)
                }.single().measure(constraints.copy(minHeight = constraints.maxHeight))
            }
            layout(label.width, label.height) { label.placeRelative(0, 0) }
        }
    }
}

@Composable
private fun DetailCountdownLabel(distance: Long, compact: Boolean) {
    val type = MaterialTheme.typography
    val isToday = distance == 0L
    val text = if (isToday) stringResource(R.string.date_today) else abs(distance).toString()
    val style = if (isToday) type.displayMedium else type.displayLarge
    val verticalPadding = if (compact) 6.dp else 26.dp
    Box(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = verticalPadding),
        contentAlignment = Alignment.Center,
    ) {
        if (isToday && !compact) {
            Text(text, style = style, fontWeight = FontWeight.SemiBold)
        } else {
            val maximumFontSize = if (isToday) style.fontSize else 108.sp
            BasicText(
                text = text,
                modifier = Modifier.fillMaxWidth(),
                style = style.copy(
                    color = LocalContentColor.current,
                    lineHeight = TextUnit.Unspecified,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                ),
                softWrap = false,
                maxLines = 1,
                autoSize = remember(maximumFontSize) { CountdownAutoSize(maximumFontSize) },
            )
        }
    }
}

private data class CountdownAutoSize(private val maximumFontSize: TextUnit) : TextAutoSize {
    private val fitToSpace = TextAutoSize.StepBased(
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
        return with(fitToSpace) { getFontSize(constraints, text) }
    }
}
