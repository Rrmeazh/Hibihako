package io.hibihako.app.ui.components.anniversary

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import io.hibihako.app.R
import io.hibihako.app.data.reminder.ReminderSettings
import io.hibihako.app.rendering.card.countdownArrow
import io.hibihako.app.ui.components.controls.AppCard
import io.hibihako.app.ui.components.controls.AppText
import io.hibihako.app.ui.layout.badgeVerticalPadding
import io.hibihako.app.ui.layout.eventDateStyle
import io.hibihako.app.ui.layout.eventNameStyle
import io.hibihako.app.ui.layout.listCardMinWidth
import io.hibihako.app.ui.layout.listCountdownShape
import io.hibihako.app.ui.layout.reminderDotSize
import io.hibihako.app.ui.layout.rowVerticalPadding
import io.hibihako.app.ui.layout.spacingExtraSmall
import io.hibihako.app.ui.layout.spacingLarge
import io.hibihako.app.ui.layout.spacingMedium
import io.hibihako.app.ui.layout.spacingSmall
import io.hibihako.app.ui.layout.tagWidthFraction
import io.hibihako.app.ui.state.AnniversaryCardData
import io.hibihako.app.ui.text.countdownText
import io.hibihako.app.ui.text.dateFormatter
import io.hibihako.app.ui.text.tagLabel
import io.hibihako.app.ui.text.userText
import io.hibihako.app.ui.theme.LocalFutureArrow
import java.time.LocalDate

@Composable
internal fun AnniversaryCard(record: AnniversaryCardData, today: LocalDate, onClick: (() -> Unit)? = null) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val nameStyle = type.eventNameStyle
    val dateStyle = type.eventDateStyle
    val labelStyle = type.labelMedium.copy(lineHeight = dateStyle.lineHeight)
    val distance = record.daysFrom(today)
    AppCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Column(
            modifier = Modifier.padding(horizontal = spacingLarge, vertical = rowVerticalPadding),
            verticalArrangement = Arrangement.spacedBy(spacingExtraSmall),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacingMedium),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppText(
                    userText(record.name),
                    modifier = Modifier.weight(1f),
                    style = nameStyle,
                )
                val arrow = countdownArrow(distance, LocalFutureArrow.current)
                CountdownSurface(listCountdownShape(arrow)) {
                    val padding = Modifier.badgePadding(spacingMedium, nameStyle.lineHeight)
                    val countdown = countdownText(distance)
                    if (distance == 0L) {
                        AppText(
                            countdown.value,
                            modifier = padding,
                            style = type.titleMedium,
                            lineHeight = nameStyle.lineHeight,
                        )
                    } else {
                        Row(
                            modifier = padding,
                            horizontalArrangement = Arrangement.spacedBy(spacingExtraSmall),
                        ) {
                            if (countdown.prefix.isNotBlank()) {
                                AppText(countdown.prefix.trimEnd(), Modifier.alignByBaseline(), style = labelStyle, maxLines = 1)
                            }
                            AppText(
                                countdown.value,
                                modifier = Modifier.alignByBaseline(),
                                style = nameStyle,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                            if (countdown.suffix.isNotBlank()) {
                                AppText(countdown.suffix.trimStart(), Modifier.alignByBaseline(), style = labelStyle, maxLines = 1)
                            }
                        }
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacingMedium),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppText(
                    record.date.format(dateFormatter()),
                    modifier = Modifier.weight(1f),
                    style = dateStyle,
                    color = colors.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.widthIn(max = listCardMinWidth * tagWidthFraction),
                    horizontalArrangement = Arrangement.spacedBy(spacingExtraSmall),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    record.reminderDot(today)?.let { dot ->
                        Spacer(
                            Modifier.size(reminderDotSize).background(dot.color, CircleShape)
                                .semantics { contentDescription = dot.description },
                        )
                    }
                    AnniversaryTag(record.tag, labelStyle)
                }
            }
        }
    }
}

@Composable
private fun Modifier.badgePadding(horizontal: Dp, lineHeight: TextUnit) =
    padding(horizontal = horizontal, vertical = badgeVerticalPadding)
        .heightIn(min = with(LocalDensity.current) { lineHeight.toDp() })
        .wrapContentHeight()

@Composable
private fun CountdownSurface(
    shape: Shape,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = shape,
        color = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer,
        content = content,
    )
}

@Composable
private fun AnniversaryTag(tag: String?, style: TextStyle) {
    val colors = anniversaryTagColors(tag)
    AppText(
        tagLabel(tag),
        modifier = Modifier.background(colors.fill, CircleShape)
            .badgePadding(spacingSmall, style.lineHeight),
        color = colors.text,
        style = style,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun ExampleAnniversaryCard(today: LocalDate) {
    val example = AnniversaryCardData(
        id = 0L,
        name = stringResource(R.string.theme_preview_event),
        date = today.plusDays(64),
        tag = stringResource(R.string.theme_preview_tag),
        reminder = ReminderSettings(enabled = true, yearly = true),
    )
    AnniversaryCard(example, today)
}
