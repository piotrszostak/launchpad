package app.olauncher

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.olauncher.data.Prefs
import app.olauncher.helper.Debouncer
import app.olauncher.helper.NoteSync
import app.olauncher.helper.ScratchpadSync
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** The one owner of the note: every screen reads and changes it here, never through [Prefs]. */
class NoteViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = Prefs(application)
    private val saver = Debouncer(viewModelScope, 300L)
    private val _text = MutableStateFlow(prefs.scratchpadText)
    val text = _text.asStateFlow()

    fun edit(text: String) {
        if (text == _text.value) return
        _text.value = text
        saver.submit { prefs.scratchpadText = _text.value }
    }

    fun replace(text: String) {
        _text.value = text
        save()
    }

    /** Saves at once, then syncs in the background. [ifChanged] is for polling, see [ScratchpadSync]. */
    fun sync(ifChanged: Boolean = false): Job {
        save()
        return viewModelScope.launch {
            ScratchpadSync.sync(getApplication(), prefs, ifChanged, _text::value, ::merge)
        }
    }

    /** Forgets the previous folder: what's in the new file and on the phone gets combined. */
    fun syncWith(folder: Uri): Job {
        save()
        return viewModelScope.launch {
            ScratchpadSync.changeFolder(prefs, folder.toString())
            sync().join()
        }
    }

    /** [synced] was made from [before]; whatever was typed since then stays. */
    private fun merge(before: String, synced: String) {
        _text.value = NoteSync.merge(base = before, file = synced, phone = _text.value)
        save()
    }

    private fun save() {
        saver.cancel()
        prefs.scratchpadText = _text.value
    }
}
