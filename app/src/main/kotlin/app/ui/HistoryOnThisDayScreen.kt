package io.hibihako.app.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import io.hibihako.app.data.HistoryEvent
import io.hibihako.app.data.HistorySource
import java.time.LocalDate
import kotlinx.coroutines.CancellationException

internal val HistorySource.label: Int
    @StringRes get() = when (this) {
        HistorySource.Baidu -> R.string.history_source_baidu
        HistorySource.Wikimedia -> R.string.history_source_wikimedia
        HistorySource.XiaoXiao -> R.string.history_source_xiaoxiao
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HistoryOnThisDayScreen(
    date: LocalDate,
    source: HistorySource?,
    load: suspend (HistorySource, LocalDate) -> List<HistoryEvent>,
    onBack: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var retry by remember { mutableIntStateOf(0) }
    var result by remember(source, date) { mutableStateOf<Result<List<HistoryEvent>>?>(null) }
    LaunchedEffect(source, date, retry) {
        if (source != null) {
            result = try {
                Result.success(load(source, date))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.w("Hibihako", "Could not load history from ${source.storageKey} (${error.javaClass.simpleName})", error)
                Result.failure(error)
            }
        }
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.history_on_this_day)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { insets ->
        val current = result
        val content = Modifier.fillMaxSize().padding(insets)
        when {
            current == null || source == null -> Box(content, contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            current.isFailure -> Box(content.padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        stringResource(R.string.history_load_failed, stringResource(source.label)),
                        color = colors.error,
                        textAlign = TextAlign.Center,
                    )
                    TextButton(onClick = {
                        result = null
                        retry++
                    }) { Text(stringResource(R.string.history_retry)) }
                }
            }
            else -> HistoryList(date, source, current.getOrThrow(), content)
        }
    }
}

@Composable
private fun HistoryList(date: LocalDate, source: HistorySource, events: List<HistoryEvent>, modifier: Modifier) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val sourceUrl = when (source) {
        HistorySource.Baidu -> "https://baike.baidu.com/calendar"
        HistorySource.Wikimedia -> "https://zh.wikipedia.org/wiki/${Uri.encode("${date.monthValue}月${date.dayOfMonth}日")}"
        HistorySource.XiaoXiao -> "https://xxapi.cn/doc/history"
    }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text(date.format(anniversaryDateFormatter), style = type.titleMedium)
                TextButton(
                    onClick = {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(sourceUrl)))
                        } catch (_: ActivityNotFoundException) {
                            Toast.makeText(context, R.string.cannot_open_link, Toast.LENGTH_SHORT).show()
                        }
                    },
                    contentPadding = PaddingValues(0.dp),
                ) { Text(stringResource(R.string.history_source_attribution, stringResource(source.label))) }
            }
        }
        if (events.isEmpty()) {
            item { Text(stringResource(R.string.history_empty), color = colors.onSurfaceVariant) }
        }
        items(events) { event ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, colors.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    event.year?.let { year ->
                        val label = if (year < 0) stringResource(R.string.history_bce_year, -year.toLong())
                        else stringResource(R.string.history_year, year)
                        Text(label, style = type.labelLarge, color = colors.primary)
                    }
                    Text(event.text, style = type.bodyLarge)
                }
            }
        }
    }
}
