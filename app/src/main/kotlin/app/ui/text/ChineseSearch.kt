package io.hibihako.app.ui.text

// Index complete names so a partial query still benefits from the surrounding phrase.
// For example, searching 髮 should match 理发 but not 发展.
internal class ChineseSearch(names: List<String>, converter: ChineseConverter) {
    private val entries = names.distinct().associateWith { name ->
        Entry(
            name.searchPoints(),
            converter.toSimplified(name).searchPoints(),
            converter.toTraditional(name).searchPoints(),
        )
    }

    fun matcher(keyword: String): (String) -> Boolean {
        val query = keyword.searchPoints()
        return { name -> entries[name]?.matches(query) ?: name.contains(keyword, ignoreCase = true) }
    }

    private class Entry(val original: IntArray, val simplified: IntArray, val traditional: IntArray) {
        fun matches(query: IntArray): Boolean {
            for (start in 0..(original.size - query.size)) {
                val match = query.indices.all { offset ->
                    val i = start + offset
                    val point = query[offset]
                    point == original[i] || point == simplified[i] || point == traditional[i]
                }
                if (match) return true
            }
            return false
        }
    }
}

private fun String.searchPoints(): IntArray =
    codePoints().map { Character.toLowerCase(Character.toUpperCase(it)) }.toArray()
