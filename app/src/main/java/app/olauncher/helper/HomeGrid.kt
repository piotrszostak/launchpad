package app.olauncher.helper

/** The note always keeps the rest, also when the zone sizes itself. */
const val HOME_ZONE_MAX_PERCENT = 70
private const val HOME_ZONE_MIN_PERCENT = 30
private const val HOME_ZONE_STEP = 5

/** Slider positions after "auto" (0): 30, 35 … 70 percent. */
const val HOME_ZONE_STEPS = (HOME_ZONE_MAX_PERCENT - HOME_ZONE_MIN_PERCENT) / HOME_ZONE_STEP + 1

fun homeZonePercent(step: Int) =
    if (step == 0) 0 else HOME_ZONE_MIN_PERCENT + (step - 1) * HOME_ZONE_STEP

fun homeZoneStep(percent: Int) =
    if (percent == 0) 0 else (percent - HOME_ZONE_MIN_PERCENT) / HOME_ZONE_STEP + 1

/** How the home apps fit their zone: rows per column, how many apps show, and the padding above and below each. */
data class HomeGrid(val perColumn: Int, val visible: Int, val padding: Int)

/** Two columns stay at four rows until they need more, so up to eight apps keep their places. */
private const val MIN_ROWS = 4

/**
 * Fits [apps] into [available] px: a tight zone first squeezes [padding] down to [minPadding],
 * then shows fewer rows. Columns fill top to bottom, so the last apps go first.
 */
fun fitHomeGrid(
    apps: Int,
    columns: Int,
    available: Int,
    textHeight: Int,
    padding: Int,
    minPadding: Int
): HomeGrid {
    val tightest = minOf(padding, minPadding)
    val wanted = if (columns == 1) apps else maxOf(MIN_ROWS, (apps + 1) / 2)
    val fitting = available.coerceAtLeast(0) / (textHeight + 2 * tightest).coerceAtLeast(1)
    val perColumn = minOf(wanted, fitting)
    val visible = minOf(apps, perColumn * columns)
    val rows = minOf(visible, perColumn)
    if (rows == 0) return HomeGrid(perColumn, 0, padding)
    val roomy = (available / rows - textHeight) / 2
    return HomeGrid(perColumn, visible, roomy.coerceIn(tightest, padding))
}
