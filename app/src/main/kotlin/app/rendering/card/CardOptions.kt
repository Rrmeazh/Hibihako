package io.hibihako.app.rendering.card

import android.graphics.Bitmap
import android.graphics.Typeface
import androidx.compose.ui.graphics.Color
import io.hibihako.app.ui.CardFontSizes
import io.hibihako.app.ui.CardMode
import io.hibihako.app.ui.HighlightedText
import io.hibihako.app.ui.state.AnniversaryBackground

internal data class TagColors(val fill: Color, val text: Color)

internal data class CardOptions(
    val mode: CardMode,
    val fonts: CardFontSizes,
    val typeface: Typeface?,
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
) {
    val description get() = listOfNotNull(title.text, countdown.text, date, tag, brandName).joinToString(" ")
}
