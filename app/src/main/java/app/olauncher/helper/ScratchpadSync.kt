package app.olauncher.helper

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract.*
import androidx.core.net.toUri
import app.olauncher.data.Prefs

/** Syncs the note with scratchpad.md in a user-picked SAF folder (e.g. an Obsidian vault). */
object ScratchpadSync {
    private const val NAME = "scratchpad.md"
    private const val OLD_NAME = "scratchpad.txt"

    private var lastSync: List<Any>? = null

    /**
     * Merges outside edits into the note and the note into the file. Any failure changes nothing more.
     * [ifChanged] is for polling: skip reading the file if neither it nor the note moved since the last sync.
     */
    fun sync(context: Context, prefs: Prefs, ifChanged: Boolean = false) {
        runCatching {
            if (prefs.syncFolderUri.isEmpty()) return
            val tree = prefs.syncFolderUri.toUri()
            val resolver = context.contentResolver
            val parent = getTreeDocumentId(tree)
            val files = mutableMapOf<String, Uri>()
            var modified = 0L
            var size = 0L
            fun state() = listOf(
                prefs.syncFolderUri,
                modified,
                size,
                prefs.scratchpadText
            )
            // A failed listing must abort: it would otherwise look like a missing file.
            resolver.query(
                buildChildDocumentsUriUsingTree(tree, parent),
                arrayOf(
                    Document.COLUMN_DOCUMENT_ID,
                    Document.COLUMN_DISPLAY_NAME,
                    Document.COLUMN_LAST_MODIFIED,
                    Document.COLUMN_SIZE
                ),
                null,
                null,
                null
            )!!.use {
                while (it.moveToNext()) {
                    val name = it.getString(1).lowercase()
                    files[name] = buildDocumentUriUsingTree(tree, it.getString(0))
                    if (name == NAME) {
                        modified = it.getLong(2)
                        size = it.getLong(3)
                    }
                }
            }
            // ponytail: a same-size edit within the storage's time step waits for the next resume or pause
            if (ifChanged && modified > 0 && state() == lastSync) return
            fun read(uri: Uri) = resolver.openInputStream(uri)!!.use { it.readBytes() }

            // Lower-case keys: storage ignores case, so a re-cased "Scratchpad.md" is still the note.
            var uri = files[NAME] ?: files[OLD_NAME]?.let { renameDocument(resolver, it, NAME) }
            val phone = prefs.scratchpadText
            val result =
                NoteSync.resolve(prefs.syncBase, uri?.let(::read), prefs.syncWriting, phone)
                    ?: return
            if (result.text != phone || result.write != prefs.syncWriting) {
                prefs.commitNote(result.text, result.write)
            }
            result.write?.let { text ->
                // octet-stream: any text/* type makes the provider append its own extension (scratchpad.md.txt)
                val target = uri
                    ?: createDocument(
                        resolver,
                        buildDocumentUriUsingTree(tree, parent),
                        "application/octet-stream",
                        NAME
                    )!!
                resolver.openOutputStream(target, "wt")!!.use { it.write(text.toByteArray()) }
                if (!read(target).contentEquals(text.toByteArray())) return
                uri = target
            }
            prefs.syncBase = result.base
            prefs.syncWriting = null
            lastSync = state()
        }
    }
}
