package io.hibihako.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.hibihako.app.R
import java.time.LocalDate
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AnniversaryDetailScreen(
    record: AnniversaryCardData?,
    today: LocalDate,
    background: AnniversaryBackground,
    backgroundPhotoFailed: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onStyle: () -> Unit,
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
            val insetDifference = with(LocalDensity.current) {
                (insets.calculateTopPadding() - insets.calculateBottomPadding()).roundToPx()
            }
            Box(
                modifier = Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets)
                    .imePadding().verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                // Center on the full screen while keeping the top bar clear on short displays.
                contentAlignment = Alignment { size, space, _ ->
                    IntOffset(
                        (space.width - size.width) / 2,
                        ((space.height - size.height - insetDifference) / 2).coerceAtLeast(0),
                    )
                },
            ) {
                Surface(
                    modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outlineVariant),
                ) {
                    Column {
                        Box(
                            Modifier.fillMaxWidth().aspectRatio(1f).clipToBounds().graphicsLayer {
                                rotationY = rotation - if (showingNoteFace) 180f else 0f
                                cameraDistance = (size.width * 2f).coerceAtLeast(1f)
                            },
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
                                AnniversaryCardPreview(
                                    options = anniversaryCardOptions(record, today, background),
                                    loadingPhoto = record.hasBackgroundPhoto && background.photo == null && !backgroundPhotoFailed,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                        if (backgroundPhotoFailed && !showingNoteFace) {
                            Text(
                                stringResource(R.string.background_unavailable),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                color = colors.onSurfaceVariant,
                            )
                        }
                        HorizontalDivider()
                        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                            DetailAction(R.string.change_style, painterResource(R.drawable.ic_settings_palette), !savingNote) {
                                if (editingNote) leaveNote(onStyle) else onStyle()
                            }
                            VerticalDivider()
                            DetailAction(
                                if (editingNote) R.string.exit_anniversary_note else R.string.anniversary_note,
                                painterResource(R.drawable.ic_note),
                                !savingNote,
                            ) {
                                if (editingNote) leaveNote() else editingNote = true
                            }
                            VerticalDivider()
                            DetailAction(R.string.share_image, rememberVectorPainter(Icons.Outlined.Share), !savingNote) {
                                if (editingNote) leaveNote(onShare) else onShare()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.DetailAction(@StringRes label: Int, icon: Painter, enabled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val tint = if (enabled) colors.primary else colors.onSurface.copy(alpha = 0.38f)
    Column(
        modifier = Modifier.weight(1f).fillMaxHeight()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp), tint = tint)
        Text(stringResource(label), color = tint, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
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
