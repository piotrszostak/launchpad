package app.olauncher.helper

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.launch

/** Collects while [owner] is on screen. In a fragment pass viewLifecycleOwner: [collector] touches its views. */
fun <T> Flow<T>.collectWhileStarted(owner: LifecycleOwner, collector: FlowCollector<T>) {
    owner.lifecycleScope.launch {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) { collect(collector) }
    }
}
