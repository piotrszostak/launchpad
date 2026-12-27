package app.olauncher.ui

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.appcompat.app.AlertDialog
import app.olauncher.R
import app.olauncher.data.Constants
import app.olauncher.helper.openUrl

/** Explains why the accessibility service is needed; [onEnable] runs before its system settings open. */
fun Context.showAccessibilityDisclosure(onEnable: () -> Unit = {}) {
    AlertDialog.Builder(this)
        .setTitle(R.string.gestures)
        .setMessage(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                getString(R.string.accessibility_disclosure) + "\n\n" +
                    getString(R.string.restricted_settings_hint)
            } else {
                getString(R.string.accessibility_disclosure)
            }
        )
        .setNegativeButton(R.string.close, null)
        .setNeutralButton(R.string.not_working) { _, _ -> openUrl(Constants.URL_DOUBLE_TAP) }
        .setPositiveButton(R.string.enable) { _, _ ->
            onEnable()
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        .show()
}
