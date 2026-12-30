package app.olauncher.ui

import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.navigation.findNavController
import androidx.recyclerview.widget.RecyclerView
import app.olauncher.MainActivity
import app.olauncher.R
import app.olauncher.data.Prefs
import app.olauncher.helper.NoteTool
import app.olauncher.helper.NoteTools
import org.junit.Assert.assertEquals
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

    private fun startActivity(): MainActivity {
        prefs.firstOpen = false
        prefs.launcherRestartTimestamp = System.currentTimeMillis()
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        shadowOf(Looper.getMainLooper()).idle()
        return activity
    }

    private fun toolbarWithKeyboardUp(): View {
        val activity = startActivity()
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

    @Test
    fun buttonsScrollTogetherInTheSavedOrder() {
        prefs.noteTools = "CHECKBOX,UNDO,-BOLD,CLOSE,LINK"
        val activity = startActivity()
        val expected = NoteTools.parse(prefs.noteTools).filter { it.enabled }
            .map { activity.getString(it.tool.label) }
        val buttons = activity.findViewById<ViewGroup>(R.id.formatTools).children
            .map { it.contentDescription.toString() }.toList()
        assertEquals(expected, buttons)
        val first = listOf(NoteTool.CHECKBOX, NoteTool.UNDO, NoteTool.CLOSE, NoteTool.LINK)
        assertEquals(first.map { activity.getString(it.label) }, buttons.take(4))
    }

    @Test
    fun closeLeavesTheNoteWithoutChangingIt() {
        val activity = startActivity()
        val note = activity.findViewById<EditText>(R.id.scratchpad)
        note.requestFocus()
        note.setText("- [ ] zażółć")
        assertTrue(note.isFocused)

        activity.findViewById<ViewGroup>(R.id.formatTools).children
            .first { it.contentDescription == activity.getString(R.string.format_close) }
            .performClick()
        shadowOf(Looper.getMainLooper()).idle()

        assertFalse(note.isFocused)
        assertEquals("- [ ] zażółć", note.text.toString())
    }

    @Test
    fun everyRowOfTheButtonListCanBeDragged() {
        val activity = startActivity()
        val navigation = activity.findNavController(R.id.nav_host_fragment)
        navigation.navigate(R.id.action_mainFragment_to_settingsFragment)
        shadowOf(Looper.getMainLooper()).idle()
        navigation.navigate(R.id.action_settingsFragment_to_noteToolsFragment)
        shadowOf(Looper.getMainLooper()).idle()

        val rows = activity.findViewById<RecyclerView>(R.id.noteTools).children.toList()
        assertTrue("first rows are on screen", rows.size >= 2)
        rows.forEach { assertTrue(it.findViewById<View>(R.id.handle).isVisible) }
    }
}
