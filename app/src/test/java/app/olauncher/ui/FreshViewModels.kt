package app.olauncher.ui

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory
import java.lang.reflect.Modifier
import org.junit.rules.ExternalResource

/**
 * androidx keeps the first application it sees in a static field and hands it to every view model.
 * Robolectric makes a new application for each test, so without this rule a screen started later
 * reads and writes the data of an earlier test. Use it in every test that starts [app.olauncher.MainActivity].
 */
class FreshViewModels : ExternalResource() {
    override fun before() {
        AndroidViewModelFactory::class.java.declaredFields
            .single {
                Modifier.isStatic(it.modifiers) && it.type == AndroidViewModelFactory::class.java
            }
            .apply { isAccessible = true }
            .set(null, null)
    }
}
