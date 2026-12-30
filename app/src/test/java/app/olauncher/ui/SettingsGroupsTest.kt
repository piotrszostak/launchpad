package app.olauncher.ui

import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.children
import androidx.core.view.descendants
import androidx.navigation.findNavController
import app.olauncher.MainActivity
import app.olauncher.R
import app.olauncher.data.Prefs
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The settings groups, top to bottom, and what the two rearranged ones hold. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pl")
class SettingsGroupsTest {
    @get:Rule
    val freshViewModels = FreshViewModels()

    @Test
    fun groupsAndTheirRows() {
        val prefs = Prefs(RuntimeEnvironment.getApplication())
        prefs.firstOpen = false
        prefs.launcherRestartTimestamp = System.currentTimeMillis()
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        activity.findNavController(R.id.nav_host_fragment)
            .navigate(R.id.action_mainFragment_to_settingsFragment)
        shadowOf(Looper.getMainLooper()).idle()

        val children = activity.findViewById<ViewGroup>(R.id.scrollLayout).children.toList()
        val groups = children.zipWithNext()
            .filter { (header, card) -> header is TextView && card is ViewGroup }
            .associate { (header, card) ->
                (header as TextView).text.toString() to titles(card as ViewGroup)
            }

        assertEquals(
            listOf(
                "Tekst w całej aplikacji",
                "Ekran główny",
                "Zegar i data",
                "Lista aplikacji",
                "Notatnik",
                "Gesty",
                "Kopia i synchronizacja",
                "Informacje"
            ),
            groups.keys.toList()
        )
        assertEquals(
            listOf(
                "Aplikacje na ekranie głównym", "Kolumny", "Rozmiar nazw aplikacji",
                "Odstęp aplikacji", "Ikony aplikacji", "Kolor tekstu", "Wyrównanie aplikacji",
                "Wysokość strefy aplikacji", "Odstęp pod aplikacjami", "Pasek powiadomień"
            ),
            groups["Ekran główny"]
        )
        assertEquals(listOf("Czcionka", "Rozmiar całego tekstu"), groups["Tekst w całej aplikacji"])
    }

    /** The first text of every row is its title. */
    private fun titles(card: ViewGroup) = card.children.filter { it.visibility == View.VISIBLE }
        .map { row ->
            val texts = if (row is ViewGroup) row.descendants else sequenceOf(row)
            texts.filterIsInstance<TextView>().first().text.toString()
        }.toList()
}
