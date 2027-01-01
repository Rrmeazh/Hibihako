package io.hibihako.app.ui.components.anniversary

import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.hibihako.app.R
import io.hibihako.app.data.database.AnniversaryStyle
import io.hibihako.app.rendering.card.AnniversaryBackground
import io.hibihako.app.rendering.card.CardMarquee
import io.hibihako.app.rendering.card.CardMode
import io.hibihako.app.rendering.card.CardOptions
import io.hibihako.app.rendering.card.CardRenderer
import io.hibihako.app.rendering.card.CountdownShape
import io.hibihako.app.rendering.card.ReminderDot
import io.hibihako.app.rendering.card.TagColors
import io.hibihako.app.rendering.card.countdownArrow
import io.hibihako.app.ui.components.controls.LocalAppIcon
import io.hibihako.app.ui.components.controls.rememberShortcutState
import io.hibihako.app.ui.layout.cardFontSizes
import io.hibihako.app.ui.layout.countdownStrip
import io.hibihako.app.ui.layout.dimensions
import io.hibihako.app.ui.state.AnniversaryCardData
import io.hibihako.app.ui.text.cardTitle
import io.hibihako.app.ui.text.countdownText
import io.hibihako.app.ui.text.dateFormatter
import io.hibihako.app.ui.text.tagLabel
import io.hibihako.app.ui.text.userText
import io.hibihako.app.ui.theme.LocalAppTypeface
import io.hibihako.app.ui.theme.LocalFutureArrow
import io.hibihako.app.ui.theme.reminderColor
import java.time.LocalDate

@Composable
internal fun anniversaryTagColors(tag: String?): TagColors {
    val colors = MaterialTheme.colorScheme
    return if (tag == null) {
        TagColors(colors.surfaceContainerHighest, colors.onSurfaceVariant)
    } else {
        TagColors(colors.secondaryContainer, colors.onSecondaryContainer)
    }
}

@Composable
internal fun AnniversaryCardData.reminderDot(today: LocalDate): ReminderDot? {
    if (!hasUpcomingReminder(today)) return null
    return ReminderDot(MaterialTheme.colorScheme.reminderColor, stringResource(R.string.reminder_on))
}

@Composable
internal fun anniversaryCardOptions(
    record: AnniversaryCardData,
    today: LocalDate,
    background: AnniversaryBackground = AnniversaryBackground(),
    style: AnniversaryStyle = record.style,
    mode: CardMode = CardMode.Standard,
    showReminder: Boolean = true,
): CardOptions {
    val compact = mode == CardMode.Compact
    val colors = MaterialTheme.colorScheme
    val distance = record.daysFrom(today)
    val datePattern = if (compact) R.string.date_pattern_square else R.string.date_pattern_detail
    return CardOptions(
        dimensions = mode.dimensions,
        fonts = LocalDensity.current.cardFontSizes(mode),
        typeface = LocalAppTypeface.current,
        title = cardTitle(userText(record.name), distance, compact),
        isToday = distance == 0L,
        countdownShape = CountdownShape(
            countdownArrow(distance, LocalFutureArrow.current), style.roundedCountdown, countdownStrip,
        ),
        countdown = countdownText(distance, compact),
        date = record.date.format(dateFormatter(datePattern)),
        tag = if (compact || style.showTag) tagLabel(record.tag) else null,
        customIcon = LocalAppIcon.current,
        brandName = if (!compact && style.showBrand) {
            rememberShortcutState().name?.takeIf { it.isNotBlank() }?.let { userText(it) }
                ?: stringResource(R.string.app_name)
        } else null,
        background = if (compact) AnniversaryBackground() else background,
        surfaceColor = colors.surface.toArgb(),
        textColor = colors.onSurface.toArgb(),
        dateColor = colors.onSurfaceVariant.toArgb(),
        tagColors = anniversaryTagColors(record.tag),
        reminderDot = if (showReminder && (compact || style.showTag)) record.reminderDot(today) else null,
        panelColor = colors.primaryContainer.toArgb(),
        panelTextColor = colors.onPrimaryContainer.toArgb(),
    )
}

@Composable
internal fun AnniversaryCardPreview(
    options: CardOptions,
    modifier: Modifier,
    loadingPhoto: Boolean = false,
    description: String = options.description,
) {
    if (loadingPhoto) {
        Box(modifier, contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val context = LocalContext.current
    BoxWithConstraints(
        modifier.semantics { contentDescription = description },
        contentAlignment = Alignment.TopCenter,
    ) {
        val side = minOf(constraints.maxWidth, constraints.maxHeight)
        if (side == 0) return@BoxWithConstraints
        val renderer = remember(context, options, side) { CardRenderer(context, options, side.toFloat()) }
        Spacer(Modifier.matchParentSize().drawBehind {
            drawIntoCanvas { renderer.draw(it.nativeCanvas) }
        })
        renderer.titleMarquee?.let { ScrollingCardLine(it, renderer.contentWidth) }
        renderer.dateMarquee?.let { ScrollingCardLine(it, renderer.contentWidth) }
    }
}

@Composable
private fun ScrollingCardLine(line: CardMarquee, viewport: Float) {
    val frame = with(LocalDensity.current) {
        // Expand the marquee clip without moving the text baseline.
        Modifier.offset(y = (line.top - line.paddingTop).toDp())
            .width(viewport.toDp())
            .basicMarquee(iterations = Int.MAX_VALUE)
            .width(line.text.width.toDp())
            .padding(top = line.paddingTop.toDp(), bottom = line.paddingBottom.toDp())
            .height(line.text.height.toDp())
    }
    Spacer(frame.drawBehind { drawIntoCanvas { line.text.draw(it.nativeCanvas) } })
}
