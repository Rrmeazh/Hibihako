package io.hibihako.app.ui.text

import androidx.collection.MutableIntIntMap
import androidx.collection.MutableLongIntMap
import java.io.InputStream

// The four OpenCC tables map one code point to one code point, including in phrases.
// Keep the positions aligned for mixed-script search and note selections.
internal class ChineseConverter(open: (String) -> InputStream) {
    private val simplified = Dictionary("TS", open)
    private val traditional = Dictionary("ST", open)

    fun toSimplified(text: String): String = simplified.convert(text, traditional)
    fun toTraditional(text: String): String = traditional.convert(text, simplified)

    private class Dictionary(prefix: String, open: (String) -> InputStream) {
        private val characters = MutableIntIntMap()
        // One trie for all phrases. Pack the parent node and character into one edge key
        // to avoid a map per prefix. Node zero is the root.
        private val edges = MutableLongIntMap()
        private val phrases = arrayListOf<IntArray?>(null)

        init {
            fun read(table: String, add: (String, String) -> Unit) {
                open("opencc/$prefix$table.txt").bufferedReader().useLines { lines ->
                    for (line in lines) {
                        if (line.isBlank() || line.startsWith('#')) continue
                        val key = line.substringBefore('\t')
                        val value = line.substringAfter('\t').substringBefore(' ')
                        require(key.codePointCount(0, key.length) == value.codePointCount(0, value.length))
                        add(key, value)
                    }
                }
            }
            read("Characters") { key, value ->
                characters[key.codePointAt(0)] = value.codePointAt(0)
            }
            read("Phrases") { key, value ->
                var node = 0
                var offset = 0
                while (offset < key.length) {
                    val point = key.codePointAt(offset)
                    node = edges.getOrPut(edge(node, point)) {
                        phrases.add(null)
                        phrases.lastIndex
                    }
                    offset += Character.charCount(point)
                }
                phrases[node] = value.codePoints().toArray()
            }
        }

        private fun edge(node: Int, point: Int) = (node.toLong() shl 32) or point.toLong()

        private fun single(point: Int) = characters.getOrDefault(point, point)

        fun convert(text: String, reverse: Dictionary): String {
            if (text.none { it >= '\u3400' }) return text
            val input = text.codePoints().toArray()
            val output = StringBuilder(text.length)
            var start = 0
            while (start < input.size) {
                val phrase = longestMatch(input, start, reverse)
                if (phrase != null) {
                    for (point in phrase) output.appendCodePoint(point)
                    start += phrase.size
                } else {
                    output.appendCodePoint(single(input[start++]))
                }
            }
            return output.toString()
        }

        private fun longestMatch(input: IntArray, start: Int, reverse: Dictionary): IntArray? {
            var best: IntArray? = null
            var exact = 0
            var mixed = 0
            for (i in start until input.size) {
                val point = input[i]
                val source = reverse.single(point)
                val samePath = mixed == exact && source == point
                if (exact >= 0) exact = edges.getOrDefault(edge(exact, point), -1)
                if (samePath) {
                    mixed = exact
                } else if (mixed >= 0) {
                    mixed = edges.getOrDefault(edge(mixed, source), -1)
                }
                if (exact < 0 && mixed < 0) break
                val direct = if (exact < 0) null else phrases[exact]
                if (direct != null) {
                    best = direct
                } else if (mixed >= 0 && mixed != exact) {
                    // 頭发 can match 头发, but never rewrite an explicit 發 as 髮.
                    val candidate = phrases[mixed] ?: continue
                    val compatible = candidate.indices.all { j ->
                        val original = input[start + j]
                        original == candidate[j] || original == reverse.single(original)
                    }
                    if (compatible) best = candidate
                }
            }
            return best
        }
    }
}
