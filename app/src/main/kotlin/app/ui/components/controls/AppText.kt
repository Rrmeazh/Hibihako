package io.hibihako.app.ui.components.controls

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import io.hibihako.app.rendering.font.forEachFallbackRange
import io.hibihako.app.ui.theme.LocalAppTypeface
import io.hibihako.app.ui.theme.LocalFallbackFamily
import java.util.BitSet

@Composable
internal fun AppText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    style: TextStyle = LocalTextStyle.current,
) {
    Text(
        fontText(text), modifier, color = color, fontWeight = fontWeight, textAlign = textAlign,
        lineHeight = lineHeight, overflow = overflow, softWrap = softWrap, maxLines = maxLines, style = style,
    )
}

@Composable
internal fun fontText(text: String): AnnotatedString {
    val glyphs = LocalAppTypeface.current?.fallback?.primaryGlyphs
    val family = LocalFallbackFamily.current
    return remember(text, glyphs, family) {
        val original = AnnotatedString(text)
        if (glyphs == null || family == null) original else original.withFallback(glyphs, family)
    }
}

@Composable
internal fun fontTransformation(original: VisualTransformation = VisualTransformation.None): VisualTransformation {
    val glyphs = LocalAppTypeface.current?.fallback?.primaryGlyphs ?: return original
    val family = LocalFallbackFamily.current ?: return original
    return remember(original, glyphs, family) {
        VisualTransformation { value ->
            val transformed = original.filter(value)
            TransformedText(transformed.text.withFallback(glyphs, family), transformed.offsetMapping)
        }
    }
}

private fun AnnotatedString.withFallback(glyphs: BitSet, family: FontFamily): AnnotatedString {
    val result = AnnotatedString.Builder(this)
    val style = SpanStyle(fontFamily = family)
    glyphs.forEachFallbackRange(text) { start, end -> result.addStyle(style, start, end) }
    return result.toAnnotatedString()
}
