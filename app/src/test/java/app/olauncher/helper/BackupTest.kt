package app.olauncher.helper

import java.util.Calendar
import java.util.GregorianCalendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupTest {
    @Test
    fun roundTripKeepsTypes() {
        val settings = mapOf(
            "FIRST_OPEN" to false,
            "HOME_APPS_NUM" to 4,
            "FIRST_OPEN_TIME" to 1_700_000_000_000L,
            "TEXT_SIZE_SCALE" to 1.1f,
            "APP_NAME_1" to "Notes",
            "HIDDEN_APPS" to setOf("a|0", "b|0")
        )
        val note = "# todo\n- [ ] milk"
        val data = Backup.decode(Backup.encode(settings, note))!!
        assertEquals(settings, data.settings)
        assertEquals(note, data.note)
    }

    @Test
    fun oldSinglePageBackupStillRestores() {
        val old = """{"format":"scratchpad-launcher-backup","version":1,
            "scratchpad":"note","settings":{}}"""
        assertEquals("note", Backup.decode(old)!!.note)
    }

    @Test
    fun oldBackupWithPagesRestoresTheFirstOne() {
        val old = """{"format":"scratchpad-launcher-backup","version":1,"scratchpad":"one",
            "pages":["one","two"],"settings":{"HOME_PAGES":["i",2]}}"""
        val data = Backup.decode(old)!!
        assertEquals("one", data.note)
        assertEquals(mapOf("HOME_PAGES" to 2), data.settings)
    }

    @Test
    fun fileNameCarriesTheDay() {
        val day = GregorianCalendar(2026, Calendar.JANUARY, 5).time
        assertEquals("launchpad-backup-2026-01-05.json", Backup.fileName(day))
    }

    @Test
    fun plainNoteIsNotABackup() {
        assertNull(Backup.decode("just a note"))
        assertNull(Backup.decode("{\"some\": \"json note\"}"))
    }
}
