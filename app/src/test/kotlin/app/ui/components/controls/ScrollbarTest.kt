package io.hibihako.app.ui.components.controls

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScrollbarTest {
    private data class Item(val index: Int, val offset: Int, val height: Int)

    private fun range(
        vararg items: Item,
        count: Int = items.size,
        start: Int = 0,
        end: Int = 100,
        spacing: Int = 0,
        padding: Int = 0,
        columns: Int = 1,
        pinned: Int = 0,
    ) = lazyScrollbarRange(
        items.toList(), count, start, end, spacing, padding, columns, pinned,
        Item::index, Item::offset, Item::height,
    )

    @Test
    fun emptyAndUnmeasuredListsHaveNoRange() {
        assertNull(range())
        assertNull(range(Item(0, 0, 0)))
        assertNull(range(Item(0, 0, 100), pinned = 100))
    }

    @Test
    fun includesPaddingAndRowSpacingAtBothEnds() {
        assertEquals(
            ScrollbarRange(0f, 0.5f),
            range(Item(0, 0, 80), count = 2, start = -10, end = 90, spacing = 10),
        )
        assertEquals(
            ScrollbarRange(0.5f, 1f),
            range(Item(1, 0, 80), count = 2, padding = 20),
        )
    }

    @Test
    fun partialRowsUseTheirOwnHeight() {
        assertEquals(
            ScrollbarRange(0.25f, 0.75f),
            range(Item(0, -30, 60), Item(1, 30, 140)),
        )
    }

    @Test
    fun gridCountsTallestCardPerRowAndIncompleteLastRow() {
        assertEquals(
            ScrollbarRange(0.25f, 1f),
            range(Item(0, -40, 20), Item(1, -40, 80), Item(2, 40, 60), columns = 2),
        )
    }

    @Test
    fun pinnedMonthAndCardsBehindItAreOutsideTheVisibleRange() {
        assertEquals(
            ScrollbarRange(0.5f, 1f),
            range(Item(0, 0, 60), Item(1, 20, 40), Item(2, 60, 40), pinned = 60),
        )
    }
}
