package app.olauncher.ui

import android.app.Activity
import android.app.Application
import android.content.DialogInterface
import android.os.Bundle
import android.os.Looper
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.navigation.findNavController
import app.olauncher.MainActivity
import app.olauncher.R
import app.olauncher.data.Prefs
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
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
import org.robolectric.shadows.ShadowDialog

/** Number rows: buttons, reset and typing; name and note sizes above the 150% limit are capped. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TextSizeSettingsTest {
    @get:Rule
    val freshViewModels = FreshViewModels()

    private val prefs by lazy { Prefs(RuntimeEnvironment.getApplication()) }

    /** The screen on top: changing the overall size replaces it with a new one. */
    private lateinit var activity: Activity
    private lateinit var controller: ActivityController<MainActivity>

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
        controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        controller.windowFocusChanged(true)
        activity.findNavController(R.id.nav_host_fragment)
            .navigate(R.id.action_mainFragment_to_settingsFragment)
        idle()
    }

    @Test
    fun savedSizesShowAsPercentAndStay() {
        assertEquals("110%", valueOf(R.id.appTextScale))
        assertEquals("150%", valueOf(R.id.scratchpadSize))
        assertEquals(1.5f, prefs.scratchpadTextScale)
        assertEquals("100%", valueOf(R.id.textSize))
        assertEquals(1.1f, prefs.appTextScale)
    }

    @Test
    fun buttonsMoveOneStepAndResetReturnsToDefault() {
        val row = R.id.scratchpadLineSpacing
        assertFalse(part(row, R.id.stepperReset).isVisible)
        tap(row, R.id.stepperPlus)
        assertEquals(1.4f, prefs.scratchpadLineSpacing)
        assertEquals("140%", valueOf(row))
        assertTrue(part(row, R.id.stepperReset).isVisible)
        tap(row, R.id.stepperMinus)
        tap(row, R.id.stepperMinus)
        assertEquals(1.2f, prefs.scratchpadLineSpacing)
        tap(row, R.id.stepperReset)
        assertEquals(1.3f, prefs.scratchpadLineSpacing)
        assertFalse(part(row, R.id.stepperReset).isVisible)
    }

    @Test
    fun onlyRowsWithoutAnObviousDefaultCanBeReset() {
        val rows = listOf(
            R.id.homeAppsNum,
            R.id.homeColumns,
            R.id.appTextScale,
            R.id.appSpacing,
            R.id.homeZone,
            R.id.homeBottomMargin,
            R.id.scratchpadSize,
            R.id.scratchpadLineSpacing,
            R.id.textSize
        )
        rows.forEach {
            tap(
                it,
                if (it ==
                    R.id.homeColumns
                ) {
                    R.id.stepperMinus
                } else {
                    R.id.stepperPlus
                }
            )
        }
        assertEquals(
            listOf(R.id.homeBottomMargin, R.id.scratchpadLineSpacing),
            rows.filter { part(it, R.id.stepperReset).isVisible }
        )
    }

    @Test
    fun buttonStopsAtTheEnd() {
        assertFalse(part(R.id.homeColumns, R.id.stepperPlus).isEnabled)
        tap(R.id.homeColumns, R.id.stepperMinus)
        assertEquals(1, prefs.homeColumns)
        assertFalse(part(R.id.homeColumns, R.id.stepperMinus).isEnabled)
        assertTrue(part(R.id.homeColumns, R.id.stepperPlus).isEnabled)
    }

    @Test
    fun typedNumbersAreSaved() {
        assertFalse(type(R.id.appTextScale, "137").isShowing)
        assertEquals(1.37f, prefs.appTextScale)
        assertEquals("137%", valueOf(R.id.appTextScale))
        type(R.id.appSpacing, "145")
        assertEquals(1.45f, prefs.appSpacing)
        assertEquals("145%", valueOf(R.id.appSpacing))
    }

    @Test
    fun namesAndNoteStopAtOneAndAHalf() {
        assertTrue(type(R.id.appTextScale, "151").isShowing)
        assertEquals(1.1f, prefs.appTextScale)
        assertFalse(type(R.id.appTextScale, "150").isShowing)
        assertEquals(1.5f, prefs.appTextScale)
        prefs.appTextScale = 2.5f
        assertEquals(1.5f, prefs.appTextScale)
    }

    @Test
    fun wrongNumberKeepsDialogAndSize() {
        val dialog = type(R.id.textSize, "300")
        assertTrue(dialog.isShowing)
        assertEquals(
            activity.getString(R.string.number_out_of_range, "50", "150"),
            dialog.findViewById<TextView>(R.id.numberError)!!.text
        )
        assertEquals(1f, prefs.textSizeScale)
    }

    @Test
    fun severalTapsOnOverallSizeRebuildOnceAndStayInSettings() {
        val before = activity
        repeat(3) { tap(R.id.textSize, R.id.stepperPlus) }
        assertSame(before, activity)
        assertEquals(1.15f, prefs.textSizeScale)
        idle(2)
        assertNotSame(before, activity)
        assertEquals("115%", valueOf(R.id.textSize))
        assertEquals(1.15f, activity.resources.configuration.fontScale)
        assertEquals(R.id.settingsFragment, screen())
    }

    @Test
    fun leavingRightAfterATapStillAppliesTheSize() {
        val before = activity
        tap(R.id.textSize, R.id.stepperPlus)
        (activity as MainActivity).onBackPressedDispatcher.onBackPressed()
        idle(2)
        assertNotSame(before, activity)
        assertEquals(1.05f, activity.resources.configuration.fontScale)
        assertEquals(R.id.mainFragment, screen())
    }

    @Test
    fun rebuildWaitsForAnOpenDialog() {
        val before = activity
        tap(R.id.textSize, R.id.stepperPlus)
        tap(R.id.textSize, R.id.stepperValue)
        val dialog = ShadowDialog.getLatestDialog()
        controller.windowFocusChanged(false)
        idle(3)
        assertTrue(dialog.isShowing)
        assertSame(before, activity)
        dialog.dismiss()
        controller.windowFocusChanged(true)
        idle(2)
        assertNotSame(before, activity)
    }

    private fun screen() = activity.findNavController(R.id.nav_host_fragment).currentDestination?.id

    private fun part(row: Int, id: Int): View = activity.findViewById<View>(row).findViewById(id)

    private fun valueOf(row: Int) = (part(row, R.id.stepperValue) as TextView).text.toString()

    private fun tap(row: Int, button: Int) {
        part(row, button).performClick()
        idle()
    }

    private fun type(row: Int, text: String): AlertDialog {
        tap(row, R.id.stepperValue)
        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        dialog.findViewById<EditText>(R.id.numberField)!!.setText(text)
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick()
        idle()
        return dialog
    }

    private fun idle(seconds: Long) =
        shadowOf(Looper.getMainLooper()).idleFor(seconds, TimeUnit.SECONDS)

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()
}
