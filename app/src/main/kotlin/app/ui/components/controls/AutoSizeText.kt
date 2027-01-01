package io.hibihako.app.ui.components.controls

import androidx.annotation.StringRes
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import io.hibihako.app.ui.layout.optionMinFontSize

@Composable
internal fun OptionLabel(@StringRes label: Int) {
    AutoSizeText(stringResource(label))
}

@Composable
internal fun AutoSizeText(
    text: String,
    style: TextStyle = MaterialTheme.typography.labelLarge,
    color: Color = LocalContentColor.current,
) {
    BasicText(
        text = fontText(text),
        style = style.copy(color = color, textAlign = TextAlign.Center),
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = optionMinFontSize, maxFontSize = style.fontSize),
    )
}
