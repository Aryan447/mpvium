package app.aryan447.mpvium.ui.player

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.util.AttributeSet
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.drm.DefaultDrmSessionManager
import androidx.media3.exoplayer.drm.DefaultDrmSessionManagerProvider
import androidx.media3.exoplayer.drm.FrameworkMediaDrm
import androidx.media3.exoplayer.drm.LocalMediaDrmCallback
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.SubtitleView
import app.aryan447.mpvium.preferences.AudioPreferences
import app.aryan447.mpvium.preferences.SubtitlesPreferences
import app.aryan447.mpvium.utils.media.PipeUrlParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Native Android Media3 / ExoPlayer view backed by a [SurfaceView] for hardware
 * Dolby Vision and HDR10/HDR10+ output, plus a [SubtitleView] for captions.
 */
@OptIn(UnstableApi::class)
class Media3PlayerView @JvmOverloads constructor(
  context: Context,
  attrs: AttributeSet? = null,
) : FrameLayout(context, attrs),
  KoinComponent {

  companion object {
    private const val TAG = "Media3PlayerView"
  }

  private val audioPreferences: AudioPreferences by inject()
  private val subtitlesPreferences: SubtitlesPreferences by inject()
  private val sharedHttpClient: OkHttpClient by inject()

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private val aspectRatioLayout = AspectRatioFrameLayout(context).apply {
    layoutParams = LayoutParams(
      ViewGroup.LayoutParams.MATCH_PARENT,
      ViewGroup.LayoutParams.MATCH_PARENT,
      Gravity.CENTER,
    )
    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
  }

  private val surfaceView = SurfaceView(context).apply {
    layoutParams = ViewGroup.LayoutParams(
      ViewGroup.LayoutParams.MATCH_PARENT,
      ViewGroup.LayoutParams.MATCH_PARENT,
    )
  }

  private val subtitleView = SubtitleView(context).apply {
    layoutParams = LayoutParams(
      ViewGroup.LayoutParams.MATCH_PARENT,
      ViewGroup.LayoutParams.MATCH_PARENT,
    )
  }

  private var trackSelector: DefaultTrackSelector? = null
  var exoPlayer: ExoPlayer? = null
    private set

  private var httpDataSourceFactory: OkHttpDataSource.Factory? = null
  private var baseHttpHeaders: Map<String, String> = emptyMap()
  private var currentMediaUri: Uri? = null
  private var currentTitle: String? = null
  private var pendingClearKeyJwk: String? = null
  private var pendingDrmConfig: MediaItem.DrmConfiguration? = null
  private val externalSubtitles = mutableListOf<MediaItem.SubtitleConfiguration>()
  private var positionPollJob: Job? = null
  private var bufferingDebounceJob: Job? = null
  private var lastAppliedFrameRate = 0f
  private var isScrubbing = false
  private var lastSeekTargetMs = 0L
  private var ioRecoveryAttempts = 0

  // Track mapping: TrackNode.id -> (TrackGroup index, track index inside group)
  private val trackLookup = mutableMapOf<Int, Pair<Tracks.Group, Int>>()

  // Reactive state flows consumed by PlayerViewModel and PlayerActivity
  private val _paused = MutableStateFlow<Boolean?>(false)
  val paused: StateFlow<Boolean?> = _paused.asStateFlow()

  private val _positionSeconds = MutableStateFlow<Int?>(0)
  val positionSeconds: StateFlow<Int?> = _positionSeconds.asStateFlow()

  private val _precisePositionSeconds = MutableStateFlow(0f)
  val precisePositionSeconds: StateFlow<Float> = _precisePositionSeconds.asStateFlow()

  private val _durationSeconds = MutableStateFlow<Int?>(0)
  val durationSeconds: StateFlow<Int?> = _durationSeconds.asStateFlow()

  private val _preciseDurationSeconds = MutableStateFlow(0f)
  val preciseDurationSeconds: StateFlow<Float> = _preciseDurationSeconds.asStateFlow()

  private val _buffering = MutableStateFlow<Boolean?>(false)
  val buffering: StateFlow<Boolean?> = _buffering.asStateFlow()

  private val _playbackSpeed = MutableStateFlow<Float?>(1f)
  val playbackSpeed: StateFlow<Float?> = _playbackSpeed.asStateFlow()

  private val _mediaTitle = MutableStateFlow<String?>("")
  val mediaTitle: StateFlow<String?> = _mediaTitle.asStateFlow()

  private val _videoTracks = MutableStateFlow<List<TrackNode>>(emptyList())
  val videoTracks: StateFlow<List<TrackNode>> = _videoTracks.asStateFlow()

  private val _audioTracks = MutableStateFlow<List<TrackNode>>(emptyList())
  val audioTracks: StateFlow<List<TrackNode>> = _audioTracks.asStateFlow()

  private val _subtitleTracks = MutableStateFlow<List<TrackNode>>(emptyList())
  val subtitleTracks: StateFlow<List<TrackNode>> = _subtitleTracks.asStateFlow()

  private val _videoWidth = MutableStateFlow(0)
  val videoWidth: StateFlow<Int> = _videoWidth.asStateFlow()

  private val _videoHeight = MutableStateFlow(0)
  val videoHeight: StateFlow<Int> = _videoHeight.asStateFlow()

  private val _isDolbyVision = MutableStateFlow(false)
  val isDolbyVision: StateFlow<Boolean> = _isDolbyVision.asStateFlow()

  private val _decoderLabel = MutableStateFlow("Media3 (HW)")
  val decoderLabel: StateFlow<String> = _decoderLabel.asStateFlow()

  var onPlaybackEnded: (() -> Unit)? = null
  var onFirstFrameRendered: (() -> Unit)? = null
  var onPlaybackError: ((String) -> Unit)? = null

  init {
    setBackgroundColor(Color.BLACK)
    aspectRatioLayout.addView(surfaceView)
    addView(aspectRatioLayout)
    addView(subtitleView)
    applySubtitleStyle()
  }

  fun initialize(httpHeaders: Map<String, String> = emptyMap()) {
    if (exoPlayer != null) return

    // Derive from the app-wide client so every player shares one connection
    // pool and dispatcher instead of spinning up its own per playback.
    val okHttpClient = sharedHttpClient.newBuilder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(30, TimeUnit.SECONDS)
      .writeTimeout(10, TimeUnit.SECONDS)
      .retryOnConnectionFailure(true)
      .followRedirects(true)
      .followSslRedirects(true)
      .build()

    baseHttpHeaders = httpHeaders
    val okHttpFactory = OkHttpDataSource.Factory(okHttpClient).apply {
      if (httpHeaders.isNotEmpty()) {
        setDefaultRequestProperties(httpHeaders)
      }
    }
    httpDataSourceFactory = okHttpFactory

    val dataSourceFactory = DefaultDataSource.Factory(context, okHttpFactory)
    val defaultDrmProvider = DefaultDrmSessionManagerProvider()
    val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory).apply {
      setDrmSessionManagerProvider { mediaItem ->
        val jwk = pendingClearKeyJwk
        if (jwk != null && mediaItem.localConfiguration?.drmConfiguration?.scheme == C.CLEARKEY_UUID) {
          DefaultDrmSessionManager.Builder()
            .setUuidAndExoMediaDrmProvider(C.CLEARKEY_UUID, FrameworkMediaDrm.DEFAULT_PROVIDER)
            .build(LocalMediaDrmCallback(jwk.toByteArray(Charsets.UTF_8)))
        } else {
          defaultDrmProvider.get(mediaItem)
        }
      }
    }

    val selector = DefaultTrackSelector(context).apply {
      val preferredAudio = audioPreferences.preferredLanguages.get()
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
      val preferredSub = subtitlesPreferences.preferredLanguages.get()
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }

      setParameters(
        buildUponParameters()
          .apply {
            if (preferredAudio.isNotEmpty()) {
              setPreferredAudioLanguages(*preferredAudio.toTypedArray())
            }
            if (preferredSub.isNotEmpty()) {
              setPreferredTextLanguages(*preferredSub.toTypedArray())
            }
          },
      )
    }
    trackSelector = selector

    val renderersFactory = DefaultRenderersFactory(context)
      .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF)
      .setEnableDecoderFallback(true)

    val loadControl = DefaultLoadControl.Builder()
      .setBufferDurationsMs(
        /* minBufferMs = */ 15_000,
        /* maxBufferMs = */ 50_000,
        /* bufferForPlaybackMs = */ 1_500,
        /* bufferForPlaybackAfterRebufferMs = */ 3_000,
      )
      .build()

    val player = ExoPlayer.Builder(context, renderersFactory)
      .setTrackSelector(selector)
      .setMediaSourceFactory(mediaSourceFactory)
      .setLoadControl(loadControl)
      .setAudioAttributes(
        AudioAttributes.Builder()
          .setUsage(C.USAGE_MEDIA)
          .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
          .build(),
        /* handleAudioFocus = */ false,
      )
      .build()

    player.setVideoSurfaceView(surfaceView)
    player.addListener(playerListener)
    exoPlayer = player
    Media3PlayerHolder.attach(this)
    startPositionPolling()
  }

  fun setHttpHeaders(headers: Map<String, String>) {
    baseHttpHeaders = headers
    httpDataSourceFactory?.setDefaultRequestProperties(headers)
  }

  fun playUri(
    uri: Uri,
    title: String? = null,
    startPositionMs: Long = 0L,
    startPaused: Boolean = false,
  ) {
    val player = exoPlayer ?: return
    val parsed = PipeUrlParser.parse(uri.toString())
    val cleanUri = Uri.parse(parsed.baseUrl)
    currentMediaUri = cleanUri
    currentTitle = title
    externalSubtitles.clear()
    lastSeekTargetMs = startPositionMs.coerceAtLeast(0L)
    ioRecoveryAttempts = 0
    title?.let { _mediaTitle.value = it }

    val mergedHeaders = LinkedHashMap<String, String>(baseHttpHeaders).apply {
      putAll(parsed.headers)
    }
    httpDataSourceFactory?.apply {
      setUserAgent(mergedHeaders["User-Agent"])
      setDefaultRequestProperties(mergedHeaders)
    }

    if (parsed.isClearKey) {
      pendingClearKeyJwk = parsed.buildClearKeyJwkJson()
      val drmBuilder = MediaItem.DrmConfiguration.Builder(C.CLEARKEY_UUID)
      parsed.drmLicenseUrl?.let { drmBuilder.setLicenseUri(it) }
      pendingDrmConfig = drmBuilder.build()
    } else {
      pendingClearKeyJwk = null
      pendingDrmConfig = null
    }

    val mediaItem = buildMediaItem(cleanUri, title)
    player.setMediaItem(mediaItem, startPositionMs.coerceAtLeast(0L))
    player.playWhenReady = !startPaused
    player.prepare()
  }

  fun addExternalSubtitle(uri: Uri, mimeType: String?, label: String?, select: Boolean = true) {
    val player = exoPlayer ?: return
    val baseUri = currentMediaUri ?: return
    val resolvedMime = mimeType ?: guessSubtitleMimeType(uri.toString())
    val subConfig = MediaItem.SubtitleConfiguration.Builder(uri)
      .setMimeType(resolvedMime)
      .setLabel(label ?: uri.lastPathSegment ?: "External")
      .setSelectionFlags(if (select) C.SELECTION_FLAG_DEFAULT else 0)
      .build()
    externalSubtitles.add(subConfig)

    val pos = player.currentPosition
    val wasPlaying = player.playWhenReady
    val updatedItem = buildMediaItem(baseUri, currentTitle)
    player.setMediaItem(updatedItem, pos)
    player.playWhenReady = wasPlaying
    player.prepare()
  }

  private fun buildMediaItem(uri: Uri, title: String?): MediaItem {
    val builder = MediaItem.Builder().setUri(uri)
    val lowerPath = uri.path?.lowercase() ?: uri.toString().lowercase()
    when {
      lowerPath.endsWith(".m3u8") || lowerPath.contains(".m3u8?") -> builder.setMimeType(MimeTypes.APPLICATION_M3U8)
      lowerPath.endsWith(".mpd") || lowerPath.contains(".mpd?") -> builder.setMimeType(MimeTypes.APPLICATION_MPD)
    }
    pendingDrmConfig?.let { builder.setDrmConfiguration(it) }
    if (!title.isNullOrBlank()) {
      builder.setMediaMetadata(MediaMetadata.Builder().setTitle(title).build())
    }
    if (externalSubtitles.isNotEmpty()) {
      builder.setSubtitleConfigurations(externalSubtitles)
    }
    return builder.build()
  }

  fun setPaused(paused: Boolean) {
    exoPlayer?.playWhenReady = !paused
  }

  fun togglePause() {
    val player = exoPlayer ?: return
    player.playWhenReady = !player.playWhenReady
  }

  fun setScrubbing(scrubbing: Boolean) {
    isScrubbing = scrubbing
    if (scrubbing) {
      bufferingDebounceJob?.cancel()
      _buffering.value = false
    }
  }

  fun seekToSeconds(seconds: Float, exact: Boolean = false) {
    val player = exoPlayer ?: return
    val targetMs = (seconds * 1000f).toLong().coerceAtLeast(0L)
    val durationMs = player.duration
    val clampedMs = if (durationMs != C.TIME_UNSET && durationMs > 0) {
      targetMs.coerceIn(0L, durationMs)
    } else {
      targetMs
    }
    lastSeekTargetMs = clampedMs
    player.setSeekParameters(if (exact) SeekParameters.EXACT else SeekParameters.CLOSEST_SYNC)
    player.seekTo(clampedMs)
    _precisePositionSeconds.value = clampedMs / 1000f
    _positionSeconds.value = (clampedMs / 1000L).toInt()
  }

  fun seekBySeconds(deltaSeconds: Int) {
    val player = exoPlayer ?: return
    val currentMs = player.currentPosition
    seekToSeconds((currentMs / 1000f) + deltaSeconds)
  }

  fun setPlaybackSpeed(speed: Float) {
    val clamped = speed.coerceIn(0.25f, 4.0f)
    exoPlayer?.setPlaybackSpeed(clamped)
    _playbackSpeed.value = clamped
  }

  fun setVideoAspect(aspect: VideoAspect) {
    aspectRatioLayout.resizeMode = when (aspect) {
      VideoAspect.Fit -> AspectRatioFrameLayout.RESIZE_MODE_FIT
      VideoAspect.Crop -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
      VideoAspect.Stretch -> AspectRatioFrameLayout.RESIZE_MODE_FILL
      VideoAspect.DynamicCrop -> AspectRatioFrameLayout.RESIZE_MODE_FIT
    }
  }

  fun setVideoZoom(zoom: Float) {
    // mpv uses log2 scale (0 = 1x, 1 = 2x, -1 = 0.5x)
    val scale = Math.pow(2.0, zoom.toDouble()).toFloat().coerceIn(0.25f, 4.0f)
    aspectRatioLayout.scaleX = scale
    aspectRatioLayout.scaleY = scale
  }

  fun setVideoPan(panX: Float, panY: Float) {
    aspectRatioLayout.translationX = panX * width
    aspectRatioLayout.translationY = panY * height
  }

  fun selectTrack(trackId: Int) {
    val selector = trackSelector ?: return
    val (group, trackIndex) = trackLookup[trackId] ?: return
    val params = selector.buildUponParameters()
      .setTrackTypeDisabled(group.type, false)
      .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, trackIndex))
      .build()
    selector.setParameters(params)
  }

  fun clearVideoQualityOverride() {
    val selector = trackSelector ?: return
    val params = selector.buildUponParameters()
      .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
      .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
      .setMaxVideoSize(Int.MAX_VALUE, Int.MAX_VALUE)
      .build()
    selector.setParameters(params)
  }

  fun disableTrackType(trackType: @C.TrackType Int) {
    val selector = trackSelector ?: return
    val params = selector.buildUponParameters()
      .setTrackTypeDisabled(trackType, true)
      .build()
    selector.setParameters(params)
  }

  fun applySubtitleStyle() {
    val fontSize = subtitlesPreferences.fontSize.get().coerceIn(12, 96)
    val bold = subtitlesPreferences.bold.get()
    val italic = subtitlesPreferences.italic.get()
    val typeface = when {
      bold && italic -> Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC)
      bold -> Typeface.DEFAULT_BOLD
      italic -> Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
      else -> Typeface.DEFAULT
    }
    val textColor = subtitlesPreferences.textColor.get()
    val bgColor = subtitlesPreferences.backgroundColor.get()
    val borderColor = subtitlesPreferences.borderColor.get()

    subtitleView.setStyle(
      CaptionStyleCompat(
        textColor,
        bgColor,
        Color.TRANSPARENT,
        CaptionStyleCompat.EDGE_TYPE_OUTLINE,
        borderColor,
        typeface,
      ),
    )
    subtitleView.setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, (fontSize * 0.45f).coerceIn(12f, 42f))
  }

  fun release() {
    positionPollJob?.cancel()
    positionPollJob = null
    bufferingDebounceJob?.cancel()
    bufferingDebounceJob = null
    scope.cancel()
    Media3PlayerHolder.detach(this)
    exoPlayer?.removeListener(playerListener)
    exoPlayer?.release()
    exoPlayer = null
    trackSelector = null
  }

  private fun startPositionPolling() {
    positionPollJob?.cancel()
    positionPollJob = scope.launch {
      while (isActive) {
        val player = exoPlayer
        if (player != null && !isScrubbing) {
          val posMs = player.currentPosition.coerceAtLeast(0L)
          val durMs = player.duration
          _precisePositionSeconds.value = posMs / 1000f
          _positionSeconds.value = (posMs / 1000L).toInt()
          if (durMs != C.TIME_UNSET && durMs > 0L) {
            _preciseDurationSeconds.value = durMs / 1000f
            _durationSeconds.value = (durMs / 1000L).toInt()
          }
        }
        delay(200L)
      }
    }
  }

  private val playerListener = object : Player.Listener {
    override fun onIsPlayingChanged(isPlaying: Boolean) {
      val player = exoPlayer ?: return
      _paused.value = !player.playWhenReady
    }

    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
      _paused.value = !playWhenReady
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
      if (playbackState == Player.STATE_BUFFERING) {
        if (!isScrubbing && bufferingDebounceJob?.isActive != true) {
          bufferingDebounceJob = scope.launch {
            delay(280L)
            if (!isScrubbing && exoPlayer?.playbackState == Player.STATE_BUFFERING) {
              _buffering.value = true
            }
          }
        }
      } else {
        bufferingDebounceJob?.cancel()
        _buffering.value = false
      }
      if (playbackState == Player.STATE_READY) {
        ioRecoveryAttempts = 0
        val durMs = exoPlayer?.duration ?: C.TIME_UNSET
        if (durMs != C.TIME_UNSET && durMs > 0L) {
          _preciseDurationSeconds.value = durMs / 1000f
          _durationSeconds.value = (durMs / 1000L).toInt()
        }
      } else if (playbackState == Player.STATE_ENDED) {
        onPlaybackEnded?.invoke()
      }
    }

    override fun onRenderedFirstFrame() {
      onFirstFrameRendered?.invoke()
    }

    override fun onVideoSizeChanged(videoSize: VideoSize) {
      if (videoSize.width > 0 && videoSize.height > 0) {
        _videoWidth.value = videoSize.width
        _videoHeight.value = videoSize.height
        val aspect = (videoSize.width * videoSize.pixelWidthHeightRatio) / videoSize.height.toFloat()
        aspectRatioLayout.setAspectRatio(aspect)
      }
    }

    override fun onTracksChanged(tracks: Tracks) {
      updateTracks(tracks)
    }

    override fun onCues(cueGroup: CueGroup) {
      subtitleView.setCues(cueGroup.cues)
    }

    override fun onPlayerError(error: PlaybackException) {
      val player = exoPlayer
      val isRecoverableIo = error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
        error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ||
        error.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED ||
        error.errorCode == PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE ||
        error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS
      if (player != null && isRecoverableIo && ioRecoveryAttempts < 2) {
        ioRecoveryAttempts++
        val resumeMs = lastSeekTargetMs.takeIf { it > 0L } ?: player.currentPosition.coerceAtLeast(0L)
        Log.w(TAG, "Recovering Media3 from ${error.errorCodeName} at ${resumeMs}ms (attempt $ioRecoveryAttempts)")
        player.prepare()
        player.seekTo(resumeMs)
        return
      }
      Log.e(TAG, "Media3 playback error: ${error.errorCodeName}", error)
      onPlaybackError?.invoke(error.localizedMessage ?: error.errorCodeName)
    }
  }

  private fun updateTracks(tracks: Tracks) {
    trackLookup.clear()
    val videoList = mutableListOf<TrackNode>()
    val audioList = mutableListOf<TrackNode>()
    val subList = mutableListOf<TrackNode>()
    var nextId = 1
    var detectedDolbyVision = false

    for (group in tracks.groups) {
      val typeStr = when (group.type) {
        C.TRACK_TYPE_VIDEO -> "video"
        C.TRACK_TYPE_AUDIO -> "audio"
        C.TRACK_TYPE_TEXT -> "sub"
        else -> continue
      }

      for (i in 0 until group.length) {
        val format: Format = group.getTrackFormat(i)
        val id = nextId++
        trackLookup[id] = group to i

        val isDv = format.sampleMimeType == MimeTypes.VIDEO_DOLBY_VISION ||
          (format.codecs?.contains("dvhe", ignoreCase = true) == true) ||
          (format.codecs?.contains("dvh1", ignoreCase = true) == true)
        if (isDv && group.isTrackSelected(i)) {
          detectedDolbyVision = true
          syncSurfaceFrameRate(format.frameRate)
        } else if (group.type == C.TRACK_TYPE_VIDEO && group.isTrackSelected(i)) {
          syncSurfaceFrameRate(format.frameRate)
        }

        val node = TrackNode(
          id = id,
          type = typeStr,
          title = format.label,
          lang = format.language,
          default = (format.selectionFlags and C.SELECTION_FLAG_DEFAULT) != 0,
          forced = (format.selectionFlags and C.SELECTION_FLAG_FORCED) != 0,
          selected = group.isTrackSelected(i),
          external = false,
          codec = format.sampleMimeType ?: format.codecs,
          demuxW = format.width.takeIf { it > 0 }?.toLong(),
          demuxH = format.height.takeIf { it > 0 }?.toLong(),
          demuxChannelCount = format.channelCount.takeIf { it > 0 }?.toLong(),
          demuxSampleRate = format.sampleRate.takeIf { it > 0 }?.toLong(),
          demuxFps = format.frameRate.takeIf { it > 0f }?.toDouble(),
          demuxBitrate = format.bitrate.takeIf { it > 0 }?.toLong(),
          dolbyVisionProfile = if (isDv) 1L else null,
        )

        when (group.type) {
          C.TRACK_TYPE_VIDEO -> videoList.add(node)
          C.TRACK_TYPE_AUDIO -> audioList.add(node)
          C.TRACK_TYPE_TEXT -> subList.add(node)
        }
      }
    }

    _isDolbyVision.value = detectedDolbyVision
    _decoderLabel.value = if (detectedDolbyVision) "Media3 (DV)" else "Media3 (HW)"
    _videoTracks.value = videoList
    _audioTracks.value = audioList
    _subtitleTracks.value = subList
  }

  private fun syncSurfaceFrameRate(fps: Float) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
    if (fps <= 0f || fps > 120f || kotlin.math.abs(fps - lastAppliedFrameRate) < 0.01f) return
    val surface: Surface = surfaceView.holder?.surface ?: return
    if (!surface.isValid) return
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        surface.setFrameRate(
          fps,
          Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE,
          Surface.CHANGE_FRAME_RATE_ONLY_IF_SEAMLESS,
        )
      } else {
        surface.setFrameRate(fps, Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE)
      }
      lastAppliedFrameRate = fps
    }
  }

  private fun guessSubtitleMimeType(path: String): String {
    val ext = File(path).extension.lowercase()
    return when (ext) {
      "srt" -> MimeTypes.APPLICATION_SUBRIP
      "vtt" -> MimeTypes.TEXT_VTT
      "ass", "ssa" -> MimeTypes.TEXT_SSA
      "ttml", "xml", "dfxp" -> MimeTypes.APPLICATION_TTML
      else -> MimeTypes.APPLICATION_SUBRIP
    }
  }
}
