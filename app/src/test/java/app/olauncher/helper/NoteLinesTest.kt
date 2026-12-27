package app.olauncher.helper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NoteLinesTest {
    /** Shows the result with the selection as `|` marks, so expectations read like the note itself. */
    private fun show(source: String, edit: MarkdownEdit?): String? {
        edit ?: return null
        val text = source.replaceRange(edit.start, edit.end, edit.replacement)
        val marked = StringBuilder(text).insert(edit.selectionEnd, '|')
        if (edit.selectionStart != edit.selectionEnd) marked.insert(edit.selectionStart, '|')
        return marked.toString()
    }

    @Test
    fun `line moves up and keeps the cursor in place`() {
        assertEquals(
            "b|b\na\nc",
            show("a\nbb\nc", MarkdownFormatter.moveLines("a\nbb\nc", 3, 3, true))
        )
    }

    @Test
    fun `line moves down past the last line without a trailing newline`() {
        assertEquals("b\n|a", show("a\nb", MarkdownFormatter.moveLines("a\nb", 0, 0, false)))
    }

    @Test
    fun `selected lines move together`() {
        val source = "a\nb\nc\nd"
        assertEquals("|b\nc|\na\nd", show(source, MarkdownFormatter.moveLines(source, 2, 5, true)))
        assertEquals("a\nd\n|b\nc|", show(source, MarkdownFormatter.moveLines(source, 2, 5, false)))
    }

    @Test
    fun `selection ending with a newline does not drag the next line along`() {
        val source = "a\nb\nc"
        assertEquals("a\nc\n|b|", show(source, MarkdownFormatter.moveLines(source, 2, 4, false)))
    }

    @Test
    fun `empty last line can move up`() {
        assertEquals("|\na", show("a\n", MarkdownFormatter.moveLines("a\n", 2, 2, true)))
    }

    @Test
    fun `first line cannot move up and last cannot move down`() {
        assertNull(MarkdownFormatter.moveLines("a\nb", 1, 1, true))
        assertNull(MarkdownFormatter.moveLines("a\nb", 2, 2, false))
        assertNull(MarkdownFormatter.moveLines("", 0, 0, true))
    }

    @Test
    fun `deleted line gives its place to the next one`() {
        val source = "one\ntwo\nx"
        assertEquals("tw|o\nx", show(source, MarkdownFormatter.deleteLines(source, 2, 2)))
        assertEquals("one\nx|", show(source, MarkdownFormatter.deleteLines(source, 6, 6)))
    }

    @Test
    fun `deleting the last line moves the cursor to the line above`() {
        assertEquals("on|e", show("one\ntwo", MarkdownFormatter.deleteLines("one\ntwo", 6, 6)))
        assertEquals("|", show("only", MarkdownFormatter.deleteLines("only", 3, 3)))
    }

    @Test
    fun `all selected lines are deleted, including partly selected ones`() {
        val source = "a\nbb\ncc\nd"
        assertEquals("a\nd|", show(source, MarkdownFormatter.deleteLines(source, 3, 6)))
    }
}
