package io.hibihako.app.ui.text

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

internal val testConverter by lazy {
    ChineseConverter { File("src/main/assets", it).inputStream() }
}

class ChineseConverterTest {
    @Test
    fun longestPhraseWinsEvenWhenItPreservesTheInput() {
        assertEquals("一出去、一齣劇、皇后、後天、理髮、出發", testConverter.toTraditional("一出去、一出剧、皇后、后天、理发、出发"))
        assertEquals("乾隆、干杯、干部、头发、发展", testConverter.toSimplified("乾隆、乾杯、幹部、頭髮、發展"))
    }

    @Test
    fun convertsScriptWithoutLocalizingVocabulary() {
        assertEquals("軟件、鼠標、網絡、視頻", testConverter.toTraditional("软件、鼠标、网络、视频"))
        assertEquals("软体、滑鼠、网路、影片", testConverter.toSimplified("軟體、滑鼠、網路、影片"))
    }

    @Test
    fun mixedScriptsRespectExistingDistinctions() {
        assertEquals("頭髮、頭髮、頭髮、頭發", testConverter.toTraditional("頭发、头髮、頭髮、頭發"))
        assertEquals("干杯、出发、皇后", testConverter.toSimplified("乾杯、出發、皇后"))
    }

    @Test
    fun handlesSupplementaryCharactersAndMultilineNotes() {
        val simplified = "2026 👩🏽‍🎓 毕业\n周𫖮 🎉 %1\$s"
        val traditional = "2026 👩🏽‍🎓 畢業\n周顗 🎉 %1\$s"
        assertEquals(traditional, testConverter.toTraditional(simplified))
        assertEquals(simplified, testConverter.toSimplified(traditional))
        assertEquals("", testConverter.toTraditional(""))
    }
}
