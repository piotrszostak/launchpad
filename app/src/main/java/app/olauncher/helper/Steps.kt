package app.olauncher.helper

import java.math.BigDecimal

/** Text sizes are stored as a scale (1.1) and shown as a percent (110%). */
fun scalePercent(scale: Float) = Math.round(scale * 100)

/**
 * A number the settings change by [step] or by typing. Values are whole numbers; [decimals] of them
 * are shown after the point (13 as 1.3). With [auto] there is one more value, 0, below [range].
 */
class Steps(
    val range: IntRange,
    private val step: Int,
    val default: Int,
    val decimals: Int = 0,
    val suffix: String = "",
    private val auto: String? = null,
    private val signed: Boolean = false
) {
    val min = if (auto == null) range.first else 0

    fun next(value: Int) = if (value < range.first) {
        range.first
    } else {
        ((Math.floorDiv(value, step) + 1) * step).coerceAtMost(range.last)
    }

    fun previous(value: Int) = if (value <= range.first) {
        min
    } else {
        ((-Math.floorDiv(-value, step) - 1) * step).coerceIn(range)
    }

    fun label(value: Int): String {
        if (auto != null && value < range.first) return auto
        val plus = if (signed && value >= 0) "+" else ""
        return plus + number(value) + suffix
    }

    fun number(value: Int): String =
        if (decimals == 0) "$value" else String.format("%.${decimals}f", unscaled(value))

    /** The typed value, or null when it is not a number within [range]. */
    fun parse(text: String): Int? {
        val typed = text.trim().removeSuffix(suffix.trim()).trim().replace(',', '.')
        val value = typed.toBigDecimalOrNull()?.movePointRight(decimals) ?: return null
        if (value < range.first.toBigDecimal() || value > range.last.toBigDecimal()) return null
        return value.toInt().takeIf { value.compareTo(it.toBigDecimal()) == 0 }
    }

    private fun unscaled(value: Int) = BigDecimal.valueOf(value.toLong(), decimals)
}
