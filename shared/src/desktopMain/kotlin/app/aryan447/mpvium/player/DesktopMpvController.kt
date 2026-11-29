package app.aryan447.mpvium.player

import app.aryan447.mpvium.platform.Platform
import com.sun.jna.Pointer
import com.sun.jna.StringArray
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

/**
 * Desktop [MpvController] backed by native `libmpv` via JNA.
 */
class DesktopMpvController : MpvController {
  private val _state = MutableStateFlow(MpvPlaybackState())
  override val state: StateFlow<MpvPlaybackState> = _state.asStateFlow()

  private var lib: DesktopMpvLibrary? = null
  private var handle: Pointer? = null
  private val running = AtomicBoolean(false)
  private var eventThread: Thread? = null

  override fun initialize(configDir: String?, windowId: Long?): Boolean {
    if (handle != null) return true

    val loaded = DesktopMpvLibrary.loadOrNull().getOrElse { err ->
      _state.update {
        it.copy(
          isAvailable = false,
          errorMessage = "libmpv not found: ${err.message}",
        )
      }
      return false
    }

    DesktopMpvLibrary.ensureCLocale()
    val ctx = loaded.mpv_create() ?: run {
      _state.update {
        it.copy(isAvailable = false, errorMessage = "mpv_create() returned null")
      }
      return false
    }

    val resolvedConfigDir = configDir ?: Platform.configDirPath()
    loaded.mpv_set_option_string(ctx, "config", "yes")
    loaded.mpv_set_option_string(ctx, "config-dir", resolvedConfigDir)
    loaded.mpv_set_option_string(ctx, "osc", "no")
    loaded.mpv_set_option_string(ctx, "input-default-bindings", "no")
    loaded.mpv_set_option_string(ctx, "keep-open", "yes")
    loaded.mpv_set_option_string(ctx, "hwdec", "auto-safe")
    if (windowId != null && windowId > 0L) {
      loaded.mpv_set_option_string(ctx, "wid", windowId.toString())
    }

    val initCode = loaded.mpv_initialize(ctx)
    if (initCode < 0) {
      val msg = loaded.mpv_error_string(initCode)
      loaded.mpv_terminate_destroy(ctx)
      _state.update {
        it.copy(isAvailable = false, errorMessage = "mpv_initialize failed: $msg")
      }
      return false
    }

    loaded.mpv_observe_property(ctx, 1L, "time-pos", DesktopMpvLibrary.MPV_FORMAT_DOUBLE)
    loaded.mpv_observe_property(ctx, 2L, "duration", DesktopMpvLibrary.MPV_FORMAT_DOUBLE)
    loaded.mpv_observe_property(ctx, 3L, "pause", DesktopMpvLibrary.MPV_FORMAT_FLAG)
    loaded.mpv_observe_property(ctx, 4L, "media-title", DesktopMpvLibrary.MPV_FORMAT_STRING)
    loaded.mpv_observe_property(ctx, 5L, "speed", DesktopMpvLibrary.MPV_FORMAT_DOUBLE)
    loaded.mpv_observe_property(ctx, 6L, "volume", DesktopMpvLibrary.MPV_FORMAT_DOUBLE)

    lib = loaded
    handle = ctx
    running.set(true)
    _state.update { it.copy(isAvailable = true, errorMessage = null) }

    eventThread = thread(isDaemon = true, name = "mpvium-mpv-events") {
      runEventLoop(loaded, ctx)
    }
    return true
  }

  private fun runEventLoop(loaded: DesktopMpvLibrary, ctx: Pointer) {
    while (running.get()) {
      val event = loaded.mpv_wait_event(ctx, 0.25) ?: continue
      when (event.event_id) {
        DesktopMpvLibrary.MPV_EVENT_NONE -> Unit
        DesktopMpvLibrary.MPV_EVENT_SHUTDOWN -> {
          running.set(false)
          _state.update { it.copy(isPlaying = false, isPaused = true) }
        }
        DesktopMpvLibrary.MPV_EVENT_FILE_LOADED -> {
          refreshProperties(loaded, ctx)
          _state.update { it.copy(isPlaying = true, isPaused = false, errorMessage = null) }
        }
        DesktopMpvLibrary.MPV_EVENT_END_FILE -> {
          _state.update { it.copy(isPlaying = false, isPaused = true) }
        }
        DesktopMpvLibrary.MPV_EVENT_PROPERTY_CHANGE -> {
          refreshProperties(loaded, ctx)
        }
      }
    }
  }

  private fun refreshProperties(loaded: DesktopMpvLibrary, ctx: Pointer) {
    val pos = readStringProp(loaded, ctx, "time-pos")?.toDoubleOrNull()
    val dur = readStringProp(loaded, ctx, "duration")?.toDoubleOrNull()
    val paused = readStringProp(loaded, ctx, "pause")?.let { it == "yes" }
    val title = readStringProp(loaded, ctx, "media-title")
    val speed = readStringProp(loaded, ctx, "speed")?.toDoubleOrNull()
    val volume = readStringProp(loaded, ctx, "volume")?.toDoubleOrNull()

    _state.update { current ->
      current.copy(
        positionSeconds = pos ?: current.positionSeconds,
        durationSeconds = dur ?: current.durationSeconds,
        isPaused = paused ?: current.isPaused,
        isPlaying = !(paused ?: current.isPaused) && current.currentPath != null,
        mediaTitle = title ?: current.mediaTitle,
        speed = speed ?: current.speed,
        volume = volume ?: current.volume,
      )
    }
  }

  private fun readStringProp(loaded: DesktopMpvLibrary, ctx: Pointer, name: String): String? {
    val ptr = loaded.mpv_get_property_string(ctx, name) ?: return null
    return try {
      ptr.getString(0)
    } finally {
      loaded.mpv_free(ptr)
    }
  }

  override fun loadFile(pathOrUrl: String) {
    _state.update { it.copy(currentPath = pathOrUrl, isPlaying = true, isPaused = false) }
    command("loadfile", pathOrUrl, "replace")
    setProperty("pause", "no")
  }

  override fun play() {
    setProperty("pause", "no")
  }

  override fun pause() {
    setProperty("pause", "yes")
  }

  override fun togglePause() {
    command("cycle", "pause")
  }

  override fun stop() {
    command("stop")
    _state.update {
      it.copy(isPlaying = false, isPaused = true, positionSeconds = 0.0, currentPath = null)
    }
  }

  override fun seekTo(seconds: Double) {
    command("seek", seconds.coerceAtLeast(0.0).toString(), "absolute")
  }

  override fun seekBy(deltaSeconds: Double) {
    command("seek", deltaSeconds.toString(), "relative")
  }

  override fun setSpeed(speed: Double) {
    setProperty("speed", speed.coerceIn(0.25, 4.0).toString())
  }

  override fun setVolume(volume: Double) {
    setProperty("volume", volume.coerceIn(0.0, 150.0).toString())
  }

  override fun setProperty(name: String, value: String) {
    val l = lib ?: return
    val ctx = handle ?: return
    l.mpv_set_property_string(ctx, name, value)
  }

  override fun getProperty(name: String): String? {
    val l = lib ?: return null
    val ctx = handle ?: return null
    return readStringProp(l, ctx, name)
  }

  override fun command(vararg args: String) {
    val l = lib ?: return
    val ctx = handle ?: return
    if (args.isEmpty()) return
    l.mpv_command(ctx, StringArray(args))
  }

  override fun release() {
    running.set(false)
    eventThread?.join(500)
    eventThread = null
    val l = lib
    val ctx = handle
    handle = null
    lib = null
    if (l != null && ctx != null) {
      l.mpv_terminate_destroy(ctx)
    }
  }
}
