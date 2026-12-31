package io.hibihako.app.rendering

import android.graphics.Typeface
import android.os.Build
import androidx.compose.ui.text.font.FontWeight

// Preserve a heavier base face, including the user's global bold setting.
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
    requested >= FontWeight.SemiBold -> Typeface.create(this, style or Typeface.BOLD)
    else -> this
}
