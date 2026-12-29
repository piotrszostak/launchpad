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
import app.olauncher.helper.parsePercent

/** Asks for a percent within [range]; a wrong number keeps the dialog open with an error at the field. */
fun Fragment.showPercentInput(
    title: CharSequence,
    current: Int,
    range: IntRange,
    onPick: (Int) -> Unit
) {
    val context = requireContext()
    val dp = context.resources.displayMetrics.density
    val field = EditText(context).apply {
        id = R.id.percentField
        inputType = InputType.TYPE_CLASS_NUMBER
        imeOptions = EditorInfo.IME_ACTION_DONE
        filters = arrayOf(InputFilter.LengthFilter(3))
        gravity = Gravity.CENTER
        minWidth = (96 * dp).toInt()
        contentDescription = title
        setSelectAllOnFocus(true)
        setText("$current")
    }
    // A line of its own: the field's built-in error bubble ends up under the keyboard.
    val error = TextView(context).apply {
        id = R.id.percentError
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
                addView(TextView(context).apply { text = "%" })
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
        val percent = parsePercent(field.text.toString(), range)
        if (percent == null) {
            error.text = getString(R.string.percent_out_of_range, range.first, range.last)
            error.isVisible = true
            field.selectAll()
            return
        }
        dialog.dismiss()
        if (percent != current) onPick(percent)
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
