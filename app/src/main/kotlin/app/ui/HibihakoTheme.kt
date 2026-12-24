package io.hibihako.app.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import com.materialkolor.PaletteStyle
import com.materialkolor.rememberDynamicColorScheme
import io.hibihako.app.data.Appearance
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
        val context = LocalContext.current
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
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
    MaterialTheme(colorScheme = scheme, content = content)
}
