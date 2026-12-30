package app.olauncher.helper

import app.olauncher.R

/** Buttons of the note's toolbar, in the default order. The names are saved in the settings: don't rename them. */
enum class NoteTool(val label: Int, val icon: Int) {
    CLOSE(R.string.format_close, R.drawable.ic_format_close),
    UNDO(R.string.format_undo, R.drawable.ic_format_undo),
    CHECKBOX(R.string.format_checkbox, R.drawable.ic_format_checkbox),
    BULLET(R.string.format_bullet, R.drawable.ic_format_bullet),
    LINE_UP(R.string.format_line_up, R.drawable.ic_format_line_up),
    LINE_DOWN(R.string.format_line_down, R.drawable.ic_format_line_down),
    INDENT(R.string.format_indent, R.drawable.ic_format_indent),
    OUTDENT(R.string.format_outdent, R.drawable.ic_format_outdent),
    DELETE_LINE(R.string.format_delete_line, R.drawable.ic_format_delete_line),
    PASTE(android.R.string.paste, R.drawable.ic_format_paste),
    BOLD(R.string.format_bold, R.drawable.ic_format_bold),
    ITALIC(R.string.format_italic, R.drawable.ic_format_italic),
    LINK(R.string.format_link, R.drawable.ic_format_link),
    CLEAR_DONE(R.string.format_clear_done, R.drawable.ic_format_clear_done)
}

/** Order and visibility of the toolbar buttons, saved as "UNDO,-PASTE,LINK" (minus: switched off). */
object NoteTools {
    data class Item(val tool: NoteTool, val enabled: Boolean)

    /**
     * Buttons missing from [saved] (added in an update) go last, switched on. Only the close button
     * goes first, where the default order has it.
     */
    fun parse(saved: String): List<Item> {
        val items = saved.split(',').mapNotNull { entry ->
            NoteTool.entries.find { it.name == entry.removePrefix("-") }
                ?.let { Item(it, !entry.startsWith("-")) }
        }
        val close = Item(NoteTool.CLOSE, true)
        val start = if (items.any { it.tool == NoteTool.CLOSE }) items else listOf(close) + items
        return (start + NoteTool.entries.map { Item(it, true) }).distinctBy { it.tool }
    }

    fun format(items: List<Item>): String =
        items.joinToString(",") { if (it.enabled) it.tool.name else "-${it.tool.name}" }
}
