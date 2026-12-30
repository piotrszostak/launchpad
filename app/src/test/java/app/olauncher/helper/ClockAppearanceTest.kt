package app.olauncher.helper

import java.text.SimpleDateFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClockAppearanceTest {
    @Test
    fun `every date pattern is valid and the default matches the old hardcoded one`() {
        ClockAppearance.dateFormats.forEach { SimpleDateFormat(it.second) }
        assertEquals("EEE, d MMM", ClockAppearance.dateFormats.first().second)
    }

    @Test
    fun `size offsets bracket zero and weights include medium default`() {
        assertTrue(ClockAppearance.sizeOffsets.first < 0 && ClockAppearance.sizeOffsets.last > 0)
        assertTrue(500 in ClockAppearance.weights.map { it.second })
    }
}
