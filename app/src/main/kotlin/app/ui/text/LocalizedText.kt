package io.hibihako.app.ui.text

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.hibihako.app.R
import io.hibihako.app.data.history.HistorySource
import io.hibihako.app.platform.locale.usesTraditionalChinese
import io.hibihako.app.rendering.card.HighlightedText
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

internal enum class AppLanguage(val tag: String, @StringRes val label: Int) {
    System("", R.string.follow_system),
    SimplifiedChinese("zh-Hans", R.string.language_chinese),
    TraditionalChinese("zh-Hant", R.string.language_traditional_chinese),
    English("en", R.string.language_english);

    companion object {
        fun fromLocale(locale: Locale?): AppLanguage = when (locale?.language) {
            "zh" -> if (locale.usesTraditionalChinese) TraditionalChinese else SimplifiedChinese
            "en" -> English
            else -> System
        }
    }
}

internal val HistorySource.label: Int
    @StringRes get() = when (this) {
        HistorySource.Baidu -> R.string.history_source_baidu
        HistorySource.Wikimedia -> R.string.history_source_wikimedia
        HistorySource.HongKongStory -> R.string.history_source_hong_kong_story
        HistorySource.XiaoXiao -> R.string.history_source_xiaoxiao
        HistorySource.MuffinLabs -> R.string.history_source_muffin_labs
        HistorySource.Byabbe -> R.string.history_source_byabbe
    }

@Composable
internal fun dateFormatter(@StringRes patternId: Int = R.string.date_pattern): DateTimeFormatter {
    val language = stringResource(R.string.resource_locale)
    val pattern = stringResource(patternId)
    return remember(language, pattern) {
        DateTimeFormatter.ofPattern(pattern, Locale.forLanguageTag(language))
    }
}

@Composable
internal fun anniversaryCount(count: Int) = pluralStringResource(R.plurals.anniversary_count, count, count)

// Only the plural selector needs an Int. Keep the full day count for display.
internal fun Long.dayQuantity() = abs(this).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()

// Split the template before inserting user text so names containing formatting tokens stay intact.
internal fun highlightValue(template: String, value: String): HighlightedText {
    val placeholder = "%1\$s"
    val position = template.indexOf(placeholder)
    if (position < 0) return HighlightedText(value)
    return HighlightedText(value, template.take(position), template.substring(position + placeholder.length))
}

@Composable
internal fun countdownText(distance: Long, compact: Boolean = true): HighlightedText {
    if (distance == 0L) return HighlightedText(stringResource(R.string.date_today))
    val days = abs(distance).toString()
    if (!compact) return HighlightedText(days)
    val template = if (distance > 0) R.plurals.countdown_future else R.plurals.countdown_past
    return highlightValue(pluralStringResource(template, distance.dayQuantity()), days)
}

@Composable
internal fun cardTitle(name: String, distance: Long, compact: Boolean): HighlightedText {
    if (distance == 0L || compact) return HighlightedText(name)
    val template = if (distance > 0) R.plurals.detail_title_future else R.plurals.detail_title_past
    return highlightValue(pluralStringResource(template, distance.dayQuantity()), name)
}

@Composable
internal fun tagLabel(name: String?, distinguishDuplicates: Boolean = false): String {
    val untagged = stringResource(R.string.untagged)
    if (name == null) return untagged
    val display = LocalUserText.current
    val label = display.tags[name] ?: userText(name)
    return when {
        distinguishDuplicates && display.needsOriginal(name, label) ->
            stringResource(R.string.converted_tag_name, label, name)
        label == untagged || label == stringResource(R.string.all_tags) -> stringResource(R.string.custom_tag_name, label)
        else -> label
    }
}
