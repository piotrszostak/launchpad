package app.olauncher.helper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TextScaleTest {
    private val range = 50..500

    @Test fun savedScalesShowAsPercent() {
        assertEquals(110, scalePercent(1.1f))
        assertEquals(50, scalePercent(0.5f))
        assertEquals(500, scalePercent(5f))
    }

    @Test fun sliderMovesByQuarters() {
        assertEquals(18, percentSteps(range))
        assertEquals(50, stepPercent(0, range))
        assertEquals(125, stepPercent(3, range))
        assertEquals(500, stepPercent(18, range))
    }

    @Test fun typedValueRestsOnNearestStep() {
        assertEquals(2, percentStep(110, range))
        assertEquals(3, percentStep(115, range))
        assertEquals(18, percentStep(900, range))
    }

    @Test fun typedPercentIsReadWithinRange() {
        assertEquals(110, parsePercent("110", range))
        assertEquals(110, parsePercent(" 110 % ", range))
        assertEquals(50, parsePercent("50", range))
        assertEquals(500, parsePercent("500", range))
    }

    @Test fun wrongPercentIsRejected() {
        listOf("", "49", "501", "abc", "99999999999").forEach {
            assertNull(it, parsePercent(it, range))
        }
    }
}
