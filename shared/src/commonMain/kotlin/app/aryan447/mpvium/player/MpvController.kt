package app.aryan447.mpvium.player

import kotlinx.coroutines.flow.StateFlow

/**
 * Snapshot of active mpv playback state shared across platforms.
 */
data class MpvPlaybackState(
  val isAvailable: Boolean = false,
  val isPlaying: Boolean = false,
  val isPaused: Boolean = true,
  val mediaTitle: String? = null,
  val currentPath: String? = null,
  val positionSeconds: Double = 0.0,
  val durationSeconds: Double = 0.0,
  val speed: Double = 1.0,
  val volume: Double = 100.0,
  val errorMessage: String? = null,
)

/**
 * Platform-agnostic libmpv playback controller.
 *
 * Android wraps `is.xyz.mpv.MPVLib`; Desktop binds directly to `libmpv` via JNA.
 */
interface MpvController {
  val state: StateFlow<MpvPlaybackState>

  fun initialize(configDir: String? = null, windowId: Long? = null): Boolean

  fun loadFile(pathOrUrl: String)

  fun play()

  fun pause()

  fun togglePause()

  fun stop()

  fun seekTo(seconds: Double)

  fun seekBy(deltaSeconds: Double)

  fun setSpeed(speed: Double)

  fun setVolume(volume: Double)

  fun setProperty(name: String, value: String)

  fun getProperty(name: String): String?

  fun command(vararg args: String)

  fun release()
}
