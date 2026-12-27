package app.olauncher.helper

import org.junit.Assert.assertEquals
import org.junit.Test

class NoteToolsTest {
    private val default = listOf(
        "UNDO", "CHECKBOX", "BULLET", "LINE_UP", "LINE_DOWN", "INDENT", "OUTDENT",
        "DELETE_LINE", "PASTE", "BOLD", "ITALIC", "LINK", "CLEAR_DONE"
    )

    @Test
    fun `nothing saved shows every button in the default order`() {
        val tools = NoteTools.parse("")
        assertEquals(default, tools.map { it.tool.name })
        assertEquals(emptyList<NoteTool>(), tools.filterNot { it.enabled }.map { it.tool })
    }

    @Test
    fun `saved order and switched off buttons come back`() {
        val tools = NoteTools.parse("-UNDO,LINK,-BOLD,CHECKBOX")
        assertEquals(listOf("UNDO", "LINK", "BOLD", "CHECKBOX"), tools.take(4).map { it.tool.name })
        assertEquals(listOf("UNDO", "BOLD"), tools.filterNot { it.enabled }.map { it.tool.name })
        assertEquals(default.sorted(), tools.map { it.tool.name }.sorted())
    }

    @Test
    fun `undo stays first and unknown or repeated names are skipped`() {
        val tools = NoteTools.parse("LINK,FUTURE,LINK,,UNDO")
        assertEquals(listOf("UNDO", "LINK", "CHECKBOX"), tools.take(3).map { it.tool.name })
        assertEquals(default.size, tools.size)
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
