package app.olauncher.helper

import android.graphics.Color
import android.text.SpannableStringBuilder
import android.text.TextPaint
import android.text.style.CharacterStyle
import android.text.style.ReplacementSpan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The raw markdown markers, seen only while the note is being edited. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MarkdownMarkersTest {

    @Test
    fun markersAreBoldAndInTheLinkColourWhileEditing() {
        // Text to the positions of its marker characters.
        val notes = mapOf(
            "# a" to listOf(0),
            "- a" to listOf(0),
            "- [ ] a" to listOf(0, 2, 3, 4),
            "- [x] **a**" to listOf(0, 2, 3, 4, 6, 7, 9, 10),
            "**a**" to listOf(0, 1, 3, 4),
            "*a*" to listOf(0, 2),
            "~~a~~" to listOf(0, 1, 3, 4),
            "==a==" to listOf(0, 1, 3, 4),
            "`a`" to listOf(0, 2),
            "<u>a</u>" to listOf(0, 1, 2, 4, 5, 6, 7),
            "[a](https://b.pl)" to listOf(0, 2, 3, 16),
            "\\*a" to listOf(0),
            "---" to listOf(0, 1, 2),
            "# **a**" to listOf(0, 2, 3, 5, 6)
        )
        for ((text, markers) in notes) {
            val note = style(text, editing = true)
            for (at in markers) {
                val paint = note.paintAt(at)
                assertEquals("colour of $at in $text", LINK, paint.color)
                assertTrue("bold $at in $text", paint.isBold())
            }
        }
    }

    @Test
    fun markersAreAsBigAsTheTextNextToThem() {
        for (text in listOf("# a", "### a", "- a", "**a**", "# **a**")) {
            val note = style(text, editing = true)
            val size = note.paintAt(text.indexOf('a')).textSize
            text.indices.forEach {
                assertEquals("size of $it in $text", size, note.paintAt(it).textSize, 0.01f)
            }
        }
    }

    @Test
    fun textAndLinkAddressAreNotStyledAsMarkers() {
        assertEquals(TEXT, style("- a", editing = true).paintAt(2).color)
        assertFalse(style("- a", editing = true).paintAt(2).isBold())
        val address = style("[a](https://b.pl)", editing = true).paintAt(8)
        assertEquals(DIM, address.color)
        assertFalse(address.isBold())
    }

    @Test
    fun markersStayHiddenOutsideEditing() {
        for ((text, end) in listOf("# a" to 2, "**a**" to 2, "`a`" to 1, "- [ ] a" to 2)) {
            val note = style(text, editing = false)
            assertEquals(text, 1, note.getSpans(0, end, ReplacementSpan::class.java).size)
        }
    }

    private fun style(text: String, editing: Boolean) = SpannableStringBuilder(text).also {
        MarkdownStyler.apply(it, DIM, TEXT, LINK, editing)
    }

    private fun SpannableStringBuilder.paintAt(at: Int) = TextPaint().apply {
        textSize = 100f
        color = TEXT
        getSpans(at, at + 1, CharacterStyle::class.java)
            .filter { it !is ReplacementSpan }
            .forEach { it.updateDrawState(this) }
    }

    private fun TextPaint.isBold() = isFakeBoldText || typeface?.isBold == true

    private companion object {
        const val TEXT = Color.WHITE
        const val DIM = Color.GRAY
        const val LINK = Color.BLUE
    }
}
