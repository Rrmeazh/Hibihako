package io.hibihako.app.rendering.font

import android.graphics.Typeface
import android.os.Build
import androidx.compose.ui.text.font.FontWeight
import java.text.BreakIterator
import java.util.BitSet
import java.util.Locale

internal class AppTypeface(val primary: Typeface, val fallback: FallbackFont? = null) {
    fun bold() = AppTypeface(
        primary.boldFace(),
        fallback?.let { FallbackFont(it.face.boldFace(), it.primaryGlyphs) },
    )
}

internal class FallbackFont(val face: Typeface, val primaryGlyphs: BitSet)

private fun Typeface.boldFace() = Typeface.create(this, if (isItalic) Typeface.BOLD_ITALIC else Typeface.BOLD)

// Apply each UI role relative to the face that will actually draw the text.
internal fun appFontWeight(base: Int, requested: FontWeight): Int {
    if (requested == FontWeight.Normal) return base
    val extra = (base - FontWeight.Normal.weight).coerceAtLeast(0)
    return (requested.weight + extra).coerceAtMost(1000)
}

internal fun Typeface.forWeight(requested: FontWeight): Typeface = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> {
        val target = appFontWeight(weight, requested)
        if (target == weight) this else Typeface.create(this, target, isItalic)
    }
    requested >= FontWeight.SemiBold -> boldFace()
    else -> this
}

// Keep combining marks and emoji sequences with their base character. Both Compose
// and StaticLayout expect UTF-16 offsets, even for supplementary characters.
internal inline fun BitSet.forEachFallbackRange(text: String, apply: (Int, Int) -> Unit) {
    if (text.isEmpty()) return
    val breaks = BreakIterator.getCharacterInstance(Locale.ROOT)
    breaks.setText(text)
    var start = -1
    var index = breaks.first()
    while (index != BreakIterator.DONE && index < text.length) {
        if (!get(text.codePointAt(index))) {
            if (start == -1) start = index
        } else if (start != -1) {
            apply(start, index)
            start = -1
        }
        index = breaks.next()
    }
    if (start != -1) apply(start, text.length)
}
