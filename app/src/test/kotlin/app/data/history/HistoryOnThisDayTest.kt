package io.hibihako.app.data.history

import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import io.hibihako.app.data.preferences.sourceKey
import java.io.IOException
import java.time.LocalDate
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class HistoryOnThisDayTest {
    private val chinese = HistoryLanguage.Chinese
    private val english = HistoryLanguage.English
    private val date = LocalDate.of(2024, 2, 29)

    @Test
    fun sourcesFollowTheTranslatedResourceLocale() {
        assertEquals(chinese, HistoryLanguage.fromLocale("zh-CN"))
        assertEquals(chinese, HistoryLanguage.fromLocale("zh-Hant-TW"))
        assertEquals(english, HistoryLanguage.fromLocale("en"))
        assertEquals(english, HistoryLanguage.fromLocale("en-US"))
        assertEquals(english, HistoryLanguage.fromLocale("en-GB"))
        assertEquals(chinese, HistoryLanguage.fromLocale("und"))
    }

    @Test
    fun eachLanguageOffersItsOwnSourcesAndDefaults() {
        assertEquals(listOf(HistorySource.Baidu, HistorySource.Wikimedia, HistorySource.XiaoXiao), chinese.sources)
        assertEquals(listOf(HistorySource.Wikimedia, HistorySource.MuffinLabs, HistorySource.Byabbe), english.sources)
        assertEquals(HistorySource.Baidu, chinese.selectedSource(null))
        assertEquals(HistorySource.Wikimedia, english.selectedSource(null))
        assertEquals(HistorySource.Wikimedia, english.selectedSource("baidu"))
        assertEquals(HistorySource.Baidu, chinese.selectedSource("byabbe"))
    }

    @Test
    fun originalPreferenceSurvivesAnEnglishSelection() {
        val values = preferencesOf(
            stringPreferencesKey("history_source") to "xiaoxiao",
            english.sourceKey to "muffinlabs",
        )
        assertEquals(HistorySource.XiaoXiao, chinese.selectedSource(values[chinese.sourceKey]))
        assertEquals(HistorySource.MuffinLabs, english.selectedSource(values[english.sourceKey]))
    }

    @Test
    fun requestsAndCacheFilesUseTheSelectedLanguage() {
        val wiki = HistorySource.Wikimedia
        assertEquals("history-wikimedia.json", chinese.cacheName(wiki))
        assertNotEquals(chinese.cacheName(wiki), english.cacheName(wiki))
        assertEquals("https://zh.wikipedia.org/api/rest_v1/feed/onthisday/events/02/29", chinese.endpoint(wiki, date))
        assertEquals("https://en.wikipedia.org/api/rest_v1/feed/onthisday/events/02/29", english.endpoint(wiki, date))
        assertEquals("https://history.muffinlabs.com/date/2/29", english.endpoint(HistorySource.MuffinLabs, date))
        assertEquals("https://byabbe.se/on-this-day/2/29/events.json", english.endpoint(HistorySource.Byabbe, date))
        assertThrows(IllegalArgumentException::class.java) { english.endpoint(HistorySource.XiaoXiao, date) }
    }

    @Test
    fun wikimediaKeepsSignedYearsAndEventTextInBothLanguages() {
        for (text in listOf("Example", "示例")) {
            val body = JSONObject("""{"events":[{"year":-42,"text":"$text"}]}""")
            assertEquals(
                listOf(HistoryEvent(-42, text)),
                parseHistoryEvents(HistorySource.Wikimedia, date, body),
            )
        }
    }

    @Test
    fun muffinLabsReadsEventsOnlyAndRemovesEmptyOrDuplicateRows() {
        val body = JSONObject("""{
            "date":"February 29",
            "data":{"Events":[{"year":"42 BC","text":" First "},{"year":"42 BC","text":"First"},
                {"year":"2024","text":"Second"},{"year":"2016","text":" "}],"Births":[{"text":"Ignore"}]}
        }""")
        assertEquals(
            listOf(HistoryEvent(-42, "First"), HistoryEvent(2024, "Second")),
            parseHistoryEvents(HistorySource.MuffinLabs, date, body),
        )
    }

    @Test
    fun byabbeHandlesErasAndUnknownYearsWithoutDroppingText() {
        val body = JSONObject("""{"date":"February 29","events":[
            {"year":"153 BC","description":"First"},{"year":"AD 69","description":"Second"},
            {"year":"unknown","description":"Third"}]}""")
        assertEquals(
            listOf(HistoryEvent(-153, "First"), HistoryEvent(69, "Second"), HistoryEvent(null, "Third")),
            parseHistoryEvents(HistorySource.Byabbe, date, body),
        )
    }

    @Test
    fun wrongDayIsRejectedBeforeCaching() {
        val body = JSONObject("""{"date":"March 1","events":[],"data":{"Events":[]}}""")
        for (source in listOf(HistorySource.Byabbe, HistorySource.MuffinLabs)) {
            assertThrows(IOException::class.java) { parseHistoryEvents(source, date, body) }
        }
    }
}
