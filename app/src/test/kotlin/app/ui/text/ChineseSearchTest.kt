package io.hibihako.app.ui.text

import io.hibihako.app.ui.state.AnniversaryCardData
import io.hibihako.app.ui.state.filterAnniversaryCards
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class ChineseSearchTest {
    private val names = listOf("理发Day🎓", "發展", "發展", "畢業", "毕业", "頭发", "軟體", "周𫖮生日")
    private val search = ChineseSearch(names, testConverter)

    @Test
    fun matchingUsesTheNameForContextAndPreservesVocabulary() {
        fun matches(query: String) = names.filter(search.matcher(query))
        assertEquals(listOf("理发Day🎓", "頭发"), matches("髮"))
        assertEquals(listOf("發展", "發展"), matches("發"))
        assertEquals(names.take(3) + "頭发", matches("发"))
        assertEquals(listOf("理发Day🎓"), matches("理髮dAY🎓"))
        assertEquals(listOf("畢業", "毕业"), matches("畢业"))
        assertEquals(listOf("畢業", "毕业"), matches("毕業"))
        assertEquals(listOf("周𫖮生日"), matches("顗生"))
        assertEquals(emptyList<String>(), matches("软件"))
        assertEquals(names, matches(""))
    }

    @Test
    fun scriptAwareSearchRetainsFiltersAndOrder() {
        val records = names.mapIndexed { i, name ->
            AnniversaryCardData(i.toLong(), name, LocalDate.of(2026, 1, 1), "Tag", tagId = i % 2 + 1L)
        }
        assertEquals(listOf(records[4]), filterAnniversaryCards(records, setOf(1L), "畢業", search))
        assertEquals(listOf(records[3], records[4]), filterAnniversaryCards(records, emptySet(), "毕业", search))
        assertEquals(listOf(records[1], records[2]), filterAnniversaryCards(records, emptySet(), "发展", search))
        assertEquals(records, filterAnniversaryCards(records, emptySet(), "", search))
    }
}
