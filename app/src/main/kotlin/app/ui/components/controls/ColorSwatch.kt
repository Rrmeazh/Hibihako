package io.hibihako.app.ui.components.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import io.hibihako.app.ui.layout.colorSwatchSize
import io.hibihako.app.ui.layout.outlineWidth

@Composable
internal fun ColorSwatch(color: Color) {
    Spacer(
        Modifier.size(colorSwatchSize).background(color, CircleShape)
            .border(outlineWidth, MaterialTheme.colorScheme.outline, CircleShape),
    )
}
