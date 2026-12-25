package io.hibihako.app.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.Modifier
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
internal val barHeight = 48.dp ////
internal const val searchIconScale = 1.32f
internal val searchIconOffset = 1.dp ////

internal fun Modifier.homeBarWidth() = fillMaxWidth().wrapContentWidth().contentWidth(homeBarMaxWidth)

// 条状纪念日与标签
internal val homeEventNameSize = 16.sp ////
internal val homeEventDateSize = 12.sp ////
internal val eventLineHeight = 20.sp ////
internal val eventRowGap = 6.dp ////
internal val eventTagRadius = 12.dp ////
internal val eventTagPadding = 9.dp ////
internal val badgeVerticalPadding = 2.dp ////
internal val arrowMaxDepth = 10.dp
internal const val arrowHeightFraction = 0.36f ////
internal const val arrowWidthFraction = 0.10f

// 详情与备注
internal val detailCornerRadius = 28.dp ////
internal val notePadding = 20.dp ////
internal val noteTitleSize = 16.sp ////

// 日历
internal val calendarEventSpace = 104.dp ////
internal const val calendarEventFraction = 0.4f ////
internal const val calendarRowDivisor = 9 ////
internal val calendarHorizontalPadding = 10.dp ////
internal val calendarDayRadius = 12.dp ////
internal val todayDiameter = 26.dp
internal val yearDotSize = 7.dp
internal val yearDotMinHeight = 8.dp ////
internal val yearDotGap = 3.dp ////
internal val yearDotVerticalGap = 2.dp ////
internal val yearLegendTopPadding = 6.dp ////
internal val yearLegendGap = 14.dp ////
internal val yearLabelGap = 5.dp ////

// 设置项
internal val settingsChildBottomPadding = 6.dp ////
internal val settingsControlHeight = 64.dp ////
internal const val settingsLabelWidthFraction = 0.7f
internal const val shortcutNameWidthFraction = 0.54f
internal val tagManagementGap = 10.dp ////
internal val tagActionEndPadding = 6.dp ////

// 弹窗与抽屉
internal val updateDialogRadius = 24.dp ////
internal val updateButtonPadding = 6.dp ////
internal val updateButtonHeight = 48.dp ////
internal val fieldMinHeight = 56.dp ////
internal val dateWheelMinRowHeight = 48.dp ////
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
internal val cropPreviewMaxSize = 360.dp
internal const val cropPreviewHeightFraction = 0.52f ////

// 方块、详情及导出图片。以下比例均相对于卡片边长。
internal const val compactMarginFraction = 1.0 / 15 ////
internal const val standardMarginFraction = 0.09 ////
// 标题和日期沿用首页字号的数值，按边长换算，不受系统字体缩放影响。
internal val compactTitleFraction = homeEventNameSize.value / 180.0 ////
internal const val standardTitleFraction = 1.0 / 15 ////
internal val compactDateFraction = homeEventDateSize.value / 180.0 ////
internal const val standardDateFraction = 0.05 ////
internal const val compactTagFraction = 11.0 / 180 ////
internal const val standardTagFraction = 0.04 ////
internal const val compactTagPaddingFraction = 0.05 ////
internal const val standardTagPaddingFraction = 0.032 ////
internal const val brandTextFraction = 0.0384f ////
internal const val squareTagWidthFraction = 0.7f
internal const val countdownInsetFraction = 0.03f
internal const val compactCountdownSideFraction = 0.2 ////
internal const val standardCountdownSideFraction = 0.24 ////
// 数字字号同时受数字区域高度限制。
internal const val compactCountdownHeightFraction = 0.56 ////
internal const val standardCountdownHeightFraction = 0.672 ////
// 相对于对应文字字号的比例。
internal const val compactTitleHeightScale = 1.5f ////
internal const val standardDirectionScale = 2f / 3f ////
internal const val brandIconGapScale = 0.5f ////
internal const val squareTagHeightScale = 2f ////
internal const val countdownLabelScale = 0.5f ////
// 数字区域及其周围留白，以一份行距为单位。
internal const val squareEdgeGaps = 2f ////
internal const val compactPanelGap = 2f ////
internal const val standardPanelGap = 1f ////
internal const val panelHeightWeight = 8f ////
internal const val panelMaxHeightFraction = 0.4f ////
internal const val brandBottomGaps = 1.5f ////
internal const val brandBottomGapsWithoutTag = 1.25f ////
// 箭头条带与圆角矩形
internal const val stripInsetHeightFraction = 0.52f ////
internal const val stripInsetWidthFraction = 0.14f
internal const val stripStrokeFraction = 0.24f
internal const val stripDepthFraction = 0.56f
internal const val panelCornerFraction = 0.14f ////
