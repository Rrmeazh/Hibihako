package io.hibihako.app.ui.screens.detail

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import io.hibihako.app.R
import io.hibihako.app.rendering.card.AnniversaryBackground
import io.hibihako.app.ui.components.anniversary.AnniversaryCardPreview
import io.hibihako.app.ui.components.anniversary.anniversaryCardOptions
import io.hibihako.app.ui.components.controls.AppCard
import io.hibihako.app.ui.components.controls.AppIconButton
import io.hibihako.app.ui.components.controls.AppNoteField
import io.hibihako.app.ui.components.controls.AppScaffold
import io.hibihako.app.ui.components.controls.AppText
import io.hibihako.app.ui.components.controls.ContentTopBar
import io.hibihako.app.ui.components.controls.verticalScrollWithScrollbar
import io.hibihako.app.ui.layout.actionIconSize
import io.hibihako.app.ui.layout.contentHorizontalPadding
import io.hibihako.app.ui.layout.contentWidth
import io.hibihako.app.ui.layout.rowVerticalPadding
import io.hibihako.app.ui.layout.spacingExtraSmall
import io.hibihako.app.ui.layout.spacingLarge
import io.hibihako.app.ui.layout.spacingSmall
import io.hibihako.app.ui.state.AnniversaryCardData
import io.hibihako.app.ui.theme.disabledContentColor
import java.time.LocalDate
import kotlinx.coroutines.launch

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
    AppScaffold(
        topBar = {
            ContentTopBar(
                onBack = { if (editingNote) leaveNote() else onBack() },
                backEnabled = !savingNote,
            ) {
                AppIconButton(onClick = onEdit, enabled = record != null && !savingNote) {
                    Icon(Icons.Default.Edit, stringResource(R.string.edit_anniversary))
                }
            }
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
                    .imePadding().verticalScrollWithScrollbar()
                    .padding(horizontal = contentHorizontalPadding, vertical = spacingLarge),
                // Center on the full screen while keeping the top bar clear on short displays.
                contentAlignment = Alignment { size, space, _ ->
                    IntOffset(
                        (space.width - size.width) / 2,
                        ((space.height - size.height - insetDifference) / 2).coerceAtLeast(0),
                    )
                },
            ) {
                AppCard(modifier = Modifier.contentWidth(), shape = MaterialTheme.shapes.extraLarge) {
                    Column {
                        Box(
                            Modifier.fillMaxWidth().aspectRatio(1f).clipToBounds().graphicsLayer {
                                rotationY = rotation - if (showingNoteFace) 180f else 0f
                                cameraDistance = (size.width * 2f).coerceAtLeast(1f)
                            },
                        ) {
                            if (showingNoteFace) {
                                AppNoteField(
                                    value = noteDraft ?: record.note,
                                    onValueChange = {
                                        noteDraft = it
                                        noteSaveFailed = false
                                    },
                                    modifier = Modifier.fillMaxSize().padding(spacingLarge),
                                    placeholder = stringResource(R.string.anniversary_note_placeholder),
                                    enabled = editingNote && !savingNote,
                                    error = if (noteSaveFailed) stringResource(R.string.anniversary_note_save_failed) else null,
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
                            AppText(
                                stringResource(R.string.background_unavailable),
                                modifier = Modifier.padding(horizontal = spacingLarge, vertical = spacingSmall),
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
    val tint = if (enabled) colors.primary else colors.disabledContentColor
    Column(
        modifier = Modifier.weight(1f).fillMaxHeight()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = spacingExtraSmall, vertical = rowVerticalPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacingExtraSmall, Alignment.CenterVertically),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(actionIconSize), tint = tint)
        AppText(stringResource(label), color = tint, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}
