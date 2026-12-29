package app.olauncher.ui

import android.graphics.Paint
import android.graphics.Typeface
import android.os.Looper
import android.text.Spanned
import android.text.TextPaint
import android.text.style.MetricAffectingSpan
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.navigation.findNavController
import app.olauncher.MainActivity
import app.olauncher.R
import app.olauncher.data.Prefs
import app.olauncher.helper.Backup
import app.olauncher.helper.NoteFont
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/** The note font: picked in the settings, used by the note, and old choices still work. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class NoteFontTest {
    @get:Rule
    val freshViewModels = FreshViewModels()

    private val prefs by lazy { Prefs(RuntimeEnvironment.getApplication()) }
    private lateinit var controller: ActivityController<MainActivity>
    private val activity get() = controller.get()

    @Before
    fun prepare() {
        prefs.firstOpen = false
        prefs.launcherRestartTimestamp = System.currentTimeMillis()
        prefs.scratchpadText = "zażółć"
    }

    @Test
    fun listsEveryFontInItsOwnTypeface() {
        openSettings()
        val labels = openPicker()

        assertEquals(
            listOf(
                "Sans", "Serif", "Mono", "Space Grotesk", "Fraunces", "Caveat",
                "Inter", "JetBrains Mono", "Atkinson Hyperlegible"
            ),
            labels.map { it.toString() }
        )
        val looks = labels.map { look(typefaceOf(it)) }
        assertEquals("no two rows look the same: $looks", labels.size, looks.toSet().size)
    }

    @Test
    fun pickedFontIsShownInSettingsAndUsedByTheNote() {
        openSettings()
        val labels = openPicker()
        val picked = labels.indexOfFirst { it.toString() == "JetBrains Mono" }
        val expected = look(typefaceOf(labels[picked]))
        val list = (ShadowDialog.getLatestDialog() as AlertDialog).listView
        list.performItemClick(null, picked, list.getItemIdAtPosition(picked))
        idle()

        assertEquals(
            "JetBrains Mono",
            activity.findViewById<TextView>(R.id.scratchpadFont).text.toString()
        )
        activity.onBackPressedDispatcher.onBackPressed()
        idle()
        assertEquals(expected, look(noteTypeface()))
    }

    @Test
    fun choiceFromAnOldBackupStays() {
        restore("serif")
        openHome()
        assertEquals(look(Typeface.SERIF), look(noteTypeface()))
        assertNotEquals(look(Typeface.SANS_SERIF), look(noteTypeface()))
    }

    @Test
    fun unknownFontFallsBackToSans() {
        restore("font_from_the_future")
        openSettings()
        assertEquals(
            "Sans",
            activity.findViewById<TextView>(R.id.scratchpadFont).text.toString()
        )
        activity.onBackPressedDispatcher.onBackPressed()
        idle()
        assertEquals(look(Typeface.SANS_SERIF), look(noteTypeface()))
    }

    @Test
    fun boldUsesTheRealBoldCut() {
        val app = RuntimeEnvironment.getApplication()
        listOf(NoteFont.INTER, NoteFont.ATKINSON_HYPERLEGIBLE, NoteFont.FRAUNCES).forEach {
            val regular = it.typeface(app)
            // A synthetic bold keeps the regular widths.
            assertNotEquals(it.key, look(regular), look(Typeface.create(regular, Typeface.BOLD)))
        }
    }

    private fun restore(font: String) {
        val backup = """{"format":"scratchpad-launcher-backup","version":1,"scratchpad":"note",
            "settings":{"FIRST_OPEN":["b",false],"SCRATCHPAD_FONT":["s","$font"]}}"""
        prefs.replaceSettings(Backup.decode(backup)!!.settings)
        prefs.launcherRestartTimestamp = System.currentTimeMillis()
    }

    private fun openHome() {
        controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        idle()
    }

    private fun openSettings() {
        openHome()
        activity.findNavController(R.id.nav_host_fragment)
            .navigate(R.id.action_mainFragment_to_settingsFragment)
        idle()
    }

    private fun openPicker(): List<CharSequence> {
        (activity.findViewById<View>(R.id.scratchpadFont).parent as View).performClick()
        idle()
        val adapter = (ShadowDialog.getLatestDialog() as AlertDialog).listView.adapter
        return (0 until adapter.count).map { adapter.getItem(it) as CharSequence }
    }

    private fun typefaceOf(label: CharSequence): Typeface? {
        val paint = TextPaint()
        (label as? Spanned)?.getSpans(0, label.length, MetricAffectingSpan::class.java)
            ?.forEach { it.updateMeasureState(paint) }
        return paint.typeface
    }

    private fun noteTypeface() = activity.findViewById<EditText>(R.id.scratchpad).typeface

    /** Width alone isn't enough: Mono and JetBrains Mono are equally wide. */
    private fun look(typeface: Typeface?) = Paint().apply {
        this.typeface = typeface
        textSize = 100f
    }.let { it.measureText("Zażółć gęślą jaźń 123") to it.ascent() }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()
}
