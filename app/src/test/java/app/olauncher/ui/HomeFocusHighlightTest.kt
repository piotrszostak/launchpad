package app.olauncher.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Looper
import android.view.View
import androidx.test.platform.app.InstrumentationRegistry
import app.olauncher.MainActivity
import app.olauncher.R
import app.olauncher.data.Prefs
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The focused home screen must not get the system highlight: a white veil over the whole wallpaper. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeFocusHighlightTest {
    @get:Rule
    val freshViewModels = FreshViewModels()

    @Test
    fun focusedHomeScreenLeavesTheWallpaperClear() {
        InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
        val prefs = Prefs(RuntimeEnvironment.getApplication())
        prefs.firstOpen = false
        prefs.launcherRestartTimestamp = System.currentTimeMillis()
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        shadowOf(Looper.getMainLooper()).idle()

        val home = activity.findViewById<View>(R.id.mainLayout)
        home.requestFocus()
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(home.isFocused)

        val picture = Bitmap.createBitmap(home.width, home.height, Bitmap.Config.ARGB_8888)
        // The highlight fades in, starting from the first drawing.
        home.draw(Canvas(picture))
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
        picture.eraseColor(Color.TRANSPARENT)
        home.draw(Canvas(picture))
        assertEquals(Color.TRANSPARENT, picture.getPixel(home.width - 2, home.height / 3))
    }
}
