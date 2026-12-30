package app.olauncher.ui

import android.content.DialogInterface
import android.os.Looper
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.navigation.findNavController
import app.olauncher.MainActivity
import app.olauncher.R
import app.olauncher.data.Prefs
import app.olauncher.helper.ClockAppearance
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

/** Number rows of the clock and date screen: saved values, sliders, reset, typing and the preview. */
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
        assertEquals("${clockPercent(4)}%", valueOf(R.id.clockSize))
        assertEquals("5%", valueOf(R.id.clockSpacing))
        assertEquals("8 dp", valueOf(R.id.clockMargin))
        assertEquals("${datePercent(-3)}%", valueOf(R.id.dateSize))
        assertEquals("-2%", valueOf(R.id.dateSpacing))
        assertEquals("-4 dp", valueOf(R.id.dateMargin))
        assertEquals("6 dp", valueOf(R.id.lineGap))
        assertTrue(clockPercent(4) > 100)
        assertTrue(datePercent(-3) < 100)
    }

    @Test
    fun slidersStandAtTheSavedValues() {
        val expected = listOf(
            4 - ClockAppearance.sizeOffsets.first,
            5 - ClockAppearance.letterSpacings.first,
            8 - ClockAppearance.margins.first,
            -3 - ClockAppearance.sizeOffsets.first,
            -2 - ClockAppearance.letterSpacings.first,
            -4 - ClockAppearance.margins.first,
            6 - ClockAppearance.gaps.first
        )
        assertEquals(expected, rows.map { slider(it).progress })
    }

    @Test
    fun draggingSavesAndChangesThePreview() {
        val clock = activity.findViewById<FittingTextClock>(R.id.previewClock)
        val date = activity.findViewById<TextView>(R.id.previewDate)

        val dateSize = date.textSize
        drag(R.id.dateSize, -2 - ClockAppearance.sizeOffsets.first)
        assertEquals(-2, prefs.dateSizeOffset)
        assertEquals("${datePercent(-2)}%", valueOf(R.id.dateSize))
        assertTrue(date.textSize > dateSize)

        drag(R.id.clockSpacing, 4 - ClockAppearance.letterSpacings.first)
        assertEquals(4, prefs.clockLetterSpacing)
        assertEquals("4%", valueOf(R.id.clockSpacing))
        assertEquals(0.04f, clock.letterSpacing, 0.001f)

        drag(R.id.clockMargin, 12 - ClockAppearance.margins.first)
        assertEquals(12, prefs.clockMargin)
        assertEquals(px(12), (clock.layoutParams as ViewGroup.MarginLayoutParams).marginStart)

        drag(R.id.lineGap, 4 - ClockAppearance.gaps.first)
        assertEquals(4, prefs.clockDateGap)
        assertEquals(px(4), (date.layoutParams as ViewGroup.MarginLayoutParams).topMargin)
    }

    @Test
    fun sliderReachesBothEndsOfTheRange() {
        val gaps = ClockAppearance.gaps
        assertEquals(gaps.last - gaps.first, slider(R.id.lineGap).max)
        drag(R.id.lineGap, slider(R.id.lineGap).max)
        assertEquals(gaps.last, prefs.clockDateGap)
        drag(R.id.lineGap, 0)
        assertEquals(gaps.first, prefs.clockDateGap)
    }

    @Test
    fun typedNumberIsSaved() {
        val dialog = type(R.id.clockSpacing, "-5")
        assertFalse(dialog.isShowing)
        assertEquals(-5, prefs.clockLetterSpacing)
        assertEquals("-5%", valueOf(R.id.clockSpacing))
        assertEquals(0, slider(R.id.clockSpacing).progress)
    }

    @Test
    fun typedPercentSavesTheNearestSize() {
        type(R.id.dateSize, "${datePercent(5) + 1} %")
        assertEquals(5, prefs.dateSizeOffset)
        assertEquals("${datePercent(5)}%", valueOf(R.id.dateSize))
    }

    @Test
    fun numberOutsideTheRangeKeepsTheDialogOpen() {
        val dialog = type(R.id.clockSize, "999")
        assertTrue(dialog.isShowing)
        assertEquals(4, prefs.clockSizeOffset)
    }

    @Test
    fun resetAllRefreshesEveryRow() {
        activity.findViewById<View>(R.id.reset).performClick()
        idle()
        val defaults = listOf("100%", "0%", "0 dp", "100%", "0%", "0 dp", "0 dp")
        assertEquals(defaults, rows.map { valueOf(it) })
        val zeros = listOf(
            -ClockAppearance.sizeOffsets.first,
            -ClockAppearance.letterSpacings.first,
            -ClockAppearance.margins.first,
            -ClockAppearance.sizeOffsets.first,
            -ClockAppearance.letterSpacings.first,
            -ClockAppearance.margins.first,
            -ClockAppearance.gaps.first
        )
        assertEquals(zeros, rows.map { slider(it).progress })
        drag(R.id.clockSize, 1 - ClockAppearance.sizeOffsets.first)
        assertEquals(1, prefs.clockSizeOffset)
    }

    private fun clockPercent(offset: Int) = percent(R.dimen.time_size, offset)

    private fun datePercent(offset: Int) = percent(R.dimen.text_large, offset)

    private fun percent(baseRes: Int, offsetSp: Int): Int {
        val base = activity.resources.getDimension(baseRes)
        val offset = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            offsetSp.toFloat(),
            activity.resources.displayMetrics
        )
        return (100 * (base + offset) / base).roundToInt()
    }

    private fun px(dp: Int) = (dp * activity.resources.displayMetrics.density).roundToInt()

    private fun part(row: Int, id: Int): View = activity.findViewById<View>(row).findViewById(id)

    private fun valueOf(row: Int) = (part(row, R.id.sliderValue) as TextView).text.toString()

    private fun slider(row: Int) = part(row, R.id.sliderBar) as SeekBar

    /** Moves the slider the way a finger does: the listener hears that it was the user. */
    private fun drag(row: Int, progress: Int) {
        val bar = slider(row)
        bar.progress = progress
        shadowOf(bar).onSeekBarChangeListener.onProgressChanged(bar, progress, true)
        idle()
    }

    private fun type(row: Int, text: String): AlertDialog {
        part(row, R.id.sliderValue).performClick()
        idle()
        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        dialog.findViewById<EditText>(R.id.numberField)!!.setText(text)
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick()
        idle()
        return dialog
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()
}
