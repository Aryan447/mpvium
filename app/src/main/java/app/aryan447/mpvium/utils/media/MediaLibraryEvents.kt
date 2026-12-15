package app.aryan447.mpvium.utils.media

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Simple app-wide event bus to notify screens/viewmodels when the media library changes
 * (copy/move/delete/rename, private storage move/restore, rescans, etc.).
 */
object MediaLibraryEvents {
  data class RecentlyMarkedWatchedEvent(
    val mediaIdentifier: String,
    val previousPosition: Int,
  )

  private val _changes =
    MutableSharedFlow<Unit>(replay = 0, extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
  val changes: SharedFlow<Unit> = _changes

  private val _recentlyMarkedWatched = MutableStateFlow<RecentlyMarkedWatchedEvent?>(null)
  val recentlyMarkedWatched: StateFlow<RecentlyMarkedWatchedEvent?> = _recentlyMarkedWatched.asStateFlow()

  fun notifyChanged() {
    _changes.tryEmit(Unit)
  }

  fun postRecentlyMarkedWatched(
    mediaIdentifier: String,
    previousPosition: Int,
  ) {
    _recentlyMarkedWatched.value = RecentlyMarkedWatchedEvent(
      mediaIdentifier = mediaIdentifier,
      previousPosition = previousPosition,
    )
  }

  fun clearRecentlyMarkedWatched() {
    _recentlyMarkedWatched.value = null
  }
}
