package app.olauncher.ui

import android.app.Activity
import android.app.Application
import android.content.DialogInterface
import android.os.Bundle
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.widget.EditText
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.navigation.findNavController
import app.olauncher.MainActivity
import app.olauncher.R
import app.olauncher.data.Prefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

/** Any percent can be typed; app name and note sizes saved above the 200% limit are capped. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TextSizeSettingsTest {
    @get:Rule
    val freshViewModels = FreshViewModels()

    private val prefs by lazy { Prefs(RuntimeEnvironment.getApplication()) }

    /** The screen on top: changing the overall size replaces it with a new one. */
    private lateinit var activity: Activity

    @Before
    fun openSettings() {
        prefs.firstOpen = false
        prefs.launcherRestartTimestamp = System.currentTimeMillis()
        prefs.appTextScale = 1.1f
        prefs.scratchpadTextScale = 3f
        RuntimeEnvironment.getApplication().registerActivityLifecycleCallbacks(
            object : Application.ActivityLifecycleCallbacks {
                override fun onActivityResumed(resumed: Activity) {
                    activity = resumed
                }
                override fun onActivityCreated(a: Activity, state: Bundle?) = Unit
                override fun onActivityStarted(a: Activity) = Unit
                override fun onActivityPaused(a: Activity) = Unit
                override fun onActivityStopped(a: Activity) = Unit
                override fun onActivitySaveInstanceState(a: Activity, state: Bundle) = Unit
                override fun onActivityDestroyed(a: Activity) = Unit
            }
        )
        Robolectric.buildActivity(MainActivity::class.java).setup()
        activity.findNavController(R.id.nav_host_fragment)
            .navigate(R.id.action_mainFragment_to_settingsFragment)
        idle()
    }

    @Test
    fun savedSizesShowAsPercentAndStay() {
        assertEquals("110%", textOf(R.id.appTextScaleValue))
        assertEquals("200%", textOf(R.id.scratchpadSizeValue))
        assertEquals(2f, prefs.scratchpadTextScale)
        assertEquals("100%", textOf(R.id.textSizeValue))
        assertEquals(6, activity.findViewById<SeekBar>(R.id.scratchpadSizeBar).progress)
        assertEquals(1.1f, prefs.appTextScale)
    }

    @Test
    fun typedPercentIsSaved() {
        val dialog = type(R.id.appTextScaleValue, "135")
        assertFalse(dialog.isShowing)
        assertEquals(1.35f, prefs.appTextScale)
        assertEquals("135%", textOf(R.id.appTextScaleValue))
    }

    @Test
    fun namesAndNoteStopAtTwiceTheSize() {
        assertTrue(type(R.id.appTextScaleValue, "201").isShowing)
        assertEquals(1.1f, prefs.appTextScale)
        assertFalse(type(R.id.appTextScaleValue, "200").isShowing)
        assertEquals(2f, prefs.appTextScale)
        prefs.appTextScale = 2.5f
        assertEquals(2f, prefs.appTextScale)
    }

    @Test
    fun wrongPercentKeepsDialogAndSize() {
        val dialog = type(R.id.textSizeValue, "300")
        assertTrue(dialog.isShowing)
        assertEquals(
            activity.getString(R.string.percent_out_of_range, 50, 150),
            dialog.findViewById<TextView>(R.id.percentError)!!.text
        )
        assertEquals(1f, prefs.textSizeScale)
    }

    @Test
    fun changingOverallSizeStaysInSettings() {
        type(R.id.textSizeValue, "125")
        assertEquals(1.25f, prefs.textSizeScale)
        assertEquals("125%", textOf(R.id.textSizeValue))
        assertEquals(
            R.id.settingsFragment,
            activity.findNavController(R.id.nav_host_fragment).currentDestination?.id
        )
    }

    @Test
    fun draggingAwayAndBackPicksTheStep() {
        val bar = activity.findViewById<SeekBar>(R.id.appTextScaleBar)
        drag(bar, 0.33f)
        assertEquals("an untouched bar keeps the typed size", 1.1f, prefs.appTextScale)
        drag(bar, 0.33f, 0.8f, 0.33f)
        assertEquals(1f, prefs.appTextScale)
        assertEquals("100%", textOf(R.id.appTextScaleValue))
    }

    /** Touches [bar] at the given fractions of its track and lets go at the last one. */
    private fun drag(bar: SeekBar, vararg at: Float) {
        bar.layout(0, 0, 1000 + bar.paddingLeft + bar.paddingRight, 100)
        fun send(action: Int, fraction: Float) {
            val event = MotionEvent.obtain(0, 0, action, bar.paddingLeft + fraction * 1000, 50f, 0)
            bar.onTouchEvent(event)
            event.recycle()
        }
        send(MotionEvent.ACTION_DOWN, at.first())
        at.forEach { send(MotionEvent.ACTION_MOVE, it) }
        send(MotionEvent.ACTION_UP, at.last())
        idle()
    }

    private fun textOf(id: Int) = activity.findViewById<TextView>(id).text.toString()

    private fun type(value: Int, text: String): AlertDialog {
        (activity.findViewById<View>(value).parent as View).performClick()
        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        dialog.findViewById<EditText>(R.id.percentField)!!.setText(text)
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick()
        idle()
        return dialog
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()
}
