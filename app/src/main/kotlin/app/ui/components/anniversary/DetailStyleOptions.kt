package io.hibihako.app.ui.components.anniversary

import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.hibihako.app.R
import io.hibihako.app.data.database.AnniversaryStyle
import io.hibihako.app.ui.components.controls.SegmentedSetting
import io.hibihako.app.ui.components.controls.SettingsToggle

@Composable
internal fun DetailStyleOptions(
    style: AnniversaryStyle,
    enabled: Boolean = true,
    dividers: Boolean = false,
    onChange: (AnniversaryStyle) -> Unit,
) {
    SegmentedSetting(
        title = R.string.countdown_shape,
        labels = listOf(R.string.countdown_strip, R.string.countdown_rounded),
        selected = if (style.roundedCountdown) 1 else 0,
        enabled = enabled,
    ) { index ->
        val rounded = index == 1
        if (rounded != style.roundedCountdown) onChange(style.copy(roundedCountdown = rounded))
    }
    if (dividers) HorizontalDivider()
    SettingsToggle(stringResource(R.string.show_tag), style.showTag, enabled) { onChange(style.copy(showTag = it)) }
    if (dividers) HorizontalDivider()
    SettingsToggle(stringResource(R.string.show_app_brand), style.showBrand, enabled) { onChange(style.copy(showBrand = it)) }
}
