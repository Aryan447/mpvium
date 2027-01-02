package app.aryan447.mpvium.ui.player

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Coordinates [DynamicCropEngine] with libmpv's `cropdetect` video filter,
 * log stream, and `video-crop` property.
 */
internal class DynamicCropController(
  private val scope: CoroutineScope,
) {
  private var engine: DynamicCropEngine? = null
  private var logJob: Job? = null
  private var isFilterInserted = false
  private var insertedLimit = DynamicCropEngine.DEFAULT_DETECT_LIMIT
  private var isActive = false
  private var previousHwPlusDecoder: Decoder? = null
  private var sourceWidth = 0
  private var sourceHeight = 0
  private var originalMsgLevel: String? = null

  fun isRunning(): Boolean = isActive

  fun start(
    currentHwdec: String?,
    onSwitchToHwCopy: () -> Unit,
  ) {
    if (isActive) return
    isActive = true

    if (currentHwdec == Decoder.HWPlus.value) {
      previousHwPlusDecoder = Decoder.HWPlus
      onSwitchToHwCopy()
    }

    val width = runCatching {
      MpvPlayer.mpv.getPropertyInt("width") ?: MpvPlayer.mpv.getPropertyInt("video-params/w")
    }.getOrNull() ?: 0
    val height = runCatching {
      MpvPlayer.mpv.getPropertyInt("height") ?: MpvPlayer.mpv.getPropertyInt("video-params/h")
    }.getOrNull() ?: 0

    if (width <= 0 || height <= 0) {
      Log.d(TAG, "Deferring DynamicCrop start until video dimensions are ready")
      return
    }

    startWithDimensions(width, height)
  }

  fun onVideoDimensionsReady(width: Int, height: Int) {
    if (!isActive || width <= 0 || height <= 0) return
    if (engine != null && width == sourceWidth && height == sourceHeight) return
    startWithDimensions(width, height)
  }

  /** `cropdetect` cannot read `HW+` surfaces, so fall back once that decoder becomes active. */
  fun onHwdecChanged(
    currentHwdec: String?,
    onSwitchToHwCopy: () -> Unit,
  ) {
    if (!isActive || currentHwdec != Decoder.HWPlus.value) return
    previousHwPlusDecoder = Decoder.HWPlus
    onSwitchToHwCopy()
  }

  private fun startWithDimensions(width: Int, height: Int) {
    val newEngine = DynamicCropEngine(sourceWidth = width, sourceHeight = height)
    engine = newEngine
    sourceWidth = width
    sourceHeight = height

    runCatching {
      MpvPlayer.mpv.setPropertyDouble("panscan", 0.0)
      MpvPlayer.mpv.setPropertyDouble("video-aspect-override", -1.0)
      MpvPlayer.mpv.setPropertyString("video-crop", "")
    }

    enableCropdetectLog()
    insertCropdetectFilter(newEngine.currentLimit, replaceExisting = true)

    logJob?.cancel()
    logJob = scope.launch(Dispatchers.Default) {
      MpvPlayer.mpv.logFlow.collect { (prefix, _, text) ->
        if (!isActive || prefix != "ffmpeg") return@collect
        val activeEngine = engine ?: return@collect
        if (activeEngine !== newEngine) return@collect
        val actions = activeEngine.onLogLine(text)
        for (action in actions) {
          when (action) {
            is DynamicCropEngine.Action.ApplyCrop -> {
              val cropValue = if (action.isSource) "" else action.rect.mpvVideoCrop
              runCatching { MpvPlayer.mpv.setPropertyString("video-crop", cropValue) }
            }
            is DynamicCropEngine.Action.UpdateLimit -> {
              updateCropdetectLimit(action.limit)
            }
          }
        }
      }
    }
  }

  /**
   * Stops dynamic crop, removes the `cropdetect` filter, and clears `video-crop`.
   * Returns the decoder to restore if we previously fell back from `HW+`.
   */
  fun stop(restoreDecoder: Boolean = true): Decoder? {
    isActive = false
    logJob?.cancel()
    logJob = null
    engine = null

    if (isFilterInserted) {
      runCatching { MpvPlayer.mpv.command("vf", "remove", "@$FILTER_LABEL") }
      isFilterInserted = false
    }
    restoreLogLevel()
    runCatching { MpvPlayer.mpv.setPropertyString("video-crop", "") }

    val toRestore = if (restoreDecoder) previousHwPlusDecoder else null
    previousHwPlusDecoder = null
    return toRestore
  }

  fun onPauseChanged(paused: Boolean) {
    engine?.isPaused = paused
  }

  fun onSeek() {
    engine?.onSeek()
  }

  fun onPlaybackRestart() {
    val activeEngine = engine ?: return
    // Seeking rebuilds the filter graph with its initial limit; bring it back in sync.
    val limit = activeEngine.currentLimit
    if (limit != insertedLimit) {
      runCatching { sendCropdetectLimit(limit) }
    }
    activeEngine.onPlaybackRestart()
  }

  /**
   * `cropdetect` reports at verbose level, but the player library only forwards what
   * `msg-level` allows (`warn` by default), so raise it for ffmpeg while crop is active.
   */
  private fun enableCropdetectLog() {
    if (originalMsgLevel != null) return
    runCatching {
      val current = MpvPlayer.mpv.getPropertyString("msg-level").orEmpty()
      val raised = if (current.isEmpty()) FFMPEG_LOG_LEVEL else "$current,$FFMPEG_LOG_LEVEL"
      MpvPlayer.mpv.setPropertyString("msg-level", raised)
      originalMsgLevel = current
    }.onFailure { Log.w(TAG, "Failed to enable cropdetect output", it) }
  }

  private fun restoreLogLevel() {
    val original = originalMsgLevel ?: return
    originalMsgLevel = null
    runCatching { MpvPlayer.mpv.setPropertyString("msg-level", original) }
  }

  private fun sendCropdetectLimit(limit: Int): Int =
    MpvPlayer.mpv.command("vf-command", FILTER_LABEL, "limit", "$limit/255", "cropdetect")

  private fun updateCropdetectLimit(limit: Int) {
    val rc = runCatching { sendCropdetectLimit(limit) }.getOrElse { -1 }
    if (rc < 0) {
      insertCropdetectFilter(limit, replaceExisting = true)
    }
  }

  private fun insertCropdetectFilter(limit: Int, replaceExisting: Boolean) {
    if (replaceExisting && isFilterInserted) {
      runCatching { MpvPlayer.mpv.command("vf", "remove", "@$FILTER_LABEL") }
      isFilterInserted = false
    }
    val graph = "@$FILTER_LABEL:lavfi=[split[a][b];[b]cropdetect@dyn_cd=limit=$limit/255:round=${DynamicCropEngine.DEFAULT_DETECT_ROUND}:reset=1,nullsink;[a]null]"
    val rc = runCatching { MpvPlayer.mpv.command("vf", "pre", graph) }.getOrElse { -1 }
    isFilterInserted = rc >= 0
    insertedLimit = limit
    if (!isFilterInserted) {
      Log.w(TAG, "Failed to insert cropdetect filter (rc=$rc)")
    }
  }

  companion object {
    private const val TAG = "DynamicCropController"
    private const val FILTER_LABEL = "mpvium-dynamic-crop"
    private const val FFMPEG_LOG_LEVEL = "ffmpeg=v"
  }
}
