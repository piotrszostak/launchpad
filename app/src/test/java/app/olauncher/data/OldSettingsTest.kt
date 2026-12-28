package app.olauncher.data

import app.olauncher.helper.Backup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Backups made before screen time and the recent apps column were removed still restore. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OldSettingsTest {
    private val old = """{"format":"scratchpad-launcher-backup","version":1,"scratchpad":"note",
        "settings":{
            "RECENT_APPS_COLUMN":["i",1],
            "SCREEN_TIME_VISIBLE":["b",true],
            "SCREEN_TIME_LAST_UPDATED":["l",1700000000000],
            "SCREEN_TIME_APP_PACKAGE":["s","com.example.time"],
            "SCREEN_TIME_APP_USER":["s","UserHandle{0}"],
            "SCREEN_TIME_APP_CLASS_NAME":["s","com.example.time.Main"],
            "HOME_APPS_NUM":["i",10],
            "APP_NAME_5":["s","Mail"],
            "APP_PACKAGE_5":["s","com.example.mail"],
            "SWIPE_LEFT_RECENTS":["b",true]}}"""

    @Test
    fun removedSettingsDoNotDisturbTheRest() {
        val prefs = Prefs(RuntimeEnvironment.getApplication())
        val data = Backup.decode(old)!!
        prefs.replaceSettings(data.settings)

        assertEquals("note", data.note)
        assertEquals(10, prefs.homeAppsNum)
        assertEquals("Mail", prefs.getAppName(5))
        assertEquals("com.example.mail", prefs.getAppPackage(5))
        assertTrue(prefs.swipeLeftRecents)

        prefs.updateAppActivityClassName("com.example.time", "com.example.time.Other")
        assertEquals("the old values stay as they were", data.settings, prefs.allSettings)
    }
}
