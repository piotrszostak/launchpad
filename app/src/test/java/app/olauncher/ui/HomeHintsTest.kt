package app.olauncher.ui

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Rect
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import app.olauncher.MainActivity
import app.olauncher.R
import app.olauncher.data.Prefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The first-run tips and the "set as default" link never cover the apps on the home screen. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // real text heights
@Config(sdk = [35], qualifiers = "pl-w411dp-h914dp-xxhdpi")
class HomeHintsTest {
    @get:Rule
    val freshViewModels = FreshViewModels()

    @Test
    fun tipsSitUnderTheApps() = checkHint(R.id.firstRunTips, firstRun = true)

    @Test
    fun defaultLauncherLinkSitsUnderTheApps() = checkHint(R.id.setDefaultLauncher, firstRun = false)

    private fun checkHint(id: Int, firstRun: Boolean) {
        useOtherLauncherAsDefault()
        val prefs = Prefs(RuntimeEnvironment.getApplication())
        prefs.firstOpen = false
        prefs.firstSettingsOpen = firstRun
        prefs.launcherRestartTimestamp = System.currentTimeMillis()
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        shadowOf(Looper.getMainLooper()).idle()

        val hint = activity.findViewById<View>(id)
        assertEquals(View.VISIBLE, hint.visibility)
        val lastApp = activity.findViewById<View>(R.id.homeApp3)
        assertEquals(View.VISIBLE, lastApp.visibility)
        val root = activity.findViewById<ViewGroup>(R.id.mainLayout)
        assertTrue(
            "the hint starts under the last app",
            top(root, hint) >= top(root, lastApp) + lastApp.height
        )
        assertTrue("the hint fits on the screen", top(root, hint) + hint.height <= root.height)
    }

    private fun useOtherLauncherAsDefault() {
        val packages = shadowOf(RuntimeEnvironment.getApplication().packageManager)
        val home = ComponentName("other.launcher", "other.launcher.Home")
        packages.addActivityIfNotPresent(home)
        packages.addIntentFilterForActivity(
            home,
            IntentFilter(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                addCategory(Intent.CATEGORY_DEFAULT)
                priority = 1
            }
        )
    }

    private fun top(root: ViewGroup, view: View): Int =
        Rect().also { root.offsetDescendantRectToMyCoords(view, it) }.top
}
