package app.olauncher.ui

import android.text.InputFilter
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import app.olauncher.R
import app.olauncher.helper.Steps

/** Asks for a number within the range of [steps]; a wrong number keeps the dialog open with an error at the field. */
fun Fragment.showNumberInput(
    title: CharSequence,
    current: Int,
    steps: Steps,
    onPick: (Int) -> Unit
) {
    val context = requireContext()
    val dp = context.resources.displayMetrics.density
    val field = EditText(context).apply {
        id = R.id.numberField
        inputType = InputType.TYPE_CLASS_NUMBER or
            (if (steps.decimals > 0) InputType.TYPE_NUMBER_FLAG_DECIMAL else 0) or
            (if (steps.range.first < 0) InputType.TYPE_NUMBER_FLAG_SIGNED else 0)
        imeOptions = EditorInfo.IME_ACTION_DONE
        filters = arrayOf(InputFilter.LengthFilter(6))
        gravity = Gravity.CENTER
        minWidth = (96 * dp).toInt()
        contentDescription = title
        setSelectAllOnFocus(true)
        setText(steps.number(current.coerceIn(steps.range)))
    }
    // A line of its own: the field's built-in error bubble ends up under the keyboard.
    val error = TextView(context).apply {
        id = R.id.numberError
        gravity = Gravity.CENTER
        setPadding(0, (8 * dp).toInt(), 0, 0)
        accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        isVisible = false
    }
    val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding((24 * dp).toInt(), (20 * dp).toInt(), (24 * dp).toInt(), 0)
        addView(
            LinearLayout(context).apply {
                gravity = Gravity.CENTER
                addView(field)
                addView(TextView(context).apply { text = steps.suffix })
            }
        )
        addView(error)
    }
    val dialog = AlertDialog.Builder(context)
        .setTitle(title)
        .setView(content)
        .setNegativeButton(android.R.string.cancel, null)
        .setPositiveButton(android.R.string.ok, null)
        .create()

    fun submit() {
        val number = steps.parse(field.text.toString())
        if (number == null) {
            error.text = getString(
                R.string.number_out_of_range,
                steps.number(steps.range.first),
                steps.number(steps.range.last)
            )
            error.isVisible = true
            field.selectAll()
            return
        }
        dialog.dismiss()
        if (number != current) onPick(number)
    }
    field.setOnEditorActionListener { _, action, _ ->
        (action == EditorInfo.IME_ACTION_DONE).also { if (it) submit() }
    }
    dialog.window?.apply {
        setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE)
        // Near the top: a centred dialog has its buttons under the keyboard.
        setGravity(Gravity.TOP)
        attributes = attributes.apply { y = (72 * dp).toInt() }
    }
    dialog.show()
    // Set after show(): a listener given to the builder would always close the dialog.
    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { submit() }
    field.requestFocus()
    dialog.dismissWithView(this)
}
