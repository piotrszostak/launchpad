package app.olauncher.helper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val STORAGE = "com.android.externalstorage.documents"

class SyncFolderNameTest {
    @Test
    fun `a folder on the phone goes by its last part`() {
        assertEquals("Notatki", syncFolderName(STORAGE, "primary:Documents/Notatki"))
        assertEquals("Notatki", syncFolderName(STORAGE, "1A2B-3C4D:Notatki"))
    }

    @Test
    fun `the top of the storage has no name`() = assertNull(syncFolderName(STORAGE, "primary:"))

    @Test
    fun `other apps' folder ids are not names`() =
        assertNull(syncFolderName("com.example.cloud", "acc=1;doc=encoded=x/y"))
}
