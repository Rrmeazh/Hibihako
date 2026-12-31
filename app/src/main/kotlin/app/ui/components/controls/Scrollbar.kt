package io.hibihako.app.ui.components.controls

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import io.hibihako.app.ui.layout.scrollbarAlpha
import io.hibihako.app.ui.layout.scrollbarWidth
import io.hibihako.app.ui.layout.spacingExtraSmall

@Composable
internal fun Modifier.verticalScrollWithScrollbar(inOuterPadding: Boolean = false): Modifier {
    val state = rememberScrollState()
    return scrollbar(state, inOuterPadding) {
        val total = state.viewportSize.toFloat() + state.maxValue
        if (state.viewportSize == 0) null
        else ScrollbarRange(state.value / total, (state.value + state.viewportSize) / total)
    }.verticalScroll(state)
}

@Composable
internal fun Modifier.verticalScrollbar(state: LazyListState) = scrollbar(state) {
    with(state.layoutInfo) {
        lazyScrollbarRange(
            visibleItemsInfo, totalItemsCount, viewportStartOffset, viewportEndOffset,
            mainAxisItemSpacing, afterContentPadding,
            index = { it.index }, offset = { it.offset }, height = { it.size },
        )
    }
}

@Composable
internal fun Modifier.verticalScrollbar(state: LazyGridState, columns: Int = 1, pinnedHeight: Int = 0) =
    scrollbar(state) {
        with(state.layoutInfo) {
            lazyScrollbarRange(
                visibleItemsInfo, totalItemsCount, viewportStartOffset, viewportEndOffset,
                mainAxisItemSpacing, afterContentPadding, columns, pinnedHeight,
                index = { it.index }, offset = { it.offset.y }, height = { it.size.height },
            )
        }
    }

@Composable
private fun Modifier.scrollbar(
    state: ScrollableState,
    inOuterPadding: Boolean = false,
    range: () -> ScrollbarRange?,
): Modifier {
    val color = MaterialTheme.colorScheme.primary.copy(alpha = scrollbarAlpha)
    return drawWithContent {
        drawContent()
        if (!state.canScrollBackward && !state.canScrollForward) return@drawWithContent
        val visible = range() ?: return@drawWithContent
        val width = scrollbarWidth.toPx()
        val inset = spacingExtraSmall.toPx()
        val track = size.height - 2 * inset
        if (track <= 0f) return@drawWithContent
        val length = (track * (visible.end - visible.start)).coerceIn(minOf(width, track), track)
        val x = if (inOuterPadding) size.width + inset else size.width - inset - width
        val y = inset + minOf(track * visible.start, track - length)
        drawRoundRect(color, Offset(x, y), Size(width, length), CornerRadius(width / 2))
    }
}

internal data class ScrollbarRange(val start: Float, val end: Float)

// Lazy layouts only measure nearby items. Count rows, including the fraction visible at each edge.
internal inline fun <T> lazyScrollbarRange(
    items: List<T>,
    itemCount: Int,
    viewportStart: Int,
    viewportEnd: Int,
    spacing: Int,
    bottomPadding: Int,
    columns: Int = 1,
    pinnedHeight: Int = 0,
    index: (T) -> Int,
    offset: (T) -> Int,
    height: (T) -> Int,
): ScrollbarRange? {
    // A pinned month reduces the visible list area, but the scrollbar spans the whole page.
    val headerCount = if (pinnedHeight > 0) 1 else 0
    val rows = (itemCount - headerCount + columns - 1) / columns
    val start = viewportStart + pinnedHeight
    if (rows <= 0 || start >= viewportEnd) return null

    var first = -1f
    var last = 0f
    var i = 0
    while (i < items.size) {
        val item = items[i++]
        if (index(item) < headerCount) continue
        val row = (index(item) - headerCount) / columns
        var rowHeight = height(item)
        while (i < items.size && (index(items[i]) - headerCount) / columns == row) {
            rowHeight = maxOf(rowHeight, height(items[i++]))
        }
        // Include the leading padding in the first row and the gap after each subsequent card.
        val top = offset(item) + if (row == 0) viewportStart else 0
        val bottom = offset(item) + rowHeight + if (row == rows - 1) bottomPadding else spacing
        if (bottom <= start || top >= viewportEnd || bottom <= top) continue
        val span = (bottom - top).toFloat()
        if (first < 0f) first = row + (start - top).coerceAtLeast(0) / span
        last = row + 1 - (bottom - viewportEnd).coerceAtLeast(0) / span
    }
    return if (first < 0f) null else ScrollbarRange(first / rows, last / rows)
}
