package app.aryan447.mpvium.ui.player

/**
 * Holds the active [Media3PlayerView] instance when the Media3 / ExoPlayer backend is active.
 *
 * Mirrors [MpvPlayer] so [PlayerViewModel], [MediaPlaybackService], and [MPVPipHelper] can
 * interact with Media3 without holding a direct reference to [PlayerActivity].
 */
object Media3PlayerHolder {
  @Volatile
  var current: Media3PlayerView? = null
    private set

  val isReady: Boolean
    get() = current != null

  fun attach(view: Media3PlayerView) {
    current = view
  }

  fun detach(view: Media3PlayerView) {
    if (current === view) current = null
  }
}
