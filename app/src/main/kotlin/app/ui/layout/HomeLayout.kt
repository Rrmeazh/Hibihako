package io.hibihako.app.ui.layout

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp

// 首页列数及内容区宽度
internal class HomeLayout(width: Dp, val squares: Boolean) {
    val columns: Int
    val sidePadding: Dp

    init {
        // Two squares and their gap occupy the width of one list card.
        val minWidth = if (squares) (listCardMinWidth - cardGap) / 2 else listCardMinWidth
        val maxWidth = if (squares) (contentMaxWidth - cardGap) / 2 else contentMaxWidth
        val available = width - contentHorizontalPadding * 2
        val capacity = ((available + cardGap) / (minWidth + cardGap)).toInt()
        columns = if (squares) capacity.coerceIn(2, 4) else capacity.coerceIn(1, 2)
        val maxContent = maxWidth * columns + cardGap * (columns - 1)
        sidePadding = maxOf(contentHorizontalPadding, (width - maxContent) / 2)
    }
}

private val homeBarMaxWidth = contentMaxWidth * 2 + cardGap

internal fun Modifier.homeBarWidth() = fillMaxWidth().wrapContentWidth().contentWidth(homeBarMaxWidth)
