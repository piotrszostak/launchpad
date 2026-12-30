package app.olauncher.ui

import android.content.DialogInterface
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.navigation.findNavController
import app.olauncher.MainActivity
import app.olauncher.R
import app.olauncher.data.Prefs
import kotlin.math.roundToInt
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

/** Number rows of the clock and date screen: saved values, buttons, reset, typing and the preview. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ClockAppearanceScreenTest {
    @get:Rule
    val freshViewModels = FreshViewModels()

    private val prefs by lazy { Prefs(RuntimeEnvironment.getApplication()) }
    private lateinit var activity: MainActivity

    private val rows = listOf(
        R.id.clockSize,
        R.id.clockSpacing,
        R.id.clockMargin,
        R.id.dateSize,
        R.id.dateSpacing,
        R.id.dateMargin,
        R.id.lineGap
    )

    @Before
    fun openScreen() {
        prefs.firstOpen = false
        prefs.launcherRestartTimestamp = System.currentTimeMillis()
        prefs.clockSizeOffset = 4
        prefs.clockLetterSpacing = 5
        prefs.clockMargin = 8
        prefs.dateSizeOffset = -3
        prefs.dateLetterSpacing = -2
        prefs.dateMargin = -4
        prefs.clockDateGap = 6
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        controller.windowFocusChanged(true)
        activity = controller.get()
        val navigation = activity.findNavController(R.id.nav_host_fragment)
        navigation.navigate(R.id.action_mainFragment_to_settingsFragment)
        idle()
        navigation.navigate(R.id.action_settingsFragment_to_clockAppearanceFragment)
        idle()
    }

    @Test
    fun savedValuesShowInTheRows() {
        assertEquals("+4 sp", valueOf(R.id.clockSize))
        assertEquals("+${decimal(0.05)}", valueOf(R.id.clockSpacing))
        assertEquals("8 dp", valueOf(R.id.clockMargin))
        assertEquals("-3 sp", valueOf(R.id.dateSize))
        assertEquals("${decimal(-0.02)}", valueOf(R.id.dateSpacing))
        assertEquals("-4 dp", valueOf(R.id.dateMargin))
        assertEquals("6 dp", valueOf(R.id.lineGap))
    }

    @Test
    fun buttonsSaveAndChangeThePreview() {
        val clock = activity.findViewById<FittingTextClock>(R.id.previewClock)
        val date = activity.findViewById<TextView>(R.id.previewDate)

        val dateSize = date.textSize
        tap(R.id.dateSize, R.id.stepperPlus)
        assertEquals(-2, prefs.dateSizeOffset)
        assertEquals("-2 sp", valueOf(R.id.dateSize))
        assertTrue(date.textSize > dateSize)

        tap(R.id.clockSpacing, R.id.stepperMinus)
        assertEquals(4, prefs.clockLetterSpacing)
        assertEquals(0.04f, clock.letterSpacing, 0.001f)

        tap(R.id.clockMargin, R.id.stepperPlus)
        assertEquals(12, prefs.clockMargin)
        assertEquals(px(12), (clock.layoutParams as ViewGroup.MarginLayoutParams).marginStart)

        tap(R.id.lineGap, R.id.stepperMinus)
        assertEquals(4, prefs.clockDateGap)
        assertEquals(px(4), (date.layoutParams as ViewGroup.MarginLayoutParams).topMargin)
    }

    @Test
    fun rowResetReturnsToZero() {
        assertTrue(part(R.id.clockSize, R.id.stepperReset).isVisible)
        tap(R.id.clockSize, R.id.stepperReset)
        assertEquals(0, prefs.clockSizeOffset)
        assertEquals("+0 sp", valueOf(R.id.clockSize))
        assertFalse(part(R.id.clockSize, R.id.stepperReset).isVisible)
    }

    @Test
    fun typedNumberIsSaved() {
        tap(R.id.clockSpacing, R.id.stepperValue)
        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        dialog.findViewById<EditText>(R.id.numberField)!!.setText("-0,05")
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick()
        idle()
        assertFalse(dialog.isShowing)
        assertEquals(-5, prefs.clockLetterSpacing)
        assertFalse(part(R.id.clockSpacing, R.id.stepperMinus).isEnabled)
    }

    @Test
    fun resetAllRefreshesEveryRow() {
        activity.findViewById<View>(R.id.reset).performClick()
        idle()
        val zeros = listOf(
            "+0 sp",
            "+${decimal(0.0)}",
            "0 dp",
            "+0 sp",
            "+${decimal(0.0)}",
            "0 dp",
            "0 dp"
        )
        assertEquals(zeros, rows.map { valueOf(it) })
        rows.forEach { assertFalse(part(it, R.id.stepperReset).isVisible) }
        tap(R.id.clockSize, R.id.stepperPlus)
        assertEquals(1, prefs.clockSizeOffset)
    }

    @Test
    fun buttonStopsAtTheEndOfTheRange() {
        repeat(30) { tap(R.id.lineGap, R.id.stepperPlus) }
        assertEquals(24, prefs.clockDateGap)
        assertFalse(part(R.id.lineGap, R.id.stepperPlus).isEnabled)
        assertTrue(part(R.id.lineGap, R.id.stepperMinus).isEnabled)
    }

    private fun decimal(value: Double) = String.format("%.2f", value)

    private fun px(dp: Int) = (dp * activity.resources.displayMetrics.density).roundToInt()

    private fun part(row: Int, id: Int): View = activity.findViewById<View>(row).findViewById(id)

    private fun valueOf(row: Int) = (part(row, R.id.stepperValue) as TextView).text.toString()

    private fun tap(row: Int, button: Int) {
        part(row, button).performClick()
        idle()
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()
}
