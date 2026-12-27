package app.olauncher.helper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteSyncTest {
    private fun resolve(base: String?, file: String?, phone: String, writing: String? = null) =
        NoteSync.resolve(base, file?.toByteArray(), writing, phone)!!

    @Test fun merges() {
        assertEquals("phone", NoteSync.merge("b", "b", "phone"))
        assertEquals("mac", NoteSync.merge("b", "mac", "b"))
        assertEquals("", NoteSync.merge("b", "b", ""))
        assertEquals("", NoteSync.merge("b", "", "b"))
        assertEquals("x\nphone\nmac", NoteSync.merge("x", "x\nmac\n", "x\nphone"))
        assertEquals("phone\nmac", NoteSync.merge("", "mac", "phone"))
    }

    @Test fun repeatedLineAddedOutsideSurvives() = assertEquals(
        "Mon\n- gym!\nTue\n- gym",
        NoteSync.merge("Mon\n- gym\nTue", "Mon\n- gym\nTue\n- gym", "Mon\n- gym!\nTue")
    )

    @Test fun editOnThePhoneIsWritten() {
        val r = resolve("a", "a", "a\nphone")
        assertEquals("a\nphone", r.text)
        assertEquals("a\nphone", r.write)
        assertNull(resolve(r.base, r.write, r.text).write) // second sync is a no-op
    }

    @Test fun editOutsideArrivesWithoutAWrite() {
        val r = resolve("a", "a\nmac\n\n", "a")
        assertEquals("a\nmac\n\n", r.text)
        assertNull(r.write)
        assertEquals("a\nmac\n\n", r.base)
    }

    @Test fun pageHeadingsAreOrdinaryText() {
        val file = "a\n# Page 2\nb\n\\# Page 3"
        val first = resolve(null, file, "")
        assertEquals(file, first.text)
        assertNull(first.write)
        assertEquals(
            "a\n# Page 2\nmac",
            resolve("a\n# Page 2\nb", "a\n# Page 2\nmac", "a\n# Page 2\nb").text
        )
    }

    @Test fun missingFileIsRecreatedNotObeyed() {
        val r = resolve("a", null, "a")
        assertEquals("a", r.text)
        assertEquals("a", r.write)
    }

    @Test fun emptiedOutside() = assertEquals("", resolve("a", "", "a").text)

    @Test fun tornWriteIsRedone() {
        val writing = "a é\nb"
        for (cut in listOf(0, 3, 5)) { // 3 is inside é
            val r = NoteSync.resolve("a", writing.toByteArray().copyOf(cut), writing, "a é\nb")!!
            assertEquals("a é\nb", r.text)
            assertEquals(writing, r.write)
        }
        assertNull(resolve("a", writing, "a é\nb", writing).write) // complete write
    }

    @Test fun unreadableFileChangesNothing() =
        assertNull(NoteSync.resolve("a", byteArrayOf(-1, -2), null, "a"))

    // Killed after the file was written but before the sync was confirmed, then edited again.
    @Test fun unconfirmedWriteIsTheBase() {
        val r = resolve("old", "new", "newer", writing = "new")
        assertEquals("newer", r.text)
        assertEquals("newer", r.write)
    }

    @Test fun nothingTypedIsLost() {
        val lines = listOf("", "a", "b", "# Page 2", "\\# Page 3", "# x", "```", "%%", "é\r")
        val rnd = java.util.Random(1)
        fun note() = List(rnd.nextInt(6)) { lines[rnd.nextInt(lines.size)] }.joinToString("\n")
        repeat(5_000) {
            val phone = note()
            val mac = note()
            val old = note()
            val r = resolve(old, mac, phone)
            if (phone == old) {
                assertEquals(mac, r.text)
            } else {
                assertTrue(r.text.startsWith(phone))
            }
            assertNull(resolve(r.base, r.base, r.text).write)
        }
    }
}
