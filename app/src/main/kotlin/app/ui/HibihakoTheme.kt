package io.hibihako.app.ui

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Typeface
import android.os.Build
import android.os.Handler
import androidx.annotation.RequiresApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.AndroidFont
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontLoadingStrategy
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.materialkolor.PaletteStyle
import com.materialkolor.rememberDynamicColorScheme
import io.hibihako.app.data.Appearance
import io.hibihako.app.data.ArrowDirection
import io.hibihako.app.data.ThemeColorSource
import io.hibihako.app.data.ThemeMode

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
        wallpaperColorScheme(dark)
    } else {
        rememberDynamicColorScheme(
            seedColor = Color(appearance.customColor),
            isDark = dark,
            isAmoled = false,
            style = PaletteStyle.Content,
        )
    }
    val neutral = rememberDynamicColorScheme(
        seedColor = Color.Black,
        isDark = dark,
        isAmoled = false,
        style = PaletteStyle.Monochrome,
    )
    val scheme = remember(colors, neutral, dark) {
        val card = if (dark) Color(0xFF171717) else neutral.surfaceContainerLowest
        colors.copy(
            background = neutral.background,
            onBackground = neutral.onBackground,
            surface = card,
            onSurface = neutral.onSurface,
            surfaceVariant = neutral.surfaceVariant,
            onSurfaceVariant = neutral.onSurfaceVariant,
            surfaceContainerLowest = neutral.surfaceContainerLowest,
            surfaceContainerLow = neutral.surfaceContainerLow,
            surfaceContainer = neutral.surfaceContainer,
            surfaceContainerHigh = neutral.surfaceContainerHigh,
            surfaceContainerHighest = neutral.surfaceContainerHighest,
            outlineVariant = colors.primary.copy(alpha = 0.65f).compositeOver(card),
        )
    }
    CompositionLocalProvider(LocalFutureArrow provides appearance.futureArrow) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

internal val LocalFutureArrow = staticCompositionLocalOf { ArrowDirection.Right }

private val ColorScheme.disabledButtonColor get() = onSurface.copy(alpha = 0.12f)
internal val ColorScheme.disabledContentColor get() = onSurface.copy(alpha = 0.38f)

@Composable
internal fun cardBorder() = BorderStroke(outlineWidth, MaterialTheme.colorScheme.outlineVariant)

@Composable
internal fun primaryButtonBorder(enabled: Boolean = true): BorderStroke {
    val colors = MaterialTheme.colorScheme
    return BorderStroke(outlineWidth, if (enabled) colors.primary else colors.disabledButtonColor)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun selectionSegmentColors() = with(MaterialTheme.colorScheme) {
    SegmentedButtonDefaults.colors(
        activeContainerColor = primary,
        activeContentColor = onPrimary,
        activeBorderColor = primary,
        inactiveContainerColor = Color.Transparent,
        inactiveContentColor = primary,
        inactiveBorderColor = primary,
        disabledActiveContainerColor = disabledButtonColor,
        disabledActiveContentColor = disabledContentColor,
        disabledActiveBorderColor = disabledButtonColor,
        disabledInactiveContainerColor = Color.Transparent,
        disabledInactiveContentColor = disabledContentColor,
        disabledInactiveBorderColor = disabledButtonColor,
    )
}

@RequiresApi(Build.VERSION_CODES.S)
@Composable
private fun wallpaperColorScheme(dark: Boolean): ColorScheme {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    fun readPalette() = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

    var colors by remember(context, dark, configuration) { mutableStateOf(readPalette()) }
    LifecycleResumeEffect(context, dark, configuration) {
        val manager = WallpaperManager.getInstance(context)
        val listener = WallpaperManager.OnColorsChangedListener { _, which ->
            if (which and WallpaperManager.FLAG_SYSTEM != 0) colors = readPalette()
        }
        manager.addOnColorsChangedListener(listener, Handler(context.mainLooper))
        // The wallpaper may have changed while the app was in the background.
        colors = readPalette()
        onPauseOrDispose { manager.removeOnColorsChangedListener(listener) }
    }
    return colors
}

internal val LocalAppTypeface = staticCompositionLocalOf<Typeface?> { null }
internal val baseTypography = Typography()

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

// FontFamily(typeface) always returns the same face, even for an explicit fontWeight.
private class AppFont(val face: Typeface, override val weight: FontWeight) :
    AndroidFont(FontLoadingStrategy.Blocking, Loader, FontVariation.Settings()) {
    override val style = FontStyle.Normal

    private object Loader : TypefaceLoader {
        override fun loadBlocking(context: Context, font: AndroidFont) = (font as AppFont).face
        override suspend fun awaitLoad(context: Context, font: AndroidFont) = loadBlocking(context, font)
    }
}

@Composable
internal fun AppFontTheme(typeface: Typeface?, content: @Composable () -> Unit) {
    val typography = remember(typeface) {
        val base = baseTypography
        if (typeface == null) return@remember base
        val weights = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)
        val family = FontFamily(weights.map { AppFont(typeface.forWeight(it), it) })
        base.copy(
            displayLarge = base.displayLarge.copy(fontFamily = family),
            displayMedium = base.displayMedium.copy(fontFamily = family),
            displaySmall = base.displaySmall.copy(fontFamily = family),
            headlineLarge = base.headlineLarge.copy(fontFamily = family),
            headlineMedium = base.headlineMedium.copy(fontFamily = family),
            headlineSmall = base.headlineSmall.copy(fontFamily = family),
            titleLarge = base.titleLarge.copy(fontFamily = family),
            titleMedium = base.titleMedium.copy(fontFamily = family),
            titleSmall = base.titleSmall.copy(fontFamily = family),
            bodyLarge = base.bodyLarge.copy(fontFamily = family),
            bodyMedium = base.bodyMedium.copy(fontFamily = family),
            bodySmall = base.bodySmall.copy(fontFamily = family),
            labelLarge = base.labelLarge.copy(fontFamily = family),
            labelMedium = base.labelMedium.copy(fontFamily = family),
            labelSmall = base.labelSmall.copy(fontFamily = family),
        )
    }
    CompositionLocalProvider(LocalAppTypeface provides typeface) {
        MaterialTheme(typography = typography, content = content)
    }
}
