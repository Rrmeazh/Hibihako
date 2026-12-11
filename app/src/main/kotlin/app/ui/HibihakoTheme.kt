package io.hibihako.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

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
fun HibihakoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}
