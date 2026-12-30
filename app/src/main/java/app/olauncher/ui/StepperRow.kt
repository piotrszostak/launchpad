package app.olauncher.ui

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import androidx.core.content.withStyledAttributes
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import app.olauncher.R
import app.olauncher.databinding.StepperRowBinding
import app.olauncher.helper.Steps

/** A settings row for a number: reset (if resettable and changed), minus, the value (tap to type it), plus. */
class StepperRow(context: Context, attrs: AttributeSet?) : LinearLayout(context, attrs) {
    private val binding = StepperRowBinding.inflate(LayoutInflater.from(context), this)

    private var resettable = false

    init {
        context.withStyledAttributes(attrs, R.styleable.StepperRow) {
            binding.stepperTitle.text = getText(R.styleable.StepperRow_title)
            resettable = getBoolean(R.styleable.StepperRow_resettable, false)
        }
        binding.stepperReset.isVisible = resettable
        val title = binding.stepperTitle.text
        fun describe(button: View, action: Int) {
            button.contentDescription = "$title, ${context.getString(action)}"
        }
        describe(binding.stepperReset, R.string.reset)
        describe(binding.stepperMinus, R.string.decrease)
        describe(binding.stepperPlus, R.string.increase)
        binding.stepperValue.accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
    }

    fun bind(fragment: Fragment, steps: Steps, saved: Int, save: (Int) -> Unit) {
        var value = saved
        fun show() {
            binding.stepperValue.text = steps.label(value)
            if (resettable) binding.stepperReset.isInvisible = value == steps.default
            enable(binding.stepperMinus, value > steps.min)
            enable(binding.stepperPlus, value < steps.range.last)
        }
        fun change(picked: Int) {
            if (picked == value) return
            value = picked
            show()
            save(picked)
        }
        binding.stepperReset.setOnClickListener { change(steps.default) }
        binding.stepperMinus.setOnClickListener { change(steps.previous(value)) }
        binding.stepperPlus.setOnClickListener { change(steps.next(value)) }
        binding.stepperValue.setOnClickListener {
            fragment.showNumberInput(binding.stepperTitle.text, value, steps, ::change)
        }
        show()
    }

    private fun enable(button: View, enabled: Boolean) {
        button.isEnabled = enabled
        button.alpha = if (enabled) 1f else 0.3f
    }
}
