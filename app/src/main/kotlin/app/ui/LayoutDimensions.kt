package io.hibihako.app.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// 仅集中自定义尺寸。dp 为界面尺寸，sp 为字号和行高，Fraction 为占比。

// 通用间距
internal val spacingExtraSmall = 4.dp ////
internal val spacingSmall = 8.dp ////
internal val spacingMedium = 12.dp ////
internal val spacingLarge = 16.dp ////
internal val spacingExtraLarge = 24.dp ////

// 通用布局
internal val contentMaxWidth = 440.dp
internal val controlHeight = 48.dp //
internal val rowVerticalPadding = 10.dp ////
internal val cardCornerRadius = 22.dp ////
internal val smallCardCornerRadius = 16.dp ////
internal val outlineWidth = 1.dp
internal val actionIconSize = 24.dp
internal val appIconSize = 32.dp
internal const val appIconCornerPercent = 25 ////
internal val contentHorizontalPadding = 24.dp ////
internal val cardGap = 12.dp ////

internal fun Modifier.contentWidth(maxWidth: Dp = contentMaxWidth) = widthIn(max = maxWidth).fillMaxWidth()

@Composable
internal fun titleControlHeight(): Dp {
    val style = MaterialTheme.typography.titleLarge
    // Include fallback font metrics without changing bar height when switching tags.
    val measured = rememberTextMeasurer().measure("日0", style).size.height
    return with(LocalDensity.current) {
        val lineHeight = maxOf(style.lineHeight.roundToPx(), measured)
        maxOf(controlHeight.roundToPx(), lineHeight + 2 * spacingExtraSmall.roundToPx()).toDp()
    }
}

// 首页布局
internal val listCardMinWidth = 340.dp
internal const val tagWidthFraction = 0.38f
internal val tagCountMinWidth = 24.dp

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

// 顶栏与底栏
private val homeBarMaxWidth = contentMaxWidth * 2 + cardGap
internal const val searchIconScale = 1.32f
internal val searchIconOffset = 1.dp ////

internal fun Modifier.homeBarWidth() = fillMaxWidth().wrapContentWidth().contentWidth(homeBarMaxWidth)

// 纪念日条状视图、标签
internal val homeEventNameSize = 16.sp ////
internal val homeEventDateSize = 12.sp ////
internal val eventLineHeight = homeEventNameSize * 1.25f
internal val eventRowGap = 6.dp ////
internal val eventTagRadius = 12.dp ////
internal val eventTagPadding = 9.dp ////
internal val badgeVerticalPadding = 2.dp ////
internal val arrowMaxDepth = 10.dp
internal const val arrowHeightFraction = 0.36f
internal const val arrowWidthFraction = 0.10f

// 详情与备注
internal val detailCornerRadius = 28.dp ////
internal val notePadding = 20.dp ////
internal val noteTitleSize = 16.sp ////

// 日历
internal val calendarHorizontalPadding = 10.dp ////
internal val calendarDayRadius = 12.dp ////
internal const val yearDotMaxRows = 2
internal val yearDotSize = 7.dp
internal val yearDotGap = 3.dp ////
internal val yearDotVerticalGap = 2.dp ////
internal val yearLegendGap = 14.dp ////
internal val yearLabelGap = 5.dp ////

// 设置项
internal val settingsChildBottomPadding = 6.dp ////
internal const val settingsLabelWidthFraction = 0.7f
internal const val shortcutNameWidthFraction = 0.54f
internal val tagManagementGap = 10.dp ////
internal val tagActionEndPadding = 6.dp ////

// 弹窗与抽屉
internal val updateDialogRadius = 24.dp ////
internal val updateButtonPadding = 6.dp ////
internal val dateWheelRadius = 12.dp ////
internal val dateResultPadding = 20.dp ////

// 纪念日外观与分享
internal val appearancePreviewGap = 14.dp ////
internal const val appearanceOptionsFraction = 0.66f
internal val optionMinFontSize = 9.sp ////
internal val optionMaxFontSize = 14.sp ////

// 取色盘与图片预览
internal val colorWheelSize = 240.dp
internal val colorSwatchSize = 20.dp
internal val wheelThumbRadius = colorSwatchSize / 2 ////
internal val wheelThumbInset = 1.dp ////
internal val wheelRingInset = 1.5.dp ////
internal val wheelRingWidth = 1.dp
internal const val appIconBitmapSizePx = 512

/* 以下是方块视图（Compact）、详情页及分享（Standard）。前五组的首项是 Standard 相对 Compact 的缩放系数。 */

// 水平边距
internal const val standardMarginScale = 1.35 ////
internal const val compactMarginFraction = 1.0 / 15 ////

// 标题和日期字号
internal const val standardTextScale = 0.75 ////
internal val compactTitleFraction = homeEventNameSize.value / 180.0 // 按边长180换算
internal val compactDateFraction = homeEventDateSize.value / 180.0 // 按边长180换算
internal const val compactTitleHeightScale = 1.5f
internal const val standardDirectionScale = 2f / 3f ////

// 标签。其中倒数后两项为共用系数，不缩放。
internal const val standardTagScale = 0.65 ////
internal const val compactTagFraction = 11.0 / 180 // 按边长180换算
internal const val compactTagPaddingFraction = 0.05 ////
internal const val squareTagWidthFraction = 0.7f
internal const val squareTagHeightScale = 2f

// 倒数数字。字号取卡片边长和数字区高度两项限制中的较小值，再按模式缩放。
internal const val standardCountdownScale = 1.2 ////
internal const val countdownSideFraction = 0.2 ////
internal const val countdownHeightFraction = 0.56
internal const val countdownLabelScale = 0.5f ////
internal const val countdownInsetFraction = 0.03f

// 数字区布局。其中倒数后三项为共用系数，不缩放。
internal const val standardPanelGapScale = 0.5f ////
internal const val compactPanelGap = 2f ////
internal const val squareEdgeGaps = 2f ////
internal const val panelHeightWeight = 8f
internal const val panelMaxHeightFraction = 0.4f

// 应用图标与名称（仅 Standard）
internal const val brandTextFraction = 0.0384f ////
internal const val brandIconGapScale = 0.5f ////
internal const val brandBottomGaps = 1.5f ////
internal const val brandBottomGapsWithoutTag = 1.25f ////

// 箭头条带与圆角矩形（两种模式共用）
internal const val stripInsetHeightFraction = 0.52f
internal const val stripInsetWidthFraction = 0.14f
internal const val stripStrokeFraction = 0.24f
internal const val stripDepthFraction = 0.56f
internal const val panelCornerFraction = 0.14f ////
