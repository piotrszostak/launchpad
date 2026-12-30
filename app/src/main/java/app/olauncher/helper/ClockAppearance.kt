package app.olauncher.helper

import android.content.Context
import android.util.TypedValue
import android.view.ViewGroup
import android.widget.TextClock
import android.widget.TextView
import app.olauncher.data.Prefs
import app.olauncher.ui.FittingTextClock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** Per-element clock/date styling. Sizes are sp offsets from the layout's own size. */
object ClockAppearance {
    val weights = listOf("Regular" to 400, "Medium" to 500, "Bold" to 700)
    val hourFormats = listOf("System" to 0, "12-hour" to 1, "24-hour" to 2)
    val dateFormats = listOf(
        "Thu, 1 Oct" to "EEE, d MMM",
        "Thursday, 1 October" to "EEEE, d MMMM",
        "1 October 2026" to "d MMMM yyyy",
        "Oct 1" to "MMM d",
        "2026-10-01" to "yyyy-MM-dd"
    )
    val sizeOffsets = -20..40

    /** Letter spacing is stored in hundredths of an em. */
    val letterSpacings = -5..20
    val gaps = -16..24
    val margins = -16..64

    fun apply(context: Context, clock: FittingTextClock, date: TextView, prefs: Prefs) {
        clock.typeface = NoteFont.of(prefs.clockFont).typeface(context, prefs.clockWeight)
        date.typeface = NoteFont.of(prefs.dateFont).typeface(context, prefs.dateWeight)
        clock.setPreferredSizePx(sizePx(context, clock, prefs.clockSizeOffset))
        date.setTextSize(TypedValue.COMPLEX_UNIT_PX, sizePx(context, date, prefs.dateSizeOffset))
        clock.letterSpacing = prefs.clockLetterSpacing / 100f
        date.letterSpacing = prefs.dateLetterSpacing / 100f
        // Margins, not padding: they can go negative (tuck the date up under the clock, or past the home padding).
        setMargins(context, clock, 0, prefs.clockMargin)
        setMargins(context, date, prefs.clockDateGap, prefs.dateMargin)
        applyHourFormat(clock, prefs.clockHourFormat)
    }

    /** Both sides, so a centred element stays centred; only the side it's aligned to is visible. */
    private fun setMargins(context: Context, view: TextView, topDp: Int, sideDp: Int) {
        val density = context.resources.displayMetrics.density
        (view.layoutParams as? ViewGroup.MarginLayoutParams)?.let {
            it.topMargin = (topDp * density).roundToInt()
            it.marginStart = (sideDp * density).roundToInt()
            it.marginEnd = it.marginStart
            view.layoutParams = it
        }
    }

    fun formatDate(prefs: Prefs, now: Date = Date()): String = SimpleDateFormat(
        dateFormats[prefs.dateFormat.coerceIn(dateFormats.indices)].second,
        Locale.getDefault()
    )
        .format(now).replace(".,", ",")

    /** The size on screen as a percent of the layout's own size, [baseRes]. */
    fun sizePercent(context: Context, baseRes: Int, offsetSp: Int): Int {
        val base = context.resources.getDimension(baseRes)
        return (100 * (base + offsetPx(context, offsetSp)) / base).roundToInt()
    }

    private fun applyHourFormat(clock: TextClock, mode: Int) {
        val (f12, f24) = when (mode) {
            1 -> "h:mm" to "h:mm"
            2 -> "HH:mm" to "HH:mm"
            else -> "h:mm" to "HH:mm"
        }
        clock.format12Hour = f12
        clock.format24Hour = f24
    }

    /** The view's size as inflated (first call) plus the user's offset; remembered so reapplying doesn't compound. */
    private fun sizePx(context: Context, view: TextView, offsetSp: Int): Float {
        val base =
            (view.getTag(view.id) as? Float) ?: view.textSize.also { view.setTag(view.id, it) }
        return base + offsetPx(context, offsetSp)
    }

    private fun offsetPx(context: Context, offsetSp: Int) = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_SP,
        offsetSp.toFloat(),
        context.resources.displayMetrics
    )
}
