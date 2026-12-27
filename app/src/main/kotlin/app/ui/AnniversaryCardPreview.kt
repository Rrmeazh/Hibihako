package io.hibihako.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.hibihako.app.R
import io.hibihako.app.data.AnniversaryStyle
import java.time.LocalDate

internal data class TagColors(val fill: Color, val text: Color)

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
internal fun anniversaryCardOptions(
    record: AnniversaryCardData,
    today: LocalDate,
    background: AnniversaryBackground = AnniversaryBackground(),
    style: AnniversaryStyle = record.style,
    mode: CardMode = CardMode.Standard,
): CardOptions {
    val compact = mode == CardMode.Compact
    val colors = MaterialTheme.colorScheme
    val distance = record.daysFrom(today)
    val datePattern = if (compact) R.string.date_pattern_square else R.string.date_pattern_detail
    return CardOptions(
        mode = mode,
        typeface = LocalAppTypeface.current,
        title = cardTitle(record.name, distance, compact),
        isToday = distance == 0L,
        countdownShape = CountdownShape(countdownArrow(distance, LocalFutureArrow.current), style.roundedCountdown),
        countdown = countdownText(distance, compact),
        date = record.date.format(dateFormatter(datePattern)),
        tag = if (compact || style.showTag) tagLabel(record.tag) else null,
        customIcon = LocalAppIcon.current,
        brandName = if (!compact && style.showBrand) {
            rememberShortcutState().name?.takeIf { it.isNotBlank() } ?: stringResource(R.string.app_name)
        } else null,
        background = if (compact) AnniversaryBackground() else background,
        surfaceColor = colors.surface.toArgb(),
        textColor = colors.onSurface.toArgb(),
        dateColor = colors.onSurfaceVariant.toArgb(),
        tagColors = anniversaryTagColors(record.tag),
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
    Spacer(
        modifier.semantics { contentDescription = description }.drawWithCache {
            val renderer = CardRenderer(context, options, size.minDimension)
            onDrawBehind { drawIntoCanvas { renderer.draw(it.nativeCanvas) } }
        },
    )
}
