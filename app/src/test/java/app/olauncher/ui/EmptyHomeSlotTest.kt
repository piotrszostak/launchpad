package app.olauncher.ui

import android.os.Looper
import android.view.View
import androidx.appcompat.widget.SearchView
import androidx.navigation.findNavController
import app.olauncher.MainActivity
import app.olauncher.R
import app.olauncher.data.Prefs
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** A tap on an empty place on the home screen opens the list to choose an app for it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class EmptyHomeSlotTest {
    @get:Rule
    val freshViewModels = FreshViewModels()

    @Test
    fun tapOnAnEmptySlotOpensTheAppChoice() {
        val prefs = Prefs(RuntimeEnvironment.getApplication())
        prefs.firstOpen = false
        prefs.launcherRestartTimestamp = System.currentTimeMillis()
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        shadowOf(Looper.getMainLooper()).idle()

        activity.findViewById<View>(R.id.homeApp2).performClick()
        shadowOf(Looper.getMainLooper()).idle()

        val nav = activity.findNavController(R.id.nav_host_fragment)
        assertEquals(R.id.appListFragment, nav.currentDestination?.id)
        val search = activity.findViewById<SearchView>(R.id.search)
        assertEquals(activity.getString(R.string.choose_app), search.queryHint.toString())
    }
}
