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
    private val traditional = HistoryLanguage.TraditionalChinese
    private val english = HistoryLanguage.English
    private val date = LocalDate.of(2024, 2, 29)

    @Test
    fun sourcesFollowTheTranslatedResourceLocale() {
        assertEquals(chinese, HistoryLanguage.fromLocale("zh-CN"))
        assertEquals(chinese, HistoryLanguage.fromLocale("zh-Hans"))
        assertEquals(chinese, HistoryLanguage.fromLocale("zh-Hans-HK"))
        for (tag in listOf("zh-Hant", "zh-Hant-TW", "zh-TW", "zh-HK", "zh-MO", "zh-Hant-CN")) {
            assertEquals(tag, traditional, HistoryLanguage.fromLocale(tag))
        }
        assertEquals(english, HistoryLanguage.fromLocale("en"))
        assertEquals(english, HistoryLanguage.fromLocale("en-US"))
        assertEquals(english, HistoryLanguage.fromLocale("en-GB"))
        assertEquals(chinese, HistoryLanguage.fromLocale("und"))
    }

    @Test
    fun eachLanguageOffersItsOwnSourcesAndDefaults() {
        assertEquals(listOf(HistorySource.Baidu, HistorySource.Wikimedia, HistorySource.XiaoXiao), chinese.sources)
        assertEquals(listOf(HistorySource.Wikimedia, HistorySource.HongKongStory), traditional.sources)
        assertEquals(listOf(HistorySource.Wikimedia, HistorySource.MuffinLabs, HistorySource.Byabbe), english.sources)
        assertEquals(HistorySource.Baidu, chinese.selectedSource(null))
        assertEquals(HistorySource.Wikimedia, traditional.selectedSource(null))
        assertEquals(HistorySource.Wikimedia, english.selectedSource(null))
        assertEquals(HistorySource.Wikimedia, english.selectedSource("baidu"))
        assertEquals(HistorySource.Baidu, chinese.selectedSource("byabbe"))
    }

    @Test
    fun originalPreferenceSurvivesSelectionsInOtherLanguages() {
        val values = preferencesOf(
            stringPreferencesKey("history_source") to "xiaoxiao",
            traditional.sourceKey to "hongkongstory",
            english.sourceKey to "muffinlabs",
        )
        assertEquals(HistorySource.XiaoXiao, chinese.selectedSource(values[chinese.sourceKey]))
        assertEquals(HistorySource.HongKongStory, traditional.selectedSource(values[traditional.sourceKey]))
        assertEquals(HistorySource.MuffinLabs, english.selectedSource(values[english.sourceKey]))
    }

    @Test
    fun requestsAndCacheFilesUseTheSelectedLanguage() {
        val wiki = HistorySource.Wikimedia
        assertEquals("history-wikimedia.json", chinese.cacheName(wiki))
        assertNotEquals(chinese.cacheName(wiki), english.cacheName(wiki))
        assertNotEquals(chinese.cacheName(wiki), traditional.cacheName(wiki))
        assertEquals("zh-Hant", traditional.languageTag)
        assertEquals("zh-Hans", chinese.languageTag)
        assertEquals(chinese.endpoint(wiki, date), traditional.endpoint(wiki, date))
        assertEquals("https://zh.wikipedia.org/api/rest_v1/feed/onthisday/events/02/29", chinese.endpoint(wiki, date))
        assertEquals("https://en.wikipedia.org/api/rest_v1/feed/onthisday/events/02/29", english.endpoint(wiki, date))
        assertEquals("https://history.muffinlabs.com/date/2/29", english.endpoint(HistorySource.MuffinLabs, date))
        assertEquals("https://byabbe.se/on-this-day/2/29/events.json", english.endpoint(HistorySource.Byabbe, date))
        assertThrows(IllegalArgumentException::class.java) { english.endpoint(HistorySource.XiaoXiao, date) }
    }

    @Test
    fun hongKongStoryUsesTheRequestedMonthAndDay() {
        val source = HistorySource.HongKongStory
        val day = LocalDate.of(2027, 1, 2)
        assertEquals("https://hongkongstory.org/data/on-this-day/01-02.json", traditional.endpoint(source, day))
        assertThrows(IllegalArgumentException::class.java) { chinese.endpoint(source, day) }
        assertThrows(IllegalArgumentException::class.java) { english.endpoint(source, day) }
    }

    @Test
    fun hongKongStoryKeepsTheChineseFactAndItsPageReference() {
        val row = """{"year":2000,"exactDate":"2000-02-29","headlineFact":" 測試事件 ",
            "headlineFactEn":"Example","sourceName":"測試卷","pageRef":12}"""
        val body = JSONObject("""{"date":"02-29","entries":[$row,$row]}""")
        val source = HistorySource.HongKongStory
        assertEquals(
            listOf(HistoryEvent(2000, "測試事件", HistoryReference("測試卷", 12))),
            parseHistoryEvents(source, date, body),
        )
        val empty = JSONObject("""{"date":"02-29","entries":[]}""")
        assertEquals(emptyList<HistoryEvent>(), parseHistoryEvents(source, date, empty))
    }

    @Test
    fun hongKongStoryRejectsMismatchedDaysYearsAndInvalidLeapDays() {
        val source = HistorySource.HongKongStory
        for ((year, wrong) in listOf(2000 to "2000-02-28", 2000 to "2004-02-29", 2001 to "2001-02-29")) {
            val body = JSONObject("""{"date":"02-29","entries":[
                {"year":$year,"exactDate":"$wrong","headlineFact":"測試","sourceName":"測試卷","pageRef":12}
            ]}""")
            assertThrows(IOException::class.java) { parseHistoryEvents(source, date, body) }
        }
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
        for (source in listOf(HistorySource.Byabbe, HistorySource.MuffinLabs, HistorySource.HongKongStory)) {
            assertThrows(IOException::class.java) { parseHistoryEvents(source, date, body) }
        }
    }
}
