package app.olauncher.helper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NoteHistoryTest {
    private val history = NoteHistory()
    private var text = ""

    private fun replace(start: Int, end: Int, new: String) {
        history.record(start, text.substring(start, end), new)
        text = text.replaceRange(start, end, new)
    }

    private fun type(keys: String) = keys.forEach { replace(text.length, text.length, "$it") }

    private fun undo(): String? {
        val edit = history.undo() ?: return null
        text = text.replaceRange(edit.start, edit.end, edit.replacement)
        return StringBuilder(text).insert(edit.selectionStart, '|').toString()
    }

    @Test
    fun `typing is undone word by word`() {
        type("milk and eggs")
        assertEquals("milk and |", undo())
        assertEquals("milk |", undo())
        assertEquals("|", undo())
        assertNull(undo())
    }

    @Test
    fun `keyboard that rewrites the whole word on every key still makes one step`() {
        type("a ")
        replace(2, 2, "m")
        replace(2, 3, "mi")
        replace(2, 4, "mil")
        replace(2, 5, "mil") // the keyboard only confirms the word
        assertEquals("a |", undo())
    }

    @Test
    fun `deleting backwards comes back word by word`() {
        type("one two")
        while (text.isNotEmpty()) replace(text.length - 1, text.length, "")
        assertEquals("one |", undo())
        assertEquals("one two|", undo())
    }

    @Test
    fun `list marker added after enter is undone before the newline`() {
        type("- a\n")
        replace(4, 4, "- ")
        assertEquals("- a\n|", undo())
    }

    @Test
    fun `each button press is its own step`() {
        type("x")
        repeat(2) {
            history.split()
            replace(0, 0, "  ")
            history.split()
        }
        assertEquals("|  x", undo())
        assertEquals("|x", undo())
        assertEquals("|", undo())
    }

    @Test
    fun `replaced text comes back`() {
        type("teh")
        replace(0, 3, "the")
        assertEquals("teh|", undo())
    }

    @Test
    fun `typing elsewhere starts a new step`() {
        type("bc")
        replace(0, 0, "a")
        assertEquals("|bc", undo())
    }

    @Test
    fun `cleared history has nothing to undo`() {
        type("a")
        history.clear()
        assertNull(undo())
    }
}
