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
import app.olauncher.data.MAX_HOME_APPS
import app.olauncher.data.Prefs
import app.olauncher.helper.HOME_ZONE_MAX_PERCENT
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

    /** The link coming up over an already full grid used to be squeezed to a few invisible pixels. */
    @Test
    @Config(qualifiers = "en-w411dp-h911dp-420dpi")
    fun defaultLauncherLinkKeepsItsHeightUnderAFullGrid() {
        Prefs(RuntimeEnvironment.getApplication()).apply {
            homeAppsNum = MAX_HOME_APPS
            homeZonePercent = HOME_ZONE_MAX_PERCENT
        }
        checkHint(R.id.setDefaultLauncher, firstRun = false, showLater = true)
    }

    private fun checkHint(id: Int, firstRun: Boolean, showLater: Boolean = false) {
        if (!showLater) useOtherLauncherAsDefault()
        val prefs = Prefs(RuntimeEnvironment.getApplication())
        prefs.firstOpen = false
        prefs.firstSettingsOpen = firstRun
        prefs.launcherRestartTimestamp = System.currentTimeMillis()
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        shadowOf(Looper.getMainLooper()).idle()

        val hint = activity.findViewById<View>(id)
        if (showLater) {
            assertEquals(View.GONE, hint.visibility)
            controller.pause()
            useOtherLauncherAsDefault()
            controller.resume()
            shadowOf(Looper.getMainLooper()).idle()
        }
        assertEquals(View.VISIBLE, hint.visibility)
        val minHeight = (48 * activity.resources.displayMetrics.density).toInt()
        if (id == R.id.setDefaultLauncher) {
            assertTrue("the link keeps its height, was ${hint.height}", hint.height >= minHeight)
        }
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
