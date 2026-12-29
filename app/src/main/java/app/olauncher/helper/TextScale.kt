package app.olauncher.helper

/** Text sizes are stored as a scale (1.1) and shown as a percent (110%). */
private const val PERCENT_STEP = 25

fun scalePercent(scale: Float) = Math.round(scale * 100)

/** Last slider position for [range]; positions are 25% apart. */
fun percentSteps(range: IntRange) = (range.last - range.first) / PERCENT_STEP

fun stepPercent(step: Int, range: IntRange) = range.first + step * PERCENT_STEP

/** Nearest slider position, as typed sizes may fall between two. */
fun percentStep(percent: Int, range: IntRange) =
    (percent.coerceIn(range) - range.first + PERCENT_STEP / 2) / PERCENT_STEP

/** The typed percent, or null when it is not a number within [range]. */
fun parsePercent(text: String, range: IntRange): Int? =
    text.trim().removeSuffix("%").trim().toIntOrNull()?.takeIf { it in range }
