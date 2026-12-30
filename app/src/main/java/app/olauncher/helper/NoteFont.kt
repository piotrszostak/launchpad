package app.olauncher.helper

import android.content.Context
import android.graphics.Typeface
import android.os.Build
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.style.MetricAffectingSpan
import androidx.annotation.FontRes
import androidx.annotation.StringRes
import androidx.annotation.StyleRes
import androidx.core.content.res.ResourcesCompat
import app.olauncher.R
import app.olauncher.data.Prefs
import app.olauncher.data.SAME_AS_APP_FONT

/**
 * A font for the whole app, or only for the note, the clock or the date. [key] is what the settings
 * and backups store, so it never changes; [overlay] is the theme that sets the font everywhere.
 */
enum class NoteFont(
    val key: String,
    @StringRes private val label: Int,
    @FontRes private val family: Int = 0,
    @StyleRes val overlay: Int = 0
) {
    SAME_AS_APP(SAME_AS_APP_FONT, R.string.font_same_as_app),

    /** The system's own font, so it needs no overlay. */
    SANS("sans-serif", R.string.font_sans),
    SERIF("serif", R.string.font_serif, overlay = R.style.AppFontSerif),
    MONO("monospace", R.string.font_mono, overlay = R.style.AppFontMono),
    SPACE_GROTESK(
        "space_grotesk",
        R.string.font_space_grotesk,
        R.font.note_space_grotesk,
        R.style.AppFontSpaceGrotesk
    ),
    INTER("inter", R.string.font_inter, R.font.note_inter, R.style.AppFontInter),
    JETBRAINS_MONO(
        "jetbrains_mono",
        R.string.font_jetbrains_mono,
        R.font.note_jetbrains_mono,
        R.style.AppFontJetBrainsMono
    ),
    ATKINSON_HYPERLEGIBLE(
        "atkinson_hyperlegible",
        R.string.font_atkinson_hyperlegible,
        R.font.note_atkinson_hyperlegible,
        R.style.AppFontAtkinsonHyperlegible
    );

    fun typeface(context: Context, weight: Int = 400): Typeface {
        if (this == SAME_AS_APP) return ofApp(Prefs(context)).typeface(context, weight)
        val regular = if (family == 0) {
            Typeface.create(key, Typeface.NORMAL)
        } else {
            ResourcesCompat.getFont(context, family) ?: Typeface.DEFAULT
        }
        return when {
            weight == 400 -> regular

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P ->
                Typeface.create(regular, weight, false)

            weight == 700 -> Typeface.create(regular, Typeface.BOLD)

            this == SANS -> Typeface.create("sans-serif-medium", Typeface.NORMAL)

            else -> regular
        }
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
        /** Fonts the app itself can have. */
        val forApp = entries - SAME_AS_APP

        /** Sans for a font this version doesn't have, e.g. a removed one or from a newer backup. */
        fun of(key: String): NoteFont = when (key) {
            // The clock's old name for Mono; its old "sans" needs no case.
            "mono" -> MONO

            else -> entries.find { it.key == key } ?: SANS
        }

        fun ofApp(prefs: Prefs): NoteFont = of(prefs.appFont).takeIf { it in forApp } ?: SANS
    }
}
