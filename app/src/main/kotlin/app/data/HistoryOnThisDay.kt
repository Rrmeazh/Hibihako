package io.hibihako.app.data

import android.content.Context
import android.text.Html
import android.util.AtomicFile
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

internal enum class HistorySource(val storageKey: String) {
    Baidu("baidu"),
    Wikimedia("wikimedia"),
    XiaoXiao("xiaoxiao");

    val cacheName get() = "history-${storageKey}.json"
}

internal data class HistoryEvent(val year: Int?, val text: String)

internal class HistoryOnThisDay(context: Context) {
    private val directory = context.applicationContext.filesDir

    private companion object {
        val cacheLock = Mutex()
    }

    suspend fun load(source: HistorySource, date: LocalDate): List<HistoryEvent> = withContext(Dispatchers.IO) {
        cacheLock.withLock {
            val cache = AtomicFile(File(directory, source.cacheName))
            AppCache.withCacheFiles { readCache(cache, date) } ?: requestEvents(source, date).also { events ->
                AppCache.withCacheFiles { writeCache(cache, date, events) }
            }
        }
    }
}

private fun readCache(file: AtomicFile, date: LocalDate): List<HistoryEvent>? = try {
    val cached = JSONObject(file.readFully().decodeToString())
    if (cached.getString("date") == date.toString()) {
        cached.getJSONArray("events").objects { event ->
            HistoryEvent(event.optString("year").toIntOrNull(), event.getString("text"))
        }
    } else null
} catch (_: IOException) {
    null
} catch (_: JSONException) {
    null
}

private fun writeCache(file: AtomicFile, date: LocalDate, events: List<HistoryEvent>) {
    val entries = JSONArray()
    events.forEach { event ->
        entries.put(JSONObject().put("year", event.year).put("text", event.text))
    }
    val data = JSONObject().put("date", date.toString()).put("events", entries).toString().encodeToByteArray()
    val stream = file.startWrite()
    try {
        stream.write(data)
        file.finishWrite(stream)
    } catch (error: IOException) {
        file.failWrite(stream)
        throw error
    }
}

private fun requestEvents(source: HistorySource, date: LocalDate): List<HistoryEvent> {
    val month = date.monthValue.toString().padStart(2, '0')
    val day = date.dayOfMonth.toString().padStart(2, '0')
    val endpoint = when (source) {
        HistorySource.Baidu -> "https://baike.baidu.com/cms/home/eventsOnHistory/$month.json"
        HistorySource.Wikimedia -> "https://zh.wikipedia.org/api/rest_v1/feed/onthisday/events/$month/$day"
        HistorySource.XiaoXiao -> "https://v2.xxapi.cn/api/history"
    }
    val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
        connectTimeout = 8_000
        readTimeout = 8_000
        setRequestProperty("Accept", "application/json")
        setRequestProperty("User-Agent", "Hibihako ($hibihakoProjectUrl)")
    }
    val body = try {
        if (connection.responseCode != HttpURLConnection.HTTP_OK) {
            throw IOException("${source.storageKey} history request returned HTTP ${connection.responseCode}")
        }
        connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
    } finally {
        connection.disconnect()
    }
    return parseHistoryEvents(source, date, body)
}

private val xiaoXiaoDate = Regex("""(前|公元前)?(-?\d+)年\s*(\d{1,2})月\s*(\d{1,2})日[\s:：]*(.+)""")

internal fun parseHistoryEvents(source: HistorySource, date: LocalDate, body: JSONObject): List<HistoryEvent> {
    val entries = when (source) {
        HistorySource.Baidu -> {
            val month = date.monthValue.toString().padStart(2, '0')
            val day = date.dayOfMonth.toString().padStart(2, '0')
            body.getJSONObject(month).getJSONArray(month + day).objects { event ->
                val year = event.optString("year").trim().removeSuffix("年")
                    .replace("公元前", "-").replace("前", "-").toIntOrNull()
                val title = Html.fromHtml(event.getString("title"), Html.FROM_HTML_MODE_COMPACT).toString().trim()
                HistoryEvent(year, title)
            }
        }
        HistorySource.Wikimedia -> body.getJSONArray("events").objects { event ->
            HistoryEvent(event.optString("year").toIntOrNull(), event.getString("text").trim())
        }
        HistorySource.XiaoXiao -> {
            if (body.getInt("code") != 200) throw IOException("XiaoXiao history request failed")
            val rows = body.getJSONArray("data")
            List(rows.length()) { index ->
                val match = xiaoXiaoDate.matchEntire(rows.getString(index).trim())
                    ?: throw IOException("Unexpected XiaoXiao history date")
                val (era, year, month, day, event) = match.destructured
                if (month.toInt() != date.monthValue || day.toInt() != date.dayOfMonth) {
                    throw IOException("XiaoXiao history response is for a different day")
                }
                HistoryEvent((if (era.isEmpty()) year else "-$year").toIntOrNull(), event.trim())
            }
        }
    }
    val events = entries.filter { it.text.isNotBlank() }.distinct()
    if (entries.isNotEmpty() && events.isEmpty()) throw IOException("History response has no event text")
    return events
}

private inline fun <T> JSONArray.objects(transform: (JSONObject) -> T): List<T> =
    List(length()) { index -> transform(getJSONObject(index)) }
