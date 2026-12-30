package app.olauncher.helper

/** Text sizes are stored as a scale (1.1) and shown as a percent (110%). */
fun scalePercent(scale: Float) = Math.round(scale * 100)

/**
 * A whole number the settings change by [step] or by typing. With [auto] there is one more value,
 * 0, below [range].
 */
class Steps(
    val range: IntRange,
    private val step: Int,
    val default: Int,
    val suffix: String = "",
    private val auto: String? = null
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

    fun label(value: Int): String =
        if (auto != null && value < range.first) auto else "$value$suffix"

    /** The typed value, or null when it is not a whole number within [range]. */
    fun parse(text: String): Int? {
        val typed = text.trim().removeSuffix(suffix.trim()).trim().replace(',', '.')
        val value = typed.toBigDecimalOrNull() ?: return null
        if (value < range.first.toBigDecimal() || value > range.last.toBigDecimal()) return null
        return value.toInt().takeIf { value.compareTo(it.toBigDecimal()) == 0 }
    }
}
