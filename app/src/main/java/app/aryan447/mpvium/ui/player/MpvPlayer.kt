package app.aryan447.mpvium.ui.player

import `is`.xyz.mpv.MPV

/**
 * Holds the player instance owned by [MPVView].
 *
 * The app used to talk to a single global `MPVLib` object. The new library exposes
 * instance-based [MPV] players, so everything that is not the view itself goes
 * through this holder instead.
 */
object MpvPlayer {
  @Volatile
  private var current: MPV? = null

  val mpv: MPV
    get() = current ?: error("MPV is not initialized")

  val mpvOrNull: MPV?
    get() = current

  val isReady: Boolean
    get() = current != null

  fun attach(instance: MPV) {
    current = instance
  }

  fun detach(instance: MPV) {
    if (current === instance) current = null
  }
}
