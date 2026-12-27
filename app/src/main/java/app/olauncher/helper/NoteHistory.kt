package app.olauncher.helper

/**
 * Undo steps of the note: a word typed or deleted, or one button press. The text field's own history
 * joins everything typed in one go, so a single undo could empty the note.
 */
class NoteHistory {
    private class Step(val start: Int, val removed: String, val inserted: String)

    private val steps = ArrayDeque<Step>()
    private var joinNext = false

    /** Notes that [removed] at [start] was replaced with [inserted]. */
    fun record(start: Int, removed: String, inserted: String) {
        if (removed == inserted) return
        // Keyboards rewrite the whole word on every key: keep only what really changed.
        val prefix = removed.commonPrefixWith(inserted).length
        val suffix = removed.drop(prefix).commonSuffixWith(inserted.drop(prefix)).length
        val step = Step(
            start + prefix,
            removed.substring(prefix, removed.length - suffix),
            inserted.substring(prefix, inserted.length - suffix)
        )
        val joined = if (joinNext) steps.lastOrNull()?.let { join(it, step) } else null
        if (joined != null) steps.removeLast()
        steps.addLast(joined ?: step)
        if (steps.size > MAX_STEPS) steps.removeFirst()
        joinNext = true
    }

    /** The next change starts a new step. */
    fun split() {
        joinNext = false
    }

    fun clear() {
        steps.clear()
        split()
    }

    /** The edit that takes back the last step; null when there is nothing left. */
    fun undo(): MarkdownEdit? {
        split()
        val step = steps.removeLastOrNull() ?: return null
        val cursor = step.start + step.removed.length
        return MarkdownEdit(
            step.start,
            step.start + step.inserted.length,
            step.removed,
            cursor,
            cursor
        )
    }

    private fun join(last: Step, next: Step): Step? = when {
        last.removed.isEmpty() && next.removed.isEmpty() &&
            next.start == last.start + last.inserted.length &&
            !startsWord(last.inserted, next.inserted) ->
            Step(last.start, "", last.inserted + next.inserted)

        last.inserted.isEmpty() && next.inserted.isEmpty() &&
            next.start + next.removed.length == last.start &&
            !startsWord(next.removed, last.removed) ->
            Step(next.start, next.removed + last.removed, "")

        else -> null
    }

    private fun startsWord(before: String, after: String) =
        before.last().isWhitespace() && !after.first().isWhitespace()

    private companion object {
        const val MAX_STEPS = 200
    }
}
