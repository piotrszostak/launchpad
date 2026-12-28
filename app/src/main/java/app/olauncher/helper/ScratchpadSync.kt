package app.olauncher.helper

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract.*
import android.util.Log
import androidx.core.net.toUri
import app.olauncher.data.Prefs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The step at which a sync failed. */
enum class SyncError { NO_ACCESS, UNREADABLE, WRITE_FAILED }

sealed interface SyncResult {
    data object Done : SyncResult

    /** Another sync was running; says nothing about the folder. */
    data object Skipped : SyncResult
    data class Failed(val error: SyncError) : SyncResult
}

/** A name to show for a picked folder; null when its id isn't a path or it's the top of the storage. */
fun syncFolderName(authority: String?, documentId: String): String? =
    documentId.substringAfter(':').substringAfterLast('/')
        .takeIf { authority == "com.android.externalstorage.documents" && it.isNotEmpty() }

/** Syncs the note with scratchpad.md in a user-picked SAF folder (e.g. an Obsidian vault). */
object ScratchpadSync {
    private const val NAME = "scratchpad.md"
    private const val OLD_NAME = "scratchpad.txt"

    /** One sync at a time, and none across a change of folder: its base must not reach the new one. */
    private val running = Mutex()
    private var lastSync: List<Any>? = null

    suspend fun changeFolder(prefs: Prefs, uri: String) = running.withLock {
        prefs.syncFolderUri = uri
        prefs.resetSync()
    }

    /**
     * Merges outside edits into the note and the note into the file. Any failure changes nothing more.
     * [ifChanged] is for polling: skip reading the file if neither it nor the note moved since the last sync.
     * Files are handled off the main thread, so the note can change meanwhile: [note] is read once, on
     * the main thread, and [onMerged] gets that text and the merged one there, before the file is written.
     */
    suspend fun sync(
        context: Context,
        prefs: Prefs,
        ifChanged: Boolean,
        note: () -> String,
        onMerged: (before: String, merged: String) -> Unit
    ): SyncResult {
        if (ifChanged && running.isLocked) return SyncResult.Skipped
        return running.withLock {
            val phone = withContext(Dispatchers.Main.immediate) { note() }
            withContext(Dispatchers.IO) { syncFile(context, prefs, ifChanged, phone, onMerged) }
        }
    }

    private suspend fun syncFile(
        context: Context,
        prefs: Prefs,
        ifChanged: Boolean,
        phone: String,
        onMerged: (before: String, merged: String) -> Unit
    ): SyncResult {
        var step = SyncError.NO_ACCESS
        try {
            if (prefs.syncFolderUri.isEmpty()) return SyncResult.Done
            val tree = prefs.syncFolderUri.toUri()
            val resolver = context.contentResolver
            val parent = getTreeDocumentId(tree)
            val files = mutableMapOf<String, Uri>()
            var modified = 0L
            var size = 0L
            fun state(text: String) = listOf(prefs.syncFolderUri, modified, size, text)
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
            if (ifChanged && modified > 0 && state(phone) == lastSync) return SyncResult.Done
            fun read(uri: Uri) = resolver.openInputStream(uri)!!.use { it.readBytes() }

            // Lower-case keys: storage ignores case, so a re-cased "Scratchpad.md" is still the note.
            step = SyncError.WRITE_FAILED
            var uri = files[NAME] ?: files[OLD_NAME]?.let { renameDocument(resolver, it, NAME) }
            step = SyncError.UNREADABLE
            val result =
                NoteSync.resolve(prefs.syncBase, uri?.let(::read), prefs.syncWriting, phone)
                    ?: return SyncResult.Failed(step)
            step = SyncError.WRITE_FAILED
            if (result.text != phone) {
                withContext(Dispatchers.Main.immediate) { onMerged(phone, result.text) }
            }
            if (result.text != phone || result.write != prefs.syncWriting) {
                prefs.commitSyncWriting(result.write)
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
                if (!read(target).contentEquals(text.toByteArray())) {
                    return SyncResult.Failed(step)
                }
                uri = target
            }
            prefs.syncBase = result.base
            prefs.syncWriting = null
            lastSync = state(result.text)
            return SyncResult.Done
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Providers belong to other apps and may throw anything.
            // One line, no stack trace: polling repeats it every few seconds.
            Log.w("ScratchpadSync", "Sync failed: $step ($e)")
            return SyncResult.Failed(step)
        }
    }
}
