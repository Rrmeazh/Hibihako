package io.hibihako.app.data.history

import android.content.Context
import android.text.Html
import android.util.AtomicFile
import io.hibihako.app.data.storage.AppCache
import io.hibihako.app.data.update.hibihakoProjectUrl
import io.hibihako.app.platform.locale.usesTraditionalChinese
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.MonthDay
import java.time.format.DateTimeFormatter
import java.util.Locale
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
    HongKongStory("hongkongstory"),
    XiaoXiao("xiaoxiao"),
    MuffinLabs("muffinlabs"),
    Byabbe("byabbe"),
}

internal enum class HistoryLanguage(val code: String, val sources: List<HistorySource>) {
    Chinese("zh", listOf(HistorySource.Baidu, HistorySource.Wikimedia, HistorySource.XiaoXiao)),
    TraditionalChinese("zh-Hant", listOf(HistorySource.Wikimedia, HistorySource.HongKongStory)),
    English("en", listOf(HistorySource.Wikimedia, HistorySource.MuffinLabs, HistorySource.Byabbe));

    companion object {
        fun fromLocale(tag: String): HistoryLanguage {
            val locale = Locale.forLanguageTag(tag)
            return when {
                locale.usesTraditionalChinese -> TraditionalChinese
                locale.language == "en" -> English
                else -> Chinese
            }
        }
    }

    fun selectedSource(key: String?) = sources.firstOrNull { it.storageKey == key } ?: sources.first()

    val wikipediaUrl get() = "https://${code.substringBefore('-')}.wikipedia.org"
    val languageTag get() = if (this == Chinese) "zh-Hans" else code

    // Preserve the original Chinese cache files, including the shared Wikimedia provider.
    fun cacheName(source: HistorySource): String {
        val suffix = if (this == Chinese) "" else "-$code"
        return "history-${source.storageKey}$suffix.json"
    }
}

internal data class HistoryReference(val name: String, val page: Int)

internal data class HistoryEvent(val year: Int?, val text: String, val reference: HistoryReference? = null)

internal class HistoryOnThisDay(context: Context) {
    private val directory = context.applicationContext.filesDir

    private companion object {
        val cacheLock = Mutex()
    }

    suspend fun load(
        source: HistorySource,
        date: LocalDate,
        language: HistoryLanguage,
    ): List<HistoryEvent> = withContext(Dispatchers.IO) {
        cacheLock.withLock {
            val cache = AtomicFile(File(directory, language.cacheName(source)))
            AppCache.withCacheFiles { readCache(cache, date, language.code) }
                ?: requestEvents(source, date, language).also { events ->
                    AppCache.withCacheFiles { writeCache(cache, date, language.code, events) }
                }
        }
    }
}

private fun readCache(file: AtomicFile, date: LocalDate, language: String): List<HistoryEvent>? = try {
    val cached = JSONObject(file.readFully().decodeToString())
    val cachedLanguage = cached.optString("language", HistoryLanguage.Chinese.code)
    if (cached.getString("date") == date.toString() && cachedLanguage == language) {
        cached.getJSONArray("events").objects { event ->
            HistoryEvent(
                event.optString("year").toIntOrNull(), event.getString("text"),
                if (event.has("sourceName")) event.historyReference() else null,
            )
        }
    } else null
} catch (_: IOException) {
    null
} catch (_: JSONException) {
    null
}

private fun writeCache(file: AtomicFile, date: LocalDate, language: String, events: List<HistoryEvent>) {
    val entries = JSONArray()
    events.forEach { event ->
        val item = JSONObject().put("year", event.year).put("text", event.text)
        event.reference?.let { item.put("sourceName", it.name).put("pageRef", it.page) }
        entries.put(item)
    }
    val data = JSONObject().put("date", date.toString()).put("language", language)
        .put("events", entries).toString().encodeToByteArray()
    val stream = file.startWrite()
    try {
        stream.write(data)
        file.finishWrite(stream)
    } catch (error: IOException) {
        file.failWrite(stream)
        throw error
    }
}

private val monthDay = DateTimeFormatter.ofPattern("MM-dd", Locale.ROOT)

internal fun HistoryLanguage.endpoint(source: HistorySource, date: LocalDate): String {
    require(source in sources)
    val month = date.monthValue.toString().padStart(2, '0')
    val day = date.dayOfMonth.toString().padStart(2, '0')
    return when (source) {
        HistorySource.Baidu -> "https://baike.baidu.com/cms/home/eventsOnHistory/$month.json"
        HistorySource.Wikimedia -> "$wikipediaUrl/api/rest_v1/feed/onthisday/events/$month/$day"
        HistorySource.HongKongStory -> "https://hongkongstory.org/data/on-this-day/$month-$day.json"
        HistorySource.XiaoXiao -> "https://v2.xxapi.cn/api/history"
        HistorySource.MuffinLabs -> "https://history.muffinlabs.com/date/${date.monthValue}/${date.dayOfMonth}"
        HistorySource.Byabbe -> "https://byabbe.se/on-this-day/${date.monthValue}/${date.dayOfMonth}/events.json"
    }
}

private fun requestEvents(source: HistorySource, date: LocalDate, language: HistoryLanguage): List<HistoryEvent> {
    val connection = (URL(language.endpoint(source, date)).openConnection() as HttpURLConnection).apply {
        connectTimeout = 8_000
        readTimeout = 8_000
        setRequestProperty("Accept", "application/json")
        if (source == HistorySource.Wikimedia) setRequestProperty("Accept-Language", language.languageTag)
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
private val englishDate = DateTimeFormatter.ofPattern("MMMM d", Locale.ENGLISH)
private val englishYear = Regex("""(?:AD\s+)?(-?\d+)(?:\s+(BC|BCE|AD|CE))?""", RegexOption.IGNORE_CASE)

private fun JSONObject.historyReference() = HistoryReference(getString("sourceName"), getInt("pageRef"))

private fun parseHongKongStory(date: LocalDate, body: JSONObject): List<HistoryEvent> {
    val day = MonthDay.from(date)
    if (body.getString("date") != day.format(monthDay)) {
        throw IOException("Hong Kong Story response is for a different day")
    }
    return body.getJSONArray("entries").objects { event ->
        val year = event.getInt("year")
        if (!day.isValidYear(year) || event.getString("exactDate") != day.atYear(year).toString()) {
            throw IOException("Hong Kong Story entry has an inconsistent date")
        }
        HistoryEvent(year, event.getString("headlineFact").trim(), event.historyReference())
    }
}

private fun parseEnglishYear(value: String): Int? {
    val (year, era) = englishYear.matchEntire(value.trim())?.destructured ?: return null
    val number = year.toIntOrNull() ?: return null
    return if (era.startsWith("BC", ignoreCase = true) && number > 0) -number else number
}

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
        HistorySource.HongKongStory -> parseHongKongStory(date, body)
        HistorySource.MuffinLabs, HistorySource.Byabbe -> {
            if (body.getString("date") != date.format(englishDate)) {
                throw IOException("${source.storageKey} history response is for a different day")
            }
            val muffinLabs = source == HistorySource.MuffinLabs
            val rows = if (muffinLabs) body.getJSONObject("data").getJSONArray("Events") else body.getJSONArray("events")
            val textKey = if (muffinLabs) "text" else "description"
            rows.objects { event ->
                HistoryEvent(parseEnglishYear(event.optString("year")), event.getString(textKey).trim())
            }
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
