package app.aryan447.mpvium.ui.player

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.provider.OpenableColumns
import android.provider.Settings
import android.util.DisplayMetrics
import android.util.Log
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.compose.ui.graphics.luminance
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import app.aryan447.mpvium.R
import app.aryan447.mpvium.preferences.AudioPreferences
import app.aryan447.mpvium.preferences.GesturePreferences
import app.aryan447.mpvium.preferences.PlayerPreferences
import app.aryan447.mpvium.preferences.SubtitlesPreferences
import app.aryan447.mpvium.ui.player.controls.components.panels.toColorHexString
import app.aryan447.mpvium.repository.wyzie.WyzieSearchRepository
import app.aryan447.mpvium.repository.wyzie.WyzieSubtitle
import app.aryan447.mpvium.utils.media.ChecksumUtils
import app.aryan447.mpvium.utils.media.MediaInfoParser
import app.aryan447.mpvium.utils.media.SubtitleReleaseParser
import `is`.xyz.mpv.MPV
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.serialization.json.Json
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import androidx.documentfile.provider.DocumentFile
import app.aryan447.mpvium.preferences.AdvancedPreferences
import kotlin.properties.ReadOnlyProperty
import kotlin.reflect.KProperty
import `is`.xyz.mpv.propFlow
import `is`.xyz.mpv.MPVNode


enum class RepeatMode {
  OFF,      // No repeat
  ONE,      // Repeat current file
  ALL       // Repeat all (playlist)
}

class PlayerViewModelProviderFactory(
  private val host: PlayerHost,
) : ViewModelProvider.Factory {
  override fun <T : ViewModel> create(
    modelClass: Class<T>,
    extras: CreationExtras,
  ): T {
    if (modelClass.isAssignableFrom(PlayerViewModel::class.java)) {
      @Suppress("UNCHECKED_CAST")
      return PlayerViewModel(host) as T
    }
    throw IllegalArgumentException("Unknown ViewModel class")
  }
}

@Suppress("TooManyFunctions")
class PlayerViewModel(
  private val host: PlayerHost,
) : ViewModel(),
  KoinComponent {
  private val playerPreferences: PlayerPreferences by inject()
  private val gesturePreferences: GesturePreferences by inject()
  private val audioPreferences: AudioPreferences by inject()
  private val subtitlesPreferences: SubtitlesPreferences by inject()
  private val advancedPreferences: AdvancedPreferences by inject()
  private val json: Json by inject()
  private val playbackStateDao: app.aryan447.mpvium.database.dao.PlaybackStateDao by inject()
  private val wyzieRepository: WyzieSearchRepository by inject()
  private val introSkipRepository: app.aryan447.mpvium.repository.intro.IntroSkipRepository by inject()
  private val explainRepository: app.aryan447.mpvium.repository.explain.ExplainRepository by inject()
  private val appearancePreferences: app.aryan447.mpvium.preferences.AppearancePreferences by inject()
  private val decoderPreferences: app.aryan447.mpvium.preferences.DecoderPreferences by inject()
  private val anime4kManager: app.aryan447.mpvium.domain.anime4k.Anime4KManager by inject()
  private val browserPreferences: app.aryan447.mpvium.preferences.BrowserPreferences by inject()
  private val subtitleProfileRepository: app.aryan447.mpvium.repository.subtitle.SubtitleProfileRepository by inject()

  // Playlist items for the playlist sheet
  private val _playlistItems = kotlinx.coroutines.flow.MutableStateFlow<List<app.aryan447.mpvium.ui.player.controls.components.sheets.PlaylistItem>>(emptyList())
  val playlistItems: kotlinx.coroutines.flow.StateFlow<List<app.aryan447.mpvium.ui.player.controls.components.sheets.PlaylistItem>> = _playlistItems.asStateFlow()

  // Wyzie Search Results
  private val _wyzieSearchResults = MutableStateFlow<List<WyzieSubtitle>>(emptyList())
  val wyzieSearchResults: StateFlow<List<WyzieSubtitle>> = _wyzieSearchResults.asStateFlow()

  private val _isDownloadingSub = MutableStateFlow(false)
  val isDownloadingSub: StateFlow<Boolean> = _isDownloadingSub.asStateFlow()

  /** URLs of individual search results currently being downloaded. */
  private val _downloadingSubtitleUrls = MutableStateFlow<Set<String>>(emptySet())
  val downloadingSubtitleUrls: StateFlow<Set<String>> = _downloadingSubtitleUrls.asStateFlow()

  private val _isSearchingSub = MutableStateFlow(false)
  val isSearchingSub: StateFlow<Boolean> = _isSearchingSub.asStateFlow()

  /** Only the newest subtitle search may publish results or clear the spinner. */
  private var subtitleSearchGeneration = 0

  private val _isOnlineSectionExpanded = MutableStateFlow(true)
  val isOnlineSectionExpanded: StateFlow<Boolean> = _isOnlineSectionExpanded.asStateFlow()

  // Media Search / Autocomplete
  private val _mediaSearchResults = MutableStateFlow<List<app.aryan447.mpvium.repository.wyzie.WyzieTmdbResult>>(emptyList())
  val mediaSearchResults: StateFlow<List<app.aryan447.mpvium.repository.wyzie.WyzieTmdbResult>> = _mediaSearchResults.asStateFlow()

  private val _isSearchingMedia = MutableStateFlow(false)
  val isSearchingMedia: StateFlow<Boolean> = _isSearchingMedia.asStateFlow()

  // TV Show Details
  private val _selectedMedia = MutableStateFlow<app.aryan447.mpvium.repository.wyzie.WyzieTmdbResult?>(null)
  val selectedMedia: StateFlow<app.aryan447.mpvium.repository.wyzie.WyzieTmdbResult?> = _selectedMedia.asStateFlow()

  private val _selectedTvShow = MutableStateFlow<app.aryan447.mpvium.repository.wyzie.WyzieTvShowDetails?>(null)
  val selectedTvShow: StateFlow<app.aryan447.mpvium.repository.wyzie.WyzieTvShowDetails?> = _selectedTvShow.asStateFlow()

  private val _isFetchingTvDetails = MutableStateFlow(false)
  val isFetchingTvDetails: StateFlow<Boolean> = _isFetchingTvDetails.asStateFlow()

  // Season / Episode
  private val _selectedSeason = MutableStateFlow<app.aryan447.mpvium.repository.wyzie.WyzieSeason?>(null)
  val selectedSeason: StateFlow<app.aryan447.mpvium.repository.wyzie.WyzieSeason?> = _selectedSeason.asStateFlow()

  private val _seasonEpisodes = MutableStateFlow<List<app.aryan447.mpvium.repository.wyzie.WyzieEpisode>>(emptyList())
  val seasonEpisodes: StateFlow<List<app.aryan447.mpvium.repository.wyzie.WyzieEpisode>> = _seasonEpisodes.asStateFlow()

  private val _isFetchingEpisodes = MutableStateFlow(false)
  val isFetchingEpisodes: StateFlow<Boolean> = _isFetchingEpisodes.asStateFlow()

  private val _selectedEpisode = MutableStateFlow<app.aryan447.mpvium.repository.wyzie.WyzieEpisode?>(null)
  val selectedEpisode: StateFlow<app.aryan447.mpvium.repository.wyzie.WyzieEpisode?> = _selectedEpisode.asStateFlow()

  fun toggleOnlineSection() {
      _isOnlineSectionExpanded.value = !_isOnlineSectionExpanded.value
  }

  // Cache for video metadata to avoid re-extracting — LruCache handles bounds + thread-safety
  private val metadataCache = object : android.util.LruCache<String, Pair<String, String>>(100) {}

  private fun updateMetadataCache(key: String, value: Pair<String, String>) {
    metadataCache.put(key, value)
  }

  // Unified playback state flows (fed by either libmpv or Media3 backend)
  private val _isMedia3Active = MutableStateFlow(false)
  val isMedia3Active: StateFlow<Boolean> = _isMedia3Active.asStateFlow()

  private val _isDolbyVision = MutableStateFlow(false)
  val isDolbyVision: StateFlow<Boolean> = _isDolbyVision.asStateFlow()

  private val _pausedState = MutableStateFlow<Boolean?>(null)
  val pausedFlow: StateFlow<Boolean?> = _pausedState.asStateFlow()
  val paused: Boolean?
    get() = _pausedState.value

  private val _posState = MutableStateFlow<Int?>(null)
  val posFlow: StateFlow<Int?> = _posState.asStateFlow()
  val pos: Int?
    get() = _posState.value

  private val _durationState = MutableStateFlow<Int?>(null)
  val durationFlow: StateFlow<Int?> = _durationState.asStateFlow()
  val duration: Int?
    get() = _durationState.value

  private val _pausedForCacheState = MutableStateFlow<Boolean?>(null)
  val pausedForCacheFlow: StateFlow<Boolean?> = _pausedForCacheState.asStateFlow()

  private val _playbackSpeedState = MutableStateFlow<Float?>(1f)
  val playbackSpeedFlow: StateFlow<Float?> = _playbackSpeedState.asStateFlow()

  private val _currentChapterState = MutableStateFlow<Int?>(null)
  val currentChapterFlow: StateFlow<Int?> = _currentChapterState.asStateFlow()

  private val _activeDecoderLabel = MutableStateFlow<String?>(null)
  val activeDecoderLabel: StateFlow<String?> = _activeDecoderLabel.asStateFlow()

  private val _rawMediaTitleState = MutableStateFlow<String?>(null)
  val rawMediaTitleFlow: StateFlow<String?> = _rawMediaTitleState.asStateFlow()

  private val _subDelayState = MutableStateFlow(0.0)
  val subDelayFlow: StateFlow<Double> = _subDelayState.asStateFlow()

  private val _mpvVolumeState = MutableStateFlow<Int?>(100)
  val mpvVolumeFlow: StateFlow<Int?> = _mpvVolumeState.asStateFlow()

  private val _volumeBoostCapState = MutableStateFlow<Int?>(null)
  private val volumeBoostCap: Int?
    get() = _volumeBoostCapState.value

  private var backendObserverJob: Job? = null

  // High-precision position and duration for smooth seekbar
  private val _precisePosition = MutableStateFlow(0f)
  val precisePosition = _precisePosition.asStateFlow()

  // Seek settling guard: prevents seekbar and timers from snapping back
  // to stale pre-seek time-pos polls while libmpv processes an asynchronous seek.
  @Volatile
  private var pendingSeekTarget: Float? = null
  @Volatile
  private var pendingSeekBase: Float = Float.NaN
  @Volatile
  private var pendingSeekTimeoutMs: Long = 0L

  fun registerSeekTarget(target: Float) {
    val currentPrecise = _precisePosition.value
    if (pendingSeekBase.isNaN()) {
      pendingSeekBase = currentPrecise
    }
    pendingSeekTarget = target
    pendingSeekTimeoutMs = android.os.SystemClock.uptimeMillis() + 800L
    _precisePosition.value = target
  }

  private val _preciseDuration = MutableStateFlow(0f)
  val preciseDuration = _preciseDuration.asStateFlow()

  // Intro/recap skip state
  private val _introSkipWindows = MutableStateFlow<List<app.aryan447.mpvium.repository.intro.IntroWindow>>(emptyList())
  private val _introSkipWindow = MutableStateFlow<app.aryan447.mpvium.repository.intro.IntroWindow?>(null)
  val introSkipWindow: StateFlow<app.aryan447.mpvium.repository.intro.IntroWindow?> = _introSkipWindow.asStateFlow()
  private val _creditsSkipWindow = MutableStateFlow<app.aryan447.mpvium.repository.intro.IntroWindow?>(null)

  private val _introSkipShown = MutableStateFlow(false)
  val introSkipShown: StateFlow<Boolean> = _introSkipShown.asStateFlow()

  private var introSkipTitle = ""
  private val dismissedWindows = mutableSetOf<app.aryan447.mpvium.repository.intro.IntroWindow>()
  private val dismissedChapterStarts = mutableSetOf<Int>()
  private val dismissedNextEpisodeStarts = mutableSetOf<Int>()

  // Media title for subtitle association (must be declared before init blocks that reference it)
  var currentMediaTitle: String = ""
  var currentFilePath: String? = null
  private var lastAutoSelectedMediaTitle: String? = null

  // Audio-only mode properties
  private val _isAudioMode = MutableStateFlow(false)
  val isAudioMode: StateFlow<Boolean> = _isAudioMode.asStateFlow()

  private val _audioTitle = MutableStateFlow("")
  val audioTitle: StateFlow<String> = _audioTitle.asStateFlow()

  private val _audioArtist = MutableStateFlow("")
  val audioArtist: StateFlow<String> = _audioArtist.asStateFlow()

  private val _audioAlbum = MutableStateFlow("")
  val audioAlbum: StateFlow<String> = _audioAlbum.asStateFlow()

  private val _audioArtUri = MutableStateFlow<Uri?>(null)
  val audioArtUri: StateFlow<Uri?> = _audioArtUri.asStateFlow()

  fun setAudioMode(
    enabled: Boolean,
    title: String? = null,
    artist: String? = null,
    album: String? = null,
    artUri: Uri? = null,
  ) {
    _isAudioMode.value = enabled
    title?.let { _audioTitle.value = it }
    artist?.let { _audioArtist.value = it }
    album?.let { _audioAlbum.value = it }
    _audioArtUri.value = artUri
  }

  // Audio state
  val currentVolume = MutableStateFlow(host.audioManager.getStreamVolume(AudioManager.STREAM_MUSIC))
  val preciseVolume = MutableStateFlow<Int?>(null)
  private val _volumeOverscroll = MutableStateFlow(0f)
  val volumeOverscroll: StateFlow<Float> = _volumeOverscroll.asStateFlow()
  private val _brightnessOverscroll = MutableStateFlow(0f)
  val brightnessOverscroll: StateFlow<Float> = _brightnessOverscroll.asStateFlow()

  init {
    // Detect when playback enters an intro/recap window so the UI can offer a skip.
    // Suspends completely when there are no intro windows or playback is paused.
    viewModelScope.launch {
      combine(_introSkipWindows, _pausedState) { windows, isPaused ->
        windows to (isPaused == true)
      }.collectLatest { (windows, isPaused) ->
        val titleKnown = currentMediaTitle.isNotBlank()
        if (windows.isEmpty() || !titleKnown) {
          if (_introSkipShown.value || _introSkipWindow.value != null || _creditsSkipWindow.value != null) {
            _introSkipWindow.value = null
            _introSkipShown.value = false
            _creditsSkipWindow.value = null
          }
          return@collectLatest
        }

        while (isActive) {
          val pos = if (_isMedia3Active.value) {
            _posState.value ?: 0
          } else {
            MpvPlayer.mpv.getPropertyDouble("time-pos")?.toInt()
              ?: MpvPlayer.mpv.getPropertyInt("time-pos")
              ?: 0
          }

          val introEnabled = playerPreferences.skipIntroEnabled.get()
          val nextEpEnabled = playerPreferences.nextEpisodeEnabled.get()
          if (!introEnabled && !nextEpEnabled) {
            _introSkipWindow.value = null
            _introSkipShown.value = false
            _creditsSkipWindow.value = null
            break
          }

          // Un-dismiss windows if user seeks backward before their start
          dismissedWindows.removeAll { it.startSeconds > pos }

          val active = if (introEnabled) {
            windows.firstOrNull {
              it.type != app.aryan447.mpvium.repository.intro.IntroSegmentType.CREDITS &&
                it.contains(pos) &&
                !dismissedWindows.contains(it)
            }
          } else {
            null
          }
          if (_introSkipWindow.value != active) {
            _introSkipWindow.value = active
            _introSkipShown.value = (active != null)
          }

          val activeCredits = if (nextEpEnabled) {
            windows.firstOrNull {
              it.type == app.aryan447.mpvium.repository.intro.IntroSegmentType.CREDITS &&
                it.contains(pos) &&
                !dismissedWindows.contains(it)
            }
          } else {
            null
          }
          if (_creditsSkipWindow.value != activeCredits) {
            _creditsSkipWindow.value = activeCredits
          }
          if (isPaused) break
          delay(500)
        }
      }
    }
  }
  val maxVolume = host.audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)

  private val _subtitleTracks = MutableStateFlow<List<TrackNode>>(persistentListOf())
  val subtitleTracks: StateFlow<List<TrackNode>> = _subtitleTracks.asStateFlow()

  private val _audioTracks = MutableStateFlow<List<TrackNode>>(persistentListOf())
  val audioTracks: StateFlow<List<TrackNode>> = _audioTracks.asStateFlow()

  private val _videoTracks = MutableStateFlow<List<TrackNode>>(persistentListOf())
  val videoTracks: StateFlow<List<TrackNode>> = _videoTracks.asStateFlow()

  private val _chapters = MutableStateFlow<List<dev.vivvvek.seeker.Segment>>(persistentListOf())
  val chapters: StateFlow<List<dev.vivvvek.seeker.Segment>> = _chapters.asStateFlow()

  fun attachMpvBackend() {
    backendObserverJob?.cancel()
    _isMedia3Active.value = false
    _isDolbyVision.value = false
    backendObserverJob = viewModelScope.launch {
      launch {
        MpvPlayer.mpv.propFlow<Boolean>("pause").collect { isPaused ->
          _pausedState.value = isPaused
          dynamicCropController.onPauseChanged(isPaused == true)
        }
      }
      launch {
        MpvPlayer.mpv.eventFlow.collect { (eventId, _) ->
          when (eventId) {
            MPV.mpvEvent.MPV_EVENT_SEEK -> dynamicCropController.onSeek()
            MPV.mpvEvent.MPV_EVENT_PLAYBACK_RESTART -> dynamicCropController.onPlaybackRestart()
          }
        }
      }
      launch { MpvPlayer.mpv.propFlow<Int>("time-pos").collect { _posState.value = it } }
      launch {
        MpvPlayer.mpv.propFlow<Int>("duration").collect { durInt ->
          _durationState.value = durInt
          val dur = MpvPlayer.mpv.getPropertyDouble("duration")
          if (dur != null && dur > 0) {
            _preciseDuration.value = dur.toFloat()
          }
        }
      }
      launch { MpvPlayer.mpv.propFlow<Int>("volume-max").collect { _volumeBoostCapState.value = it } }
      launch { MpvPlayer.mpv.propFlow<Boolean>("paused-for-cache").collect { _pausedForCacheState.value = it } }
      launch { MpvPlayer.mpv.propFlow<Float>("speed").collect { _playbackSpeedState.value = it } }
      launch { MpvPlayer.mpv.propFlow<Int>("chapter").collect { _currentChapterState.value = it } }
      launch {
        MpvPlayer.mpv.propFlow<String>("hwdec-current").collect { hwdec ->
          _activeDecoderLabel.value = hwdec
          dynamicCropController.onHwdecChanged(hwdec) { updateDecoder(Decoder.HW) }
        }
      }
      launch { MpvPlayer.mpv.propFlow<String>("media-title").collect { _rawMediaTitleState.value = it } }
      launch { MpvPlayer.mpv.propFlow<Double>("sub-delay").collect { _subDelayState.value = it ?: 0.0 } }
      launch { MpvPlayer.mpv.propFlow<Int>("volume").collect { _mpvVolumeState.value = it } }
      launch {
        MpvPlayer.mpv.propFlow<MPVNode>("track-list").collect { node ->
          val all = node?.toObject<List<TrackNode>>(json) ?: emptyList()
          val subs = all.filter { it.isSubtitle }.toImmutableList()
          val audios = all.filter { it.isAudio }.toImmutableList()
          _subtitleTracks.value = subs
          _audioTracks.value = audios
          _videoTracks.value = all.filter { it.isVideo }.toImmutableList()
          applySeriesTrackPreferencesIfNeeded(subs, audios)
        }
      }
      launch {
        MpvPlayer.mpv.propFlow<MPVNode>("chapter-list").collect { node ->
          _chapters.value = runCatching {
            node?.toObject<List<ChapterNode>>(json)?.mapIndexed { index, chapter ->
              val name = chapter.title.orEmpty().ifBlank { "Chapter ${index + 1}" }
              dev.vivvvek.seeker.Segment(name, chapter.time.toFloat())
            }?.toImmutableList()
          }.onFailure { e ->
            Log.e("PlayerViewModel", "Error parsing chapter-list: ${e.message}", e)
          }.getOrElse { persistentListOf() } ?: persistentListOf()
        }
      }
    }
  }

  fun attachMedia3Backend(media3View: Media3PlayerView) {
    backendObserverJob?.cancel()
    _isMedia3Active.value = true
    _chapters.value = persistentListOf()
    _currentChapterState.value = null
    _mpvVolumeState.value = 100
    _subDelayState.value = 0.0
    backendObserverJob = viewModelScope.launch {
      launch { media3View.paused.collect { _pausedState.value = it } }
      launch { media3View.positionSeconds.collect { _posState.value = it } }
      launch { media3View.precisePositionSeconds.collect { _precisePosition.value = it } }
      launch { media3View.durationSeconds.collect { _durationState.value = it } }
      launch { media3View.preciseDurationSeconds.collect { _preciseDuration.value = it } }
      launch { media3View.buffering.collect { _pausedForCacheState.value = it } }
      launch { media3View.playbackSpeed.collect { _playbackSpeedState.value = it } }
      launch { media3View.mediaTitle.collect { _rawMediaTitleState.value = it } }
      launch { media3View.subtitleTracks.collect { _subtitleTracks.value = it.toImmutableList() } }
      launch { media3View.audioTracks.collect { _audioTracks.value = it.toImmutableList() } }
      launch { media3View.videoTracks.collect { _videoTracks.value = it.toImmutableList() } }
      launch { media3View.decoderLabel.collect { _activeDecoderLabel.value = it } }
      launch { media3View.isDolbyVision.collect { _isDolbyVision.value = it } }
    }
  }

  // UI state
  private val _controlsShown = MutableStateFlow(false)
  val controlsShown: StateFlow<Boolean> = _controlsShown.asStateFlow()

  private val _controlsInteractionTimestamp = MutableStateFlow(0L)
  val controlsInteractionTimestamp: StateFlow<Long> = _controlsInteractionTimestamp.asStateFlow()

  fun keepControlsAlive() {
    _controlsInteractionTimestamp.value = android.os.SystemClock.uptimeMillis()
  }

  private val _seekBarShown = MutableStateFlow(false)
  val seekBarShown: StateFlow<Boolean> = _seekBarShown.asStateFlow()

  // Demuxer cache state (Spec 17: Lean seek cache)
  private val _cacheRanges = MutableStateFlow<ImmutableList<SeekCacheResolver.SeekableRange>>(persistentListOf())
  val cacheRanges: StateFlow<ImmutableList<SeekCacheResolver.SeekableRange>> = _cacheRanges.asStateFlow()

  private val _forwardCacheDuration = MutableStateFlow(0f)
  val forwardCacheDuration: StateFlow<Float> = _forwardCacheDuration.asStateFlow()

  private var cachePollJob: Job? = null

  private val _areControlsLocked = MutableStateFlow(false)
  val areControlsLocked: StateFlow<Boolean> = _areControlsLocked.asStateFlow()

  val playerUpdate = MutableStateFlow<PlayerUpdates>(PlayerUpdates.None)
  val isBrightnessSliderShown = MutableStateFlow(false)
  val isVolumeSliderShown = MutableStateFlow(false)
  val volumeSliderTimestamp = MutableStateFlow(0L)
  val brightnessSliderTimestamp = MutableStateFlow(0L)
  val currentBrightness =
    MutableStateFlow(
      runCatching {
        Settings.System
          .getFloat(host.hostContentResolver, Settings.System.SCREEN_BRIGHTNESS)
          .normalize(0f, 255f, 0f, 1f)
      }.getOrElse { 0f },
    )

  val sheetShown = MutableStateFlow(Sheets.None)
  val panelShown = MutableStateFlow(Panels.None)

  // Seek state
  private val _seekText = MutableStateFlow<String?>(null)
  val seekText: StateFlow<String?> = _seekText.asStateFlow()

  private val _doubleTapSeekAmount = MutableStateFlow(0)
  val doubleTapSeekAmount: StateFlow<Int> = _doubleTapSeekAmount.asStateFlow()

  private val _isSeekingForwards = MutableStateFlow(false)
  val isSeekingForwards: StateFlow<Boolean> = _isSeekingForwards.asStateFlow()

  // Frame navigation
  private val _currentFrame = MutableStateFlow(0)
  val currentFrame: StateFlow<Int> = _currentFrame.asStateFlow()

  private val _totalFrames = MutableStateFlow(0)
  val totalFrames: StateFlow<Int> = _totalFrames.asStateFlow()

  private val _isFrameNavigationExpanded = MutableStateFlow(false)
  val isFrameNavigationExpanded: StateFlow<Boolean> = _isFrameNavigationExpanded.asStateFlow()

  private val _isSnapshotLoading = MutableStateFlow(false)
  val isSnapshotLoading: StateFlow<Boolean> = _isSnapshotLoading.asStateFlow()

  // Video zoom
  private val _videoZoom = MutableStateFlow(0f)
  val videoZoom: StateFlow<Float> = _videoZoom.asStateFlow()

  // Video aspect ratio (now persisted via preferences)
  private val _videoAspect = MutableStateFlow(playerPreferences.defaultVideoAspect.get())
  val videoAspect: StateFlow<VideoAspect> = _videoAspect.asStateFlow()
  private val dynamicCropController = DynamicCropController(viewModelScope)

  // Current aspect ratio value (for custom ratios and tracking)
  private val _currentAspectRatio = MutableStateFlow(playerPreferences.defaultCustomAspectRatio.get())
  val currentAspectRatio: StateFlow<Double> = _currentAspectRatio.asStateFlow()

  // Network stream quality
  private val _currentStreamQuality = MutableStateFlow(playerPreferences.defaultStreamQuality.get())
  val currentStreamQuality: StateFlow<StreamQuality> = _currentStreamQuality.asStateFlow()

  private val _isYouTubeStream = MutableStateFlow(false)
  val isYouTubeStream: StateFlow<Boolean> = _isYouTubeStream.asStateFlow()

  private val _isNetworkStream = MutableStateFlow(false)
  val isNetworkStream: StateFlow<Boolean> = _isNetworkStream.asStateFlow()

  private val _availableYouTubeHeights = MutableStateFlow<List<Int>>(emptyList())
  val availableYouTubeHeights: StateFlow<List<Int>> = _availableYouTubeHeights.asStateFlow()

  private val _activeYouTubeHeight = MutableStateFlow<Int?>(null)
  val activeYouTubeHeight: StateFlow<Int?> = _activeYouTubeHeight.asStateFlow()

  private val _youtubeQualitySwitchRequest = MutableSharedFlow<StreamQuality>(extraBufferCapacity = 1)
  val youtubeQualitySwitchRequest: SharedFlow<StreamQuality> = _youtubeQualitySwitchRequest.asSharedFlow()

  private val _isMedia3AutoQuality = MutableStateFlow(true)
  val isMedia3AutoQuality: StateFlow<Boolean> = _isMedia3AutoQuality.asStateFlow()

  fun updateStreamSourceState(
    isYouTube: Boolean,
    isNetwork: Boolean,
    availableHeights: List<Int> = emptyList(),
    activeHeight: Int? = null,
  ) {
    _isYouTubeStream.value = isYouTube
    _isNetworkStream.value = isNetwork
    _availableYouTubeHeights.value = availableHeights
    _activeYouTubeHeight.value = activeHeight
  }

  fun selectStreamQuality(quality: StreamQuality) {
    playerPreferences.defaultStreamQuality.set(quality)
    _currentStreamQuality.value = quality

    if (_isYouTubeStream.value) {
      _youtubeQualitySwitchRequest.tryEmit(quality)
    } else {
      applyVideoTrackQuality(quality)
    }

    val qualityLabel = host.context.getString(quality.titleRes)
    playerUpdate.update {
      PlayerUpdates.ShowText(host.context.getString(R.string.player_quality_changed, qualityLabel))
    }
  }

  fun selectMedia3VideoTrack(trackId: Int?) {
    val media3 = Media3PlayerHolder.current ?: return
    if (trackId == null) {
      media3.clearVideoQualityOverride()
      _isMedia3AutoQuality.value = true
      _currentStreamQuality.value = StreamQuality.Auto
      val qualityLabel = host.context.getString(StreamQuality.Auto.titleRes)
      playerUpdate.update {
        PlayerUpdates.ShowText(host.context.getString(R.string.player_quality_changed, qualityLabel))
      }
      return
    }

    val track = videoTracks.value.firstOrNull { it.id == trackId } ?: return
    media3.selectTrack(trackId)
    _isMedia3AutoQuality.value = false
    val heightLabel = track.demuxH?.takeIf { it > 0 }?.let { "${it}p" }
      ?: track.title?.takeIf { it.isNotBlank() }
      ?: "Track ${track.id}"
    playerUpdate.update {
      PlayerUpdates.ShowText(host.context.getString(R.string.player_quality_changed, heightLabel))
    }
  }

  fun applyVideoTrackQuality(quality: StreamQuality) {
    val tracks = videoTracks.value
    if (tracks.size <= 1) return

    val media3 = Media3PlayerHolder.current
    if (media3 != null && isMedia3Active.value) {
      if (quality == StreamQuality.Auto) {
        media3.clearVideoQualityOverride()
        _isMedia3AutoQuality.value = true
        return
      }
      _isMedia3AutoQuality.value = false
      val tracksWithHeight = tracks.filter { (it.demuxH ?: 0L) > 0L }
      val chosen = when {
        quality == StreamQuality.Highest && tracksWithHeight.isNotEmpty() ->
          tracksWithHeight.maxWithOrNull(compareBy<TrackNode> { it.demuxH ?: 0L }.thenBy { it.demuxBitrate ?: it.hlsBitrate ?: 0L })
        quality == StreamQuality.Highest ->
          tracks.maxByOrNull { it.demuxBitrate ?: it.hlsBitrate ?: 0L }
        tracksWithHeight.isNotEmpty() -> {
          val maxHeight = quality.maxHeight ?: return
          val withinCap = tracksWithHeight.filter { (it.demuxH ?: 0L) <= maxHeight }
          if (withinCap.isNotEmpty()) {
            if (quality == StreamQuality.DataSaver) {
              withinCap.maxWithOrNull(compareBy<TrackNode> { it.demuxH ?: 0L }.thenBy { -(it.demuxBitrate ?: it.hlsBitrate ?: 0L) })
            } else {
              withinCap.maxWithOrNull(compareBy<TrackNode> { it.demuxH ?: 0L }.thenBy { it.demuxBitrate ?: it.hlsBitrate ?: 0L })
            }
          } else {
            tracksWithHeight.minWithOrNull(compareBy<TrackNode> { it.demuxH ?: Long.MAX_VALUE }.thenBy { it.demuxBitrate ?: it.hlsBitrate ?: 0L })
          }
        }
        quality == StreamQuality.DataSaver ->
          tracks.minByOrNull { it.demuxBitrate ?: it.hlsBitrate ?: Long.MAX_VALUE }
        else ->
          tracks.maxByOrNull { it.demuxBitrate ?: it.hlsBitrate ?: 0L }
      }
      chosen?.let { media3.selectTrack(it.id) }
      return
    }

    if (quality == StreamQuality.Auto) {
      MpvPlayer.mpv.setPropertyString("vid", "auto")
      return
    }

    val tracksWithHeight = tracks.filter { (it.demuxH ?: 0L) > 0L }
    if (quality == StreamQuality.Highest) {
      val highest = if (tracksWithHeight.isNotEmpty()) {
        tracksWithHeight.maxWithOrNull(compareBy<TrackNode> { it.demuxH ?: 0L }.thenBy { it.hlsBitrate ?: 0L })
      } else {
        tracks.maxByOrNull { it.hlsBitrate ?: 0L }
      }
      highest?.let { MpvPlayer.mpv.setPropertyInt("vid", it.id) }
      return
    }

    val maxHeight = quality.maxHeight ?: return
    val chosen = if (tracksWithHeight.isNotEmpty()) {
      val withinCap = tracksWithHeight.filter { (it.demuxH ?: 0L) <= maxHeight }
      if (withinCap.isNotEmpty()) {
        if (quality == StreamQuality.DataSaver) {
          withinCap.maxWithOrNull(compareBy<TrackNode> { it.demuxH ?: 0L }.thenBy { -(it.hlsBitrate ?: 0L) })
        } else {
          withinCap.maxWithOrNull(compareBy<TrackNode> { it.demuxH ?: 0L }.thenBy { it.hlsBitrate ?: 0L })
        }
      } else {
        tracksWithHeight.minWithOrNull(compareBy<TrackNode> { it.demuxH ?: Long.MAX_VALUE }.thenBy { it.hlsBitrate ?: 0L })
      }
    } else {
      if (quality == StreamQuality.DataSaver) {
        tracks.minByOrNull { it.hlsBitrate ?: Long.MAX_VALUE }
      } else {
        tracks.maxByOrNull { it.hlsBitrate ?: 0L }
      }
    }

    chosen?.let { MpvPlayer.mpv.setPropertyInt("vid", it.id) }
  }

  // Timer
  private var timerJob: Job? = null
  private val _remainingTime = MutableStateFlow(0)
  val remainingTime: StateFlow<Int> = _remainingTime.asStateFlow()
  private var sleepFadeBaseVolume: Int? = null
  private var pauseFadeJob: Job? = null
  private var preFadePauseVolume: Int? = null

  // External subtitle tracking
  private val _externalSubtitles = mutableListOf<String>()
  val externalSubtitles: List<String> get() = _externalSubtitles.toList()

  // Friendly labels for downloaded external subtitles, keyed by source URI.
  private val externalSubtitleLabels = mutableMapOf<String, String>()

  // Mapping from mpv internal path/URI to the original source URI (resolves deletion issues)
  private val mpvPathToUriMap = mutableMapOf<String, String>()

  // Repeat and Shuffle state
  private val _repeatMode = MutableStateFlow(RepeatMode.OFF)
  val repeatMode: StateFlow<RepeatMode> = _repeatMode.asStateFlow()

  private val _shuffleEnabled = MutableStateFlow(false)
  val shuffleEnabled: StateFlow<Boolean> = _shuffleEnabled.asStateFlow()

  // A-B Loop state
  private val _abLoopA = MutableStateFlow<Double?>(null)
  val abLoopA: StateFlow<Double?> = _abLoopA.asStateFlow()

  private val _abLoopB = MutableStateFlow<Double?>(null)
  val abLoopB: StateFlow<Double?> = _abLoopB.asStateFlow()

  private val _isABLoopExpanded = MutableStateFlow(false)
  val isABLoopExpanded: StateFlow<Boolean> = _isABLoopExpanded.asStateFlow()

  // Mirroring state
  private val _isMirrored = MutableStateFlow(false)
  val isMirrored: StateFlow<Boolean> = _isMirrored.asStateFlow()

  // Vertical flip state
  private val _isVerticalFlipped = MutableStateFlow(false)
  val isVerticalFlipped: StateFlow<Boolean> = _isVerticalFlipped.asStateFlow()

  init {
    // Track selection is now handled by TrackSelector in PlayerActivity

    // Restore repeat mode and shuffle state from preferences
    _repeatMode.value = playerPreferences.repeatMode.get()
    _shuffleEnabled.value = playerPreferences.shuffleEnabled.get()

    // Observe volume boost cap changes to enforce limits dynamically (in PiP)
    viewModelScope.launch {
      audioPreferences.volumeBoostCap.changes().collect { cap ->
        if (_isMedia3Active.value || !MpvPlayer.isReady) return@collect
        val maxVol = 100 + cap
        runCatching {
          MpvConfigWriter.setPropertyString("volume-max", maxVol.toString())

          // Clamp current volume if it exceeds the new limit
          val currentMpvVol = MpvPlayer.mpv.getPropertyInt("volume") ?: 100
          if (currentMpvVol > maxVol) {
            MpvPlayer.mpv.setPropertyInt("volume", maxVol)
          }
        }.onFailure { e ->
          Log.e(TAG, "Error setting volume-max: $maxVol", e)
        }
      }
    }

    // Monitor duration and AB loop changes to automatically enable precise seeking
    viewModelScope.launch {
      combine(
        _durationState,
        abLoopA,
        abLoopB
      ) { duration, loopA, loopB ->
        Triple(duration, loopA, loopB)
      }.collect { (duration, loopA, loopB) ->
        if (_isMedia3Active.value || !MpvPlayer.isReady) return@collect
        val videoDuration = duration ?: 0

        // Only override hr-seek when duration is actually known and stable
        if (videoDuration > 0) {
          // Use precise seeking for videos shorter than 2 minutes, or if AB loop is active, or if preference is enabled
          val isLoopActive = loopA != null || loopB != null
          val shouldUsePreciseSeeking = playerPreferences.usePreciseSeeking.get() || videoDuration < 120 || isLoopActive

          // Update hr-seek settings dynamically
          MpvConfigWriter.setPropertyString("hr-seek", if (shouldUsePreciseSeeking) "yes" else "no")
          MpvConfigWriter.setPropertyString("hr-seek-framedrop", "yes")
          MpvConfigWriter.setPropertyString("hr-seek-demuxer-offset", "0")
          MpvConfigWriter.setPropertyString("framedrop", "vo")
        }
      }
    }

    // Observe controls visibility and leanSeekCache preference to manage cache polling.
    // Must stay in this (later) init block: `controlsShown`/`seekBarShown` are declared
    // above the previous init block, so referencing them there collects null flows and
    // crashes the ViewModel with a NullPointerException inside Flow.combine.
    viewModelScope.launch {
      combine(controlsShown, seekBarShown, advancedPreferences.leanSeekCache.changes()) { c, s, lean ->
        (c || s) && lean
      }.collect { shouldPoll ->
        updateCachePolling(shouldPoll)
      }
    }

    // Poll precise position at ~24fps ONLY when controls/seekbar are visible and playback is active.
    // When controls are hidden, this suspends completely to avoid waking the main thread 24x/sec.
    viewModelScope.launch {
      combine(controlsShown, seekBarShown, _pausedState, _isMedia3Active) { controls, seekBar, isPaused, isMedia3 ->
        Triple(controls || seekBar, isPaused == true, isMedia3)
      }.collectLatest { (isVisible, isPaused, isMedia3) ->
        if (!isVisible || isMedia3) return@collectLatest

        while (isActive) {
          val time = if (MpvPlayer.isReady) MpvPlayer.mpv.getPropertyDouble("time-pos")?.toFloat() else null
          if (time != null) {
            val target = pendingSeekTarget
            if (target != null) {
              val now = android.os.SystemClock.uptimeMillis()
              val base = pendingSeekBase
              val distToTarget = kotlin.math.abs(time - target)
              val distToBase = if (base.isNaN()) Float.MAX_VALUE else kotlin.math.abs(time - base)
              val baseToTarget = if (base.isNaN()) 0f else kotlin.math.abs(base - target)

              val landed = distToTarget <= 1.5f ||
                (baseToTarget > 3.0f && distToBase >= 2.0f && distToTarget < distToBase) ||
                now >= pendingSeekTimeoutMs

              if (landed) {
                pendingSeekTarget = null
                pendingSeekBase = Float.NaN
                _precisePosition.value = time
              } else {
                _precisePosition.value = target
              }
            } else {
              _precisePosition.value = time
            }
          }
          if (isPaused && pendingSeekTarget == null) break
          delay(42) // ~24fps updates while seekbar is visible and playing
        }
      }
    }
  }

  // Cached values
  private val doubleTapToSeekDuration: Int
    get() = gesturePreferences.doubleTapToSeekDuration.get()
  private val inputMethodManager by lazy {
    host.context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
  }

  // Seek coalescing for smooth performance
  private var pendingSeekOffset: Int = 0
  private var seekCoalesceJob: Job? = null
  private var lastScrubSeekUptimeMs = 0L

  // Accidental seek undo state
  data class AccidentalSeekUndoState(
    val preJumpPosition: Int,
    val deltaSeconds: Int,
  )

  private val _accidentalSeekUndo = MutableStateFlow<AccidentalSeekUndoState?>(null)
  val accidentalSeekUndo: StateFlow<AccidentalSeekUndoState?> = _accidentalSeekUndo.asStateFlow()
  private var accidentalSeekUndoJob: Job? = null
  private var scrubStartPosition: Int? = null
  private val _lastManualSeekUptimeMs = MutableStateFlow(0L)
  val lastManualSeekUptimeMs: StateFlow<Long> = _lastManualSeekUptimeMs.asStateFlow()

  // Time-aware resume context rewind state
  data class ResumeContextRewindState(
    val savedPosition: Int,
    val rewoundSeconds: Int,
  )

  private val _resumeContextRewind = MutableStateFlow<ResumeContextRewindState?>(null)
  val resumeContextRewind: StateFlow<ResumeContextRewindState?> = _resumeContextRewind.asStateFlow()
  private var resumeContextRewindJob: Job? = null

  // "What Did They Say?" Clarify Rewind state
  private data class ClarifyRewindState(
    val originalPos: Int,
    val previousSid: Int,
    val previousSubVisibility: Boolean,
    val activatedTrackId: Int?,
  )

  private val _clarifyRewindActive = MutableStateFlow(false)
  val clarifyRewindActive: StateFlow<Boolean> = _clarifyRewindActive.asStateFlow()
  private var clarifyRewindJob: Job? = null
  private var clarifyRewindState: ClarifyRewindState? = null

  private val _audioDisconnectedNotice = MutableStateFlow(false)
  val audioDisconnectedNotice: StateFlow<Boolean> = _audioDisconnectedNotice.asStateFlow()
  private var audioDisconnectJob: Job? = null

  private val _tvChapterStripIndex = MutableStateFlow<Int?>(null)
  val tvChapterStripIndex: StateFlow<Int?> = _tvChapterStripIndex.asStateFlow()

  // Volume-zero auto-subtitles state
  private var muteAutoSubState: ClarifyRewindState? = null

  private companion object {
    const val TAG = "PlayerViewModel"
    const val SEEK_COALESCE_DELAY_MS = 60L
    const val ACCIDENTAL_SEEK_UNDO_THRESHOLD_SECONDS = 25
    const val ACCIDENTAL_SEEK_UNDO_DURATION_MS = 4000L
    const val RESUME_CONTEXT_REWIND_DURATION_MS = 2000L
    const val CLARIFY_REWIND_SECONDS = 8
    const val CLARIFY_REWIND_MAX_DURATION_MS = 10_000L

    /**
     * Minimum gap between intermediate scrub (finger-down) seeks. Drags emit
     * a seek per motion event; without coalescing the decoder is flooded and
     * every seek stalls. Dropped intermediates are safe: the scrub preview is
     * local UI state and the release always issues one final exact seek.
     */
    const val SCRUB_SEEK_THROTTLE_MS = 80L

    /**
     * Landing tolerance (seconds): on gesture release, mpv is already parked
     * at the requested spot by the final throttled keyframe scrub seek, so a
     * target within this distance of the live position skips the redundant
     * exact seek (whose keyframe-to-exact re-decode stalls high-res tablet
     * playback for ~0.5-1s). Mirrors the seekbar settle guard's tolerance.
     */
    const val SEEK_SETTLE_TOLERANCE_SEC = 1.5f

    /**
     * Landing hold: after a keyframe seek the audio clock jumps to the target
     * while the video pipeline still decodes from the keyframe toward it, so
     * an immediate resume leaves the picture frozen while audio/timer advance
     * (~0.5-1s on high-res content). Keep the player paused through the
     * landing and only resume once video-pts crosses the target.
     */
    val VALID_SUBTITLE_EXTENSIONS =
      setOf(
        // Common & modern
        "srt", "vtt", "ass", "ssa",
        // DVD / Blu-ray
        "sub", "idx", "sup",
        // Streaming / XML / Professional
        "xml", "ttml", "dfxp", "itt", "ebu", "imsc", "usf",
        // Online platforms
        "sbv", "srv1", "srv2", "srv3", "json",
        // Legacy & niche
        "sami", "smi", "mpl", "pjs", "stl", "rt", "psb", "cap",
        // Broadcast captions
        "scc", "vttx",
        // Karaoke / lyrics
        "lrc", "krc",
        // Fallback / raw text
        "txt", "pgs"
      )
  }

  // ==================== Timer ====================

  fun startTimer(seconds: Int) {
    timerJob?.cancel()
    sleepFadeBaseVolume?.let { baseVol ->
      MpvPlayer.mpv.setPropertyInt("volume", baseVol)
      sleepFadeBaseVolume = null
    }
    _remainingTime.value = seconds
    if (seconds < 1) return

    timerJob =
      viewModelScope.launch {
        val fadeSeconds = 15
        for (time in seconds downTo 0) {
          _remainingTime.value = time
          if (time in 1..fadeSeconds) {
            if (sleepFadeBaseVolume == null) {
              sleepFadeBaseVolume = MpvPlayer.mpv.getPropertyInt("volume") ?: 100
            }
            val baseVol = sleepFadeBaseVolume ?: 100
            val fadedVol = ((baseVol * time) / fadeSeconds.toFloat()).roundToInt().coerceAtLeast(0)
            MpvPlayer.mpv.setPropertyInt("volume", fadedVol)
          }
          delay(1000)
        }
        if (_isMedia3Active.value) {
          withContext(Dispatchers.Main) { Media3PlayerHolder.current?.setPaused(true) }
        } else {
          MpvPlayer.mpv.setPropertyBoolean("pause", true)
          sleepFadeBaseVolume?.let { baseVol ->
            MpvPlayer.mpv.setPropertyInt("volume", baseVol)
            sleepFadeBaseVolume = null
          }
        }
        showToast(host.context.getString(R.string.toast_sleep_timer_ended))
      }
  }

  // ==================== Decoder ====================

  private var decoderSwitchJob: Job? = null

  fun updateDecoder(decoder: Decoder) {
    decoderSwitchJob?.cancel()
    decoderSwitchJob =
      viewModelScope.launch(Dispatchers.IO) {
        val wasPaused = MpvPlayer.mpv.getPropertyBoolean("pause") ?: (paused == true)
        val savedPos = MpvPlayer.mpv.getPropertyDouble("time-pos")

        // Ensure 10-bit HEVC/H.264 profiles are never filtered out by mpv.
        MpvPlayer.mpv.setPropertyString("hwdec-codecs", "all")
        MpvPlayer.mpv.setPropertyString("hwdec", decoder.value)

        // Reload the video pipeline so MediaCodec cleanly initializes or tears down
        // (e.g. P010 10-bit buffer negotiation on MediaTek when switching no <-> mediacodec-copy).
        runCatching {
          MpvPlayer.mpv.command("video-reload")
        }.onFailure {
          if (savedPos != null && savedPos >= 0.0) {
            runCatching { MpvPlayer.mpv.command("seek", savedPos.toString(), "absolute+exact") }
          }
        }

        delay(250L)

        // Preserve exact time-pos and pause state across the reload.
        if (savedPos != null && savedPos >= 0.0) {
          val currentPos = MpvPlayer.mpv.getPropertyDouble("time-pos")
          val tolerance = if (wasPaused) 0.05 else 1.0
          if (currentPos == null || abs(currentPos - savedPos) > tolerance) {
            MpvPlayer.mpv.command("seek", savedPos.toString(), "absolute+exact")
          }
        }
        MpvPlayer.mpv.setPropertyBoolean("pause", wasPaused)

        // Safety net: verify hwdec-current after reload. If mediacodec-copy failed to stick
        // (e.g. unsupported 10-bit P010 buffer negotiation), fall back cleanly and notify the user.
        val activeHwdec = MpvPlayer.mpv.getPropertyString("hwdec-current")
        if (decoder == Decoder.HW && activeHwdec != Decoder.HW.value) {
          val fallback = activeHwdec?.takeIf { it.isNotBlank() } ?: Decoder.SW.value
          MpvPlayer.mpv.setPropertyString("hwdec", fallback)
          val pixFmt = MpvPlayer.mpv.getPropertyString("video-params/pixelformat").orEmpty()
          val msgRes =
            if (pixFmt.contains("10")) {
              R.string.player_decoder_hw_copy_10bit_unsupported
            } else {
              R.string.player_decoder_hw_copy_unsupported
            }
          withContext(Dispatchers.Main) {
            showToast(host.context.getString(msgRes))
          }
        }
      }
  }

  // ==================== Audio/Subtitle Management ====================

  fun addAudio(uri: Uri) {
    viewModelScope.launch(Dispatchers.IO) {
      runCatching {
        val path =
          uri.resolveUri(host.context)
            ?: return@launch withContext(Dispatchers.Main) {
              showToast("Failed to load audio file: Invalid URI")
            }

        MpvPlayer.mpv.command("audio-add", path, "cached")
        withContext(Dispatchers.Main) {
          showToast("Audio track added")
        }
      }.onFailure { e ->
        withContext(Dispatchers.Main) {
          showToast("Failed to load audio: ${e.message}")
        }
        android.util.Log.e("PlayerViewModel", "Error adding audio", e)
      }
    }
  }

  fun addSubtitle(
    uri: Uri,
    select: Boolean = true,
    silent: Boolean = false,
    displayLabel: String? = null,
  ) {
    viewModelScope.launch(Dispatchers.IO) {
      val uriString = uri.toString()
      if (_externalSubtitles.contains(uriString)) {
        android.util.Log.d("PlayerViewModel", "Subtitle already tracked, skipping: $uriString")
        if (!silent) {
          withContext(Dispatchers.Main) {
            showToast(host.context.getString(R.string.player_sheets_subtitle_already_added))
          }
        }
        return@launch
      }

      runCatching {
        val fileName = getFileNameFromUri(uri) ?: "subtitle.srt"

        if (!isValidSubtitleFile(fileName)) {
          return@launch withContext(Dispatchers.Main) {
            showToast("Invalid subtitle file format")
          }
        }

        // Take persistent URI permission for content:// URIs
        if (uri.scheme == "content") {
          try {
            host.context.contentResolver.takePersistableUriPermission(
              uri,
              Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
          } catch (e: SecurityException) {
            // Permission already granted, not available, or not needed (e.g. from tree).
            android.util.Log.i("PlayerViewModel", "Persistent permission not taken for $uri (may already have it via tree)")
          }
        }

        if (_isMedia3Active.value) {
          withContext(Dispatchers.Main) {
            Media3PlayerHolder.current?.addExternalSubtitle(uri, null, displayLabel ?: fileName, select)
          }
        } else {
          val mpvPath = uri.resolveUri(host.context) ?: uri.toString()
          val mode = if (select) "select" else "auto"

          // Store mapping for reliable physical deletion later
          mpvPathToUriMap[mpvPath] = uri.toString()

          MpvPlayer.mpv.command("sub-add", mpvPath, mode)
        }

        // Track external subtitle URI for persistence
        val uriString = uri.toString()
        if (!_externalSubtitles.contains(uriString)) {
          _externalSubtitles.add(uriString)
        }
        if (!displayLabel.isNullOrBlank()) {
          externalSubtitleLabels[uriString] = displayLabel
        }

        val displayName = displayLabel?.takeIf { it.isNotBlank() }
          ?: fileName.take(30).let { if (fileName.length > 30) "$it..." else it }
        if (!silent) {
          withContext(Dispatchers.Main) {
            showToast("$displayName added")
          }
        }
      }.onFailure {
        if (!silent) {
          withContext(Dispatchers.Main) {
            showToast("Failed to load subtitle")
          }
        }
      }
    }
  }

  private fun scanLocalSubtitles(mediaTitle: String) {
    viewModelScope.launch(Dispatchers.IO) {
      val saveFolderUri = subtitlesPreferences.subtitleSaveFolder.get()
      if (saveFolderUri.isBlank()) return@launch

      try {
        val sanitizedTitle = MediaInfoParser.parse(mediaTitle).title
        val fullTitle = mediaTitle.substringBeforeLast(".")
        val checksumTitle = ChecksumUtils.getCRC32(mediaTitle)
        val parentDir = DocumentFile.fromTreeUri(host.context, Uri.parse(saveFolderUri)) ?: return@launch

        // Scan potential folder names for compatibility: checksum, full, and sanitized
        listOf(checksumTitle, fullTitle, sanitizedTitle).distinct().forEach { folderName ->
          val movieDir = parentDir.findFile(folderName) ?: return@forEach
          if (movieDir.isDirectory) {
            movieDir.listFiles().forEach { file ->
              if (file.isFile && isValidSubtitleFile(file.name ?: "")) {
                withContext(Dispatchers.Main) {
                  // Don't auto-select during scan, just make available
                  addSubtitle(file.uri, select = false, silent = true)
                }
              }
            }
          }
        }
      } catch (e: Exception) {
        android.util.Log.e("PlayerViewModel", "Error scanning local subtitles: ${e.message}", e)
      }
    }
  }

  fun setMediaTitle(mediaTitle: String, filePath: String? = null) {
    currentFilePath = filePath ?: if (!_isMedia3Active.value && MpvPlayer.isReady) MpvPlayer.mpv.getPropertyString("path") else null
    if (currentMediaTitle != mediaTitle) {
      currentMediaTitle = mediaTitle
      lastAutoSelectedMediaTitle = null
      // Clear external subtitles when media changes
      _externalSubtitles.clear()
      externalSubtitleLabels.clear()
      // Scan for previously downloaded/added subtitles
      scanLocalSubtitles(mediaTitle)

      // 1. Reset Aspect Ratio to saved preference
      val savedAspect = playerPreferences.defaultVideoAspect.get()
      val savedCustomRatio = playerPreferences.defaultCustomAspectRatio.get()

      if (savedCustomRatio > 0) {
        // Apply saved custom aspect ratio
        dynamicCropController.stop(restoreDecoder = false)
        _currentAspectRatio.value = savedCustomRatio
        runCatching {
          MpvConfigWriter.setPropertyDouble("panscan", 0.0)
          MpvConfigWriter.setPropertyDouble("video-aspect-override", savedCustomRatio)
        }
      } else {
        // Apply saved standard aspect mode (Fit, Crop, Stretch, or DynamicCrop)
        _videoAspect.value = savedAspect
        _currentAspectRatio.value = -1.0
        runCatching {
          when (savedAspect) {
            VideoAspect.Fit -> {
              dynamicCropController.stop(restoreDecoder = false)
              MpvConfigWriter.setPropertyDouble("panscan", 0.0)
              MpvConfigWriter.setPropertyDouble("video-aspect-override", -1.0)
            }
            VideoAspect.Crop -> {
              dynamicCropController.stop(restoreDecoder = false)
              MpvConfigWriter.setPropertyDouble("video-aspect-override", -1.0)
              MpvConfigWriter.setPropertyDouble("panscan", 1.0)
            }
            VideoAspect.Stretch -> {
              dynamicCropController.stop(restoreDecoder = false)
              @Suppress("DEPRECATION")
              val dm = DisplayMetrics()
              @Suppress("DEPRECATION")
              host.hostWindowManager.defaultDisplay.getRealMetrics(dm)
              val rotate = MpvPlayer.mpv.getPropertyInt("video-params/rotate") ?: 0
              val isVideoRotated = (rotate % 180 == 90)
              val screenRatio = if (isVideoRotated) {
                dm.heightPixels.toDouble() / dm.widthPixels.toDouble()
              } else {
                dm.widthPixels.toDouble() / dm.heightPixels.toDouble()
              }
              MpvConfigWriter.setPropertyDouble("video-aspect-override", screenRatio)
              MpvConfigWriter.setPropertyDouble("panscan", 0.0)
            }
            VideoAspect.DynamicCrop -> {
              dynamicCropController.stop(restoreDecoder = false)
              startDynamicCrop(showUpdate = false)
            }
          }
        }
      }

      // 2. Reset Video Zoom
      if (_videoZoom.value != 0f) {
          _videoZoom.value = 0f
          runCatching { MpvConfigWriter.setPropertyDouble("video-zoom", 0.0) }
      }

      // 3. Reset Video Pan
      if (_videoPanX.value != 0f || _videoPanY.value != 0f) {
          _videoPanX.value = 0f
          _videoPanY.value = 0f
          runCatching {
              MpvConfigWriter.setPropertyDouble("video-pan-x", 0.0)
              MpvConfigWriter.setPropertyDouble("video-pan-y", 0.0)
          }
      }
      // ---------------------------------------------------

      // Load intro/recap skip window for the new media
      loadIntroSkip(mediaTitle)
    }
  }

  private fun loadIntroSkip(mediaTitle: String) {
    introSkipTitle = mediaTitle
    dismissedWindows.clear()
    dismissedChapterStarts.clear()
    dismissedNextEpisodeStarts.clear()
    _introSkipShown.value = false
    _introSkipWindows.value = emptyList()
    _introSkipWindow.value = null
    _creditsSkipWindow.value = null
    _smartSkip.value = null
    _smartSkipRemaining.value = 0
    _nextEpisodePrompt.value = null
    _nextEpisodeRemaining.value = 0
    // New media gets a fresh upscale/compare state as well.
    shadersBypassed = false
    activeShaderChain = null
    _shaderPeek.value = ShaderPeekState.Hidden
    if (!playerPreferences.skipIntroEnabled.get() && !playerPreferences.nextEpisodeEnabled.get()) return
    viewModelScope.launch(Dispatchers.IO) {
      val windows = introSkipRepository.getSkipWindows(mediaTitle)
      if (introSkipTitle == mediaTitle) {
        _introSkipWindows.value = windows
      }
    }
  }

  fun skipIntro() {
    val window = _introSkipWindow.value ?: return
    dismissedWindows.add(window)
    _introSkipShown.value = false
    _introSkipWindow.value = null
    val target = window.endSeconds.coerceIn(0, duration ?: 0)
    seekTo(target)
  }

  // Smart Skip: one contextual skip target backed by the intro/recap API
  // with a chapter-title heuristic fallback (e.g. "Opening", "Recap").
  private val _smartSkip = MutableStateFlow<SmartSkip?>(null)
  val smartSkip: StateFlow<SmartSkip?> = _smartSkip.asStateFlow()

  private val _smartSkipRemaining = MutableStateFlow(0)
  val smartSkipRemaining: StateFlow<Int> = _smartSkipRemaining.asStateFlow()

  private val _nextEpisodePrompt = MutableStateFlow<NextEpisodePrompt?>(null)
  val nextEpisodePrompt: StateFlow<NextEpisodePrompt?> = _nextEpisodePrompt.asStateFlow()

  private val _nextEpisodeRemaining = MutableStateFlow(0)
  val nextEpisodeRemaining: StateFlow<Int> = _nextEpisodeRemaining.asStateFlow()

  private fun detectChapterSkip(pos: Int): SmartSkip? {
    // Un-dismiss chapters if user seeks backward before their start
    dismissedChapterStarts.removeAll { it > pos }
    val segments = chapters.value
    if (segments.size < 2) return null
    val index = segments.indexOfLast { it.start <= pos }
    if (index < 0) return null
    val segment = segments[index]
    val segStart = segment.start.toInt()
    if (segStart in dismissedChapterStarts) return null
    val segEnd = segments.getOrNull(index + 1)?.start?.toInt()
      ?: duration
      ?: return null
    if (segEnd - segStart > MAX_SMART_SKIP_CHAPTER_SECONDS) return null
    if (pos >= segEnd - 2) return null
    val title = segment.name.lowercase()
    val isRecap = "recap" in title || "previously" in title
    val isIntro = "intro" in title || "opening" in title || title == "op" || "prologue" in title
    if (!isIntro && !isRecap) return null
    return SmartSkip(isRecap = isRecap, targetSeconds = segEnd, chapterStartSeconds = segStart)
  }

  private fun recordCurrentSmartSkipDismissal() {
    _introSkipWindow.value?.let { dismissedWindows.add(it) }
    _smartSkip.value?.chapterStartSeconds?.let { dismissedChapterStarts.add(it) }
    _introSkipWindow.value = null
    _introSkipShown.value = false
    _smartSkip.value = null
  }

  fun dismissSmartSkip() {
    recordCurrentSmartSkipDismissal()
  }

  fun skipSmart() {
    val target = _smartSkip.value?.targetSeconds ?: return
    recordCurrentSmartSkipDismissal()
    seekTo(target.coerceIn(0, duration ?: 0))
  }

  private fun detectNextEpisodePrompt(pos: Int): NextEpisodePrompt? {
    if (!playerPreferences.nextEpisodeEnabled.get() || !hasNext()) return null
    dismissedNextEpisodeStarts.removeAll { it > pos }

    val apiCredits = _creditsSkipWindow.value
    if (apiCredits != null) {
      return NextEpisodePrompt(
        windowStartSeconds = apiCredits.startSeconds,
        targetSeconds = apiCredits.endSeconds,
        isFromApi = true,
      )
    }

    val segments = chapters.value
    if (segments.size >= 2) {
      val index = segments.indexOfLast { it.start <= pos }
      if (index >= 0) {
        val segment = segments[index]
        val segStart = segment.start.toInt()
        val segEnd = segments.getOrNull(index + 1)?.start?.toInt() ?: duration
        if (segEnd != null &&
          segStart !in dismissedNextEpisodeStarts &&
          segEnd - segStart <= MAX_SMART_SKIP_CHAPTER_SECONDS &&
          pos < segEnd
        ) {
          val title = segment.name.lowercase()
          val isEnding = "ending" in title ||
            "outro" in title ||
            "credits" in title ||
            "closing" in title ||
            title == "ed" ||
            title.startsWith("ed ") ||
            title.endsWith(" ed")
          if (isEnding) {
            return NextEpisodePrompt(
              windowStartSeconds = segStart,
              targetSeconds = segEnd,
              isFromChapter = true,
            )
          }
        }
      }
    }

    val totalDuration = duration ?: return null
    if (totalDuration >= 180) {
      val fallbackStart = (totalDuration - 30).coerceAtLeast(0)
      if (pos in fallbackStart until totalDuration && fallbackStart !in dismissedNextEpisodeStarts) {
        return NextEpisodePrompt(
          windowStartSeconds = fallbackStart,
          targetSeconds = totalDuration,
        )
      }
    }
    return null
  }

  private fun recordCurrentNextEpisodeDismissal() {
    _creditsSkipWindow.value?.let { dismissedWindows.add(it) }
    _nextEpisodePrompt.value?.let {
      if (!it.isFromApi) {
        dismissedNextEpisodeStarts.add(it.windowStartSeconds)
      }
    }
    _creditsSkipWindow.value = null
    _nextEpisodePrompt.value = null
  }

  fun dismissNextEpisodePrompt() {
    recordCurrentNextEpisodeDismissal()
  }

  fun triggerNextEpisode() {
    recordCurrentNextEpisodeDismissal()
    playNext()
  }

  // Shader Peek: one-tap Anime4K upscale suggestion and original/upscaled
  // compare. Suggest appears for SD content while upscaling is off; the
  // compare toggle appears while an upscale chain is active.
  private val _shaderPeek = MutableStateFlow<ShaderPeekState>(ShaderPeekState.Hidden)
  val shaderPeek: StateFlow<ShaderPeekState> = _shaderPeek.asStateFlow()

  private var shadersBypassed = false
  private var activeShaderChain: String? = null

  private fun updateShaderPeek() {
    if (_isMedia3Active.value || !MpvPlayer.isReady) {
      _shaderPeek.value = ShaderPeekState.Hidden
      return
    }
    val videoHeight = MpvPlayer.mpv.getPropertyInt("video-params/h") ?: 0
    val gpuCompatible = !(decoderPreferences.gpuNext.get() && !decoderPreferences.useVulkan.get())
    val upscaleAllowed = appearancePreferences.batterySaver.get().allowsVideoEnhancement
    val enabled = decoderPreferences.enableAnime4K.get()
    val mode = decoderPreferences.anime4kMode.get()
    // Suggestions are strictly opt-in; the compare toggle only exists
    // while the user keeps Anime4K enabled themselves.
    val suggestAllowed = decoderPreferences.shaderPeekSuggest.get()
    val peek: ShaderPeekState = when {
      !upscaleAllowed || !gpuCompatible || videoHeight <= 0 || videoHeight >= SHADER_PEAK_MAX_HEIGHT -> ShaderPeekState.Hidden
      !enabled && suggestAllowed && videoHeight <= SHADER_PEAK_SUGGEST_MAX_HEIGHT -> ShaderPeekState.Suggest
      enabled && mode != "OFF" -> ShaderPeekState.Active(bypassed = shadersBypassed)
      else -> ShaderPeekState.Hidden
    }
    if (peek != _shaderPeek.value) {
      _shaderPeek.value = peek
    }
  }

  private fun currentAnime4KChain(): String {
    if (!anime4kManager.initialize()) return ""
    val mode = runCatching { app.aryan447.mpvium.domain.anime4k.Anime4KManager.Mode.valueOf(decoderPreferences.anime4kMode.get()) }
      .getOrDefault(app.aryan447.mpvium.domain.anime4k.Anime4KManager.Mode.OFF)
    val quality = runCatching { app.aryan447.mpvium.domain.anime4k.Anime4KManager.Quality.valueOf(decoderPreferences.anime4kQuality.get()) }
      .getOrDefault(app.aryan447.mpvium.domain.anime4k.Anime4KManager.Quality.BALANCED)
    return anime4kManager.getShaderChain(mode, quality)
  }

  fun toggleShaderPeek() {
    if (_shaderPeek.value !is ShaderPeekState.Active) return
    viewModelScope.launch(Dispatchers.IO) {
      runCatching {
        if (!shadersBypassed) {
          if (activeShaderChain.isNullOrEmpty()) {
            activeShaderChain = currentAnime4KChain()
          }
          MpvPlayer.mpv.setPropertyString("glsl-shaders", "")
          shadersBypassed = true
          withContext(Dispatchers.Main) {
            showToast(host.context.getString(R.string.player_shader_peek_off))
          }
        } else {
          val chain = activeShaderChain?.takeIf { it.isNotEmpty() } ?: currentAnime4KChain()
          if (chain.isNotEmpty()) {
            activeShaderChain = chain
            MpvPlayer.mpv.setPropertyString("glsl-shaders", chain)
          }
          shadersBypassed = false
          withContext(Dispatchers.Main) {
            showToast(host.context.getString(R.string.player_shader_peek_on))
          }
        }
        _shaderPeek.value = ShaderPeekState.Active(bypassed = shadersBypassed)
      }
    }
  }

  fun enableUpscale() {
    viewModelScope.launch(Dispatchers.IO) {
      runCatching {
        decoderPreferences.enableAnime4K.set(true)
        if (decoderPreferences.anime4kMode.get() == "OFF") {
          decoderPreferences.anime4kMode.set("A")
        }
        shadersBypassed = false
        val chain = currentAnime4KChain()
        if (chain.isNotEmpty()) {
          activeShaderChain = chain
          MpvPlayer.mpv.setPropertyString("glsl-shaders", chain)
          withContext(Dispatchers.Main) {
            showToast(host.context.getString(R.string.player_shader_peek_on))
          }
        }
      }
    }
  }

  // Explain (dictionary + dialogue references) state. The subtitle line
  // remembers the last non-blank line so the sheet stays useful even
  // when no subtitle is on screen at the moment it is opened.
  private val _subtitleLine = MutableStateFlow("")
  val subtitleLine: StateFlow<String> = _subtitleLine.asStateFlow()

  sealed interface WordLookupState {
    data object Idle : WordLookupState
    data object Loading : WordLookupState
    data class Done(val result: app.aryan447.mpvium.repository.explain.WordDefinition) : WordLookupState
    data object NotFound : WordLookupState
    data object Error : WordLookupState
  }

  private val _wordState = MutableStateFlow<WordLookupState>(WordLookupState.Idle)
  val wordState: StateFlow<WordLookupState> = _wordState.asStateFlow()

  sealed interface RefsState {
    data object Idle : RefsState
    data object Loading : RefsState
    data class Done(val refs: List<app.aryan447.mpvium.repository.explain.ReferenceExplanation>) : RefsState
    data object Empty : RefsState
    data object Error : RefsState
  }

  private val _refsState = MutableStateFlow<RefsState>(RefsState.Idle)
  val refsState: StateFlow<RefsState> = _refsState.asStateFlow()

  private var lookupJob: kotlinx.coroutines.Job? = null
  private var refsJob: kotlinx.coroutines.Job? = null

  fun lookupWord(word: String) {
    val clean = word.trim()
    if (clean.isBlank()) return
    lookupJob?.cancel()
    lookupJob = viewModelScope.launch(Dispatchers.IO) {
      _wordState.value = WordLookupState.Loading
      _wordState.value = try {
        val definition = explainRepository.define(clean)
        if (definition != null) {
          val target = translationTargetLang()
          val translation = if (target != null) {
            runCatching { explainRepository.translate(definition.word, target) }.getOrNull()
          } else {
            null
          }
          WordLookupState.Done(definition.copy(translation = translation))
        } else {
          WordLookupState.NotFound
        }
      } catch (_: Exception) {
        WordLookupState.Error
      }
    }
  }

  /**
   * ISO language code looked-up words are translated into, or null when
   * no translation is needed (target is English). Empty preference falls
   * back to the system language.
   */
  private fun translationTargetLang(): String? {
    val code = subtitlesPreferences.explainTranslationLang.get().lowercase().trim()
      .ifBlank { java.util.Locale.getDefault().language.lowercase() }
    return code.takeIf { it.isNotBlank() && it != "en" }
  }

  /**
   * True when the selected subtitle track is image-based (PGS, DVD, …),
   * which has no text for Explain to work with.
   */
  val subtitleIsImageBased: StateFlow<Boolean> = subtitleTracks
    .map { tracks ->
      tracks.firstOrNull { it.isSelected }?.let(::isImageSubtitle) ?: false
    }
    .stateIn(viewModelScope, SharingStarted.Lazily, false)

  private fun isImageSubtitle(track: app.aryan447.mpvium.ui.player.TrackNode): Boolean {
    if (track.image == true) return true
    return track.codec?.lowercase() in IMAGE_SUBTITLE_CODECS
  }

  fun explainReferences(line: String) {
    refsJob?.cancel()
    _wordState.value = WordLookupState.Idle
    refsJob = viewModelScope.launch(Dispatchers.IO) {
      _refsState.value = RefsState.Loading
      _refsState.value = try {
        val refs = explainRepository.explain(line)
        if (refs.isNotEmpty()) RefsState.Done(refs) else RefsState.Empty
      } catch (_: Exception) {
        RefsState.Error
      }
    }
  }

  /**
   * Strip ASS override blocks ({...}) and common control codes so the
   * Explain sheet works with plain readable text.
   */
  private fun cleanSubtitleText(raw: String): String =
    raw.replace(Regex("\\{[^}]*\\}"), " ")
      .replace("\\N", " ")
      .replace("\\n", " ")
      .replace("\\h", " ")
      .replace(Regex("\\s+"), " ")
      .trim()

  /**
   * Auxiliary 250ms poller for Smart Skip, Shader Peek and the Explain
   * line. Declared here — after every state property above — because
   * coroutines launched on Dispatchers.Main.immediate run their first
   * tick synchronously: touching not-yet-initialized properties from an
   * init-block launch crashes Player creation with an NPE.
   */
  @Suppress("unused")
  private val auxiliaryPoller = viewModelScope.launch {
    var lastRawSub: String? = null
    _pausedState.collectLatest { isPaused ->
      updateShaderPeek()
      if (isPaused == true) return@collectLatest

      while (isActive) {
        val pos = if (_isMedia3Active.value) {
          _posState.value ?: 0
        } else if (MpvPlayer.isReady) {
          MpvPlayer.mpv.getPropertyDouble("time-pos")?.toInt()
            ?: MpvPlayer.mpv.getPropertyInt("time-pos")
            ?: 0
        } else {
          0
        }

        // Smart Skip: the API window wins, otherwise fall back to the
        // chapter-title heuristic (e.g. "Opening", "Recap").
        val smart = if (!playerPreferences.skipIntroEnabled.get()) {
          null
        } else {
          val apiActive = _introSkipWindow.value
          if (apiActive != null) {
            SmartSkip(
              isRecap = apiActive.type == app.aryan447.mpvium.repository.intro.IntroSegmentType.RECAP,
              targetSeconds = apiActive.endSeconds,
            )
          } else if (chapters.value.isNotEmpty()) {
            detectChapterSkip(pos)
          } else {
            null
          }
        }
        if (smart != _smartSkip.value) {
          _smartSkip.value = smart
        }
        _smartSkipRemaining.value = smart?.let { (it.targetSeconds - pos).coerceAtLeast(0) } ?: 0

        val nextPrompt = detectNextEpisodePrompt(pos)
        if (nextPrompt != _nextEpisodePrompt.value) {
          _nextEpisodePrompt.value = nextPrompt
        }
        _nextEpisodeRemaining.value = nextPrompt?.let { (it.targetSeconds - pos).coerceAtLeast(0) } ?: 0

        // Shader Peek availability follows the video height and prefs.
        updateShaderPeek()

        // Track the latest subtitle line for Explain (keeps the last
        // non-blank line so the sheet stays useful between lines).
        runCatching {
          val rawSub = MpvPlayer.mpv.getPropertyString("sub-text")
          if (!rawSub.isNullOrBlank() && rawSub != lastRawSub) {
            lastRawSub = rawSub
            val cleaned = cleanSubtitleText(rawSub)
            if (cleaned.isNotBlank() && cleaned != _subtitleLine.value) {
              _subtitleLine.value = cleaned
            }
          }
        }
        delay(1000)
      }
    }
  }


  fun removeSubtitle(id: Int) {
    viewModelScope.launch(Dispatchers.IO) {
      // Find the subtitle track info before removing
      val tracks = subtitleTracks.value
      val trackToRemove = tracks.firstOrNull { it.id == id }

      // If it's external, physically delete the file if we can find its URI
      if (trackToRemove?.external == true && trackToRemove.externalFilename != null) {
        val mpvPath = trackToRemove.externalFilename
        val originalUriString = mpvPathToUriMap[mpvPath] ?: mpvPath
        val uri = Uri.parse(originalUriString)

        val deleted = wyzieRepository.deleteSubtitleFile(uri)

        if (deleted) {
          _externalSubtitles.remove(originalUriString)
          externalSubtitleLabels.remove(originalUriString)
          mpvPathToUriMap.remove(mpvPath)
          withContext(Dispatchers.Main) {
            showToast("Subtitle deleted")
          }
        }
      }

        MpvPlayer.mpv.command("sub-remove", id.toString())
    }
  }

  // --- Media Search and Series Management ---

  private var mediaSearchJob: Job? = null

  fun searchMedia(query: String) {
    mediaSearchJob?.cancel()
    if (query.isBlank()) {
      _mediaSearchResults.value = emptyList()
      return
    }

    mediaSearchJob = viewModelScope.launch {
      delay(300) // Debounce
      _isSearchingMedia.value = true
      wyzieRepository.searchMedia(query)
        .onSuccess { results ->
          _mediaSearchResults.value = results
        }
        .onFailure {
          // Silent failure for autocomplete, or optionally show toast(if someone is reading this if u need u can impelmen this in future )
        }
      _isSearchingMedia.value = false
    }
  }

  fun selectMedia(result: app.aryan447.mpvium.repository.wyzie.WyzieTmdbResult) {
    _mediaSearchResults.value = emptyList() // Clear results after selection
    // A search already in flight belongs to the previous title.
    subtitleSearchGeneration++
    _wyzieSearchResults.value = emptyList()
    _selectedMedia.value = result
    _selectedTvShow.value = null
    _selectedSeason.value = null
    _seasonEpisodes.value = emptyList()
    _selectedEpisode.value = null

    if (result.mediaType == "tv") {
      fetchTvShowDetails(result.id)
    } else {
      searchSubtitles(result.title, year = result.releaseYear)
    }
  }

  private fun fetchTvShowDetails(id: Int) {
    viewModelScope.launch {
      _isFetchingTvDetails.value = true
      wyzieRepository.getTvShowDetails(id)
        .onSuccess { details ->
          val validSeasons = details.seasons.filter { it.season_number > 0 }.sortedBy { it.season_number }
          _selectedTvShow.value = details.copy(seasons = validSeasons)
          _selectedSeason.value = null
          _seasonEpisodes.value = emptyList()
        }
        .onFailure {
          showToast("Failed to load TV show details: ${it.message}")
        }
      _isFetchingTvDetails.value = false
    }
  }

  fun selectSeason(season: app.aryan447.mpvium.repository.wyzie.WyzieSeason) {
    val tvShowId = _selectedTvShow.value?.id ?: return
    subtitleSearchGeneration++
    _wyzieSearchResults.value = emptyList()
    _selectedSeason.value = season

    viewModelScope.launch {
      _isFetchingEpisodes.value = true
      wyzieRepository.getSeasonEpisodes(tvShowId, season.season_number)
        .onSuccess { episodes ->
          val validEpisodes = episodes.filter { it.episode_number > 0 }.sortedBy { it.episode_number }
          _seasonEpisodes.value = validEpisodes
          _selectedEpisode.value = null
        }
        .onFailure {
          showToast("Failed to load episodes: ${it.message}")
        }
      _isFetchingEpisodes.value = false
    }
  }

  fun selectEpisode(episode: app.aryan447.mpvium.repository.wyzie.WyzieEpisode) {
    _selectedEpisode.value = episode
    val tvShowName = _selectedTvShow.value?.name ?: currentMediaTitle
    searchSubtitles(
      tvShowName,
      episode.season_number,
      episode.episode_number,
      _selectedMedia.value?.releaseYear,
    )
  }

  fun clearMediaSelection() {
    _selectedMedia.value = null
    _selectedTvShow.value = null
    _selectedSeason.value = null
    _seasonEpisodes.value = emptyList()
    _selectedEpisode.value = null
  }

  // --- Subtitle Search ---
  fun searchSubtitles(query: String, season: Int? = null, episode: Int? = null, year: String? = null) {
     val generation = ++subtitleSearchGeneration
     // Never leave the previous query's tracks on screen while this one runs.
     _wyzieSearchResults.value = emptyList()
     viewModelScope.launch {
         _isSearchingSub.value = true
         wyzieRepository.search(query, season, episode, year)
             .onSuccess { results ->
                 // A slower earlier search must not overwrite a newer query's results.
                 if (generation == subtitleSearchGeneration) _wyzieSearchResults.value = results
             }
             .onFailure {
                 if (generation == subtitleSearchGeneration) showToast("Search failed: ${it.message}")
             }
         if (generation == subtitleSearchGeneration) _isSearchingSub.value = false
     }
  }

  fun downloadSubtitle(subtitle: WyzieSubtitle) {
      if (subtitle.url in _downloadingSubtitleUrls.value) return
      viewModelScope.launch {
          _downloadingSubtitleUrls.update { it + subtitle.url }
          _isDownloadingSub.value = true
          try {
              wyzieRepository.download(subtitle, currentMediaTitle)
                  .onSuccess { uri ->
                      addSubtitle(uri, displayLabel = subtitleTrackLabel(subtitle))
                  }
                  .onFailure {
                      showToast("Download failed: ${it.message}")
                  }
          } finally {
              _downloadingSubtitleUrls.update { it - subtitle.url }
              _isDownloadingSub.value = _downloadingSubtitleUrls.value.isNotEmpty()
          }
      }
  }

  /** Friendly label for the external track list, e.g. "English · 1080p · WEB-DL · FGT". */
  private fun subtitleTrackLabel(subtitle: WyzieSubtitle): String {
      val parsed = SubtitleReleaseParser.parse(subtitle.displayName)
      val parts = buildList {
          add(subtitle.displayLanguage)
          parsed.quality?.let(::add)
          parsed.source?.let(::add)
          parsed.videoCodec?.let(::add)
          (parsed.releaseGroup ?: subtitle.origin)?.let(::add)
          if (subtitle.isHearingImpaired) add("HI")
      }
      return parts.distinct().joinToString(" · ")
  }

  /** Label for a track's external filename, if it was added from online search. */
  fun externalSubtitleLabelFor(pathOrUri: String): String? {
      val uri = mpvPathToUriMap[pathOrUri] ?: pathOrUri
      return externalSubtitleLabels[uri]
  }


  private val _subtitleDelayNudgeVisible = MutableStateFlow(false)
  val subtitleDelayNudgeVisible: StateFlow<Boolean> = _subtitleDelayNudgeVisible.asStateFlow()
  private var subtitleDelayNudgeJob: Job? = null
  private var seriesTrackPrefsAppliedForPath: String? = null

  fun showSubtitleDelayNudge() {
    subtitleDelayNudgeJob?.cancel()
    _subtitleDelayNudgeVisible.value = true
    subtitleDelayNudgeJob = viewModelScope.launch(Dispatchers.Main) {
      delay(4000L)
      _subtitleDelayNudgeVisible.value = false
    }
  }

  fun nudgeSubtitleDelay(deltaSeconds: Double) {
    if (_isMedia3Active.value || !MpvPlayer.isReady) return
    val current = MpvPlayer.mpv.getPropertyDouble("sub-delay") ?: 0.0
    val next = ((current + deltaSeconds) * 10.0).roundToInt() / 10.0
    MpvPlayer.mpv.setPropertyDouble("sub-delay", next)
    showSubtitleDelayNudge()
  }

  fun setSubtitleContrastBoost(enabled: Boolean) {
    subtitlesPreferences.contrastBoost.set(enabled)
    if (_isMedia3Active.value || !MpvPlayer.isReady) return
    if (enabled) {
      MpvPlayer.mpv.setPropertyString("sub-back-color", "#99000000")
      MpvPlayer.mpv.setPropertyInt("sub-shadow-offset", 2)
    } else {
      MpvPlayer.mpv.setPropertyString("sub-back-color", subtitlesPreferences.backgroundColor.get().toColorHexString())
      MpvPlayer.mpv.setPropertyInt("sub-shadow-offset", subtitlesPreferences.shadowOffset.get())
    }
  }

  private fun applySeriesTrackPreferencesIfNeeded(
    subs: List<TrackNode>,
    audios: List<TrackNode>,
  ) {
    if (subs.isEmpty() && audios.isEmpty()) return
    val filePath = currentFilePath ?: MpvPlayer.mpv.getPropertyString("path") ?: return
    if (seriesTrackPrefsAppliedForPath == filePath) return
    val title = currentMediaTitle.ifBlank { MpvPlayer.mpv.getPropertyString("media-title") ?: "" }
    val key = subtitleProfileRepository.resolveKey(title, filePath)
    if (key.startsWith("movie:")) {
      seriesTrackPrefsAppliedForPath = filePath
      return
    }
    val profile = subtitleProfileRepository.getProfile(key) ?: run {
      seriesTrackPrefsAppliedForPath = filePath
      return
    }
    seriesTrackPrefsAppliedForPath = filePath

    profile.preferredAudioLang?.takeIf { it.isNotBlank() }?.let { prefAudio ->
      val currentAid = MpvPlayer.mpv.getPropertyInt("aid") ?: 0
      val currentAudioLang = audios.find { it.id == currentAid }?.lang
      if (!currentAudioLang.equals(prefAudio, ignoreCase = true)) {
        val match = audios.firstOrNull { it.lang.equals(prefAudio, ignoreCase = true) }
        if (match != null) {
          MpvPlayer.mpv.setPropertyInt("aid", match.id)
        }
      }
    }

    profile.preferredSubLang?.takeIf { it.isNotBlank() }?.let { prefSub ->
      val pattern = profile.preferredSubTitlePattern?.takeIf { it.isNotBlank() }
      val langMatches = subs.filter { it.lang.equals(prefSub, ignoreCase = true) }
      val match = if (pattern != null && langMatches.size > 1) {
        langMatches.firstOrNull { it.title?.contains(pattern, ignoreCase = true) == true } ?: langMatches.firstOrNull()
      } else {
        langMatches.firstOrNull()
      }
      if (match != null) {
        val currentSid = MpvPlayer.mpv.getPropertyInt("sid") ?: 0
        if (currentSid != match.id) {
          MpvPlayer.mpv.setPropertyInt("sid", match.id)
        }
      }
    }
  }

  fun toggleSubtitle(id: Int) {
    cancelClarifyRewind(restoreSubtitles = false)
    muteAutoSubState = null
    val wasSelected = isSubtitleSelected(id)
    if (_isMedia3Active.value) {
      val currentlySelected = _subtitleTracks.value.any { it.id == id && it.isSelected }
      val nextSelectedId = if (currentlySelected) null else id
      _subtitleTracks.value = _subtitleTracks.value.map { track ->
        track.copy(selected = track.id == nextSelectedId)
      }.toImmutableList()
      if (currentlySelected) {
        Media3PlayerHolder.current?.disableTrackType(androidx.media3.common.C.TRACK_TYPE_TEXT)
      } else {
        Media3PlayerHolder.current?.selectTrack(id)
      }
      return
    }
    val primarySid = MpvPlayer.mpv.getPropertyInt("sid") ?: 0
    val secondarySid = MpvPlayer.mpv.getPropertyInt("secondary-sid") ?: 0

    var nextPrimary = primarySid
    var nextSecondary = secondarySid
    when {
      id == primarySid -> {
        nextPrimary = 0
        MpvPlayer.mpv.setPropertyString("sid", "no")
      }
      id == secondarySid -> {
        nextSecondary = 0
        MpvPlayer.mpv.setPropertyString("secondary-sid", "no")
      }
      primarySid <= 0 -> {
        nextPrimary = id
        MpvPlayer.mpv.setPropertyInt("sid", id)
      }
      secondarySid <= 0 -> {
        nextSecondary = id
        MpvPlayer.mpv.setPropertyInt("secondary-sid", id)
      }
      else -> {
        nextPrimary = id
        MpvPlayer.mpv.setPropertyInt("sid", id)
      }
    }
    _subtitleTracks.value = _subtitleTracks.value.map { track ->
      val isNowSelected = (track.id == nextPrimary && nextPrimary > 0) ||
        (track.id == nextSecondary && nextSecondary > 0)
      track.copy(selected = isNowSelected)
    }.toImmutableList()

    if (!wasSelected) {
      val track = _subtitleTracks.value.find { it.id == id }
      if (track != null && !track.lang.isNullOrBlank()) {
        viewModelScope.launch(Dispatchers.IO) {
          val title = currentMediaTitle.ifBlank { MpvPlayer.mpv.getPropertyString("media-title") ?: "" }
          val filePath = currentFilePath ?: MpvPlayer.mpv.getPropertyString("path")
          val key = subtitleProfileRepository.resolveKey(title, filePath)
          subtitleProfileRepository.saveTrackPreference(
            key = key,
            subLang = track.lang,
            subTitlePattern = track.title,
          )
        }
      }
    }
  }

  fun isSubtitleSelected(id: Int): Boolean =
    _subtitleTracks.value.any { it.id == id && it.isSelected }

  fun resetSubtitleScale() {
    viewModelScope.launch(Dispatchers.IO) {
      MpvPlayer.mpv.setPropertyFloat("sub-scale", 1f)
      if (subtitlesPreferences.subtitleScope.get() == app.aryan447.mpvium.preferences.SubtitleScope.PER_TITLE) {
        val title = currentMediaTitle.ifBlank { MpvPlayer.mpv.getPropertyString("media-title") ?: "" }
        val filePath = currentFilePath ?: MpvPlayer.mpv.getPropertyString("path")
        val key = subtitleProfileRepository.resolveKey(title, filePath)
        val currentPos = MpvPlayer.mpv.getPropertyInt("sub-pos") ?: subtitlesPreferences.subPos.get()
        subtitleProfileRepository.saveProfile(key, subPos = currentPos, subScale = 1f)
      } else {
        subtitlesPreferences.subScale.set(1f)
      }
      playerUpdate.update { PlayerUpdates.SubtitleScale(100, isReset = true) }
    }
  }

  private fun getFileNameFromUri(uri: Uri): String? =
    when (uri.scheme) {
      "content" ->
        host.context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
          val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (nameIndex >= 0 && cursor.moveToFirst()) cursor.getString(nameIndex) else null
        }

      "file" -> uri.lastPathSegment
      else -> uri.lastPathSegment
    }

  private fun isValidSubtitleFile(fileName: String): Boolean =
    fileName.substringAfterLast('.', "").lowercase() in VALID_SUBTITLE_EXTENSIONS

  // ==================== Playback Control ====================

  fun pauseUnpause() {
    if (_isMedia3Active.value) {
      val media3 = Media3PlayerHolder.current ?: return
      val isPaused = _pausedState.value ?: false
      if (isPaused) {
        host.requestAudioFocus()
        media3.setPaused(false)
      } else {
        media3.setPaused(true)
        host.abandonAudioFocus()
      }
      return
    }
    pauseFadeJob?.cancel()
    pauseFadeJob = viewModelScope.launch(Dispatchers.IO) {
      val isPaused = MpvPlayer.mpv.getPropertyBoolean("pause") ?: false
      if (isPaused) {
        performMicroFadeUnpause()
      } else {
        performMicroFadePause()
        withContext(Dispatchers.Main) { host.abandonAudioFocus() }
      }
    }
  }

  /**
   * @param transientPause true for scrub/swipe holds that resume on release.
   * Keeps audio focus so resume is instant and other apps don't duck/flap.
   */
  fun pause(transientPause: Boolean = false) {
    if (_isMedia3Active.value) {
      Media3PlayerHolder.current?.setPaused(true)
      if (!transientPause) {
        host.abandonAudioFocus()
      }
      return
    }
    if (transientPause) {
      pauseFadeJob?.cancel()
      viewModelScope.launch(Dispatchers.IO) {
        MpvPlayer.mpv.setPropertyBoolean("pause", true)
      }
      return
    }
    pauseFadeJob?.cancel()
    pauseFadeJob = viewModelScope.launch(Dispatchers.IO) {
      performMicroFadePause()
      withContext(Dispatchers.Main) { host.abandonAudioFocus() }
    }
  }

  fun unpause() {
    if (_isMedia3Active.value) {
      host.requestAudioFocus()
      Media3PlayerHolder.current?.setPaused(false)
      return
    }
    pauseFadeJob?.cancel()
    pauseFadeJob = viewModelScope.launch(Dispatchers.IO) {
      performMicroFadeUnpause()
    }
  }

  private suspend fun performMicroFadePause() {
    val currentVol = MpvPlayer.mpv.getPropertyInt("volume") ?: 100
    val restoreVol = preFadePauseVolume ?: currentVol
    if (restoreVol > 0) {
      preFadePauseVolume = restoreVol
      val steps = 4
      for (i in (steps - 1) downTo 0) {
        MpvPlayer.mpv.setPropertyInt("volume", (restoreVol * i) / steps)
        delay(20L)
      }
    }
    MpvPlayer.mpv.setPropertyBoolean("pause", true)
    MpvPlayer.mpv.setPropertyInt("volume", restoreVol)
    preFadePauseVolume = null
  }

  private suspend fun performMicroFadeUnpause() {
    val targetVol = preFadePauseVolume ?: MpvPlayer.mpv.getPropertyInt("volume") ?: 100
    preFadePauseVolume = targetVol
    withContext(Dispatchers.Main) { host.requestAudioFocus() }
    if (targetVol > 0) {
      MpvPlayer.mpv.setPropertyInt("volume", 0)
    }
    MpvPlayer.mpv.setPropertyBoolean("pause", false)
    if (targetVol > 0) {
      val steps = 4
      for (i in 1..steps) {
        delay(20L)
        MpvPlayer.mpv.setPropertyInt("volume", (targetVol * i) / steps)
      }
    }
    preFadePauseVolume = null
  }

  // ==================== UI Control ====================

  fun showControls() {
    if (sheetShown.value != Sheets.None || panelShown.value != Panels.None) return
    try {
      if (playerPreferences.showSystemStatusBar.get()) {
        host.windowInsetsController.show(WindowInsetsCompat.Type.statusBars())
        host.windowInsetsController.isAppearanceLightStatusBars = false
      }
      if (playerPreferences.showSystemNavigationBar.get()) {
        host.windowInsetsController.show(WindowInsetsCompat.Type.navigationBars())
      }
    } catch (e: Exception) {
      // Defensive: InsetsController animation can crash under FD pressure
      // (e.g. during high-res HEVC playback on certain devices)
      Log.e(TAG, "Failed to show system bars", e)
    }
    _controlsShown.value = true
  }

  fun hideControls() {
    try {
      if (playerPreferences.showSystemStatusBar.get()) {
        host.windowInsetsController.hide(WindowInsetsCompat.Type.statusBars())
      }
      if (playerPreferences.showSystemNavigationBar.get()) {
        host.windowInsetsController.hide(WindowInsetsCompat.Type.navigationBars())
      }
    } catch (e: Exception) {
      Log.e(TAG, "Failed to hide system bars", e)
    }
    _controlsShown.value = false
    _seekBarShown.value = false
  }

  fun autoHideControls() {
    try {
      if (playerPreferences.showSystemStatusBar.get()) {
        host.windowInsetsController.hide(WindowInsetsCompat.Type.statusBars())
      }
      if (playerPreferences.showSystemNavigationBar.get()) {
        host.windowInsetsController.hide(WindowInsetsCompat.Type.navigationBars())
      }
    } catch (e: Exception) {
      Log.e(TAG, "Failed to hide system bars", e)
    }
    _controlsShown.value = false
    _seekBarShown.value = true
  }

  fun showSeekBar() {
    if (sheetShown.value == Sheets.None) {
      _seekBarShown.value = true
    }
  }

  fun hideSeekBar() {
    _seekBarShown.value = false
  }

  fun lockControls() {
    _areControlsLocked.value = true
  }

  fun unlockControls() {
    _areControlsLocked.value = false
  }

  // ==================== Seeking ====================

  // Monotonic guard so rapid taps/drags can't apply out of order:
  // seekTo runs on the IO pool, so an older request may otherwise
  // execute after a newer one and yank playback backwards.
  private val seekSequence = AtomicInteger(0)

  fun seekBy(offset: Int) {
    cancelClarifyRewind(restoreSubtitles = false)
    coalesceSeek(offset)
  }

  fun seekTo(
    position: Int,
    isScrubbing: Boolean = false,
    exact: Boolean = false,
  ) {
    cancelClarifyRewind(restoreSubtitles = false)
    if (isScrubbing) {
      if (scrubStartPosition == null) {
        scrubStartPosition = pos ?: position
      }
      clearAccidentalSeekUndo()
    } else {
      val preJump = scrubStartPosition ?: pos ?: position
      scrubStartPosition = null
      recordOrClearSeekUndo(preJump, position)
      _lastManualSeekUptimeMs.value = android.os.SystemClock.uptimeMillis()
    }
    seekToInternal(position, isScrubbing = isScrubbing, exact = exact)
  }

  private fun seekToInternal(
    position: Int,
    isScrubbing: Boolean = false,
    exact: Boolean = false,
  ) {
    registerSeekTarget(position.toFloat())
    if (isScrubbing) {
      val now = android.os.SystemClock.uptimeMillis()
      if (now - lastScrubSeekUptimeMs < SCRUB_SEEK_THROTTLE_MS) return
      lastScrubSeekUptimeMs = now
    }
    val sequence = seekSequence.incrementAndGet()
    val cachedDuration = duration
    viewModelScope.launch(Dispatchers.IO) {
      dispatchAbsoluteSeek(position, isScrubbing, sequence, cachedDuration, forceExact = exact)
    }
  }

  fun seekToAndResume(
    position: Int,
    exact: Boolean = false,
  ) {
    cancelClarifyRewind(restoreSubtitles = false)
    val preJump = scrubStartPosition ?: pos ?: position
    scrubStartPosition = null
    recordOrClearSeekUndo(preJump, position)
    _lastManualSeekUptimeMs.value = android.os.SystemClock.uptimeMillis()
    seekToAndResumeInternal(position, exact = exact)
  }

  private fun seekToAndResumeInternal(
    position: Int,
    exact: Boolean = false,
  ) {
    registerSeekTarget(position.toFloat())
    val sequence = seekSequence.incrementAndGet()
    val cachedDuration = duration
    viewModelScope.launch(Dispatchers.IO) {
      dispatchAbsoluteSeek(
        position = position,
        isScrubbing = false,
        sequence = sequence,
        cachedDuration = cachedDuration,
        forceExact = exact,
      )
      withContext(Dispatchers.Main) { host.requestAudioFocus() }
      if (_isMedia3Active.value) {
        withContext(Dispatchers.Main) { Media3PlayerHolder.current?.setPaused(false) }
      } else {
        MpvPlayer.mpv.setPropertyBoolean("pause", false)
      }
    }
  }

  fun undoAccidentalSeek() {
    val undo = _accidentalSeekUndo.value ?: return
    clearAccidentalSeekUndo()
    scrubStartPosition = null
    if (paused == true) {
      seekToInternal(undo.preJumpPosition, isScrubbing = false, exact = true)
    } else {
      seekToAndResumeInternal(undo.preJumpPosition, exact = true)
    }
  }

  fun clearAccidentalSeekUndo() {
    accidentalSeekUndoJob?.cancel()
    accidentalSeekUndoJob = null
    _accidentalSeekUndo.value = null
  }

  fun onAudioBecomingNoisy() {
    val wasPlaying = paused != true
    pause()
    if (wasPlaying) {
      audioDisconnectJob?.cancel()
      _audioDisconnectedNotice.value = true
      audioDisconnectJob = viewModelScope.launch(Dispatchers.Main) {
        delay(3000L)
        _audioDisconnectedNotice.value = false
      }
    }
  }

  fun resumeFromAudioDisconnect() {
    audioDisconnectJob?.cancel()
    audioDisconnectJob = null
    _audioDisconnectedNotice.value = false
    unpause()
  }

  fun showTvChapterStrip(): Boolean {
    val list = chapters.value
    if (list.isEmpty()) return false
    val current = (MpvPlayer.mpv.getPropertyInt("chapter") ?: 0).coerceIn(0, list.lastIndex)
    _tvChapterStripIndex.value = current
    return true
  }

  fun moveTvChapterStripSelection(delta: Int) {
    val list = chapters.value
    if (list.isEmpty()) {
      _tvChapterStripIndex.value = null
      return
    }
    val current = _tvChapterStripIndex.value ?: 0
    _tvChapterStripIndex.value = (current + delta).coerceIn(0, list.lastIndex)
  }

  fun confirmTvChapterStripSelection() {
    val idx = _tvChapterStripIndex.value ?: return
    _tvChapterStripIndex.value = null
    jumpToChapter(idx)
  }

  fun jumpToChapter(index: Int) {
    MpvPlayer.mpv.setPropertyInt("chapter", index)
    unpause()
  }

  fun hideTvChapterStrip() {
    _tvChapterStripIndex.value = null
  }

  fun setDarkRoomComfort(enabled: Boolean) {
    playerPreferences.darkRoomComfort.set(enabled)
    val rawTextColor = subtitlesPreferences.textColor.get()
    val targetHex = if (enabled && androidx.compose.ui.graphics.Color(rawTextColor).luminance() > 0.65f) {
      "#FFC8C4BC"
    } else {
      val a = (rawTextColor ushr 24) and 0xFF
      val r = (rawTextColor ushr 16) and 0xFF
      val g = (rawTextColor ushr 8) and 0xFF
      val b = rawTextColor and 0xFF
      String.format(java.util.Locale.US, "#%02X%02X%02X%02X", a, r, g, b)
    }
    MpvConfigWriter.setPropertyString("sub-color", targetHex)
    MpvConfigWriter.setPropertyString("secondary-sub-color", targetHex)
  }

  fun setNightDialogueBoost(enabled: Boolean) {
    audioPreferences.nightDialogueBoost.set(enabled)
    val filter = when {
      enabled -> "lavfi=[dynaudnorm=f=150:g=15:p=0.9:m=10.0]"
      audioPreferences.audioChannels.get() == app.aryan447.mpvium.preferences.AudioChannels.ReverseStereo ->
        app.aryan447.mpvium.preferences.AudioChannels.ReverseStereo.value
      audioPreferences.volumeNormalization.get() -> "dynaudnorm"
      else -> ""
    }
    MpvConfigWriter.setPropertyString("af", filter)
  }

  fun showResumeContextRewind(
    savedPosition: Int,
    rewoundSeconds: Int,
  ) {
    if (rewoundSeconds <= 0) return
    resumeContextRewindJob?.cancel()
    _resumeContextRewind.value = ResumeContextRewindState(
      savedPosition = savedPosition,
      rewoundSeconds = rewoundSeconds,
    )
    resumeContextRewindJob = viewModelScope.launch(Dispatchers.Main) {
      delay(RESUME_CONTEXT_REWIND_DURATION_MS)
      _resumeContextRewind.value = null
    }
  }

  fun clearResumeContextRewind() {
    resumeContextRewindJob?.cancel()
    resumeContextRewindJob = null
    _resumeContextRewind.value = null
  }

  fun jumpToSavedResumePosition() {
    val state = _resumeContextRewind.value ?: return
    clearResumeContextRewind()
    if (paused == true) {
      seekToInternal(state.savedPosition, isScrubbing = false, exact = true)
    } else {
      seekToAndResumeInternal(state.savedPosition, exact = true)
    }
  }

  fun triggerClarifyRewind() {
    viewModelScope.launch(Dispatchers.IO) {
      val currentPos = pos ?: MpvPlayer.mpv.getPropertyInt("time-pos") ?: 0
      val target = (currentPos - CLARIFY_REWIND_SECONDS).coerceAtLeast(0)
      val subVis = MpvPlayer.mpv.getPropertyBoolean("sub-visibility") ?: true
      val currentSid = MpvPlayer.mpv.getPropertyInt("sid") ?: 0

      if (clarifyRewindState == null) {
        var activatedId: Int? = null
        if (!subVis) {
          MpvPlayer.mpv.setPropertyBoolean("sub-visibility", true)
        }
        if (currentSid <= 0) {
          val firstTrack = subtitleTracks.value.firstOrNull { it.id > 0 }
          if (firstTrack != null) {
            MpvPlayer.mpv.setPropertyInt("sid", firstTrack.id)
            activatedId = firstTrack.id
          }
        }
        clarifyRewindState = ClarifyRewindState(
          originalPos = currentPos,
          previousSid = currentSid,
          previousSubVisibility = subVis,
          activatedTrackId = activatedId,
        )
      }

      _clarifyRewindActive.value = true
      if (paused == true) {
        seekToInternal(target, isScrubbing = false, exact = true)
      } else {
        seekToAndResumeInternal(target, exact = true)
      }

      clarifyRewindJob?.cancel()
      clarifyRewindJob = viewModelScope.launch(Dispatchers.Main) {
        val startMs = android.os.SystemClock.uptimeMillis()
        while (isActive) {
          delay(250L)
          val state = clarifyRewindState ?: break
          val elapsed = android.os.SystemClock.uptimeMillis() - startMs
          val current = pos ?: 0
          if (elapsed >= CLARIFY_REWIND_MAX_DURATION_MS || current > state.originalPos) {
            cancelClarifyRewind(restoreSubtitles = true)
            break
          }
        }
      }
    }
  }

  fun cancelClarifyRewind(restoreSubtitles: Boolean = false) {
    clarifyRewindJob?.cancel()
    clarifyRewindJob = null
    val state = clarifyRewindState
    clarifyRewindState = null
    _clarifyRewindActive.value = false
    if (restoreSubtitles && state != null) {
      viewModelScope.launch(Dispatchers.IO) {
        if (!state.previousSubVisibility) {
          MpvPlayer.mpv.setPropertyBoolean("sub-visibility", false)
        }
        if (state.activatedTrackId != null && state.previousSid <= 0) {
          MpvPlayer.mpv.setPropertyString("sid", "no")
        }
      }
    }
  }

  private fun recordOrClearSeekUndo(
    preJumpPos: Int,
    targetPos: Int,
  ) {
    if (!playerPreferences.accidentalSeekUndo.get()) {
      clearAccidentalSeekUndo()
      return
    }
    val delta = targetPos - preJumpPos
    if (kotlin.math.abs(delta) > ACCIDENTAL_SEEK_UNDO_THRESHOLD_SECONDS) {
      accidentalSeekUndoJob?.cancel()
      _accidentalSeekUndo.value = AccidentalSeekUndoState(
        preJumpPosition = preJumpPos,
        deltaSeconds = delta,
      )
      accidentalSeekUndoJob = viewModelScope.launch(Dispatchers.Main) {
        delay(ACCIDENTAL_SEEK_UNDO_DURATION_MS)
        _accidentalSeekUndo.value = null
      }
    } else {
      clearAccidentalSeekUndo()
    }
  }

  /**
   * Shared absolute-seek dispatch. Must run on an IO thread (blocking
   * property reads). Returns false when the request was dropped or
   * superseded so callers can skip follow-ups like resume.
   */
  private fun dispatchAbsoluteSeek(
    position: Int,
    isScrubbing: Boolean,
    sequence: Int,
    cachedDuration: Int?,
    forceExact: Boolean = false,
  ): Boolean {
    if (_isMedia3Active.value) {
      val maxDuration = cachedDuration ?: _durationState.value ?: 0
      val clamped = if (maxDuration > 0) position.coerceIn(0, maxDuration) else position.coerceAtLeast(0)
      if (sequence != seekSequence.get()) return false
      _precisePosition.value = clamped.toFloat()
      _posState.value = clamped
      val exact = forceExact || playerPreferences.usePreciseSeeking.get() || (maxDuration in 1 until 120)
      viewModelScope.launch(Dispatchers.Main) {
        val media3 = Media3PlayerHolder.current ?: return@launch
        media3.setScrubbing(isScrubbing)
        if (!isScrubbing) {
          media3.seekToSeconds(clamped.toFloat(), exact = exact)
        }
      }
      return true
    }
    val maxDuration = cachedDuration ?: MpvPlayer.mpv.getPropertyInt("duration") ?: 0
    var clampedPosition = position.coerceIn(0, maxDuration)

    // Clamp within AB loop if active
    val loopA = _abLoopA.value
    val loopB = _abLoopB.value
    if (loopA != null && loopB != null) {
      val min = minOf(loopA.toInt(), loopB.toInt())
      val max = maxOf(loopA.toInt(), loopB.toInt())
      clampedPosition = clampedPosition.coerceIn(min, max)
    }

    if (clampedPosition !in 0..maxDuration) return false

    seekCoalesceJob?.cancel()
    pendingSeekOffset = 0

    val shouldUsePreciseSeeking = playerPreferences.usePreciseSeeking.get() || maxDuration < 120

    // 1. Scrubbing (holding finger down): keyframes for smooth continuous scrubbing
    // 2. Gesture swipe release (forceExact): ALWAYS exact so 5:37 lands on 5:37
    // 3. Seekbar tap: keyframe by default (or exact if precise seeking is enabled in settings)
    val seekMode = when {
      isScrubbing -> "absolute+keyframes"
      forceExact -> "absolute+exact"
      shouldUsePreciseSeeking -> "absolute+exact"
      else -> "absolute+keyframes"
    }

    if (sequence != seekSequence.get()) return false
    MpvPlayer.mpv.command("seek", clampedPosition.toString(), seekMode)
    return true
  }

  private fun coalesceSeek(offset: Int) {
    pendingSeekOffset += offset
    seekCoalesceJob?.cancel()
    // Snapshot the already-observed values so the delayed block below needs
    // no blocking property round-trips before issuing the seek.
    val cachedDuration = duration
    val cachedPos = pos
    seekCoalesceJob =
      viewModelScope.launch(Dispatchers.IO) {
        delay(SEEK_COALESCE_DELAY_MS)
        val toApply = pendingSeekOffset
        pendingSeekOffset = 0

        if (toApply != 0) {
          if (_isMedia3Active.value) {
            withContext(Dispatchers.Main) {
              Media3PlayerHolder.current?.seekBySeconds(toApply)
            }
            return@launch
          }
          val totalDuration = cachedDuration ?: MpvPlayer.mpv.getPropertyInt("duration") ?: 0
          val currentPos = cachedPos ?: MpvPlayer.mpv.getPropertyInt("time-pos") ?: 0

          if (totalDuration > 0 && currentPos + toApply >= totalDuration) {
              recordOrClearSeekUndo(currentPos, totalDuration)
              registerSeekTarget(totalDuration.toFloat())
              // If seeking past the end, force seek to 100% absolute to ensure EOF is triggered
              MpvPlayer.mpv.command("seek", "100", "absolute-percent+exact")
          } else {
              val targetPos = (currentPos + toApply).coerceIn(0, totalDuration)
              recordOrClearSeekUndo(currentPos, targetPos)
              registerSeekTarget(targetPos.toFloat())
              // Use precise seeking for videos shorter than 2 minutes (120 seconds) or if preference is enabled
              val shouldUsePreciseSeeking = playerPreferences.usePreciseSeeking.get() || totalDuration < 120
              val seekMode = if (shouldUsePreciseSeeking) "relative+exact" else "relative+keyframes"
              MpvPlayer.mpv.command("seek", toApply.toString(), seekMode)
          }
        }
      }
  }

  fun leftSeek() {
    if ((pos ?: 0) > 0) {
      _doubleTapSeekAmount.value -= doubleTapToSeekDuration
    }
    _isSeekingForwards.value = false
    seekBy(-doubleTapToSeekDuration)
  }

  fun rightSeek() {
    if ((pos ?: 0) < (duration ?: 0)) {
      _doubleTapSeekAmount.value += doubleTapToSeekDuration
    }
    _isSeekingForwards.value = true
    seekBy(doubleTapToSeekDuration)
  }

  fun updateSeekAmount(amount: Int) {
    _doubleTapSeekAmount.value = amount
  }

  fun updateSeekText(text: String?) {
    _seekText.value = text
  }

  fun updateIsSeekingForwards(isForwards: Boolean) {
    _isSeekingForwards.value = isForwards
  }

  private fun seekToWithText(
    seekValue: Int,
    text: String?,
  ) {
    val currentPos = pos ?: return
    _isSeekingForwards.value = seekValue > currentPos
    _doubleTapSeekAmount.value = seekValue - currentPos
    _seekText.value = text
    seekTo(seekValue)
  }

  private fun seekByWithText(
    value: Int,
    text: String?,
  ) {
    val currentPos = pos ?: return
    val maxDuration = duration ?: return

    _doubleTapSeekAmount.update {
      if ((value < 0 && it < 0) || currentPos + value > maxDuration) 0 else it + value
    }
    _seekText.value = text
    _isSeekingForwards.value = value > 0
    seekBy(value)
  }

  // ==================== Brightness & Volume ====================

  fun changeBrightnessTo(brightness: Float) {
    val coercedBrightness = brightness.coerceIn(0f, 1f)
    host.hostWindow.attributes =
      host.hostWindow.attributes.apply {
        screenBrightness = coercedBrightness
      }
    currentBrightness.value = coercedBrightness

    // Save brightness to preferences if enabled
    if (playerPreferences.rememberBrightness.get()) {
      playerPreferences.defaultBrightness.set(coercedBrightness)
    }
  }

  fun updateBrightnessOverscroll(amount: Float) {
    _brightnessOverscroll.value = amount.coerceIn(-1f, 1f)
  }

  fun updateVolumeOverscroll(amount: Float) {
    _volumeOverscroll.value = amount.coerceIn(-1f, 1f)
  }

  fun displayBrightnessSlider() {
    isVolumeSliderShown.value = false
    isBrightnessSliderShown.value = true
    brightnessSliderTimestamp.value = System.currentTimeMillis()
  }

  fun changeVolumeBy(change: Int) {
    if (_isMedia3Active.value) {
      return changeVolumeTo(currentVolume.value + change)
    }
    val mpvVolume = MpvPlayer.mpv.getPropertyInt("volume")
    val absoluteMaxVolume = volumeBoostCap ?: (audioPreferences.volumeBoostCap.get() + 100)

    if (mpvVolume != null && mpvVolume < 100) {
      return changeVolumeTo(currentVolume.value + change)
    }

    if (absoluteMaxVolume > 100 && currentVolume.value == maxVolume) {
      if (mpvVolume == 100 && change < 0) {
        return changeVolumeTo(currentVolume.value + change)
      }
      val finalMPVVolume = (mpvVolume?.plus(change))?.coerceAtLeast(100) ?: 100
      if (finalMPVVolume in 100..absoluteMaxVolume) {
        return changeMPVVolumeTo(finalMPVVolume)
      }
    }
    changeVolumeTo(currentVolume.value + change)
  }

  fun changeVolumeTo(volume: Int) {
    preciseVolume.value = null
    if (!_isMedia3Active.value && (MpvPlayer.mpv.getPropertyInt("volume") ?: 100) < 100) {
      changeMPVVolumeTo(100)
    }
    val newVolume = volume.coerceIn(volumeRangeSteps())
    host.audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, newVolume, 0)
    currentVolume.value = newVolume
    evaluateMuteAwareCaptions(newVolume <= 0)
  }

  fun volumePercentRange(): IntRange {
    val minPct = audioPreferences.volumeMinLimit.get()
    val maxPct = audioPreferences.volumeMaxLimit.get()
    val lo = minOf(minPct, maxPct).coerceIn(0, 100)
    val hi = maxOf(minPct, maxPct).coerceIn(0, 100)
    return lo..maxOf(lo, hi)
  }

  fun currentVolumePercent(): Int =
    preciseVolume.value
      ?: ((currentVolume.value.toFloat() / maxVolume.coerceAtLeast(1)) * 100f)
        .roundToInt()
        .coerceIn(0, 100)

  fun changePreciseVolumeTo(percent: Int) {
    val targetPct = percent.coerceIn(volumePercentRange())
    val stepRange = volumeRangeSteps()
    val (systemVol, mpvVol) = if (targetPct == 0) {
      0.coerceIn(stepRange) to 100
    } else {
      val maxVol = maxVolume.coerceAtLeast(1)
      val ceilStep = kotlin.math.ceil(targetPct * maxVol / 100.0).toInt().coerceIn(stepRange)
      val stepPct = (ceilStep * 100f) / maxVol
      val mpv = if (stepPct <= 0f || stepPct.roundToInt() == targetPct) {
        100
      } else {
        ((targetPct / stepPct) * 100f).roundToInt().coerceIn(1, 100)
      }
      ceilStep to mpv
    }
    preciseVolume.value = targetPct
    if (systemVol != currentVolume.value) {
      host.audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, systemVol, 0)
      currentVolume.value = systemVol
    }
    changeMPVVolumeTo(mpvVol)
    evaluateMuteAwareCaptions(targetPct <= 0)
  }

  private fun evaluateMuteAwareCaptions(isMutedOrZero: Boolean) {
    if (!subtitlesPreferences.muteAwareCaptions.get()) {
      muteAutoSubState = null
      return
    }
    viewModelScope.launch(Dispatchers.IO) {
      if (isMutedOrZero) {
        if (muteAutoSubState == null) {
          val subVis = MpvPlayer.mpv.getPropertyBoolean("sub-visibility") ?: true
          val currentSid = MpvPlayer.mpv.getPropertyInt("sid") ?: 0
          if (!subVis || currentSid <= 0) {
            var activatedId: Int? = null
            if (!subVis) {
              MpvPlayer.mpv.setPropertyBoolean("sub-visibility", true)
            }
            if (currentSid <= 0) {
              val firstTrack = subtitleTracks.value.firstOrNull { it.id > 0 }
              if (firstTrack != null) {
                MpvPlayer.mpv.setPropertyInt("sid", firstTrack.id)
                activatedId = firstTrack.id
              }
            }
            muteAutoSubState = ClarifyRewindState(
              originalPos = 0,
              previousSid = currentSid,
              previousSubVisibility = subVis,
              activatedTrackId = activatedId,
            )
          }
        }
      } else {
        val saved = muteAutoSubState ?: return@launch
        muteAutoSubState = null
        if (!saved.previousSubVisibility) {
          MpvPlayer.mpv.setPropertyBoolean("sub-visibility", false)
        }
        if (saved.activatedTrackId != null && saved.previousSid <= 0) {
          MpvPlayer.mpv.setPropertyString("sid", "no")
        }
      }
    }
  }

  /**
   * Allowed system-volume range from the user's min/max limits (percent),
   * mapped onto device steps. Covers keys, gestures and slider drags since
   * they all funnel through [changeVolumeTo].
   */
  fun volumeRangeSteps(): IntRange =
    volumeRangeSteps(
      audioPreferences.volumeMinLimit.get(),
      audioPreferences.volumeMaxLimit.get(),
    )

  fun volumeRangeSteps(minPercent: Int, maxPercent: Int): IntRange {
    val loPct = minOf(minPercent, maxPercent).coerceIn(0, 100)
    val hiPct = maxOf(minPercent, maxPercent).coerceIn(0, 100)
    val lo = (maxVolume * (loPct / 100f)).roundToInt().coerceIn(0, maxVolume)
    val hi = (maxVolume * (hiPct / 100f)).roundToInt().coerceIn(0, maxVolume)
    return lo..maxOf(lo, hi)
  }

  fun changeMPVVolumeTo(volume: Int) {
    if (_isMedia3Active.value || !MpvPlayer.isReady) return
    MpvPlayer.mpv.setPropertyInt("volume", volume)
  }

  fun displayVolumeSlider() {
    isBrightnessSliderShown.value = false
    isVolumeSliderShown.value = true
    volumeSliderTimestamp.value = System.currentTimeMillis()
  }

  // ==================== Video Aspect ====================

  fun changeVideoAspect(
    aspect: VideoAspect,
    showUpdate: Boolean = true,
  ) {
    if (_isMedia3Active.value) {
      Media3PlayerHolder.current?.setVideoAspect(aspect)
      _videoAspect.value = aspect
      _currentAspectRatio.value = -1.0
      playerPreferences.defaultVideoAspect.set(aspect)
      playerPreferences.defaultCustomAspectRatio.set(-1.0)
      if (showUpdate) {
        playerUpdate.value = PlayerUpdates.AspectRatio
      }
      return
    }
    if (aspect != VideoAspect.DynamicCrop) {
      dynamicCropController.stop(restoreDecoder = true)?.let { updateDecoder(it) }
    }
    when (aspect) {
      VideoAspect.Fit -> {
        // To FIT: Reset both properties to their defaults.
        MpvPlayer.mpv.setPropertyDouble("panscan", 0.0)
        MpvPlayer.mpv.setPropertyDouble("video-aspect-override", -1.0)
      }
      VideoAspect.Crop -> {
        // To CROP: Reset aspect override first, then set panscan
        MpvPlayer.mpv.setPropertyDouble("video-aspect-override", -1.0)
        MpvPlayer.mpv.setPropertyDouble("panscan", 1.0)
      }
      VideoAspect.Stretch -> {
        // To STRETCH: Calculate screen ratio accounting for video rotation
        @Suppress("DEPRECATION")
        val dm = DisplayMetrics()
        @Suppress("DEPRECATION")
        host.hostWindowManager.defaultDisplay.getRealMetrics(dm)

        // Get video rotation from metadata
        val rotate = MpvPlayer.mpv.getPropertyInt("video-params/rotate") ?: 0
        val isVideoRotated = (rotate % 180 == 90) // 90° or 270° rotation

        // Calculate screen ratio, inverting if video is rotated
        val screenRatio = if (isVideoRotated) {
          // Video is rotated, so invert the screen ratio
          dm.heightPixels.toDouble() / dm.widthPixels.toDouble()
        } else {
          // Video is not rotated, use normal screen ratio
          dm.widthPixels.toDouble() / dm.heightPixels.toDouble()
        }

        // Set aspect override first, then reset panscan
        // This prevents the brief flash of Fit mode
        MpvPlayer.mpv.setPropertyDouble("video-aspect-override", screenRatio)
        MpvPlayer.mpv.setPropertyDouble("panscan", 0.0)
      }
      VideoAspect.DynamicCrop -> {
        startDynamicCrop(showUpdate = showUpdate)
      }
    }

    // Update the state and persist to preferences
    _videoAspect.value = aspect
    _currentAspectRatio.value = -1.0 // Reset custom ratio when using standard modes
    playerPreferences.defaultVideoAspect.set(aspect)
    playerPreferences.defaultCustomAspectRatio.set(-1.0)

    // Notify the UI
    if (showUpdate) {
      playerUpdate.value = PlayerUpdates.AspectRatio
    }
  }

  private fun startDynamicCrop(showUpdate: Boolean) {
    val currentHwdec = runCatching {
      MpvPlayer.mpv.getPropertyString("hwdec-current") ?: MpvPlayer.mpv.getPropertyString("hwdec")
    }.getOrNull()
    dynamicCropController.start(currentHwdec = currentHwdec) {
      updateDecoder(Decoder.HW)
      if (showUpdate) {
        showToast(host.context.getString(R.string.player_dynamic_crop_hw_fallback))
      }
    }
  }

  fun onVideoDimensionsChanged() {
    if (!dynamicCropController.isRunning()) return
    val width = runCatching {
      MpvPlayer.mpv.getPropertyInt("width") ?: MpvPlayer.mpv.getPropertyInt("video-params/w")
    }.getOrNull() ?: 0
    val height = runCatching {
      MpvPlayer.mpv.getPropertyInt("height") ?: MpvPlayer.mpv.getPropertyInt("video-params/h")
    }.getOrNull() ?: 0
    dynamicCropController.onVideoDimensionsReady(width, height)
  }

  fun setCustomAspectRatio(ratio: Double) {
    dynamicCropController.stop(restoreDecoder = true)?.let { updateDecoder(it) }
    MpvPlayer.mpv.setPropertyDouble("panscan", 0.0)
    MpvPlayer.mpv.setPropertyDouble("video-aspect-override", ratio)
    _currentAspectRatio.value = ratio
    playerPreferences.defaultCustomAspectRatio.set(ratio)
    playerUpdate.value = PlayerUpdates.AspectRatio
  }

  // ==================== Screen Rotation ====================

  fun cycleScreenRotations() {
    // Temporarily cycle orientation WITHOUT modifying preferences
    // Preferences remain the single source of truth and will be reapplied on next video
    host.hostRequestedOrientation =
      when (host.hostRequestedOrientation) {
        ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,
        ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE,
        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE,
        -> {
          ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        }
        else -> {
          ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
      }
  }

  // ==================== Gesture Handling ====================

  fun handleLeftDoubleTap() {
    when (gesturePreferences.leftSingleActionGesture.get()) {
      SingleActionGesture.Seek -> leftSeek()
      SingleActionGesture.PlayPause -> pauseUnpause()
      SingleActionGesture.Custom -> viewModelScope.launch(Dispatchers.IO) {
        MpvPlayer.mpv.command("keypress", CustomKeyCodes.DoubleTapLeft.keyCode)
      }
      SingleActionGesture.ClarifyRewind -> triggerClarifyRewind()
      SingleActionGesture.None -> {}
    }
  }

  fun handleCenterDoubleTap() {
    when (gesturePreferences.centerSingleActionGesture.get()) {
      SingleActionGesture.PlayPause -> pauseUnpause()
      SingleActionGesture.Custom -> viewModelScope.launch(Dispatchers.IO) {
        MpvPlayer.mpv.command("keypress", CustomKeyCodes.DoubleTapCenter.keyCode)
      }
      SingleActionGesture.ClarifyRewind -> triggerClarifyRewind()
      SingleActionGesture.Seek, SingleActionGesture.None -> {}
    }
  }

  fun handleCenterSingleTap() {
    when (gesturePreferences.centerSingleActionGesture.get()) {
      SingleActionGesture.PlayPause -> pauseUnpause()
      SingleActionGesture.Custom -> viewModelScope.launch(Dispatchers.IO) {
        MpvPlayer.mpv.command("keypress", CustomKeyCodes.DoubleTapCenter.keyCode)
      }
      SingleActionGesture.ClarifyRewind -> triggerClarifyRewind()
      SingleActionGesture.Seek, SingleActionGesture.None -> {}
    }
  }

  fun handleRightDoubleTap() {
    when (gesturePreferences.rightSingleActionGesture.get()) {
      SingleActionGesture.Seek -> rightSeek()
      SingleActionGesture.PlayPause -> pauseUnpause()
      SingleActionGesture.Custom -> viewModelScope.launch(Dispatchers.IO) {
        MpvPlayer.mpv.command("keypress", CustomKeyCodes.DoubleTapRight.keyCode)
      }
      SingleActionGesture.ClarifyRewind -> triggerClarifyRewind()
      SingleActionGesture.None -> {}
    }
  }

  fun handleMediaPrevious() {
    when (gesturePreferences.mediaPreviousGesture.get()) {
      SingleActionGesture.Seek -> seekBy(-doubleTapToSeekDuration)
      SingleActionGesture.PlayPause -> pauseUnpause()
      SingleActionGesture.Custom -> viewModelScope.launch(Dispatchers.IO) {
        MpvPlayer.mpv.command("keypress", CustomKeyCodes.MediaPrevious.keyCode)
      }
      SingleActionGesture.ClarifyRewind -> triggerClarifyRewind()
      SingleActionGesture.None -> {}
    }
  }

  fun handleMediaPlay() {
    when (gesturePreferences.mediaPlayGesture.get()) {
      SingleActionGesture.PlayPause -> pauseUnpause()
      SingleActionGesture.Custom -> viewModelScope.launch(Dispatchers.IO) {
        MpvPlayer.mpv.command("keypress", CustomKeyCodes.MediaPlay.keyCode)
      }
      SingleActionGesture.ClarifyRewind -> triggerClarifyRewind()
      SingleActionGesture.Seek, SingleActionGesture.None -> {}
    }
  }

  fun handleMediaNext() {
    when (gesturePreferences.mediaNextGesture.get()) {
      SingleActionGesture.Seek -> seekBy(doubleTapToSeekDuration)
      SingleActionGesture.PlayPause -> pauseUnpause()
      SingleActionGesture.Custom -> viewModelScope.launch(Dispatchers.IO) {
        MpvPlayer.mpv.command("keypress", CustomKeyCodes.MediaNext.keyCode)
      }
      SingleActionGesture.ClarifyRewind -> triggerClarifyRewind()
      SingleActionGesture.None -> {}
    }
  }

  // ==================== Video Zoom ====================

  fun setVideoZoom(zoom: Float) {
    _videoZoom.value = zoom
    if (_isMedia3Active.value) {
      Media3PlayerHolder.current?.setVideoZoom(zoom)
    } else {
      MpvPlayer.mpv.setPropertyDouble("video-zoom", zoom.toDouble())
    }
  }

  // Video pan (for pan & zoom feature)
  private val _videoPanX = MutableStateFlow(0f)
  val videoPanX: StateFlow<Float> = _videoPanX.asStateFlow()

  private val _videoPanY = MutableStateFlow(0f)
  val videoPanY: StateFlow<Float> = _videoPanY.asStateFlow()

  fun setVideoPan(x: Float, y: Float) {
    _videoPanX.value = x
    _videoPanY.value = y
    if (_isMedia3Active.value) {
      Media3PlayerHolder.current?.setVideoPan(x, y)
    } else {
      MpvPlayer.mpv.setPropertyDouble("video-pan-x", x.toDouble())
      MpvPlayer.mpv.setPropertyDouble("video-pan-y", y.toDouble())
    }
  }

  fun resetVideoPan() {
    setVideoPan(0f, 0f)
  }

  fun resetVideoZoom() {
    setVideoZoom(0f)
  }

  // ==================== Frame Navigation ====================

  fun updateFrameInfo() {
    _currentFrame.value = MpvPlayer.mpv.getPropertyInt("estimated-frame-number") ?: 0

    val durationValue = MpvPlayer.mpv.getPropertyDouble("duration") ?: 0.0
    val fps =
      MpvPlayer.mpv.getPropertyDouble("container-fps")
        ?: MpvPlayer.mpv.getPropertyDouble("estimated-vf-fps")
        ?: 0.0

    _totalFrames.value =
      if (durationValue > 0 && fps > 0) {
        (durationValue * fps).toInt()
      } else {
        0
      }
  }

  fun toggleFrameNavigationExpanded() {
    val wasExpanded = _isFrameNavigationExpanded.value
    _isFrameNavigationExpanded.update { !it }
    // Update frame info and pause when expanding (going from false to true)
    if (!wasExpanded) {
      // Pause the video if it's playing
      if (paused != true) {
        pauseUnpause()
      }
      updateFrameInfo()
      showFrameInfoOverlay()
      resetFrameNavigationTimer()
    } else {
      // Cancel timer when manually collapsing
      frameNavigationCollapseJob?.cancel()
    }
  }

  private fun showFrameInfoOverlay() {
    playerUpdate.value = PlayerUpdates.FrameInfo(_currentFrame.value, _totalFrames.value)
  }

  fun frameStepForward() {
    viewModelScope.launch(Dispatchers.IO) {
      if (paused != true) {
        pauseUnpause()
        delay(50)
      }
      MpvPlayer.mpv.command("no-osd", "frame-step")
      delay(100)
      updateFrameInfo()
      withContext(Dispatchers.Main) {
        showFrameInfoOverlay()
        // Reset the inactivity timer
        resetFrameNavigationTimer()
      }
    }
  }

  fun frameStepBackward() {
    viewModelScope.launch(Dispatchers.IO) {
      if (paused != true) {
        pauseUnpause()
        delay(50)
      }
      MpvPlayer.mpv.command("no-osd", "frame-back-step")
      delay(100)
      updateFrameInfo()
      withContext(Dispatchers.Main) {
        showFrameInfoOverlay()
        // Reset the inactivity timer
        resetFrameNavigationTimer()
      }
    }
  }

  private var frameNavigationCollapseJob: Job? = null

  fun resetFrameNavigationTimer() {
    frameNavigationCollapseJob?.cancel()
    frameNavigationCollapseJob = viewModelScope.launch {
      delay(10000) // 10 seconds
      if (_isFrameNavigationExpanded.value) {
        _isFrameNavigationExpanded.value = false
      }
    }
  }

  fun takeSnapshot(context: Context) {
    viewModelScope.launch(Dispatchers.IO) {
      _isSnapshotLoading.value = true
      try {
        val includeSubtitles = playerPreferences.includeSubtitlesInSnapshot.get()

        // Generate filename with timestamp
        val timestamp =
          java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.getDefault()).format(java.util.Date())
        val filename = "mpv_snapshot_$timestamp.png"

        // Create a temporary file first
        val tempFile = File(context.cacheDir, filename)

        // Take screenshot using MPV to temp file, with or without subtitles
        if (includeSubtitles) {
          MpvPlayer.mpv.command("screenshot-to-file", tempFile.absolutePath, "subtitles")
        } else {
          MpvPlayer.mpv.command("screenshot-to-file", tempFile.absolutePath, "video")
        }

        // Wait a bit for MPV to finish writing the file
        delay(200)

        // Check if file was created
        if (!tempFile.exists() || tempFile.length() == 0L) {
          withContext(Dispatchers.Main) {
            Toast.makeText(context, "Failed to create screenshot", Toast.LENGTH_SHORT).show()
          }
          return@launch
        }

        // Use different methods based on Android version
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
          // Android 10+ - Use MediaStore with RELATIVE_PATH
          val contentValues =
            android.content.ContentValues().apply {
              put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, filename)
              put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
              put(
                android.provider.MediaStore.Images.Media.RELATIVE_PATH,
                "${android.os.Environment.DIRECTORY_PICTURES}/mpvSnaps",
              )
              put(android.provider.MediaStore.Images.Media.IS_PENDING, 1)
            }

          val resolver = context.contentResolver
          val imageUri =
            resolver.insert(
              android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
              contentValues,
            )

          if (imageUri != null) {
            // Copy temp file to MediaStore
            resolver.openOutputStream(imageUri)?.use { outputStream ->
              tempFile.inputStream().use { inputStream ->
                inputStream.copyTo(outputStream)
              }
            }

            // Mark as finished
            contentValues.clear()
            contentValues.put(android.provider.MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(imageUri, contentValues, null, null)

            // Delete temp file
            tempFile.delete()

            // Show success toast
            withContext(Dispatchers.Main) {
              Toast
                .makeText(
                  context,
                  context.getString(R.string.player_sheets_frame_navigation_snapshot_saved),
                  Toast.LENGTH_SHORT,
                ).show()
            }
          } else {
            throw Exception("Failed to create MediaStore entry")
          }
        } else {
          // Android 9 and below - Use legacy external storage
          val picturesDir =
            android.os.Environment.getExternalStoragePublicDirectory(
              android.os.Environment.DIRECTORY_PICTURES,
            )
          val snapshotsDir = File(picturesDir, "mpvSnaps")

          // Create directory if it doesn't exist
          if (!snapshotsDir.exists()) {
            val created = snapshotsDir.mkdirs()
            if (!created && !snapshotsDir.exists()) {
              throw Exception("Failed to create mpvSnaps directory")
            }
          }

          val destFile = File(snapshotsDir, filename)
          tempFile.copyTo(destFile, overwrite = true)
          tempFile.delete()

          // Notify media scanner about the new file
          android.media.MediaScannerConnection.scanFile(
            context,
            arrayOf(destFile.absolutePath),
            arrayOf("image/png"),
            null,
          )

          withContext(Dispatchers.Main) {
            Toast
              .makeText(
                context,
                context.getString(R.string.player_sheets_frame_navigation_snapshot_saved),
                Toast.LENGTH_SHORT,
              ).show()
          }
        }
      } catch (e: Exception) {
        withContext(Dispatchers.Main) {
          Toast.makeText(context, "Failed to save snapshot: ${e.message}", Toast.LENGTH_LONG).show()
        }
      } finally {
        _isSnapshotLoading.value = false
      }
    }
  }

  // ==================== Playlist Management ====================

  fun hasPlaylistSupport(): Boolean {
    val activity = host as? PlayerActivity ?: return false
    if (activity.playlist.isEmpty()) return false
    // YouTube and M3U playlists always get transport controls; folder playlists
    // still depend on the playlist mode setting.
    return playerPreferences.playlistMode.get() ||
      activity.isCurrentPlaylistYouTube() ||
      activity.isCurrentPlaylistM3U()
  }

  fun getPlaylistInfo(): String? {
    val activity = host as? PlayerActivity ?: return null
    if (activity.playlist.isEmpty()) return null

    val totalCount = getPlaylistTotalCount()
    return "${activity.playlistIndex + 1}/$totalCount"
  }

  fun isPlaylistM3U(): Boolean {
    val activity = host as? PlayerActivity ?: return false
    return activity.isCurrentPlaylistM3U()
  }

  fun getPlaylistTotalCount(): Int {
    val activity = host as? PlayerActivity ?: return 0
    return activity.playlist.size
  }

  fun getPlaylistData(): List<app.aryan447.mpvium.ui.player.controls.components.sheets.PlaylistItem>? {
    val activity = host as? PlayerActivity ?: return null
    if (activity.playlist.isEmpty()) return null

    // Get current video progress
    val currentPos = pos ?: 0
    val currentDuration = duration ?: 0
    val currentProgress = if (currentDuration > 0) {
      ((currentPos.toFloat() / currentDuration.toFloat()) * 100f).coerceIn(0f, 100f)
    } else 0f

    return activity.playlist.mapIndexed { index, uri ->
      val title = activity.getPlaylistItemTitle(uri)
      // Path is not used for thumbnail loading - thumbnails are loaded directly from URI
      // Keep it for cache key compatibility
      val path = uri.toString()
      val isCurrentlyPlaying = index == activity.playlistIndex

      // Try to get from cache first (synchronized access)
      val cacheKey = uri.toString()
      val (durationStr, resolutionStr) = synchronized(metadataCache) { metadataCache[cacheKey] } ?: ("" to "")
      val watchedThresholdPercent = runCatching {
        browserPreferences.watchedThreshold.get().coerceIn(1, 100).toFloat()
      }.getOrDefault(95f)

      app.aryan447.mpvium.ui.player.controls.components.sheets.PlaylistItem(
        uri = uri,
        title = title,
        index = index,
        isPlaying = isCurrentlyPlaying,
        path = path,
        progressPercent = if (isCurrentlyPlaying) currentProgress else 0f,
        isWatched = isCurrentlyPlaying && currentProgress >= watchedThresholdPercent,
        duration = durationStr,
        resolution = resolutionStr,
      )
    }
  }

  private fun getVideoMetadata(uri: Uri): Pair<String, String> {
    // Skip metadata extraction for network streams and M3U playlists
    if (uri.scheme?.startsWith("http") == true || uri.scheme == "rtmp" || uri.scheme == "ftp" || uri.scheme == "rtsp" || uri.scheme == "mms") {
      return "" to ""
    }

    // Skip M3U/M3U8 files
    val uriString = uri.toString().lowercase()
    if (uriString.contains(".m3u8") || uriString.contains(".m3u")) {
      return "" to ""
    }

    // Try MediaStore first (much faster - uses cached values)
    val mediaStoreMetadata = getVideoMetadataFromMediaStore(uri)
    if (mediaStoreMetadata != null) {
      return mediaStoreMetadata
    }

    // Fallback to MediaMetadataRetriever only if MediaStore fails
    val retriever = android.media.MediaMetadataRetriever()
    return try {
      // For file:// URIs, use the path directly (faster)
      if (uri.scheme == "file") {
        retriever.setDataSource(uri.path)
      } else {
        // For content:// URIs, use context
        retriever.setDataSource(host.context, uri)
      }

      // Get duration
      val durationMs = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
      val durationStr = if (durationMs != null) {
        formatDuration(durationMs.toLong())
      } else ""

      // Get resolution
      val width = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
      val height = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
      val resolutionStr = if (width != null && height != null) {
        "${width}x${height}"
      } else ""

      durationStr to resolutionStr
    } catch (e: Exception) {
      android.util.Log.e("PlayerViewModel", "Failed to get video metadata for $uri", e)
      "" to ""
    } finally {
      try {
        retriever.release()
      } catch (e: Exception) {
        // Ignore release errors
      }
    }
  }

  /**
   * Get video metadata from MediaStore (fast - uses cached system values).
   * Returns null if the video is not found in MediaStore.
   */
  private fun getVideoMetadataFromMediaStore(uri: Uri): Pair<String, String>? {
    return try {
      val projection = arrayOf(
        android.provider.MediaStore.Video.Media.DURATION,
        android.provider.MediaStore.Video.Media.WIDTH,
        android.provider.MediaStore.Video.Media.HEIGHT,
        android.provider.MediaStore.Video.Media.DATA
      )

      // Determine the query URI based on the input URI scheme
      val queryUri = when (uri.scheme) {
        "content" -> {
          // If it's already a content URI, use it directly
          if (uri.toString().startsWith(android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI.toString())) {
            uri
          } else {
            // Try to find by path if available
            null
          }
        }
        "file" -> {
          // For file:// URIs, query by path
          null
        }
        else -> null
      }

      // Query by URI if we have a content URI
      if (queryUri != null) {
        host.context.contentResolver.query(
          queryUri,
          projection,
          null,
          null,
          null
        )?.use { cursor ->
          if (cursor.moveToFirst()) {
            val durationColumn = cursor.getColumnIndex(android.provider.MediaStore.Video.Media.DURATION)
            val widthColumn = cursor.getColumnIndex(android.provider.MediaStore.Video.Media.WIDTH)
            val heightColumn = cursor.getColumnIndex(android.provider.MediaStore.Video.Media.HEIGHT)

            val durationMs = if (durationColumn >= 0) cursor.getLong(durationColumn) else 0L
            val width = if (widthColumn >= 0) cursor.getInt(widthColumn) else 0
            val height = if (heightColumn >= 0) cursor.getInt(heightColumn) else 0

            val durationStr = formatDuration(durationMs)

            val resolutionStr = if (width > 0 && height > 0) {
              "${width}x${height}"
            } else ""

            return durationStr to resolutionStr
          }
        }
      }

      // Query by file path if we have a file:// URI or content URI without direct match
      val filePath = when (uri.scheme) {
        "file" -> uri.path
        "content" -> {
          // Try to get the file path from content URI
          host.context.contentResolver.query(
            uri,
            arrayOf(android.provider.MediaStore.Video.Media.DATA),
            null,
            null,
            null
          )?.use { cursor ->
            if (cursor.moveToFirst()) {
              val dataColumn = cursor.getColumnIndex(android.provider.MediaStore.Video.Media.DATA)
              if (dataColumn >= 0) cursor.getString(dataColumn) else null
            } else null
          }
        }
        else -> null
      }

      if (filePath != null) {
        val selection = "${android.provider.MediaStore.Video.Media.DATA} = ?"
        val selectionArgs = arrayOf(filePath)

        host.context.contentResolver.query(
          android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
          projection,
          selection,
          selectionArgs,
          null
        )?.use { cursor ->
          if (cursor.moveToFirst()) {
            val durationColumn = cursor.getColumnIndex(android.provider.MediaStore.Video.Media.DURATION)
            val widthColumn = cursor.getColumnIndex(android.provider.MediaStore.Video.Media.WIDTH)
            val heightColumn = cursor.getColumnIndex(android.provider.MediaStore.Video.Media.HEIGHT)

            val durationMs = if (durationColumn >= 0) cursor.getLong(durationColumn) else 0L
            val width = if (widthColumn >= 0) cursor.getInt(widthColumn) else 0
            val height = if (heightColumn >= 0) cursor.getInt(heightColumn) else 0

            val durationStr = formatDuration(durationMs)

            val resolutionStr = if (width > 0 && height > 0) {
              "${width}x${height}"
            } else ""

            return durationStr to resolutionStr
          }
        }
      }

      null
    } catch (e: Exception) {
      android.util.Log.w("PlayerViewModel", "Failed to get metadata from MediaStore for $uri, will try MediaMetadataRetriever", e)
      null
    }
  }

  /**
   * Format duration in milliseconds to hh:mm:ss or mm:ss format
   */
  private fun formatDuration(durationMs: Long): String {
    if (durationMs <= 0) return ""

    val totalSeconds = durationMs / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60

    return if (hours > 0) {
      String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
      String.format("%d:%02d", minutes, seconds)
    }
  }



  fun playPlaylistItem(index: Int) {
    val activity = host as? PlayerActivity ?: return
    activity.playPlaylistItem(index)
  }

  /**
   * Refreshes the playlist items to update the currently playing indicator.
   * Called when a new video starts playing to update the playlist UI.
   */
  fun refreshPlaylistItems() {
    viewModelScope.launch(Dispatchers.IO) {
      val updatedItems = getPlaylistData()
      if (updatedItems != null) {
        // Clear cache if playlist size changed
        if (_playlistItems.value.size != updatedItems.size) {
          metadataCache.evictAll()
        }

        _playlistItems.value = updatedItems

        // Load metadata asynchronously in the background
        loadPlaylistMetadataAsync(updatedItems)
      }
    }
  }

  /**
   * Loads metadata for all playlist items asynchronously in the background.
   * Updates the playlist items as metadata becomes available.
   * Uses batched updates to avoid O(n²) complexity with large playlists.
   * Skips metadata extraction for M3U playlists (network streams).
   */
  private fun loadPlaylistMetadataAsync(items: List<app.aryan447.mpvium.ui.player.controls.components.sheets.PlaylistItem>) {
    viewModelScope.launch(Dispatchers.IO) {
      // Skip metadata extraction for M3U playlists
      val activity = host as? PlayerActivity
      if (activity?.isCurrentPlaylistM3U() == true) {
        Log.d(TAG, "Skipping metadata extraction for M3U playlist")
        return@launch
      }

      // Limit concurrent metadata extraction to avoid overwhelming resources
      val batchSize = 5
      items.chunked(batchSize).forEach { batch ->
        val updates = mutableMapOf<String, Pair<String, String>>()

        // Extract metadata for the batch
        batch.forEach { item ->
          val cacheKey = item.uri.toString()

          // Skip if already in cache (LruCache is thread-safe)
          if (metadataCache.get(cacheKey) == null) {
            // Extract metadata
            val (durationStr, resolutionStr) = getVideoMetadata(item.uri)

            // Update cache and track update
            updateMetadataCache(cacheKey, durationStr to resolutionStr)
            updates[cacheKey] = durationStr to resolutionStr
          }
        }

        // Apply all batched updates at once (single playlist update)
        if (updates.isNotEmpty()) {
          _playlistItems.value = _playlistItems.value.map { currentItem ->
            val cacheKey = currentItem.uri.toString()
            val (durationStr, resolutionStr) = updates[cacheKey] ?: return@map currentItem
            currentItem.copy(duration = durationStr, resolution = resolutionStr)
          }
        }
      }
    }
  }

  fun hasNext(): Boolean = (host as? PlayerActivity)?.hasNext() ?: false

  fun hasPrevious(): Boolean = (host as? PlayerActivity)?.hasPrevious() ?: false

  fun playNext() {
    (host as? PlayerActivity)?.resetConsecutivePlaybackErrors()
    (host as? PlayerActivity)?.playNext()
  }

  fun playPrevious() {
    (host as? PlayerActivity)?.resetConsecutivePlaybackErrors()
    (host as? PlayerActivity)?.playPrevious()
  }

  // ==================== Repeat and Shuffle ====================

  fun applyPersistedShuffleState() {
    if (_shuffleEnabled.value) {
      val activity = host as? PlayerActivity
      activity?.onShuffleToggled(true)
    }
  }

  fun cycleRepeatMode() {
    val hasPlaylist = (host as? PlayerActivity)?.playlist?.isNotEmpty() == true

    _repeatMode.value = when (_repeatMode.value) {
      RepeatMode.OFF -> RepeatMode.ONE
      RepeatMode.ONE -> if (hasPlaylist) RepeatMode.ALL else RepeatMode.OFF
      RepeatMode.ALL -> RepeatMode.OFF
    }

    // Persist the repeat mode
    playerPreferences.repeatMode.set(_repeatMode.value)

    // Show overlay update instead of toast
    playerUpdate.value = PlayerUpdates.RepeatMode(_repeatMode.value)
  }

  fun toggleShuffle() {
    _shuffleEnabled.value = !_shuffleEnabled.value
    val activity = host as? PlayerActivity

    // Persist the shuffle state
    playerPreferences.shuffleEnabled.set(_shuffleEnabled.value)

    // Notify activity to handle shuffle state change
    activity?.onShuffleToggled(_shuffleEnabled.value)

    // Show overlay update instead of toast
    playerUpdate.value = PlayerUpdates.Shuffle(_shuffleEnabled.value)
  }

  fun shouldRepeatCurrentFile(): Boolean {
    return _repeatMode.value == RepeatMode.ONE ||
      (_repeatMode.value == RepeatMode.ALL && (host as? PlayerActivity)?.playlist?.isEmpty() == true)
  }

  fun shouldRepeatPlaylist(): Boolean {
    return _repeatMode.value == RepeatMode.ALL && (host as? PlayerActivity)?.playlist?.isNotEmpty() == true
  }

  // ==================== A-B Loop ====================

  fun toggleABLoopExpanded() {
    _isABLoopExpanded.update { !it }
  }

  fun setLoopA() {
    if (_abLoopA.value != null) {
      // Toggle off - clear point A
      _abLoopA.value = null
      MpvPlayer.mpv.setPropertyString("ab-loop-a", "no")
      return
    }

    val currentPos = MpvPlayer.mpv.getPropertyDouble("time-pos") ?: return
    _abLoopA.value = currentPos
    MpvPlayer.mpv.setPropertyDouble("ab-loop-a", currentPos)
  }

  fun setLoopB() {
    if (_abLoopB.value != null) {
      // Toggle off - clear point B
      _abLoopB.value = null
      MpvPlayer.mpv.setPropertyString("ab-loop-b", "no")
      return
    }

    val currentPos = MpvPlayer.mpv.getPropertyDouble("time-pos") ?: return
    _abLoopB.value = currentPos
    MpvPlayer.mpv.setPropertyDouble("ab-loop-b", currentPos)
  }

  fun selectAudioTrack(trackId: Int) {
    if (_isMedia3Active.value) {
      val currentlySelected = _audioTracks.value.any { it.id == trackId && it.isSelected }
      if (currentlySelected) {
        Media3PlayerHolder.current?.disableTrackType(androidx.media3.common.C.TRACK_TYPE_AUDIO)
      } else {
        Media3PlayerHolder.current?.selectTrack(trackId)
      }
      return
    }
    if (MpvPlayer.mpv.getPropertyInt("aid") == trackId) {
      MpvPlayer.mpv.setPropertyBoolean("aid", false)
    } else {
      MpvPlayer.mpv.setPropertyInt("aid", trackId)
      val track = _audioTracks.value.find { it.id == trackId }
      if (track != null && !track.lang.isNullOrBlank()) {
        viewModelScope.launch(Dispatchers.IO) {
          val title = currentMediaTitle.ifBlank { MpvPlayer.mpv.getPropertyString("media-title") ?: "" }
          val filePath = currentFilePath ?: MpvPlayer.mpv.getPropertyString("path")
          val key = subtitleProfileRepository.resolveKey(title, filePath)
          subtitleProfileRepository.saveTrackPreference(key = key, audioLang = track.lang)
        }
      }
    }
  }

  fun setPlaybackSpeed(speed: Float) {
    if (_isMedia3Active.value) {
      Media3PlayerHolder.current?.setPlaybackSpeed(speed)
      return
    }
    MpvPlayer.mpv.setPropertyFloat("speed", speed)
  }

  fun selectChapter(index: Int) {
    if (_isMedia3Active.value) {
      val target = chapters.value.getOrNull(index) ?: return
      seekTo(target.start.toInt())
      return
    }
    MpvPlayer.mpv.setPropertyInt("chapter", index)
  }

  fun clearABLoop() {
    _abLoopA.value = null
    _abLoopB.value = null
    if (!_isMedia3Active.value && MpvPlayer.isReady) {
      MpvPlayer.mpv.setPropertyString("ab-loop-a", "no")
      MpvPlayer.mpv.setPropertyString("ab-loop-b", "no")
    }
  }

  /**
   * Clears A-B loop points and collapses the panel if none were set.
   * Reads the live state directly to avoid stale-capture races on rapid taps, and calls
   * [clearABLoop] unconditionally so loops created via custom-button presets are also cleared.
   */
  fun clearABLoopOrCollapsePanel() {
    val hasPoints = _abLoopA.value != null || _abLoopB.value != null
    clearABLoop()
    if (!hasPoints) _isABLoopExpanded.value = false
  }

  // ==================== Mirroring ====================

  fun toggleMirroring() {
    val newMirrorState = !_isMirrored.value
    _isMirrored.value = newMirrorState

    // Use labeled video filter for mirroring to avoid state desync
    if (newMirrorState) {
      MpvPlayer.mpv.command("vf", "add", "@mpvium_hflip:hflip")
    } else {
      MpvPlayer.mpv.command("vf", "remove", "@mpvium_hflip")
    }
    playerUpdate.value = PlayerUpdates.ShowText(if (newMirrorState) "H-Flip On" else "H-Flip Off")
  }

  fun toggleVerticalFlip() {
    val newState = !_isVerticalFlipped.value
    _isVerticalFlipped.value = newState

    // Use labeled video filter for vflip to avoid state desync
    if (newState) {
      MpvPlayer.mpv.command("vf", "add", "@mpvium_vflip:vflip")
    } else {
      MpvPlayer.mpv.command("vf", "remove", "@mpvium_vflip")
    }

    playerUpdate.value = PlayerUpdates.ShowText(if (newState) "V-Flip On" else "V-Flip Off")
  }

  // ==================== Demuxer Cache Polling (Spec 17) ====================

  fun updateCachePolling(isControlsVisible: Boolean) {
    val enabled = advancedPreferences.leanSeekCache.get()
    if (!enabled || !isControlsVisible) {
      cachePollJob?.cancel()
      cachePollJob = null
      if (!enabled) {
        _cacheRanges.value = persistentListOf()
        _forwardCacheDuration.value = 0f
      }
      return
    }

    if (cachePollJob?.isActive == true) return

    cachePollJob = viewModelScope.launch(Dispatchers.Default) {
      while (isActive) {
        pollDemuxerCache()
        delay(600) // ~1.67 Hz (<= 2 Hz requirement)
      }
    }
  }

  private fun pollDemuxerCache() {
    val node = runCatching { MpvPlayer.mpv.getPropertyNode("demuxer-cache-state") }.getOrNull()
    val cacheSecs = runCatching {
      MpvPlayer.mpv.getPropertyDouble("demuxer-cache-time")
        ?: MpvPlayer.mpv.getPropertyDouble("demuxer-cache-duration")
        ?: 0.0
    }.getOrDefault(0.0).toFloat()
    _forwardCacheDuration.value = cacheSecs

    val parsed = SeekCacheResolver.parseDemuxerCacheRanges(node)
    val current = _cacheRanges.value
    if (SeekCacheResolver.hasCacheRangesChanged(current, parsed)) {
      _cacheRanges.value = parsed.toImmutableList()
    }
  }

  // ==================== Utility ====================

  fun executeCustomCommand(raw: String) {
    if (raw.isBlank()) return
    val commands = app.aryan447.mpvium.preferences.CustomCommandParser.parse(raw)
    if (commands.isEmpty()) return
    val scriptsDir = File(host.context.filesDir, "scripts")
    for (cmd in commands) {
      val resolvedCmd = resolveCustomCommand(cmd, scriptsDir)
      runCatching {
        MpvPlayer.mpv.command(*resolvedCmd.toTypedArray())
      }.onFailure { e ->
        Log.e("PlayerViewModel", "Failed to run custom command: ${resolvedCmd.joinToString(" ")}", e)
      }
    }
  }

  private fun resolveCustomCommand(cmd: List<String>, scriptsDir: File): List<String> {
    if (cmd.isEmpty() || cmd[0] != "script-binding" || cmd.size < 2) return cmd

    val target = cmd[1]
    if (!target.contains('/')) return cmd

    val scriptName = target.substringBefore('/')
    val bindingName = target.substringAfter('/')

    if (!scriptsDir.exists()) {
      showToast("Script '$scriptName' not found in scripts")
      return cmd
    }

    val scriptFiles = scriptsDir.listFiles() ?: return cmd
    val matched = scriptFiles.firstOrNull { file ->
      file.isFile && file.name.substringBeforeLast('.').equals(scriptName, ignoreCase = true)
    }

    return if (matched != null) {
      val matchedStem = matched.name.substringBeforeLast('.')
      listOf(cmd[0], "$matchedStem/$bindingName") + cmd.drop(2)
    } else {
      Log.w("PlayerViewModel", "Script '$scriptName' not found in ${scriptsDir.path}")
      showToast("Script '$scriptName' not found in Manage scripts")
      cmd
    }
  }

  fun showToast(message: String) {
    Toast.makeText(host.context, message, Toast.LENGTH_SHORT).show()
  }

  override fun onCleared() {
    dynamicCropController.stop(restoreDecoder = false)
    cachePollJob?.cancel()
    cachePollJob = null
    decoderSwitchJob?.cancel()
    decoderSwitchJob = null
    super.onCleared()
  }
}

// Smart Skip target: a contextual intro/recap skip with its end position.
data class SmartSkip(
  val isRecap: Boolean,
  val targetSeconds: Int,
  val chapterStartSeconds: Int? = null,
)

// Next Episode prompt target: shown during ending credits or near the end of an episode.
data class NextEpisodePrompt(
  val windowStartSeconds: Int,
  val targetSeconds: Int,
  val isFromChapter: Boolean = false,
  val isFromApi: Boolean = false,
)

// Shader Peek overlay state for one-tap Anime4K upscale + compare.
sealed interface ShaderPeekState {
  data object Hidden : ShaderPeekState
  data object Suggest : ShaderPeekState
  data class Active(val bypassed: Boolean) : ShaderPeekState
}

private const val MAX_SMART_SKIP_CHAPTER_SECONDS = 180
private const val SHADER_PEAK_MAX_HEIGHT = 2160
private const val SHADER_PEAK_SUGGEST_MAX_HEIGHT = 720

private val IMAGE_SUBTITLE_CODECS = setOf(
  "hdmv_pgs_subtitle",
  "dvd_subtitle",
  "dvd_sub",
  "dvb_subtitle",
  "xsub",
)

// Extension functions
fun Float.normalize(
  inMin: Float,
  inMax: Float,
  outMin: Float,
  outMax: Float,
): Float = (this - inMin) * (outMax - outMin) / (inMax - inMin) + outMin

fun <T> Flow<T>.collectAsState(
  scope: CoroutineScope,
  initialValue: T? = null,
) = object : ReadOnlyProperty<Any?, T?> {
  private var value: T? = initialValue

  init {
    scope.launch { collect { value = it } }
  }

  override fun getValue(
    thisRef: Any?,
    property: KProperty<*>,
  ) = value
}
