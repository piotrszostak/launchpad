package app.olauncher.helper

import org.junit.Assert.assertEquals
import org.junit.Test

/** Rows are 40 px of text with 10 px padding (60 px), squeezable to 4 px (48 px). */
class HomeGridTest {
    private fun fit(apps: Int, columns: Int, available: Int, padding: Int = 10) =
        fitHomeGrid(apps, columns, available, textHeight = 40, padding = padding, minPadding = 4)

    @Test fun upToEightAppsKeepColumnsOfFour() {
        assertEquals(HomeGrid(perColumn = 4, visible = 8, padding = 10), fit(8, 2, 1000))
        assertEquals(HomeGrid(perColumn = 4, visible = 3, padding = 10), fit(3, 2, 1000))
    }

    @Test fun moreAppsSplitEvenly() {
        assertEquals(HomeGrid(perColumn = 7, visible = 14, padding = 10), fit(14, 2, 1000))
        assertEquals(HomeGrid(perColumn = 5, visible = 9, padding = 10), fit(9, 2, 1000))
    }

    @Test fun oneColumnHoldsEveryApp() {
        assertEquals(HomeGrid(perColumn = 14, visible = 14, padding = 10), fit(14, 1, 1000))
    }

    @Test fun tightZoneShrinksPaddingBeforeHidingApps() {
        assertEquals(HomeGrid(perColumn = 7, visible = 14, padding = 5), fit(14, 2, 350))
        assertEquals(HomeGrid(perColumn = 7, visible = 14, padding = 4), fit(14, 2, 336))
    }

    @Test fun tooTightZoneHidesTheLastApps() {
        assertEquals(HomeGrid(perColumn = 6, visible = 12, padding = 7), fit(14, 2, 335))
        assertEquals(HomeGrid(perColumn = 3, visible = 3, padding = 10), fit(8, 1, 190))
    }

    @Test fun shortZoneMovesAppsToTheSecondColumnInsteadOfHidingThem() {
        assertEquals(HomeGrid(perColumn = 2, visible = 4, padding = 10), fit(4, 2, 130))
    }

    @Test fun paddingAlreadyBelowTheMinimumStays() {
        assertEquals(
            HomeGrid(perColumn = 4, visible = 8, padding = 2),
            fit(8, 2, 1000, padding = 2)
        )
    }

    @Test fun zoneSliderGoesFromAutoThroughThirtyToSeventyPercent() {
        assertEquals(
            listOf(0, 30, 35, 40, 45, 50, 55, 60, 65, 70),
            (0..HOME_ZONE_STEPS).map(::homeZonePercent)
        )
        for (step in 0..HOME_ZONE_STEPS) assertEquals(step, homeZoneStep(homeZonePercent(step)))
    }

    @Test fun noRoomOrNoAppsShowsNothing() {
        assertEquals(0, fit(8, 2, 30).visible)
        assertEquals(0, fit(8, 2, -50).visible)
        assertEquals(0, fit(0, 2, 1000).visible)
    }
}
