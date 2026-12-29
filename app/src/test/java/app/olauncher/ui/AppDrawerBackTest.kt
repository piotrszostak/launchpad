package app.olauncher.ui

import android.os.Looper
import android.view.KeyEvent
import android.view.View
import androidx.navigation.NavController
import androidx.navigation.findNavController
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

/** With the keyboard already hidden, a single Back leaves the app list even if the search field has focus. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AppDrawerBackTest {
    @get:Rule
    val freshViewModels = FreshViewModels()

    @Test
    fun backLeavesTheListWhenOnlyTheCursorIsLeft() = checkBack()

    @Test
    @Config(qualifiers = "land")
    fun backLeavesTheListInLandscapeToo() = checkBack()

    private fun checkBack() {
        val prefs = Prefs(RuntimeEnvironment.getApplication())
        prefs.firstOpen = false
        prefs.launcherRestartTimestamp = System.currentTimeMillis()
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val nav: NavController = activity.findNavController(R.id.nav_host_fragment)
        nav.navigate(R.id.action_mainFragment_to_appListFragment)
        idle()
        val field = activity.findViewById<View>(R.id.search_src_text)
        field.requestFocus()
        assertTrue("the search field has focus", field.hasFocus())

        pressBack(activity)

        assertEquals(R.id.mainFragment, nav.currentDestination?.id)
    }

    /** The order the system uses: views get the key before the keyboard does, the activity last. */
    private fun pressBack(activity: MainActivity) {
        for (action in listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)) {
            val event = KeyEvent(action, KeyEvent.KEYCODE_BACK)
            if (!activity.window.decorView.dispatchKeyEventPreIme(event)) {
                activity.dispatchKeyEvent(event)
            }
        }
        idle()
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()
}
