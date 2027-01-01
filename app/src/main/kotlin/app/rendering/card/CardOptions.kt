package io.hibihako.app.rendering.card

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import io.hibihako.app.data.storage.BackgroundImage
import io.hibihako.app.rendering.font.AppTypeface

internal data class AnniversaryBackground(val color: Int? = null, val photo: BackgroundImage? = null) {
    val isCustom: Boolean get() = color != null || photo != null
}

internal data class HighlightedText(val value: String, val prefix: String = "", val suffix: String = "") {
    val text get() = prefix + value + suffix
}

internal data class TagColors(val fill: Color, val text: Color)

internal data class ReminderDot(val color: Color, val description: String)

internal data class CardOptions(
    val dimensions: CardDimensions,
    val fonts: CardFontSizes,
    val typeface: AppTypeface?,
    val title: HighlightedText,
    val isToday: Boolean,
    val countdownShape: CountdownShape,
    val countdown: HighlightedText,
    val date: String,
    val tag: String?,
    val brandName: String?,
    val customIcon: Bitmap?,
    val background: AnniversaryBackground,
    val surfaceColor: Int,
    val textColor: Int,
    val dateColor: Int,
    val tagColors: TagColors,
    val panelColor: Int,
    val panelTextColor: Int,
    val reminderDot: ReminderDot? = null,
) {
    val description get() = listOfNotNull(title.text, countdown.text, date, tag, reminderDot?.description, brandName).joinToString(" ")
}
