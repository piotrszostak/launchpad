package app.olauncher.helper

/** Merge of the note with its synced file. Pure. */
object NoteSync {
    /** [write] is null when the file needs no change; [base] is the file's content once synced. */
    class Resolved(val text: String, val write: String?, val base: String)

    /** Three-way merge. Both changed: the phone's text stays, the file's new lines are appended. */
    fun merge(base: String, file: String, phone: String): String {
        if (file == phone || file == base) return phone
        if (phone == base) return file
        // Counted, not a set: a second "- gym" added outside is new even though one is already there.
        fun counts(text: String) = text.split("\n").groupingBy { it }.eachCount()
        val known = counts(base).toMutableMap()
        counts(phone).forEach { (line, n) -> known[line] = maxOf(n, known[line] ?: 0) }
        val added = file.split("\n").filter { line ->
            val left = known[line] ?: 0
            if (left > 0) known[line] = left - 1
            left == 0 && line.isNotBlank()
        }.joinToString("\n")
        return when {
            added.isEmpty() -> phone
            phone.isEmpty() || phone.endsWith("\n") -> phone + added
            else -> "$phone\n$added"
        }
    }

    /**
     * Null = unreadable file, change nothing. [file] null means missing. [writing] is a write that was
     * never confirmed.
     */
    fun resolve(base: String?, file: ByteArray?, writing: String?, phone: String): Resolved? {
        // A strict prefix of what we were writing is our own cut-off write, not an edit.
        val torn = writing != null && file != null && writing.encodeToByteArray().let { full ->
            file.size < full.size && file.indices.all { file[it] == full[it] }
        }
        // A write that landed but was never confirmed is what the file last held: it's the base.
        val landed =
            writing != null && file != null && writing.encodeToByteArray().contentEquals(file)
        val known = (if (landed) writing else base).orEmpty()
        val inFile = when {
            torn -> known

            file == null -> null

            else -> file.decodeToString().takeIf { it.encodeToByteArray().contentEquals(file) }
                ?: return null
        }
        val text = if (inFile == null) phone else merge(known, inFile, phone)
        return Resolved(text, text.takeIf { torn || it != inFile }, text)
    }
}
