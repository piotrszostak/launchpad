package app.olauncher.helper

import org.junit.Assert.assertEquals
import org.junit.Test

class HiddenAppsTest {
    @Test fun oldEntryGetsUserInTheFormatUsedByTheAppList() {
        assertEquals(
            setOf("com.example.app|UserHandle{0}"),
            hiddenAppsWithUser(setOf("com.example.app"), "UserHandle{0}")
        )
    }

    @Test fun entryWithUserStaysAsItIs() {
        assertEquals(
            setOf("com.example.app|UserHandle{10}"),
            hiddenAppsWithUser(setOf("com.example.app|UserHandle{10}"), "UserHandle{0}")
        )
    }
}
