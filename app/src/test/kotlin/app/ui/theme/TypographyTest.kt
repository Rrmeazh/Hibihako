package io.hibihako.app.ui.theme

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import io.hibihako.app.rendering.card.CardMode
import io.hibihako.app.ui.layout.cardFontSizes
import io.hibihako.app.ui.layout.eventDateStyle
import io.hibihako.app.ui.layout.eventNameStyle
import org.junit.Assert.assertEquals
import org.junit.Test

class TypographyTest {
    @Test
    fun squareUsesListTextSizes() {
        val name = baseTypography.eventNameStyle
        val date = baseTypography.eventDateStyle
        assertEquals(24.sp, name.lineHeight)
        assertEquals(18.sp, date.lineHeight)
        val sizes = Density(1f).cardFontSizes(CardMode.Compact)
        assertEquals(name.fontSize.value, sizes.title, 0f)
        assertEquals(date.fontSize.value, sizes.date, 0f)
        assertEquals(11f, sizes.tag, 0f)
    }
}
