package app.olauncher.helper

import org.junit.Assert.assertEquals
import org.junit.Test

class SwipeActionTest {
    @Test
    fun opensTheChosenAppByDefault() {
        assertEquals(
            SwipeAction.OPEN_APP,
            swipeAction(enabled = true, recents = false, serviceOn = false)
        )
        assertEquals(
            SwipeAction.OPEN_APP,
            swipeAction(enabled = true, recents = false, serviceOn = true)
        )
    }

    @Test
    fun showsRecentsWhenTheServiceRuns() {
        assertEquals(
            SwipeAction.SHOW_RECENTS,
            swipeAction(enabled = true, recents = true, serviceOn = true)
        )
    }

    @Test
    fun asksForTheServiceWhenItIsOff() {
        assertEquals(
            SwipeAction.ASK_FOR_SERVICE,
            swipeAction(enabled = true, recents = true, serviceOn = false)
        )
    }

    @Test
    fun disabledSwipeDoesNothing() {
        assertEquals(
            SwipeAction.NONE,
            swipeAction(enabled = false, recents = true, serviceOn = true)
        )
        assertEquals(
            SwipeAction.NONE,
            swipeAction(enabled = false, recents = false, serviceOn = false)
        )
    }
}
