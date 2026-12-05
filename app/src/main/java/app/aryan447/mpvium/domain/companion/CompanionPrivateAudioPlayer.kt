package app.aryan447.mpvium.domain.companion

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

/**
 * Lightweight audio-only player for Late-Night Private Audio mode.
 * Streams the peer's active media on the phone's headphones while the TV/Tablet is muted,
 * staying synchronized with the host's playback position and pause state.
 */
class CompanionPrivateAudioPlayer(
  private val context: Context,
) {
  companion object {
    private const val TAG = "CompanionPrivateAudio"
    private const val DRIFT_THRESHOLD_MS = 650L
  }

  private var mediaPlayer: MediaPlayer? = null
  private var currentUrl: String? = null
  private var isPrepared = false
  private var pendingSeekMs: Long = 0L
  private var shouldPlay: Boolean = true

  private val _isActive = MutableStateFlow(false)
  val isActive: StateFlow<Boolean> = _isActive.asStateFlow()

  private val _isBuffering = MutableStateFlow(false)
  val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()

  fun start(streamUrl: String, positionSec: Double, isPaused: Boolean) {
    if (streamUrl.isBlank()) return
    if (currentUrl == streamUrl && mediaPlayer != null) {
      sync(positionSec, isPaused)
      return
    }

    stop()
    currentUrl = streamUrl
    pendingSeekMs = (positionSec * 1000.0).toLong().coerceAtLeast(0L)
    shouldPlay = !isPaused
    _isActive.value = true
    _isBuffering.value = true

    try {
      val player = MediaPlayer().apply {
        setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
            .build(),
        )
        setDataSource(context, Uri.parse(streamUrl))
        setOnPreparedListener { mp ->
          isPrepared = true
          _isBuffering.value = false
          if (pendingSeekMs > 0L) {
            mp.seekTo(pendingSeekMs.toInt())
          }
          if (shouldPlay) {
            mp.start()
          }
        }
        setOnErrorListener { _, what, extra ->
          Log.w(TAG, "Private audio MediaPlayer error: what=$what extra=$extra")
          _isBuffering.value = false
          true
        }
        setOnCompletionListener {
          _isActive.value = false
        }
        prepareAsync()
      }
      mediaPlayer = player
    } catch (e: Exception) {
      Log.w(TAG, "Failed to start private audio player", e)
      stop()
    }
  }

  fun sync(positionSec: Double, isPaused: Boolean) {
    val player = mediaPlayer ?: return
    shouldPlay = !isPaused
    if (!isPrepared) {
      pendingSeekMs = (positionSec * 1000.0).toLong().coerceAtLeast(0L)
      return
    }

    try {
      if (isPaused && player.isPlaying) {
        player.pause()
      } else if (!isPaused && !player.isPlaying) {
        player.start()
      }

      val targetMs = (positionSec * 1000.0).toLong().coerceAtLeast(0L)
      val currentMs = player.currentPosition.toLong()
      if (abs(targetMs - currentMs) > DRIFT_THRESHOLD_MS) {
        player.seekTo(targetMs.toInt())
      }
    } catch (e: Exception) {
      Log.d(TAG, "Private audio sync error", e)
    }
  }

  fun stop() {
    isPrepared = false
    currentUrl = null
    _isActive.value = false
    _isBuffering.value = false
    try {
      mediaPlayer?.release()
    } catch (_: Exception) {
    }
    mediaPlayer = null
  }
}
