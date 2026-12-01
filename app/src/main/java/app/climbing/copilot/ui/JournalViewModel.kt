package app.climbing.copilot.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.climbing.copilot.CopilotApp
import app.climbing.copilot.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class JournalViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = (app as CopilotApp).repository
    val journal = repository.changes.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val messages = Channel<String>(Channel.BUFFERED)
    val notices = messages.receiveAsFlow()
    private var writing = false
    fun <T> act(task: suspend JournalRepository.() -> T, done: (T) -> Unit = {}) {
        if (writing) return
        writing = true
        viewModelScope.launch {
            try { done(repository.task()) }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { messages.send(e.message ?: "Could not save this change.") }
            finally { writing = false }
        }
    }
    fun notice(text: String) { messages.trySend(text) }
}
