package io.hibihako.app.ui.components.anniversary

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.hibihako.app.R
import io.hibihako.app.data.database.AnniversaryStyle
import io.hibihako.app.ui.components.controls.SettingControlRow
import io.hibihako.app.ui.components.controls.SettingSegments
import io.hibihako.app.ui.components.controls.SettingsToggle
import io.hibihako.app.ui.layout.appearanceOptionsFraction

@Composable
internal fun DetailStyleOptions(
    style: AnniversaryStyle,
    enabled: Boolean = true,
    dividers: Boolean = false,
    onChange: (AnniversaryStyle) -> Unit,
) {
    SettingControlRow(stringResource(R.string.countdown_shape), enabled) {
        SettingSegments(
            labels = listOf(R.string.countdown_strip, R.string.countdown_rounded),
            selected = if (style.roundedCountdown) 1 else 0,
            modifier = Modifier.fillMaxWidth(appearanceOptionsFraction),
            enabled = enabled,
        ) { index ->
            val rounded = index == 1
            if (rounded != style.roundedCountdown) onChange(style.copy(roundedCountdown = rounded))
        }
    }
    if (dividers) HorizontalDivider()
    SettingsToggle(stringResource(R.string.show_tag), style.showTag, enabled) { onChange(style.copy(showTag = it)) }
    if (dividers) HorizontalDivider()
    SettingsToggle(stringResource(R.string.show_app_brand), style.showBrand, enabled) { onChange(style.copy(showBrand = it)) }
}
