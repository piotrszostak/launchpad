package app.olauncher.helper

import org.junit.Assert.assertEquals
import org.junit.Test

class NoteToolsTest {
    private val default = listOf(
        "CLOSE", "UNDO", "CHECKBOX", "BULLET", "LINE_UP", "LINE_DOWN", "INDENT", "OUTDENT",
        "DELETE_LINE", "PASTE", "BOLD", "ITALIC", "LINK", "CLEAR_DONE"
    )

    // Saved before the close button existed. Users have lists like this one: don't change it.
    private val savedWithoutClose = "UNDO,CHECKBOX,BULLET,LINE_UP,LINE_DOWN,INDENT,-OUTDENT," +
        "DELETE_LINE,PASTE,-BOLD,-ITALIC,-LINK,-CLEAR_DONE"

    @Test
    fun `nothing saved shows every button in the default order`() {
        val tools = NoteTools.parse("")
        assertEquals(default, tools.map { it.tool.name })
        assertEquals(emptyList<NoteTool>(), tools.filterNot { it.enabled }.map { it.tool })
    }

    @Test
    fun `saved order and switched off buttons come back`() {
        val tools = NoteTools.parse("CLOSE,-UNDO,LINK,-BOLD,CHECKBOX")
        val saved = listOf("CLOSE", "UNDO", "LINK", "BOLD", "CHECKBOX")
        assertEquals(saved, tools.take(5).map { it.tool.name })
        assertEquals(listOf("UNDO", "BOLD"), tools.filterNot { it.enabled }.map { it.tool.name })
        assertEquals(default.sorted(), tools.map { it.tool.name }.sorted())
    }

    @Test
    fun `unknown or repeated names are skipped and missing buttons go last`() {
        val tools = NoteTools.parse("CLOSE,LINK,FUTURE,LINK,,UNDO")
        val expected = listOf("CLOSE", "LINK", "UNDO", "CHECKBOX", "BULLET")
        assertEquals(expected, tools.take(5).map { it.tool.name })
        assertEquals(default.size, tools.size)
    }

    @Test
    fun `list saved before the close button gets it first and switched on`() {
        assertEquals(
            "CLOSE,$savedWithoutClose",
            NoteTools.format(NoteTools.parse(savedWithoutClose))
        )
    }

    @Test
    fun `undo and close stay where they were saved`() {
        val tools = NoteTools.parse("CHECKBOX,UNDO,LINK,CLOSE,PASTE")
        val expected = listOf("CHECKBOX", "UNDO", "LINK", "CLOSE", "PASTE")
        assertEquals(expected, tools.take(5).map { it.tool.name })
    }

    @Test
    fun `switched off close stays switched off in its place`() {
        val tools = NoteTools.parse("UNDO,-CLOSE,LINK")
        assertEquals(NoteTools.Item(NoteTool.CLOSE, false), tools[1])
        assertEquals(1, tools.count { it.tool == NoteTool.CLOSE })
    }

    @Test
    fun `saving and reading again changes nothing`() {
        listOf("", savedWithoutClose, "CHECKBOX,UNDO,-CLOSE,-LINK").forEach { saved ->
            val tools = NoteTools.parse(saved)
            assertEquals(tools, NoteTools.parse(NoteTools.format(tools)))
        }
    }

    @Test
    fun `list is saved as names with a minus for switched off`() {
        val tools = listOf(
            NoteTools.Item(NoteTool.UNDO, true),
            NoteTools.Item(NoteTool.PASTE, false),
            NoteTools.Item(NoteTool.LINK, true)
        )
        assertEquals("UNDO,-PASTE,LINK", NoteTools.format(tools))
    }
}
