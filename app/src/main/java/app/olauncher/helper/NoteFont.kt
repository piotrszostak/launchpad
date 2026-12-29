package app.olauncher.helper

import android.content.Context
import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.style.MetricAffectingSpan
import androidx.annotation.FontRes
import androidx.annotation.StringRes
import androidx.core.content.res.ResourcesCompat
import app.olauncher.R

/** A font the note can use. [key] is what the settings and backups store, so it never changes. */
enum class NoteFont(
    val key: String,
    @StringRes private val label: Int,
    @FontRes private val family: Int = 0
) {
    SANS("sans-serif", R.string.font_sans),
    SERIF("serif", R.string.font_serif),
    MONO("monospace", R.string.font_mono),
    SPACE_GROTESK("space_grotesk", R.string.font_space_grotesk, R.font.note_space_grotesk),
    FRAUNCES("fraunces", R.string.font_fraunces, R.font.note_fraunces),
    CAVEAT("caveat", R.string.font_caveat, R.font.note_caveat),
    INTER("inter", R.string.font_inter, R.font.note_inter),
    JETBRAINS_MONO("jetbrains_mono", R.string.font_jetbrains_mono, R.font.note_jetbrains_mono),
    ATKINSON_HYPERLEGIBLE(
        "atkinson_hyperlegible",
        R.string.font_atkinson_hyperlegible,
        R.font.note_atkinson_hyperlegible
    );

    fun typeface(context: Context): Typeface = if (family == 0) {
        Typeface.create(key, Typeface.NORMAL)
    } else {
        ResourcesCompat.getFont(context, family) ?: Typeface.DEFAULT
    }

    fun name(context: Context): String = context.getString(label)

    /** The name written in the font itself. */
    fun sample(context: Context): CharSequence = SpannableString(name(context)).apply {
        setSpan(FontSpan(typeface(context)), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }

    /** The framework's TypefaceSpan takes a Typeface only from Android 9. */
    private class FontSpan(private val font: Typeface) : MetricAffectingSpan() {
        override fun updateMeasureState(paint: TextPaint) {
            paint.typeface = font
        }

        override fun updateDrawState(paint: TextPaint) = updateMeasureState(paint)
    }

    companion object {
        /** Sans for a font this version doesn't know, e.g. from a newer backup. */
        fun of(key: String): NoteFont = entries.find { it.key == key } ?: SANS
    }
}
