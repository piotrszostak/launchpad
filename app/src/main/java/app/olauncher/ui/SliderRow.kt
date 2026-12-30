package app.olauncher.ui

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.LinearLayout
import android.widget.SeekBar
import androidx.core.content.withStyledAttributes
import androidx.core.view.ViewCompat
import androidx.fragment.app.Fragment
import app.olauncher.R
import app.olauncher.databinding.SliderRowBinding
import app.olauncher.helper.Steps
import kotlin.math.abs

/** A settings row for a number: the title, the value (tap to type it) and a slider. */
class SliderRow(context: Context, attrs: AttributeSet?) : LinearLayout(context, attrs) {
    private val binding = SliderRowBinding.inflate(LayoutInflater.from(context), this)

    init {
        context.withStyledAttributes(attrs, R.styleable.SliderRow) {
            binding.sliderTitle.text = getText(R.styleable.SliderRow_title)
        }
        binding.sliderBar.contentDescription = binding.sliderTitle.text
    }

    /**
     * [values] are the saved values, one slider position each. [toShown] turns a saved value into
     * the number on screen, which [shown] labels and reads back when typed.
     */
    fun bind(
        fragment: Fragment,
        values: IntRange,
        shown: Steps,
        saved: Int,
        toShown: (Int) -> Int = { it },
        save: (Int) -> Unit
    ) {
        val bar = binding.sliderBar
        var value = saved
        fun show() {
            val label = shown.label(toShown(value.coerceIn(values)))
            binding.sliderValue.text = label
            ViewCompat.setStateDescription(bar, label)
        }
        fun change(picked: Int) {
            if (picked == value) return
            value = picked
            show()
            save(picked)
        }
        // bind runs again on every refresh: the previous listener must not hear these updates.
        bar.setOnSeekBarChangeListener(null)
        // SeekBar.min needs API 26, so positions count from the first value.
        bar.max = values.last - values.first
        bar.progress = value.coerceIn(values) - values.first
        bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                if (fromUser) change(values.first + progress)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) = Unit

            override fun onStopTrackingTouch(seekBar: SeekBar) = Unit
        })
        binding.sliderValue.setOnClickListener {
            fragment.showNumberInput(binding.sliderTitle.text, toShown(value), shown) { typed ->
                change(values.minBy { abs(toShown(it) - typed) })
                bar.progress = value - values.first
            }
        }
        show()
    }
}
