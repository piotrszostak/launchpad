package app.olauncher

import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.database.MatrixCursor
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import app.olauncher.data.Prefs
import app.olauncher.helper.SyncError
import java.io.File
import java.io.FileNotFoundException
import java.time.Duration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSystemClock

private const val AUTHORITY = "test.documents"

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class NoteViewModelTest {
    @get:Rule
    val disk = TemporaryFolder()
    private val main = UnconfinedTestDispatcher()
    private val app: Application = RuntimeEnvironment.getApplication()
    private val prefs = Prefs(app)
    private lateinit var folders: FolderProvider

    @Before
    fun setUp() {
        Dispatchers.setMain(main)
        folders = Robolectric.setupContentProvider(FolderProvider::class.java, AUTHORITY)
        folders.root = disk.root
        listOf("vault", "other").forEach { File(disk.root, it).mkdir() }
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `typing is saved shortly after the last character`() = runTest(main) {
        val note = NoteViewModel(app)
        note.edit("milk")
        assertEquals("", prefs.scratchpadText)
        advanceTimeBy(301)
        assertEquals("milk", prefs.scratchpadText)
    }

    @Test
    fun `leaving the screen saves at once`() = runTest(main) {
        val note = NoteViewModel(app)
        note.edit("milk")
        note.sync()
        assertEquals("milk", prefs.scratchpadText)
    }

    @Test
    fun `a restored note replaces the shown one and is saved at once`() = runTest(main) {
        val note = NoteViewModel(app)
        note.edit("milk")
        note.replace("from backup")
        assertEquals("from backup", note.text.value)
        assertEquals("from backup", prefs.scratchpadText)
    }

    @Test
    fun `the note goes to the file and outside edits come back`() = runTest(main) {
        val note = syncedNote("milk")
        assertEquals("milk", file().readText())

        file().writeText("milk\nbread")
        note.sync().join()
        assertEquals("milk\nbread", note.text.value)
        assertEquals("milk\nbread", prefs.scratchpadText)
    }

    @Test
    fun `text typed while the file is being read survives an outside edit`() = runTest(main) {
        val note = syncedNote("milk")
        file().writeText("milk\nbread")
        folders.onRead = { note.edit("milk\neggs") }
        note.sync().join()
        assertEquals("milk\neggs\nbread", note.text.value)
        assertEquals("milk\neggs\nbread", prefs.scratchpadText)

        note.sync().join()
        assertEquals("milk\neggs\nbread", file().readText())
    }

    @Test
    fun `text typed while the file is being written survives and goes out next`() = runTest(main) {
        val note = syncedNote("milk")
        note.edit("milk\neggs")
        folders.onWrite = { note.edit("milk\neggs\nbread") }
        note.sync().join()
        assertEquals("milk\neggs\nbread", note.text.value)

        note.sync(ifChanged = true).join()
        assertEquals("milk\neggs\nbread", file().readText())
        assertEquals("milk\neggs\nbread", note.text.value)
    }

    @Test
    fun `a folder picked during a sync gets the note added, not overwritten`() = runTest(main) {
        val note = syncedNote("milk")
        file("other").writeText("old list")
        note.edit("milk\neggs")
        folders.onWrite = { note.syncWith(tree("other")) }
        note.sync().join()
        note.sync().join()
        assertEquals("milk\neggs\nold list", note.text.value)
        assertEquals("milk\neggs\nold list", file("other").readText())
        assertEquals("milk\neggs", file().readText())
    }

    @Test
    fun `files are not touched on the calling thread`() = runTest(main) {
        val caller = Thread.currentThread() // the test itself may resume on another thread
        val threads = mutableSetOf<Thread>()
        folders.onQuery = { threads += Thread.currentThread() }
        syncedNote("milk")
        assertEquals(1, threads.size)
        assertNotEquals(caller, threads.single())
    }

    @Test
    fun `an unavailable folder leaves the note alone`() = runTest(main) {
        val note = syncedNote("milk")
        File(disk.root, "vault").deleteRecursively()
        note.edit("milk\neggs")
        note.sync().join()
        assertEquals("milk\neggs", note.text.value)
        assertEquals("milk\neggs", prefs.scratchpadText)
    }

    @Test
    fun `a failing sync is reported after ten seconds, not at the first failure`() = runTest(main) {
        val note = syncedNote("milk")
        File(disk.root, "vault").deleteRecursively()
        note.sync().join()
        assertNull(note.syncStatus.value.error)
        ShadowSystemClock.advanceBy(Duration.ofSeconds(9))
        note.sync(ifChanged = true).join()
        assertNull(note.syncStatus.value.error)
        ShadowSystemClock.advanceBy(Duration.ofSeconds(1))
        note.sync(ifChanged = true).join()
        assertEquals(SyncError.NO_ACCESS, note.syncStatus.value.error)
    }

    @Test
    fun `a success in between starts the ten seconds over`() = runTest(main) {
        val note = syncedNote("milk")
        val vault = File(disk.root, "vault")
        val away = File(disk.root, "away")
        vault.renameTo(away)
        note.sync().join()
        away.renameTo(vault)
        ShadowSystemClock.advanceBy(Duration.ofSeconds(9))
        note.sync(ifChanged = true).join()
        vault.renameTo(away)
        ShadowSystemClock.advanceBy(Duration.ofSeconds(9))
        note.sync().join()
        assertNull(note.syncStatus.value.error)
    }

    @Test
    fun `the error goes away once a sync succeeds`() = runTest(main) {
        val note = syncedNote("milk")
        val vault = File(disk.root, "vault")
        val away = File(disk.root, "away")
        vault.renameTo(away)
        failFor10s(note)
        assertEquals(SyncError.NO_ACCESS, note.syncStatus.value.error)
        away.renameTo(vault)
        note.sync().join()
        assertNull(note.syncStatus.value.error)
    }

    @Test
    fun `a file that is not text is unreadable and stays as it was`() = runTest(main) {
        val note = syncedNote("milk")
        val binary = byteArrayOf(0xFF.toByte(), 0xFE.toByte(), 0x00)
        file().writeBytes(binary)
        failFor10s(note)
        assertEquals(SyncError.UNREADABLE, note.syncStatus.value.error)
        assertArrayEquals(binary, file().readBytes())
        assertEquals("milk", note.text.value)
    }

    @Test
    fun `a failed write is reported as such`() = runTest(main) {
        val note = syncedNote("milk")
        note.edit("milk\neggs")
        folders.writable = false
        failFor10s(note)
        assertEquals(SyncError.WRITE_FAILED, note.syncStatus.value.error)
        assertEquals("milk\neggs", note.text.value)
    }

    @Test
    fun `a poll skipped during a sync does not clear the error`() = runTest(main) {
        val note = syncedNote("milk")
        File(disk.root, "vault").deleteRecursively()
        failFor10s(note)
        val seen = mutableListOf<SyncError?>()
        folders.onQuery = {
            note.sync(ifChanged = true)
            seen += note.syncStatus.value.error
        }
        note.sync().join()
        assertEquals(listOf<SyncError?>(SyncError.NO_ACCESS), seen)
    }

    @Test
    fun `another folder clears the error and gets its own ten seconds`() = runTest(main) {
        val note = syncedNote("milk")
        File(disk.root, "vault").deleteRecursively()
        failFor10s(note)
        note.syncWith(tree("missing")).join()
        assertNull(note.syncStatus.value.error)
        note.syncWith(tree("other")).join()
        assertEquals(SyncStatus(tree("other").toString()), note.syncStatus.value)
    }

    @Test
    fun `stopping forgets the folder and the error`() = runTest(main) {
        val note = syncedNote("milk")
        File(disk.root, "vault").deleteRecursively()
        failFor10s(note)
        note.stopSync().join()
        failFor10s(note)
        assertEquals(SyncStatus(""), note.syncStatus.value)
        assertEquals("", prefs.syncFolderUri)
    }

    private suspend fun failFor10s(note: NoteViewModel) {
        note.sync().join()
        ShadowSystemClock.advanceBy(Duration.ofSeconds(10))
        note.sync().join()
    }

    private suspend fun syncedNote(text: String) = NoteViewModel(app).also {
        it.edit(text)
        it.syncWith(tree("vault")).join()
    }

    private fun tree(name: String) = DocumentsContract.buildTreeDocumentUri(AUTHORITY, name)

    private fun file(folder: String = "vault") = File(disk.root, "$folder/scratchpad.md")
}

/** Folders on disk behind the storage API; document ids are paths. [onRead] and [onWrite] run once, mid-sync. */
class FolderProvider : ContentProvider() {
    lateinit var root: File

    @Volatile
    var onRead: (() -> Unit)? = null

    @Volatile
    var onWrite: (() -> Unit)? = null

    @Volatile
    var writable = true

    @Volatile
    var onQuery: () -> Unit = {}

    override fun onCreate() = true

    override fun query(
        uri: Uri,
        projection: Array<String>?,
        selection: String?,
        args: Array<String>?,
        order: String?
    ) = MatrixCursor(projection!!).apply {
        onQuery()
        val folder = DocumentsContract.getDocumentId(uri)
        // A folder that is gone fails instead of looking empty
        File(root, folder).listFiles()!!.forEach {
            newRow().add(Document.COLUMN_DOCUMENT_ID, "$folder/${it.name}")
                .add(Document.COLUMN_DISPLAY_NAME, it.name)
                .add(Document.COLUMN_LAST_MODIFIED, it.lastModified())
                .add(Document.COLUMN_SIZE, it.length())
        }
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val action = if (mode == "r") onRead else onWrite
        if (mode == "r") onRead = null else onWrite = null
        action?.invoke()
        if (mode != "r" && !writable) throw FileNotFoundException("read-only")
        return ParcelFileDescriptor.open(
            File(root, DocumentsContract.getDocumentId(uri)),
            ParcelFileDescriptor.parseMode(mode)
        )
    }

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        check(method == "android:createDocument") { method }
        @Suppress("DEPRECATION")
        val parent = extras!!.getParcelable<Uri>("uri")!!
        val id = DocumentsContract.getDocumentId(parent) + "/" +
            extras.getString(Document.COLUMN_DISPLAY_NAME)
        File(root, id).createNewFile()
        return Bundle().apply {
            putParcelable("uri", DocumentsContract.buildDocumentUriUsingTree(parent, id))
        }
    }

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, args: Array<String>?) = 0
    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        args: Array<String>?
    ) = 0
}
