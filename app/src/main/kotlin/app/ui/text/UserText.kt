package io.hibihako.app.ui.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

internal class UserText(
    val convert: (String) -> String,
    tagNames: List<String>,
) {
    val tags = tagNames.associateWith(convert)
    private val duplicates = tags.values.groupingBy { it }.eachCount().filterValues { it > 1 }.keys

    fun needsOriginal(name: String, label: String) = name != label && label in duplicates

    companion object {
        val original = UserText({ it }, emptyList())
    }
}

internal val LocalUserText = compositionLocalOf { UserText.original }

@Composable
internal fun userText(original: String): String {
    val display = LocalUserText.current
    return remember(original, display) { display.convert(original) }
}

internal fun UserText.noteTransformation(focused: Boolean): VisualTransformation {
    if (focused || this === UserText.original) return VisualTransformation.None
    return VisualTransformation { text ->
        val converted = convert(text.text)
        if (converted == text.text) {
            TransformedText(text, OffsetMapping.Identity)
        } else {
            TransformedText(AnnotatedString(converted), noteOffsets(text.text, converted))
        }
    }
}

// A single Han character can occupy one UTF-16 unit in one script and two in the other.
private fun noteOffsets(original: String, converted: String): OffsetMapping {
    if (original.none { it.isSurrogate() } && converted.none { it.isSurrogate() }) return OffsetMapping.Identity
    val forward = IntArray(original.length + 1)
    val backward = IntArray(converted.length + 1)
    var from = 0
    var to = 0
    while (from < original.length) {
        val fromSize = Character.charCount(original.codePointAt(from))
        val toSize = Character.charCount(converted.codePointAt(to))
        forward[from] = to
        backward[to] = from
        if (fromSize == 2) forward[from + 1] = to + toSize - 1
        if (toSize == 2) backward[to + 1] = from + fromSize - 1
        from += fromSize
        to += toSize
    }
    forward[from] = to
    backward[to] = from
    return object : OffsetMapping {
        override fun originalToTransformed(offset: Int) = forward[offset]
        override fun transformedToOriginal(offset: Int) = backward[offset]
    }
}
