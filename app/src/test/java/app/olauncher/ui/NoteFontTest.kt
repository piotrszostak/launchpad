package app.olauncher.ui

import android.app.Activity
import android.app.Application
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Bundle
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
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotSame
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

/** Fonts of the note, the clock and the whole app, picked in the settings; old choices still work. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class NoteFontTest {
    @get:Rule
    val freshViewModels = FreshViewModels()

    private val prefs by lazy { Prefs(RuntimeEnvironment.getApplication()) }
    private lateinit var controller: ActivityController<MainActivity>
    private val activity get() = controller.get()

    /** The screen on top; changing the app's font replaces it with a new one. */
    private lateinit var resumed: MainActivity
    private var rebuilds = -1

    @Before
    fun prepare() {
        prefs.firstOpen = false
        prefs.launcherRestartTimestamp = System.currentTimeMillis()
        prefs.scratchpadText = "zażółć"
        RuntimeEnvironment.getApplication().registerActivityLifecycleCallbacks(
            object : Application.ActivityLifecycleCallbacks {
                override fun onActivityResumed(a: Activity) {
                    resumed = a as MainActivity
                }
                override fun onActivityCreated(a: Activity, state: Bundle?) {
                    rebuilds++
                }
                override fun onActivityStarted(a: Activity) = Unit
                override fun onActivityPaused(a: Activity) = Unit
                override fun onActivityStopped(a: Activity) = Unit
                override fun onActivitySaveInstanceState(a: Activity, state: Bundle) = Unit
                override fun onActivityDestroyed(a: Activity) = Unit
            }
        )
    }

    @Test
    fun listsEveryFontInItsOwnTypeface() {
        openSettings()
        val labels = openPicker()

        assertEquals(
            listOf(
                "Same as app",
                "Sans",
                "Serif",
                "Mono",
                "Space Grotesk",
                "Inter",
                "JetBrains Mono",
                "Atkinson Hyperlegible"
            ),
            labels.map { it.toString() }
        )
        val looks = labels.drop(1).map { look(typefaceOf(it)) }
        assertEquals("no two fonts look the same: $looks", looks.size, looks.toSet().size)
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
    fun appFontReachesEverythingThatHasNoFontOfItsOwn() {
        prefs.dateFont = "sans"
        openSettings()
        controller.windowFocusChanged(true)
        val labels = openPicker(R.id.appFont)
        assertEquals("Sans", labels.first().toString())
        val before = activity
        val picked = labels.indexOfFirst { it.toString() == "Serif" }
        val list = (ShadowDialog.getLatestDialog() as AlertDialog).listView
        list.performItemClick(null, picked, list.getItemIdAtPosition(picked))
        controller.windowFocusChanged(true)
        shadowOf(Looper.getMainLooper()).idleFor(2, TimeUnit.SECONDS)

        assertEquals("serif", prefs.appFont)
        assertEquals("the screen was rebuilt once", 1, rebuilds)
        assertNotSame(before, resumed)
        val serif = look(Typeface.SERIF)
        assertEquals("Serif", resumed.findViewById<TextView>(R.id.appFont).text.toString())
        assertEquals(serif, look(resumed.findViewById<TextView>(R.id.appFont).typeface))
        resumed.onBackPressedDispatcher.onBackPressed()
        idle()
        assertEquals(serif, look(resumed.findViewById<TextView>(R.id.homeApp1).typeface))
        assertEquals(serif, look(resumed.findViewById<EditText>(R.id.scratchpad).typeface))
        assertEquals(
            look(NoteFont.SERIF.typeface(resumed, 500)),
            look(resumed.findViewById<TextView>(R.id.clock).typeface)
        )
        assertEquals(
            look(NoteFont.SANS.typeface(resumed, 500)),
            look(resumed.findViewById<TextView>(R.id.date).typeface)
        )
    }

    @Test
    fun bundledFontReachesLayoutsAndViewsMadeInCode() {
        prefs.appFont = "jetbrains_mono"
        openSettings()
        val expected = look(NoteFont.JETBRAINS_MONO.typeface(activity))
        assertEquals(expected, look(activity.findViewById<TextView>(R.id.hiddenApps).typeface))
        assertEquals(expected, look(TextView(activity).typeface))
    }

    @Test
    fun oldAndRemovedClockFontsStillRead() {
        val expected = mapOf(
            "sans" to NoteFont.SANS,
            "mono" to NoteFont.MONO,
            "serif" to NoteFont.SERIF,
            "space_grotesk" to NoteFont.SPACE_GROTESK,
            "condensed" to NoteFont.SANS,
            "fraunces" to NoteFont.SANS,
            "fredoka" to NoteFont.SANS,
            "caveat" to NoteFont.SANS
        )
        expected.forEach { (key, font) -> assertEquals(key, font, NoteFont.of(key)) }
    }

    @Test
    fun oldBackupWithoutFontsFollowsTheAppAndLooksAsBefore() {
        prefs.replaceSettings(mapOf("FIRST_OPEN" to false))
        listOf(prefs.scratchpadFont, prefs.clockFont, prefs.dateFont).forEach {
            assertEquals(NoteFont.SAME_AS_APP, NoteFont.of(it))
        }
        val app = RuntimeEnvironment.getApplication()
        assertEquals(look(Typeface.SANS_SERIF), look(NoteFont.SAME_AS_APP.typeface(app)))
    }

    @Test
    fun appFontCannotFollowItself() {
        prefs.appFont = "app"
        assertEquals(NoteFont.SANS, NoteFont.ofApp(prefs))
    }

    @Test
    fun boldUsesTheRealBoldCut() {
        val app = RuntimeEnvironment.getApplication()
        listOf(NoteFont.INTER, NoteFont.ATKINSON_HYPERLEGIBLE, NoteFont.SPACE_GROTESK).forEach {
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

    private fun openPicker(row: Int = R.id.scratchpadFont): List<CharSequence> {
        (activity.findViewById<View>(row).parent as View).performClick()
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
