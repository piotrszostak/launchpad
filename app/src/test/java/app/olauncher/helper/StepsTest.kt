package app.olauncher.helper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StepsTest {
    private val percent = Steps(50..150, step = 5, default = 100, suffix = "%")
    private val lineHeight = Steps(10..20, step = 1, default = 13, decimals = 1)
    private val margin = Steps(-16..64, step = 4, default = 0, suffix = " dp")
    private val zone = Steps(30..70, step = 5, default = 0, suffix = "%", auto = "Automatic")

    @Test fun movesByOneStep() {
        assertEquals(105, percent.next(100))
        assertEquals(95, percent.previous(100))
        assertEquals(14, lineHeight.next(13))
        assertEquals(-4, margin.previous(0))
    }

    @Test fun valueBetweenStepsGoesToTheNearestOneThatWay() {
        assertEquals(115, percent.next(112))
        assertEquals(110, percent.previous(112))
        assertEquals(-8, margin.next(-10))
        assertEquals(-12, margin.previous(-10))
    }

    @Test fun stopsAtBothEnds() {
        assertEquals(150, percent.next(150))
        assertEquals(50, percent.previous(50))
        assertEquals(150, percent.next(148))
        assertEquals(-16, margin.previous(-14))
    }

    @Test fun automaticSitsBelowTheRange() {
        assertEquals(30, zone.next(0))
        assertEquals(0, zone.previous(30))
        assertEquals(0, zone.previous(0))
        assertEquals("Automatic", zone.label(0))
        assertEquals("45%", zone.label(45))
        assertNull(zone.parse("0"))
    }

    @Test fun typedNumberIsReadWithinRange() {
        assertEquals(112, percent.parse(" 112 % "))
        assertEquals(50, percent.parse("50"))
        assertEquals(14, lineHeight.parse("1.4"))
        assertEquals(14, lineHeight.parse("1,4"))
        assertEquals(20, lineHeight.parse("2"))
        assertEquals(-8, margin.parse("-8"))
    }

    @Test fun wrongNumberIsRejected() {
        listOf("", "49", "151", "abc", "99999999999", "100.5", "-").forEach {
            assertNull(it, percent.parse(it))
        }
        listOf("0.9", "2.1", "1.35").forEach { assertNull(it, lineHeight.parse(it)) }
    }

    @Test fun everyLabelCanBeTypedBack() {
        for (value in lineHeight.range) {
            assertEquals(value, lineHeight.parse(lineHeight.number(value)))
        }
        for (value in margin.range) assertEquals(value, margin.parse(margin.number(value)))
    }

    @Test fun savedScalesShowAsPercent() {
        assertEquals(110, scalePercent(1.1f))
        assertEquals(50, scalePercent(0.5f))
    }
}
