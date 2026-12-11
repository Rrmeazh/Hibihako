package io.hibihako.app.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.ColorUtils
import io.hibihako.app.data.Appearance
import io.hibihako.app.data.ThemeColorSource
import io.hibihako.app.data.ThemeMode
import io.hibihako.app.data.defaultThemeColor

private val LightColors = lightColorScheme(
    primary = Color(0xFF3F654E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDFECDC),
    onPrimaryContainer = Color(0xFF203C2B),
    secondaryContainer = Color(0xFFECEBE0),
    onSecondaryContainer = Color(0xFF454638),
    background = Color(0xFFF7F6F0),
    onBackground = Color(0xFF252923),
    surface = Color(0xFFFFFEF9),
    onSurface = Color(0xFF252923),
    onSurfaceVariant = Color(0xFF575E53),
    outlineVariant = Color(0xFFE3E5DA),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA8CDB0),
    onPrimary = Color(0xFF163724),
    primaryContainer = Color(0xFF2D4F38),
    onPrimaryContainer = Color(0xFFD8F1DB),
    secondaryContainer = Color(0xFF383D33),
    onSecondaryContainer = Color(0xFFE2E6D8),
    background = Color(0xFF171B17),
    onBackground = Color(0xFFE5EAE1),
    surface = Color(0xFF212721),
    onSurface = Color(0xFFE5EAE1),
    onSurfaceVariant = Color(0xFFC0C8BB),
    outlineVariant = Color(0xFF384237),
)

@Composable
internal fun useDarkTheme(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.System -> isSystemInDarkTheme()
    ThemeMode.Light -> false
    ThemeMode.Dark -> true
}

@Composable
internal fun HibihakoTheme(appearance: Appearance, dark: Boolean, content: @Composable () -> Unit) {
    val colors = if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && appearance.colorSource == ThemeColorSource.Wallpaper
    ) {
        val context = LocalContext.current
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        remember(appearance.customColor, dark) {
            val base = if (dark) DarkColors else LightColors
            if (appearance.customColor == defaultThemeColor) base
            else base.tinted(appearance.customColor, dark)
        }
    }
    MaterialTheme(colorScheme = colors, content = content)
}

private fun ColorScheme.tinted(seed: Int, dark: Boolean): ColorScheme {
    // Neutral surfaces carry a light tint while text colors maintain contrast with them.
    fun tint(neutral: Long, amount: Float) = Color(ColorUtils.blendARGB(neutral.toInt(), seed, amount))
    val foreground = if (dark) Color.White else Color.Black
    val neutralEdge = if (dark) 0xFF474747 else 0xFFD2D2D2
    val accent = contrastingColor(seed, neutralEdge.toInt(), foreground.toArgb())
    val accentContent = if (dark) Color.Black else Color.White
    val container = if (dark) tint(0xFF242424, 0.30f) else tint(0xFFFFFFFF, 0.22f)
    val containerContent = contrastingColor(seed, container.toArgb(), foreground.toArgb())
    val secondaryTone = if (dark) tint(0xFF292929, 0.18f) else tint(0xFFF6F6F6, 0.13f)
    val secondaryText = contrastingColor(seed, secondaryTone.toArgb(), foreground.toArgb())
    val background = if (dark) tint(0xFF161616, 0.05f) else tint(0xFFFAFAFA, 0.05f)
    val surface = if (dark) tint(0xFF1D1D1D, 0.07f) else tint(0xFFFFFFFF, 0.03f)
    val surfaceText = if (dark) tint(0xFFF2F2F2, 0.08f) else tint(0xFF242424, 0.07f)
    return copy(
        primary = accent,
        onPrimary = accentContent,
        primaryContainer = container,
        onPrimaryContainer = containerContent,
        secondary = accent,
        onSecondary = accentContent,
        secondaryContainer = secondaryTone,
        onSecondaryContainer = secondaryText,
        background = background,
        onBackground = surfaceText,
        surface = surface,
        onSurface = surfaceText,
        onSurfaceVariant = if (dark) tint(0xFFD2D2D2, 0.12f) else tint(0xFF4F4F4F, 0.12f),
        surfaceTint = accent,
        surfaceVariant = secondaryTone,
        surfaceContainerLowest = background,
        surfaceContainerLow = surface,
        surfaceContainer = if (dark) tint(0xFF232323, 0.08f) else tint(0xFFF7F7F7, 0.08f),
        surfaceContainerHigh = if (dark) tint(0xFF2B2B2B, 0.10f) else tint(0xFFF0F0F0, 0.08f),
        surfaceContainerHighest = if (dark) tint(0xFF333333, 0.10f) else tint(0xFFEAEAEA, 0.10f),
        outline = if (dark) tint(0xFF9B9B9B, 0.20f) else tint(0xFF737373, 0.20f),
        outlineVariant = if (dark) tint(0xFF474747, 0.20f) else tint(0xFFDBDBDB, 0.18f),
    )
}

private fun contrastingColor(seed: Int, background: Int, target: Int): Color {
    if (ColorUtils.calculateContrast(seed, background) >= 4.5) return Color(seed)
    var low = 0f
    var high = 1f
    repeat(8) {
        val fraction = (low + high) / 2f
        val candidate = ColorUtils.blendARGB(seed, target, fraction)
        if (ColorUtils.calculateContrast(candidate, background) >= 4.5) high = fraction
        else low = fraction
    }
    return Color(ColorUtils.blendARGB(seed, target, high))
}
