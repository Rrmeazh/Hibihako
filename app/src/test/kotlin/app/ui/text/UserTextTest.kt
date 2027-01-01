package io.hibihako.app.ui.text

import androidx.compose.ui.text.AnnotatedString
import io.hibihako.app.data.preferences.Appearance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UserTextTest {
    private val display = UserText(testConverter::toTraditional, listOf("学习", "學習", "毕业"))

    @Test
    fun conversionIsOptInAndDuplicateTagsRemainDistinguishable() {
        assertFalse(Appearance().convertChinese)
        assertEquals("学习", UserText.original.convert("学习"))
        assertEquals("學習", display.tags["学习"])
        assertTrue(display.needsOriginal("学习", "學習"))
        assertFalse(display.needsOriginal("學習", "學習"))
        assertFalse(display.needsOriginal("毕业", "畢業"))
    }

    @Test
    fun editingShowsTheUnmodifiedDraftAndUnfocusedNotesUseTheDisplayLanguage() {
        val note = AnnotatedString("昨天理发\n明天出发")
        assertEquals("昨天理髮\n明天出發", display.noteTransformation(false).filter(note).text.text)
        assertEquals(note, display.noteTransformation(true).filter(note).text)
        assertEquals(note, UserText.original.noteTransformation(false).filter(note).text)
        assertEquals("昨天理发\n明天出发", note.text)
    }

    @Test
    fun noteOffsetsPreserveCodePointBoundariesInBothDirections() {
        val original = "周𫖮👩🏽‍🎓㓆"
        val converted = "周顗👩🏽‍🎓𠗣"
        val transformed = display.noteTransformation(false).filter(AnnotatedString(original))
        assertEquals(converted, transformed.text.text)
        val offsets = transformed.offsetMapping
        for (i in 0..original.codePointCount(0, original.length)) {
            val from = original.offsetByCodePoints(0, i)
            val to = converted.offsetByCodePoints(0, i)
            assertEquals(to, offsets.originalToTransformed(from))
            assertEquals(from, offsets.transformedToOriginal(to))
        }
        assertTrue((0..original.length).map(offsets::originalToTransformed).zipWithNext().all { (a, b) -> a <= b })
        assertTrue((0..converted.length).map(offsets::transformedToOriginal).zipWithNext().all { (a, b) -> a <= b })
    }
}
