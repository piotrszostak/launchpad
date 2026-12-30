package app.olauncher.helper

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.text.SpannableStringBuilder
import android.text.StaticLayout
import android.text.TextPaint
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import app.olauncher.R
import app.olauncher.ui.MarkdownEditText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The note's checkboxes as they are drawn: readable on any wallpaper and within their own line. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CheckboxSpanTest {
    private val app = RuntimeEnvironment.getApplication()
    private val paint = TextPaint().apply { textSize = TEXT_SIZE }

    @Test
    fun tickStandsOutFromTheFill() {
        for ((color, contrast) in COLORS) {
            val box = draw(CheckboxSpan(true, color))
            val area = box.boundsOf(color)
            area.inset(area.width() / 5, area.height() / 5)
            assertTrue("tick on ${hex(color)}", box.count(contrast, area) > area.width())
            assertTrue("fill of ${hex(color)}", box.count(color, area) > area.width())
        }
    }

    @Test
    fun outlineSeparatesTheBoxFromTheWallpaper() {
        for ((color, contrast) in COLORS) {
            for (checked in listOf(true, false)) {
                val box = draw(CheckboxSpan(checked, color))
                val inner = box.boundsOf(color)
                val outer = box.boundsOf(contrast)
                assertTrue(
                    "${hex(color)}, checked $checked: $outer around $inner",
                    outer.left < inner.left && outer.top < inner.top &&
                        outer.right > inner.right && outer.bottom > inner.bottom
                )
            }
        }
    }

    @Test
    fun uncheckedBoxStaysEmptyInside() {
        val box = draw(CheckboxSpan(false, Color.WHITE))
        val area = box.boundsOf(Color.WHITE)
        assertEquals(Color.TRANSPARENT, box.getPixel(area.centerX(), area.centerY()))
    }

    @Test
    fun boxIsBiggerThanACapitalLetterAndCentredOnIt() {
        val letter = Rect()
        paint.getTextBounds("H", 0, 1, letter)
        for (checked in listOf(true, false)) {
            val box = draw(CheckboxSpan(checked, Color.WHITE)).boundsOf(Color.WHITE)
            assertTrue("$box, H: $letter", box.height() > letter.height() * 1.3f)
            assertEquals(BASELINE + letter.exactCenterY(), box.exactCenterY(), 1.5f)
        }
    }

    @Test
    fun noteShadowDoesNotBlurTheBox() {
        for (checked in listOf(true, false)) {
            val span = CheckboxSpan(checked, Color.WHITE)
            val clean = draw(span)
            val shadowed = TextPaint(paint).apply {
                setShadowLayer(TEXT_SIZE * 0.12f, 0f, 0f, Color.BLACK)
            }
            assertTrue("checked $checked", clean.sameAs(draw(span, shadowed)))
        }
    }

    @Test
    fun boxesKeepTheLineHeightAndDoNotTouch() {
        for (font in NoteFont.entries) {
            paint.typeface = font.typeface(app)
            for (spacing in listOf(1f, 1.3f)) {
                val name = "${font.key}, $spacing"
                val plain = layout("Hjg\nHjg\nHjg", spacing)
                val boxes = layout("- [x] Hjg\n- [x] Hjg\n- [x] Hjg", spacing)
                for (line in 0..3) {
                    assertEquals(name, plain.getLineTop(line), boxes.getLineTop(line))
                }

                val picture =
                    Bitmap.createBitmap(boxes.width, boxes.height, Bitmap.Config.ARGB_8888)
                boxes.draw(Canvas(picture))
                // Down the left part of the fill, clear of the tick and the rounded corners.
                val runs = picture.runs((TEXT_SIZE * 0.28f).toInt(), Color.WHITE)
                assertEquals("$name: $runs", 3, runs.size)
                assertTrue("$name: first box cut, $runs", runs[0] >= runs[1] - 1)
                assertTrue("$name: last box cut, $runs", runs[2] >= runs[1] - 1)
            }
        }
    }

    @Test
    fun tapOnTheBoxTogglesOnlyItsOwnLine() {
        app.setTheme(R.style.AppTheme)
        val note = MarkdownEditText(app)
        note.layoutParams = ViewGroup.LayoutParams(1000, 1000)
        note.setTextSize(0, TEXT_SIZE)
        note.setText("- [ ] one\n- [ ] two")
        MarkdownStyler.apply(note.text!!, Color.GRAY, Color.WHITE, Color.BLUE, false)
        note.measure(
            View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.EXACTLY)
        )
        note.layout(0, 0, 1000, 1000)
        val x = note.totalPaddingLeft + TEXT_SIZE * 0.7f
        val y = note.totalPaddingTop + note.layout.getLineBaseline(1) - TEXT_SIZE * 0.35f
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            note.onTouchEvent(MotionEvent.obtain(0, 0, action, x, y, 0))
        }
        assertEquals("- [ ] one\n- [x] two", note.text.toString())
    }

    private fun layout(text: String, spacing: Float): StaticLayout {
        val note = SpannableStringBuilder(text)
        MarkdownStyler.apply(note, Color.GRAY, Color.WHITE, Color.BLUE, false)
        return StaticLayout.Builder.obtain(note, 0, note.length, paint, 1000)
            .setLineSpacing(0f, spacing)
            .build()
    }

    private fun draw(span: CheckboxSpan, paint: TextPaint = this.paint): Bitmap {
        val picture = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
        span.draw(Canvas(picture), "[x]", 0, 3, 100f, 0, BASELINE, 400, paint)
        return picture
    }

    private fun Bitmap.count(color: Int, area: Rect) = (area.top until area.bottom).sumOf { y ->
        (area.left until area.right).count { x -> getPixel(x, y) == color }
    }

    private fun Bitmap.boundsOf(color: Int): Rect {
        val bounds = Rect()
        for (y in 0 until height) {
            for (x in 0 until width) {
                if (getPixel(x, y) == color) bounds.union(Rect(x, y, x + 1, y + 1))
            }
        }
        return bounds
    }

    /** Lengths of the unbroken stretches of [color] down the column [x]. */
    private fun Bitmap.runs(x: Int, color: Int): List<Int> {
        val runs = mutableListOf<Int>()
        var length = 0
        for (y in 0 until height) {
            if (getPixel(x, y) == color) {
                length++
            } else if (length > 0) {
                runs += length
                length = 0
            }
        }
        if (length > 0) runs += length
        return runs
    }

    private fun hex(color: Int) = Integer.toHexString(color)

    private companion object {
        const val TEXT_SIZE = 100f
        const val BASELINE = 200

        /** Box colour to the colour of its tick and outline. */
        val COLORS = mapOf(Color.WHITE to Color.BLACK, Color.BLACK to Color.WHITE)
    }
}
