package app.olauncher.ui

import android.os.Looper
import android.view.View
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import app.olauncher.MainActivity
import app.olauncher.R
import app.olauncher.data.Prefs
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The note's toolbar comes up with the keyboard unless the user switched it off. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NoteToolbarTest {
    @get:Rule
    val freshViewModels = FreshViewModels()

    private val prefs = Prefs(RuntimeEnvironment.getApplication())

    private fun toolbarWithKeyboardUp(): View {
        prefs.firstOpen = false
        prefs.launcherRestartTimestamp = System.currentTimeMillis()
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        shadowOf(Looper.getMainLooper()).idle()

        val toolbar = activity.findViewById<View>(R.id.formatToolbar)
        assertFalse("hidden without the keyboard", toolbar.isVisible)
        val ime = WindowInsetsCompat.Type.ime()
        val keyboardUp = WindowInsetsCompat.Builder()
            .setInsets(ime, Insets.of(0, 0, 0, 300))
            .setVisible(ime, true)
            .build()
        ViewCompat.dispatchApplyWindowInsets(activity.findViewById(R.id.mainLayout), keyboardUp)
        return toolbar
    }

    @Test
    fun showsWithTheKeyboardWhenNeverConfigured() {
        assertTrue(toolbarWithKeyboardUp().isVisible)
    }

    @Test
    fun staysHiddenWhenSwitchedOff() {
        prefs.formatToolbar = false
        assertFalse(toolbarWithKeyboardUp().isVisible)
    }
}
