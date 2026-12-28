package app.olauncher

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.olauncher.data.Prefs
import app.olauncher.helper.Debouncer
import app.olauncher.helper.NoteSync
import app.olauncher.helper.ScratchpadSync
import app.olauncher.helper.SyncError
import app.olauncher.helper.SyncResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** [folder] is empty when sync is off; [error] is set once syncing has kept failing for a while. */
data class SyncStatus(val folder: String, val error: SyncError? = null)

/** Shorter failures are normal, e.g. while Syncthing swaps the file. */
private const val SYNC_ERROR_DELAY_MS = 10_000L

/** The one owner of the note: every screen reads and changes it here, never through [Prefs]. */
class NoteViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = Prefs(application)
    private val saver = Debouncer(viewModelScope, 300L)
    private val _text = MutableStateFlow(prefs.scratchpadText)
    val text = _text.asStateFlow()
    private val _syncStatus = MutableStateFlow(SyncStatus(prefs.syncFolderUri))
    val syncStatus = _syncStatus.asStateFlow()
    private var failingSince: Long? = null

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
            report(ScratchpadSync.sync(getApplication(), prefs, ifChanged, _text::value, ::merge))
        }
    }

    /** Forgets the previous folder: what's in the new file and on the phone gets combined. */
    fun syncWith(folder: Uri): Job {
        save()
        return viewModelScope.launch {
            changeFolder(folder.toString())
            sync().join()
        }
    }

    fun stopSync(): Job = viewModelScope.launch { changeFolder("") }

    private suspend fun changeFolder(uri: String) {
        ScratchpadSync.changeFolder(prefs, uri)
        failingSince = null
        _syncStatus.value = SyncStatus(uri)
    }

    private fun report(result: SyncResult) {
        when (result) {
            SyncResult.Skipped -> {}

            SyncResult.Done -> {
                failingSince = null
                _syncStatus.value = _syncStatus.value.copy(error = null)
            }

            is SyncResult.Failed -> {
                val now = SystemClock.elapsedRealtime()
                val since = failingSince ?: now.also { failingSince = it }
                if (now - since >= SYNC_ERROR_DELAY_MS) {
                    _syncStatus.value = _syncStatus.value.copy(error = result.error)
                }
            }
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
