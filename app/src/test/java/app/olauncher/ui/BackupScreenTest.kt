package app.olauncher.ui

import android.app.Activity
import android.content.DialogInterface
import android.content.Intent
import android.net.Uri
import android.os.Looper
import android.view.View
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import androidx.navigation.findNavController
import app.olauncher.MainActivity
import app.olauncher.R
import app.olauncher.data.Prefs
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowToast

/** Backup and restore the way the user does it: rows in the settings, the file picker, the question. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupScreenTest {
    @get:Rule
    val freshViewModels = FreshViewModels()

    @get:Rule
    val folder = TemporaryFolder()

    private val prefs by lazy { Prefs(RuntimeEnvironment.getApplication()) }
    private lateinit var controller: ActivityController<MainActivity>
    private val activity get() = controller.get()

    @Before
    fun openSettings() {
        prefs.firstOpen = false
        prefs.launcherRestartTimestamp = System.currentTimeMillis()
        prefs.scratchpadText = "- [ ] zażółć"
        prefs.homeAppsNum = 10
        prefs.swipeLeftRecents = true
        controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        activity.findNavController(R.id.nav_host_fragment)
            .navigate(R.id.action_mainFragment_to_settingsFragment)
        idle()
    }

    @Test
    fun fullBackupBringsBackNoteAndSettings() {
        val file = folder.newFile("backup.json")
        pick(R.id.backupScratchpad, file)

        prefs.homeAppsNum = 4
        prefs.swipeLeftRecents = false
        val other = folder.newFile("other.md").apply { writeText("other") }
        pick(R.id.restoreScratchpad, other)
        confirm()
        assertEquals("other", prefs.scratchpadText)
        assertEquals("a plain note leaves the settings alone", 4, prefs.homeAppsNum)

        pick(R.id.restoreScratchpad, file)
        confirm()
        assertEquals("- [ ] zażółć", prefs.scratchpadText)
        assertEquals(10, prefs.homeAppsNum)
        assertEquals(true, prefs.swipeLeftRecents)

        activity.onBackPressedDispatcher.onBackPressed()
        idle()
        assertEquals(
            "the home screen shows the restored note",
            "- [ ] zażółć",
            activity.findViewById<EditText>(R.id.scratchpad).text.toString()
        )
    }

    @Test
    fun unreadableFileChangesNothing() {
        val image = folder.newFile("image.png")
        image.writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0, 0xFF.toByte()))
        pick(R.id.restoreScratchpad, image)

        assertNull(ShadowDialog.getLatestDialog())
        assertEquals(
            activity.getString(R.string.restore_failed),
            ShadowToast.getTextOfLatestToast()
        )
        assertEquals("- [ ] zażółć", prefs.scratchpadText)
        assertEquals(10, prefs.homeAppsNum)
    }

    private fun pick(row: Int, file: File) {
        activity.findViewById<View>(row).performClick()
        val request = shadowOf(activity).nextStartedActivityForResult
        shadowOf(activity).receiveResult(
            request.intent,
            Activity.RESULT_OK,
            Intent().setData(Uri.fromFile(file))
        )
        idle()
    }

    private fun confirm() {
        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick()
        idle()
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()
}
