package app.olauncher.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

/** A dialog left over the home screen would call back into the destroyed view and crash. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DialogsCloseWithScreenTest {

    class Screen : Fragment() {
        override fun onCreateView(
            inflater: LayoutInflater,
            container: ViewGroup?,
            savedInstanceState: Bundle?
        ): View = View(requireContext())
    }

    @Test
    fun colorPickerClosesWithScreen() = assertClosesWithScreen {
        showColorPicker(initial = 0, default = 0) {}
    }

    @Test
    fun choicesCloseWithScreen() = assertClosesWithScreen {
        showChoices("title", listOf("a", "b"), checked = 0) {}
    }

    private fun assertClosesWithScreen(open: Fragment.() -> Unit) {
        val controller = Robolectric.buildActivity(FragmentActivity::class.java)
        controller.get().setTheme(androidx.appcompat.R.style.Theme_AppCompat)
        val manager = controller.setup().get().supportFragmentManager
        val screen = Screen()
        manager.beginTransaction().add(android.R.id.content, screen).commitNow()

        screen.open()
        val dialog = ShadowDialog.getLatestDialog()
        assertTrue(dialog.isShowing)

        manager.beginTransaction().remove(screen).commitNow()
        assertFalse(dialog.isShowing)
    }
}
