package app.olauncher.helper

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Editable
import android.text.Spannable
import android.text.TextPaint
import android.text.style.CharacterStyle
import android.text.style.ForegroundColorSpan
import android.text.style.LineBackgroundSpan
import android.text.style.RelativeSizeSpan
import android.text.style.ReplacementSpan
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.text.style.UnderlineSpan
import android.util.Log
import androidx.core.graphics.ColorUtils

/** Marks a span as owned by [MarkdownStyler], so a restyle pass only clears its own spans. */
private interface MarkdownSpan

private class MarkdownStyleSpan(style: Int) :
    StyleSpan(style),
    MarkdownSpan
private class MarkdownSizeSpan(scale: Float) :
    RelativeSizeSpan(scale),
    MarkdownSpan
private class MarkdownColorSpan(color: Int) :
    ForegroundColorSpan(color),
    MarkdownSpan
private class MarkdownStrikeSpan :
    StrikethroughSpan(),
    MarkdownSpan
private class MarkdownUnderlineSpan :
    UnderlineSpan(),
    MarkdownSpan

/** Link halo in the text colour, so the blue glyphs aren't muddied by the note's inverse-coloured shadow. */
private class MarkdownLinkHaloSpan(private val color: Int) :
    CharacterStyle(),
    MarkdownSpan {
    override fun updateDrawState(tp: TextPaint) =
        tp.setShadowLayer(tp.textSize * 0.06f, 0f, 0f, color)
}

/**
 * Highlight box from ascent to descent only; [BackgroundColorSpan] fills the whole line incl. the
 * 1.3 line spacing. One span per word so it can still wrap. ponytail: a space-less run can't break mid-word.
 */
private class MarkdownHighlightSpan(private val color: Int) :
    ReplacementSpan(),
    MarkdownSpan {
    override fun getSize(
        paint: Paint,
        text: CharSequence,
        start: Int,
        end: Int,
        fm: Paint.FontMetricsInt?
    ) = paint.measureText(text, start, end).toInt()

    override fun draw(
        canvas: Canvas,
        text: CharSequence,
        start: Int,
        end: Int,
        x: Float,
        top: Int,
        y: Int,
        bottom: Int,
        paint: Paint
    ) {
        val width = paint.measureText(text, start, end)
        val saved = paint.color
        paint.color = color
        canvas.drawRect(x, y + paint.ascent(), x + width, y + paint.descent(), paint)
        paint.color = saved
        canvas.drawText(text, start, end, x, y.toFloat(), paint)
    }
}
private class MarkdownCodeSpan :
    TypefaceSpan("monospace"),
    MarkdownSpan

/** Underlines a link's text; [MarkdownEditText][app.olauncher.ui.MarkdownEditText] opens [url] on tap. */
class LinkSpan(val url: String) :
    UnderlineSpan(),
    MarkdownSpan

private class HiddenMarkerSpan :
    ReplacementSpan(),
    MarkdownSpan {
    override fun getSize(
        paint: Paint,
        text: CharSequence,
        start: Int,
        end: Int,
        fm: Paint.FontMetricsInt?
    ) = 0
    override fun draw(
        canvas: Canvas,
        text: CharSequence,
        start: Int,
        end: Int,
        x: Float,
        top: Int,
        y: Int,
        bottom: Int,
        paint: Paint
    ) = Unit
}

private class BulletMarkerSpan :
    ReplacementSpan(),
    MarkdownSpan {
    override fun getSize(
        paint: Paint,
        text: CharSequence,
        start: Int,
        end: Int,
        fm: Paint.FontMetricsInt?
    ) = paint.measureText("• ").toInt()
    override fun draw(
        canvas: Canvas,
        text: CharSequence,
        start: Int,
        end: Int,
        x: Float,
        top: Int,
        y: Int,
        bottom: Int,
        paint: Paint
    ) {
        canvas.drawText("• ", x, y.toFloat(), paint)
    }
}

/** Divider across the whole text width, at the middle of the (hidden) `---` line's text. */
private class RuleSpan(private val color: Int) :
    LineBackgroundSpan,
    MarkdownSpan {
    override fun drawBackground(
        canvas: Canvas,
        paint: Paint,
        left: Int,
        right: Int,
        top: Int,
        baseline: Int,
        bottom: Int,
        text: CharSequence,
        start: Int,
        end: Int,
        lineNumber: Int
    ) {
        val linePaint = Paint(paint).apply {
            color = this@RuleSpan.color
            strokeWidth =
                paint.textSize * 0.06f
            clearShadowLayer()
        }
        val y = baseline + (paint.ascent() + paint.descent()) / 2f
        canvas.drawLine(left.toFloat(), y, right.toFloat(), y, linePaint)
    }
}

/** Draws a tappable checkbox glyph over a `[ ]`/`[x]` marker range. */
class CheckboxSpan(val checked: Boolean, private val color: Int) :
    ReplacementSpan(),
    MarkdownSpan {
    private val bounds = Rect()

    /** Same rule as the note's shadow (HomeFragment): dark around a light colour, light around a dark one. */
    private val contrast =
        if (ColorUtils.calculateLuminance(color) < 0.5) Color.WHITE else Color.BLACK

    override fun getSize(
        paint: Paint,
        text: CharSequence,
        start: Int,
        end: Int,
        fm: Paint.FontMetricsInt?
    ): Int = (paint.textSize * (GAP_BEFORE + BOX + GAP_AFTER)).toInt()

    override fun draw(
        canvas: Canvas,
        text: CharSequence,
        start: Int,
        end: Int,
        x: Float,
        top: Int,
        y: Int,
        bottom: Int,
        paint: Paint
    ) {
        val boxSize = paint.textSize * BOX
        val boxLeft = x + paint.textSize * GAP_BEFORE
        paint.getTextBounds("H", 0, 1, bounds)
        val boxTop = y + bounds.exactCenterY() - boxSize / 2f
        val rect = RectF(boxLeft, boxTop, boxLeft + boxSize, boxTop + boxSize)
        val outline = paint.textSize * OUTLINE
        val frame = boxSize * FRAME

        // A new paint, not a copy of the note's: that one carries the text shadow.
        val pen = Paint(Paint.ANTI_ALIAS_FLAG)
        if (checked) {
            pen.color = contrast
            drawBox(canvas, rect, -outline, pen)
            pen.color = color
            drawBox(canvas, rect, 0f, pen)

            pen.color = contrast
            pen.style = Paint.Style.STROKE
            pen.strokeWidth = boxSize * TICK
            pen.strokeCap = Paint.Cap.ROUND
            val path = Path().apply {
                moveTo(rect.left + boxSize * 0.22f, rect.top + boxSize * 0.55f)
                lineTo(rect.left + boxSize * 0.42f, rect.top + boxSize * 0.75f)
                lineTo(rect.left + boxSize * 0.8f, rect.top + boxSize * 0.28f)
            }
            canvas.drawPath(path, pen)
        } else {
            // The frame lies inside the box, so both states are equally big; outlined on both sides.
            pen.style = Paint.Style.STROKE
            pen.color = contrast
            pen.strokeWidth = frame + 2 * outline
            drawBox(canvas, rect, frame / 2f, pen)
            pen.color = color
            pen.strokeWidth = frame
            drawBox(canvas, rect, frame / 2f, pen)
        }
    }

    /** The box shrunk by [inset] on every side (grown when negative), its corners following along. */
    private fun drawBox(canvas: Canvas, box: RectF, inset: Float, pen: Paint) {
        val rect = RectF(box).apply { inset(inset, inset) }
        val radius = box.width() * CORNER - inset
        canvas.drawRoundRect(rect, radius, radius, pen)
    }

    private companion object {
        // Parts of the text size. A bigger BOX would make the outlines of two boxes meet at 100% line
        // spacing.
        const val BOX = 1f
        const val OUTLINE = 0.05f
        const val GAP_BEFORE = 0.1f + OUTLINE
        const val GAP_AFTER = 0.35f + OUTLINE

        // Parts of the box.
        const val CORNER = 0.2f
        const val FRAME = 0.12f
        const val TICK = 0.16f
    }
}

/**
 * Applies live markdown styling to a scratchpad [Editable] based on [MarkdownMatcher] results.
 * Purely cosmetic decoration: never touches the underlying text, so failure here can't corrupt
 * what gets saved to prefs. Any exception is swallowed - a bug in styling must never crash the
 * launcher home screen.
 */
object MarkdownStyler {

    private const val TAG = "MarkdownStyler"
    private const val FLAG = Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
    private const val MARKER_DIM_SCALE = 0.7f
    private const val HIGHLIGHT_ALPHA = 0x40

    fun apply(
        editable: Editable,
        dimColor: Int,
        accentColor: Int,
        linkColor: Int,
        editing: Boolean
    ) {
        try {
            editable.getSpans(0, editable.length, MarkdownSpan::class.java).forEach {
                editable.removeSpan(it)
            }

            for (match in MarkdownMatcher.findMatches(editable.toString())) {
                when (match) {
                    is MarkdownMatch.Header -> {
                        applyHeader(editable, match, dimColor)
                        val shade = ColorUtils.blendARGB(
                            accentColor,
                            dimColor,
                            (match.level - 1) * 0.12f
                        )
                        editable.setSpan(
                            MarkdownColorSpan(shade),
                            match.contentRange.start,
                            match.contentRange.end,
                            FLAG
                        )
                        if (!editing) hide(editable, match.markerRange)
                    }

                    is MarkdownMatch.Inline -> {
                        if (match.style == InlineStyle.HIGHLIGHT) {
                            val color = ColorUtils.setAlphaComponent(accentColor, HIGHLIGHT_ALPHA)
                            Regex(
                                "\\S+\\s*"
                            ).findAll(
                                editable.subSequence(match.content.start, match.content.end)
                            ).forEach {
                                editable.setSpan(
                                    MarkdownHighlightSpan(color),
                                    match.content.start + it.range.first,
                                    match.content.start + it.range.last + 1,
                                    FLAG
                                )
                            }
                            dim(editable, match.openMarker, dimColor)
                            dim(editable, match.closeMarker, dimColor)
                        } else {
                            val span = when (match.style) {
                                InlineStyle.BOLD -> MarkdownStyleSpan(Typeface.BOLD)
                                InlineStyle.ITALIC -> MarkdownStyleSpan(Typeface.ITALIC)
                                InlineStyle.UNDERLINE -> MarkdownUnderlineSpan()
                                InlineStyle.STRIKE -> MarkdownStrikeSpan()
                                InlineStyle.HIGHLIGHT -> error("handled above")
                                InlineStyle.CODE -> MarkdownCodeSpan()
                            }
                            applyEmphasis(
                                editable,
                                span,
                                match.content,
                                match.openMarker,
                                match.closeMarker,
                                dimColor
                            )
                        }
                    }

                    is MarkdownMatch.Link -> {
                        applyEmphasis(
                            editable,
                            LinkSpan(match.url),
                            match.content,
                            match.openMarker,
                            match.closeMarker,
                            dimColor
                        )
                        editable.setSpan(
                            MarkdownColorSpan(linkColor),
                            match.content.start,
                            match.content.end,
                            FLAG
                        )
                        editable.setSpan(
                            MarkdownLinkHaloSpan(ColorUtils.setAlphaComponent(accentColor, 0x80)),
                            match.content.start,
                            match.content.end,
                            FLAG
                        )
                    }

                    is MarkdownMatch.Escape -> dim(editable, match.markerRange, dimColor)

                    is MarkdownMatch.Tag -> editable.setSpan(
                        MarkdownColorSpan(accentColor),
                        match.range.start,
                        match.range.end,
                        FLAG
                    )

                    is MarkdownMatch.Bullet -> {
                        if (editing) {
                            dim(editable, match.markerRange, dimColor)
                        } else {
                            editable.setSpan(
                                BulletMarkerSpan(),
                                match.markerRange.start,
                                match.markerRange.end,
                                FLAG
                            )
                        }
                    }

                    is MarkdownMatch.Rule -> {
                        if (editing) {
                            dim(editable, match.range, dimColor)
                        } else {
                            editable.setSpan(
                                RuleSpan(dimColor),
                                match.range.start,
                                match.range.end,
                                FLAG
                            )
                            hide(editable, match.range)
                        }
                    }

                    is MarkdownMatch.Checkbox -> {
                        applyCheckbox(editable, match, dimColor, accentColor, editing)
                        if (!editing) {
                            hide(
                                editable,
                                TextRange(match.markerRange.start - 2, match.markerRange.start)
                            )
                        }
                    }
                }
                if (!editing) {
                    when (match) {
                        is MarkdownMatch.Inline -> {
                            hide(editable, match.openMarker)
                            hide(editable, match.closeMarker)
                        }

                        is MarkdownMatch.Link -> {
                            hide(editable, match.openMarker)
                            hide(editable, match.closeMarker)
                        }

                        is MarkdownMatch.Escape -> hide(editable, match.markerRange)

                        else -> Unit
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "failed to style scratchpad markdown", e)
        }
    }

    private fun applyHeader(editable: Editable, match: MarkdownMatch.Header, dimColor: Int) {
        val scale = 1.6f - match.level * 0.09f
        editable.setSpan(
            MarkdownSizeSpan(scale),
            match.contentRange.start,
            match.contentRange.end,
            FLAG
        )
        editable.setSpan(
            MarkdownStyleSpan(Typeface.BOLD),
            match.contentRange.start,
            match.contentRange.end,
            FLAG
        )
        editable.setSpan(
            MarkdownSizeSpan(MARKER_DIM_SCALE),
            match.markerRange.start,
            match.markerRange.end,
            FLAG
        )
        editable.setSpan(
            MarkdownColorSpan(dimColor),
            match.markerRange.start,
            match.markerRange.end,
            FLAG
        )
    }

    private fun applyEmphasis(
        editable: Editable,
        span: MarkdownSpan,
        content: TextRange,
        openMarker: TextRange,
        closeMarker: TextRange,
        dimColor: Int
    ) {
        editable.setSpan(span, content.start, content.end, FLAG)
        dim(editable, openMarker, dimColor)
        dim(editable, closeMarker, dimColor)
    }

    private fun applyCheckbox(
        editable: Editable,
        match: MarkdownMatch.Checkbox,
        dimColor: Int,
        accentColor: Int,
        editing: Boolean
    ) {
        if (editing) {
            dim(editable, match.markerRange, dimColor)
        } else {
            editable.setSpan(
                CheckboxSpan(match.checked, accentColor),
                match.markerRange.start,
                match.markerRange.end,
                FLAG
            )
        }
        if (match.checked) {
            editable.setSpan(
                MarkdownStrikeSpan(),
                match.contentRange.start,
                match.contentRange.end,
                FLAG
            )
            editable.setSpan(
                MarkdownColorSpan(dimColor),
                match.contentRange.start,
                match.contentRange.end,
                FLAG
            )
        }
    }

    // Bare URLs have empty markers, and zero-length EXCLUSIVE_EXCLUSIVE spans throw.
    private fun dim(editable: Editable, range: TextRange, dimColor: Int) {
        if (range.start == range.end) return
        editable.setSpan(MarkdownColorSpan(dimColor), range.start, range.end, FLAG)
    }

    private fun hide(editable: Editable, range: TextRange) {
        if (range.start == range.end) return
        editable.setSpan(HiddenMarkerSpan(), range.start, range.end, FLAG)
    }
}
