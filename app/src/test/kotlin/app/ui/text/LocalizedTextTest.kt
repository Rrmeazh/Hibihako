package io.hibihako.app.ui.text

import io.hibihako.app.rendering.card.HighlightedText
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalizedTextTest {
    @Test
    fun followingSystemIsDistinctFromAnExplicitAppLocale() {
        assertEquals(AppLanguage.System, AppLanguage.fromLocale(null))
        assertEquals("", AppLanguage.System.tag)
        assertEquals(AppLanguage.English, AppLanguage.fromLocale(Locale.UK))
        assertEquals(AppLanguage.English, AppLanguage.fromLocale(Locale.US))
    }

    @Test
    fun chineseLocalesUseTheScriptBeforeTheRegion() {
        for (tag in listOf("zh", "zh-CN", "zh-SG", "zh-Hans", "zh-Hans-CN", "zh-Hans-HK")) {
            assertEquals(tag, AppLanguage.SimplifiedChinese, AppLanguage.fromLocale(Locale.forLanguageTag(tag)))
        }
        for (tag in listOf("zh-Hant", "zh-TW", "zh-HK", "zh-MO", "zh-Hant-TW", "zh-Hant-CN")) {
            assertEquals(tag, AppLanguage.TraditionalChinese, AppLanguage.fromLocale(Locale.forLanguageTag(tag)))
        }
    }

    @Test
    fun systemAndInAppPickersOfferTheSameLanguages() {
        val xml = File("src/main/res/xml/locales_config.xml")
        val config = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xml)
        assertEquals(AppLanguage.SimplifiedChinese.tag, config.documentElement.getAttribute("android:defaultLocale"))
        val nodes = config.getElementsByTagName("locale")
        val tags = (0 until nodes.length).map { nodes.item(it).attributes.getNamedItem("android:name").nodeValue }
        assertEquals(AppLanguage.entries.filterNot { it == AppLanguage.System }.map { it.tag }, tags)
        for (tag in tags) assertEquals(tag, AppLanguage.fromLocale(Locale.forLanguageTag(tag)).tag)
    }

    @Test
    fun eachTranslationUsesItsOwnLocaleForDatesAndHistory() {
        val res = File("src/main/res")
        val directories = mapOf(
            "values" to "zh-Hans",
            "values-b+zh+Hant" to "zh-Hant",
            "values-en" to "en",
        )
        for ((dir, tag) in directories) {
            val strings = readStrings(File(res, "$dir/strings.xml"))
            assertEquals(dir, tag, strings["resource_locale"])
            assertEquals(tag, AppLanguage.fromLocale(Locale.forLanguageTag(tag)).tag)
        }
    }

    @Test
    fun numberAndNameCanAppearAnywhereInTheTemplate() {
        assertEquals(HighlightedText("3", "还有 ", " 天"), highlightValue("还有 %1\$s 天", "3"))
        assertEquals(HighlightedText("1", suffix = " day ago"), highlightValue("%1\$s day ago", "1"))
        val name = "100% %1\$s"
        assertEquals("Days until $name", highlightValue("Days until %1\$s", name).text)
    }

    @Test
    fun dayCountsUseAbsoluteQuantitiesWithoutOverflow() {
        assertEquals(1, (-1L).dayQuantity())
        assertEquals(Int.MAX_VALUE, (LocalDate.MAX.toEpochDay() - LocalDate.MIN.toEpochDay()).dayQuantity())
    }

    @Test
    fun translatedDatePatternsWorkWithTheirCalendarFields() {
        val date = LocalDate.of(2024, 2, 29)
        val res = File("src/main/res")
        val defaults = readStrings(File(res, "values/strings.xml"))
        for (dir in res.listFiles().orEmpty()) {
            val file = File(dir, "strings.xml")
            if (!dir.name.startsWith("values") || !file.isFile) continue
            val strings = defaults + readStrings(file)
            val locale = Locale.forLanguageTag(strings.getValue("resource_locale"))
            assertTrue(locale.language.isNotBlank())
            val patterns = listOf(
                "date_pattern", "date_pattern_square", "date_pattern_detail", "calendar_month",
                "calendar_weekday", "calendar_month_day", "history_wikimedia_page",
            )
            for (key in patterns) {
                val pattern = strings.getValue(key).let {
                    if (it.startsWith("@string/")) strings.getValue(it.removePrefix("@string/")) else it
                }.replace("\\u00A0", "\u00A0")
                val value = when (key) {
                    "calendar_month" -> YearMonth.from(date)
                    "calendar_weekday" -> DayOfWeek.from(date)
                    else -> date
                }
                assertTrue(DateTimeFormatter.ofPattern(pattern, locale).format(value).isNotBlank())
            }
        }
    }

    private fun readStrings(file: File): Map<String, String> {
        val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
            .getElementsByTagName("string")
        return (0 until nodes.length).associate {
            val node = nodes.item(it)
            node.attributes.getNamedItem("name").nodeValue to node.textContent
        }
    }
}
