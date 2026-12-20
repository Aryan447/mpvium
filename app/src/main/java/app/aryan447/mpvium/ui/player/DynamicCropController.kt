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
  private var isActive = false
  private var previousHwPlusDecoder: Decoder? = null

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
    if (!isActive || engine != null || width <= 0 || height <= 0) return
    startWithDimensions(width, height)
  }

  private fun startWithDimensions(width: Int, height: Int) {
    val newEngine = DynamicCropEngine(sourceWidth = width, sourceHeight = height)
    engine = newEngine

    runCatching {
      MpvPlayer.mpv.setPropertyDouble("panscan", 0.0)
      MpvPlayer.mpv.setPropertyDouble("video-aspect-override", -1.0)
      MpvPlayer.mpv.setPropertyString("video-crop", "")
    }

    insertCropdetectFilter(newEngine.currentLimit, replaceExisting = true)

    logJob?.cancel()
    logJob = scope.launch(Dispatchers.Default) {
      MpvPlayer.mpv.logFlow.collect { (prefix, _, text) ->
        if (!isActive || prefix != "ffmpeg") return@collect
        val activeEngine = engine ?: return@collect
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
    engine?.onPlaybackRestart()
  }

  private fun updateCropdetectLimit(limit: Int) {
    val rc = runCatching {
      MpvPlayer.mpv.command("vf-command", FILTER_LABEL, "limit", "$limit/255", "cropdetect")
    }.getOrElse { -1 }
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
    if (!isFilterInserted) {
      Log.w(TAG, "Failed to insert cropdetect filter (rc=$rc)")
    }
  }

  companion object {
    private const val TAG = "DynamicCropController"
    private const val FILTER_LABEL = "mpvium-dynamic-crop"
  }
}
