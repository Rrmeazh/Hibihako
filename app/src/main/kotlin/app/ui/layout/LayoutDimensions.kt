package io.hibihako.app.ui.layout

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.hibihako.app.R
import io.hibihako.app.data.preferences.ArrowDirection
import io.hibihako.app.rendering.card.CardDimensions
import io.hibihako.app.rendering.card.CardFontSizes
import io.hibihako.app.rendering.card.CardMode
import io.hibihako.app.rendering.card.CardSpacing
import io.hibihako.app.rendering.card.CountdownStrip
import io.hibihako.app.rendering.card.ListCountdownShape
import io.hibihako.app.ui.components.controls.fontText

// 仅集中自定义尺寸。dp 为界面尺寸，sp 为字号和行高，Fraction 为占比。

// 通用间距
internal val spacingExtraSmall = 4.dp
internal val spacingSmall = 8.dp
internal val spacingMedium = 12.dp
internal val spacingLarge = 16.dp
internal val spacingExtraLarge = 24.dp

// 通用布局
internal val contentMaxWidth = 440.dp
internal val controlHeight = 48.dp
internal val rowVerticalPadding = 10.dp
internal val outlineWidth = 1.dp
internal val actionIconSize = 24.dp
internal val appIconSize = 32.dp
internal const val appIconCornerPercent = 25
internal val contentHorizontalPadding = 24.dp
internal val cardGap = 12.dp
internal val scrollbarWidth = 3.dp
internal const val scrollbarAlpha = 0.5f

internal fun Modifier.contentWidth(maxWidth: Dp = contentMaxWidth) = widthIn(max = maxWidth).fillMaxWidth()

@Composable
internal fun titleControlHeight(): Dp {
    val style = MaterialTheme.typography.titleLarge
    // Include fallback font metrics without changing bar height when switching tags.
    val sample = stringResource(R.string.date_wheel_value, 0, stringResource(R.string.date_wheel_day))
    val measured = rememberTextMeasurer().measure(fontText(sample), style).size.height
    return with(LocalDensity.current) {
        val lineHeight = maxOf(style.lineHeight.roundToPx(), measured)
        maxOf(controlHeight.roundToPx(), lineHeight + 2 * spacingExtraSmall.roundToPx()).toDp()
    }
}

// 首页布局
internal val listCardMinWidth = 340.dp
internal val reminderDotSize = 8.dp
internal const val tagWidthFraction = 0.38f
internal val tagCountMinWidth = 24.dp

// 顶栏与底栏
internal const val searchIconScale = 1.32f
internal val searchIconOffset = 1.dp

// 纪念日条状视图、标签
internal const val eventLineHeightScale = 1.5f
internal val Typography.eventNameStyle get() = bodyLarge.copy(lineHeight = bodyLarge.fontSize * eventLineHeightScale)
internal val Typography.eventDateStyle get() = bodySmall.copy(lineHeight = bodySmall.fontSize * eventLineHeightScale)
internal val badgeVerticalPadding = 0.5.dp
internal fun listCountdownShape(arrow: ArrowDirection?) =
    ListCountdownShape(arrow, maxDepth = 10.dp, heightFraction = 0.36f, widthFraction = 0.10f)

// 日历
internal val calendarHorizontalPadding = 10.dp
internal const val yearDotMaxRows = 2
internal val yearDotSize = 7.dp
internal val yearDotGap = 3.dp
internal val yearDotVerticalGap = 2.dp
internal val yearLegendGap = 14.dp
internal val yearLabelGap = 5.dp

// 设置项
internal const val settingsLabelWidthFraction = 0.7f
internal const val shortcutNameWidthFraction = 0.54f

// 单行选项与主题色号
internal val optionMinFontSize = 9.sp

// 纪念日外观与分享
internal const val appearanceOptionsFraction = 0.66f

// 取色盘与图片预览
internal val colorWheelSize = 240.dp
internal val colorSwatchSize = 20.dp
internal val wheelThumbRadius = colorSwatchSize / 2
internal const val appIconBitmapSizePx = 512

// 按当前字体缩放将字号转换为像素，预览和导出共用。
internal fun Density.cardFontSizes(mode: CardMode) = when (mode) {
    CardMode.Compact -> CardFontSizes(16.sp.toPx(), 12.sp.toPx(), 11.sp.toPx())
    CardMode.Standard -> CardFontSizes(24.sp.toPx(), 18.sp.toPx(), 14.sp.toPx(), 16.sp.roundToPx())
}

private const val compactMarginFraction = 1.0 / 15
private const val compactPanelGap = 2f

// 方块使用 Compact，详情和分享使用 Standard。
private fun cardDimensions(mode: CardMode): CardDimensions {
    val compact = mode == CardMode.Compact
    return CardDimensions(
        mode = mode,
        spacing = CardSpacing(
            edgeGaps = 2f,
            panelGap = if (compact) compactPanelGap else compactPanelGap * 0.5f,
            panelHeightWeight = 8f,
            panelMaxHeightFraction = 0.4f,
            brandBottomGaps = 1.5f,
            brandBottomGapsWithoutTag = 1.25f,
        ),
        marginFraction = if (compact) compactMarginFraction else compactMarginFraction * 1.35,
        tagPaddingFraction = if (compact) 0.05 else 0.0325,
        tagWidthFraction = 0.7f,
        tagHeightScale = 2f,
        reminderDotScale = 0.7f,
        countdownScale = if (compact) 1.0 else 1.2,
        countdownSideFraction = 0.2,
        countdownHeightFraction = 0.56,
        countdownLabelScale = 0.5f,
        countdownInsetFraction = 0.03f,
        brandTextFraction = 0.0384f,
        brandIconGapScale = 0.5f,
        iconCornerFraction = appIconCornerPercent / 100f,
    )
}

private val compactCard = cardDimensions(CardMode.Compact)
private val standardCard = cardDimensions(CardMode.Standard)

internal val CardMode.dimensions: CardDimensions
    get() = when (this) {
        CardMode.Compact -> compactCard
        CardMode.Standard -> standardCard
    }

internal val countdownStrip = CountdownStrip(
    insetHeightFraction = 0.52f,
    insetWidthFraction = 0.14f,
    strokeFraction = 0.24f,
    depthFraction = 0.56f,
    cornerFraction = 0.14f,
)
