package app.aryan447.mpvium.utils.media

import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight in-memory queue for browser "Play Next" and "Add to Queue" actions.
 * PlayerActivity drains pending items into its active playlist when starting or advancing.
 */
object PlaybackQueueStore {
  private val _pendingUris = MutableStateFlow<List<Uri>>(emptyList())
  val pendingUris: StateFlow<List<Uri>> = _pendingUris.asStateFlow()

  fun playNext(uri: Uri) {
    _pendingUris.value = listOf(uri) + _pendingUris.value.filterNot { it == uri }
  }

  fun addToQueue(uri: Uri): Int {
    val updated = _pendingUris.value.filterNot { it == uri } + uri
    _pendingUris.value = updated
    return updated.size
  }

  fun hasPending(): Boolean = _pendingUris.value.isNotEmpty()

  fun popNext(): Uri? {
    val current = _pendingUris.value
    if (current.isEmpty()) return null
    val next = current.first()
    _pendingUris.value = current.drop(1)
    return next
  }

  fun drainAll(): List<Uri> {
    val items = _pendingUris.value
    if (items.isNotEmpty()) {
      _pendingUris.value = emptyList()
    }
    return items
  }
}
