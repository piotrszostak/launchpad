package app.olauncher.ui

import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner

/** Closes the dialog with the screen: Home pops it, and a pick made later would crash on the missing view. */
fun AlertDialog.dismissWithView(fragment: Fragment) {
    fragment.viewLifecycleOwner.lifecycle.addObserver(object : DefaultLifecycleObserver {
        override fun onDestroy(owner: LifecycleOwner) = dismiss()
    })
}

/** Standard single-choice settings picker; [onPick] gets the chosen index (skipped if unchanged). */
fun Fragment.showChoices(
    title: CharSequence,
    labels: List<CharSequence>,
    checked: Int,
    onPick: (Int) -> Unit
) {
    AlertDialog.Builder(requireContext())
        .setTitle(title)
        .setSingleChoiceItems(labels.toTypedArray(), checked) { shown, i ->
            shown.dismiss()
            if (i != checked) onPick(i)
        }
        .setNegativeButton(android.R.string.cancel, null)
        .show()
        .dismissWithView(this)
}

/** Pick one of [options] (label to value), pre-selecting [current]. */
fun <T> Fragment.showChoices(
    title: CharSequence,
    options: List<Pair<CharSequence, T>>,
    current: T,
    onPick: (T) -> Unit
) = showChoices(
    title,
    options.map {
        it.first
    },
    options.indexOfFirst { it.second == current }
) { onPick(options[it].second) }
