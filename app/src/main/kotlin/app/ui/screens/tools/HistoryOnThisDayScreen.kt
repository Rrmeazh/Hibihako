package io.hibihako.app.ui.screens.tools

import android.net.Uri
import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.hibihako.app.R
import io.hibihako.app.data.history.HistoryEvent
import io.hibihako.app.data.history.HistoryLanguage
import io.hibihako.app.data.history.HistorySource
import io.hibihako.app.platform.link.openLink
import io.hibihako.app.ui.components.controls.AppCard
import io.hibihako.app.ui.components.controls.AppScaffold
import io.hibihako.app.ui.components.controls.AppText
import io.hibihako.app.ui.components.controls.AppTextButton
import io.hibihako.app.ui.components.controls.ContentTopBar
import io.hibihako.app.ui.components.controls.verticalScrollbar
import io.hibihako.app.ui.layout.cardGap
import io.hibihako.app.ui.layout.contentHorizontalPadding
import io.hibihako.app.ui.layout.contentWidth
import io.hibihako.app.ui.layout.rowVerticalPadding
import io.hibihako.app.ui.layout.spacingExtraLarge
import io.hibihako.app.ui.layout.spacingExtraSmall
import io.hibihako.app.ui.layout.spacingLarge
import io.hibihako.app.ui.text.dateFormatter
import io.hibihako.app.ui.text.label
import java.time.LocalDate
import kotlinx.coroutines.CancellationException

@Composable
internal fun HistoryOnThisDayScreen(
    date: LocalDate,
    language: HistoryLanguage,
    source: HistorySource?,
    load: suspend (HistorySource, LocalDate, HistoryLanguage) -> List<HistoryEvent>,
    onBack: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var retry by remember { mutableIntStateOf(0) }
    var result by remember(source, date, language) { mutableStateOf<Result<List<HistoryEvent>>?>(null) }
    LaunchedEffect(source, date, language, retry) {
        if (source != null) {
            result = try {
                Result.success(load(source, date, language))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.w("Hibihako", "Could not load history from ${source.storageKey} (${error.javaClass.simpleName})", error)
                Result.failure(error)
            }
        }
    }

    AppScaffold(
        topBar = { ContentTopBar(R.string.history_on_this_day, onBack) },
    ) { insets ->
        val current = result
        val content = Modifier.fillMaxSize().padding(insets)
        when {
            current == null || source == null -> Box(content, contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            current.isFailure -> Box(
                content.padding(horizontal = contentHorizontalPadding, vertical = spacingExtraLarge),
                contentAlignment = Alignment.Center,
            ) {
                Column(Modifier.contentWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    AppText(
                        stringResource(R.string.history_load_failed, stringResource(source.label)),
                        color = colors.error,
                        textAlign = TextAlign.Center,
                    )
                    AppTextButton(onClick = {
                        result = null
                        retry++
                    }) { AppText(stringResource(R.string.retry)) }
                }
            }
            else -> {
                val wikiPage = date.format(dateFormatter(R.string.history_wikimedia_page))
                val wikiUrl = "${language.wikipediaUrl}/wiki/${Uri.encode(wikiPage)}"
                val sourceUrl = when (source) {
                    HistorySource.Baidu -> "https://baike.baidu.com/calendar"
                    HistorySource.Wikimedia -> wikiUrl
                    HistorySource.HongKongStory -> null
                    HistorySource.XiaoXiao -> "https://xxapi.cn/doc/history"
                    HistorySource.MuffinLabs -> "https://history.muffinlabs.com/"
                    HistorySource.Byabbe -> "https://byabbe.se/on-this-day/"
                }
                HistoryList(date, source, sourceUrl, wikiUrl, current.getOrThrow(), content)
            }
        }
    }
}

@Composable
private fun HistoryList(
    date: LocalDate,
    source: HistorySource,
    sourceUrl: String?,
    wikiUrl: String,
    events: List<HistoryEvent>,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val listState = rememberLazyListState()
    LazyColumn(
        state = listState,
        modifier = modifier.verticalScrollbar(listState),
        contentPadding = PaddingValues(
            start = contentHorizontalPadding, end = contentHorizontalPadding,
            top = cardGap, bottom = spacingExtraLarge,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(cardGap),
    ) {
        item {
            Column(Modifier.contentWidth()) {
                AppText(date.format(dateFormatter()), style = type.titleMedium)
                if (sourceUrl == null) {
                    AppText(
                        stringResource(R.string.history_hong_kong_note),
                        modifier = Modifier.padding(top = spacingExtraSmall),
                        style = type.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                } else {
                    AppTextButton(
                        onClick = { context.openLink(sourceUrl) },
                        contentPadding = PaddingValues(0.dp),
                    ) { AppText(stringResource(R.string.history_source_attribution, stringResource(source.label))) }
                }
                if (source == HistorySource.MuffinLabs || source == HistorySource.Byabbe) {
                    AppTextButton(
                        onClick = { context.openLink(wikiUrl) },
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        val credit = if (source == HistorySource.MuffinLabs) R.string.history_muffin_labs_credit
                        else R.string.history_wikipedia_credit
                        AppText(stringResource(credit))
                    }
                }
            }
        }
        if (events.isEmpty()) {
            item { AppText(stringResource(R.string.history_empty), Modifier.contentWidth(), color = colors.onSurfaceVariant) }
        }
        items(events) { event ->
            AppCard(modifier = Modifier.contentWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = spacingLarge, vertical = rowVerticalPadding),
                    verticalArrangement = Arrangement.spacedBy(spacingExtraSmall),
                ) {
                    event.year?.let { year ->
                        val label = if (year < 0) stringResource(R.string.history_bce_year, -year.toLong())
                        else stringResource(R.string.history_year, year)
                        AppText(label, style = type.labelLarge, color = colors.primary)
                    }
                    AppText(event.text, style = type.bodyLarge)
                    event.reference?.let { reference ->
                        AppText(
                            stringResource(R.string.history_page_reference, reference.name, reference.page),
                            style = type.bodySmall, color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
