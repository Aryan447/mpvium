package app.aryan447.mpvium.ui.player

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.ComponentCallbacks2
import android.content.ComponentName
import android.content.Context
import kotlin.math.roundToInt
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.provider.MediaStore
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.ui.Modifier
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.lifecycleScope
import app.aryan447.mpvium.BuildConfig
import app.aryan447.mpvium.R
import app.aryan447.mpvium.database.entities.PlaybackStateEntity
import app.aryan447.mpvium.databinding.PlayerLayoutBinding
import app.aryan447.mpvium.domain.playbackstate.PlaybackCheckpointDecider
import app.aryan447.mpvium.domain.playbackstate.repository.PlaybackStateRepository
import app.aryan447.mpvium.domain.streaming.LibraryIndexRepository
import app.aryan447.mpvium.domain.audio.AudioArtworkStore
import app.aryan447.mpvium.domain.media.model.LocalAlbum
import app.aryan447.mpvium.preferences.AdvancedPreferences
import app.aryan447.mpvium.preferences.AppearancePreferences
import app.aryan447.mpvium.preferences.AudioPreferences
import app.aryan447.mpvium.preferences.BrowserPreferences
import app.aryan447.mpvium.preferences.DecoderPreferences
import app.aryan447.mpvium.preferences.MpvConfigOwnershipPolicy
import app.aryan447.mpvium.preferences.ScriptFileHelper
import app.aryan447.mpvium.preferences.PlayerLayout
import app.aryan447.mpvium.preferences.PlayerPreferences
import app.aryan447.mpvium.preferences.SubtitlesPreferences
import app.aryan447.mpvium.preferences.SubtitleScope
import app.aryan447.mpvium.repository.subtitle.SubtitleProfileRepository
import app.aryan447.mpvium.ui.player.controls.PlayerControls
import app.aryan447.mpvium.ui.theme.MpviumTheme
import app.aryan447.mpvium.ui.widget.ContinueWatchingWidgetProvider
import app.aryan447.mpvium.utils.history.RecentlyPlayedOps
import app.aryan447.mpvium.utils.media.HttpUtils
import app.aryan447.mpvium.utils.media.YouTubeExtractor
import app.aryan447.mpvium.utils.media.MediaLibraryEvents
import app.aryan447.mpvium.utils.media.SubtitleOps
import app.aryan447.mpvium.utils.storage.FileTypeUtils
import app.aryan447.mpvium.utils.storage.FileFilterUtils
import com.github.k1rakishou.fsaf.FileManager
import `is`.xyz.mpv.MPV
import `is`.xyz.mpv.MPVNode
import `is`.xyz.mpv.Utils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import `is`.xyz.mpv.propFlow

/**
 * Main player activity that handles video playback using the MPV library.
 *
 * This activity manages:
 * - Video playback using MPV library
 * - System UI visibility (immersive mode)
 * - Audio focus management
 * - Picture-in-Picture (PiP) mode
 * - Background playback service
 * - MediaSession for external controls (Android Auto, Bluetooth, etc.)
 * - Playback state persistence and restoration
 * - Subtitle and audio track management
 * - Hardware key event handling
 *
 * @see PlayerViewModel for UI state management
 * @see MediaPlaybackService for background playback functionality
 */
@Suppress("TooManyFunctions", "LargeClass")
class PlayerActivity :
  AppCompatActivity(),
  PlayerHost {
  // ==================== ViewModels and Bindings ====================

  /**
   * View model for managing player UI state.
   */
  private val viewModel: PlayerViewModel by viewModels<PlayerViewModel> {
    PlayerViewModelProviderFactory(this)
  }

  /**
   * Binding for the player layout.
   */
  private val binding by lazy { PlayerLayoutBinding.inflate(layoutInflater) }

  /**
   * Observer for MPV events.
   */
  private val playerObserver by lazy { PlayerObserver(this) }

  // ==================== Dependency Injection ====================

  /**
   * Repository for managing playback state.
   */
  private val playbackStateRepository: PlaybackStateRepository by inject()

  /**
   * Repository for managing playlists.
   */
  private val playlistRepository: app.aryan447.mpvium.database.repository.PlaylistRepository by inject()

  /**
   * Preferences for player settings.
   */
  private val playerPreferences: PlayerPreferences by inject()
  private val gesturePreferences: app.aryan447.mpvium.preferences.GesturePreferences by inject()

  /**
   * Preferences for audio settings.
   */
  private val audioPreferences: AudioPreferences by inject()

  /**
   * Preferences for subtitle settings.
   */
  private val subtitlesPreferences: SubtitlesPreferences by inject()

  /**
   * Repository for subtitle profiles (position/scale per title).
   */
  private val subtitleProfileRepository: SubtitleProfileRepository by inject()

  /**
   * Preferences for advanced settings.
   */
  private val advancedPreferences: AdvancedPreferences by inject()

  /**
   * Preferences for browser settings.
   */
  private val browserPreferences: BrowserPreferences by inject()

  /**
   * Preferences for appearance settings.
   */
  private val appearancePreferences: AppearancePreferences by inject()

  /**
   * Preferences for decoder settings (hardware/software).
   */
  private val decoderPreferences: DecoderPreferences by inject()

  /**
   * Manager for file operations.
   */
  private val fileManager: FileManager by inject()

  /**
   * Library index repository for resolving series episodes across folders.
   */
  private val libraryIndexRepository: LibraryIndexRepository by inject()
  private val thumbnailRepository: app.aryan447.mpvium.domain.thumbnail.ThumbnailRepository by inject()

  /**
   * Store for audio artwork.
   */
  private val audioArtworkStore: AudioArtworkStore by inject()

  /**
   * Track selector for automatic audio/subtitle selection
   */
  private val trackSelector: TrackSelector by lazy {
    TrackSelector(audioPreferences, subtitlesPreferences)
  }

  // ==================== Views ====================

  /**
   * The MPV player view.
   */
  val player by lazy { binding.player }

  /**
   * The Media3 / ExoPlayer view used for native Dolby Vision & HDR playback.
   */
  val media3Player by lazy { binding.media3Player }

  /**
   * True when the current session is backed by Media3 instead of libmpv.
   */
  var isMedia3Engine: Boolean = false
    private set

  private var currentRawUri: Uri? = null
  private var currentPlayableUri: String? = null
  private val pendingMedia3Headers = mutableMapOf<String, String>()

  // ==================== State Management ====================

  /**
   * Current video file name being played.
   */
  private var fileName = ""

  /**
   * Unique identifier for the current media, used for saving/loading playback state.
   * For network streams, this includes a hash of the URI to ensure uniqueness.
   */
  private var mediaIdentifier = ""

  private var pendingYouTubeAudioUrl: String? = null
  private var isCurrentStreamYouTube: Boolean = false
  private var currentYouTubeUrl: String? = null
  private var pendingYouTubeResumePaused: Boolean? = null
  private var youtubeResolveJob: kotlinx.coroutines.Job? = null

  /**
   * True while the player playlist was populated from a YouTube playlist.
   * YouTube playlists show transport controls even when folder playlist mode
   * is disabled.
   */
  private var isYouTubePlaylist: Boolean = false
  private var currentYouTubePlaylistUrl: String? = null
  private var youtubePlaylistJob: Job? = null

  /**
   * Display titles for YouTube playlist entries, keyed by canonical watch URL.
   */
  private val youTubePlaylistTitles = mutableMapOf<String, String>()
  private val m3uPlaylistTitles = mutableMapOf<String, String>()

  /**
   * Playlist of URIs for sequential playback
   */
  internal var playlist: List<Uri> = emptyList()

  /**
   * Current index in the playlist
   */
  internal var playlistIndex: Int = 0

  /**
   * Shuffled order of playlist indices (when shuffle is enabled)
   */
  private var shuffledIndices: List<Int> = emptyList()

  /**
   * Current position in shuffled playlist (when shuffle is enabled)
   */
  private var shuffledPosition: Int = 0

  /**
   * Playlist ID for tracking play history (optional, only for custom playlists)
   */
  private var playlistId: Int? = null

  /**
   * Tracks the starting offset of the loaded playlist window in the full playlist.
   * Used for windowed loading to prevent ANR with large playlists.
   */
  private var playlistWindowOffset: Int = 0

  /**
   * Total count of items in the full playlist (when using windowed loading).
   * -1 means unknown or not using windowed loading.
   */
  var playlistTotalCount: Int = -1
    private set

  /**
   * Indicates whether the current playlist is an M3U playlist sourced from database.
   * Used to skip thumbnail/metadata extraction for network streams.
   */
  private var isM3uPlaylist: Boolean = false
  private var consecutivePlaybackErrors = 0

  fun resetConsecutivePlaybackErrors() {
    consecutivePlaybackErrors = 0
  }

  /**
   * Helper for managing Picture-in-Picture mode.
   */
  private lateinit var pipHelper: MPVPipHelper

  private var isReady = false // Single flag: true when video loaded and ready
  private var isUserFinishing = false
  private var isManualBackgroundPlayback = false // Track manual background playback trigger
  private var noisyReceiverRegistered = false
  private var mpvInitialized = false // Track MPV initialization state
  private var savePlaybackStateJob: Job? = null // Track ongoing save job
  private var lastSavedCheckpointPosition: Int? = null
  private var periodicCheckpointJob: Job? = null
  private var trackObserverJob: Job? = null
  private var wasPlayingBeforePause = false // Track if video was playing before pause

  // ==================== Background Playback ====================

  /**
   * Reference to the background playback service.
   */
  private var mediaPlaybackService: MediaPlaybackService? = null

  /**
   * Tracks whether we're currently bound to the background playback service.
   */
  private var serviceBound = false

  // ==================== MediaSession ====================

  /**
   * MediaSession for integration with system media controls, Android Auto, and Wear OS.
   */
  private lateinit var mediaSession: MediaSession

  /**
   * Tracks whether MediaSession has been successfully initialized.
   */
  private var mediaSessionInitialized = false

  /**
   * Builder for MediaSession playback states.
   */
  private lateinit var playbackStateBuilder: PlaybackState.Builder

  // ==================== Audio Focus ====================

  /**
   * Audio focus request for API 26+.
   */
  private var audioFocusRequest: AudioFocusRequest? = null

  /**
   * Callback to restore audio focus after it's been lost and regained.
   */
  private var restoreAudioFocus: () -> Unit = {}

  // ==================== Broadcast Receivers ====================

  /**
   * Receiver for handling noisy audio events.
   */
  private val noisyReceiver =
    object : BroadcastReceiver() {
      override fun onReceive(
        context: Context?,
        intent: Intent?,
      ) {
        if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
          viewModel.onAudioBecomingNoisy()
          window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
      }
    }

  /**
   * Listener for audio focus changes.
   */
  private val audioFocusChangeListener =
    AudioManager.OnAudioFocusChangeListener { focusChange ->
      when (focusChange) {
        AudioManager.AUDIOFOCUS_LOSS,
        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
          -> {
          // Save current state to restore later
          val oldRestore = restoreAudioFocus
          val wasPlayerPaused = viewModel.paused ?: false
          viewModel.pause()
          restoreAudioFocus = {
            oldRestore()
            if (!wasPlayerPaused) viewModel.unpause()
          }
        }

        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
          // Lower volume temporarily
          MpvPlayer.mpv.command("multiply", "volume", "0.5")
          restoreAudioFocus = {
            MpvPlayer.mpv.command("multiply", "volume", "2")
          }
        }

        AudioManager.AUDIOFOCUS_GAIN -> {
          // Restore previous audio state
          restoreAudioFocus()
          restoreAudioFocus = {}
        }

        AudioManager.AUDIOFOCUS_REQUEST_FAILED -> {
          Log.d(TAG, "Audio focus request failed")
        }
      }
    }

  override fun onCreate(savedInstanceState: Bundle?) {
    enableEdgeToEdge()
    super.onCreate(savedInstanceState)
    setContentView(binding.root)

    // OPTIMIZATION: Set volume control stream so hardware buttons control media volume
    volumeControlStream = AudioManager.STREAM_MUSIC

    MediaPlaybackService.createNotificationChannel(this)
    setupAudio()
    setupBackPressHandler()
    setupPlayerControls()
    setupPipHelper()
    setupMediaSession()

    onTaskRemovedCheckpoint = {
      if (fileName.isNotBlank() && mediaIdentifier.isNotBlank()) {
        runCatching {
          kotlinx.coroutines.runBlocking {
            saveVideoPlaybackState(fileName)?.join()
          }
        }
      }
    }

    // Persist playback position immediately whenever playback is paused
    // (including from the notification panel / MediaSession during background playback)
    lifecycleScope.launch {
      var wasPlaying = false
      viewModel.pausedFlow.collect { isPaused ->
        if (isPaused == false) {
          wasPlaying = true
        } else if (isPaused == true && wasPlaying) {
          wasPlaying = false
          if (isReady && !isFinishing && !player.isExiting && fileName.isNotBlank()) {
            saveVideoPlaybackState(fileName)
          }
        }
      }
    }

    playlistId = intent.getIntExtra("playlist_id", -1).takeIf { it != -1 }
    playlistIndex = intent.getIntExtra("playlist_index", 0)

    // Load playlist from intent extras first (fast path - backward compatibility)
    playlist = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
      intent.getParcelableArrayListExtra("playlist", Uri::class.java) ?: emptyList()
    } else {
      @Suppress("DEPRECATION")
      intent.getParcelableArrayListExtra("playlist") ?: emptyList()
    }

    // If playlist is empty but playlist_id is provided, load asynchronously from database
    // Load all items - LazyColumn handles pagination/virtualization efficiently
    if (playlist.isEmpty() && playlistId != null) {
      lifecycleScope.launch(Dispatchers.IO) {
        val pid = playlistId ?: return@launch
        try {
          // Check if this is an M3U playlist
          val playlistEntity = playlistRepository.getPlaylistById(pid)
          isM3uPlaylist = playlistEntity?.isM3uPlaylist ?: false

          // Load all items - LazyColumn will handle virtualization/pagination efficiently
          val items = playlistRepository.getPlaylistItemsAsUris(pid)
          val totalCount = items.size

          withContext(Dispatchers.Main) {
            playlist = items
            playlistWindowOffset = 0
            playlistTotalCount = totalCount
            Log.d(TAG, "Loaded all $totalCount items from playlist $pid (isM3U: $isM3uPlaylist)")
            // Re-initialize shuffle now that playlist is available
            if (viewModel.shuffleEnabled.value) {
              onShuffleToggled(true)
            }
          }
        } catch (e: Exception) {
          Log.e(TAG, "Failed to load playlist from database", e)
        }
      }
    }

    // Only auto-generate playlist from folder if playlist mode is enabled and no playlist_id
    if (playlist.isEmpty() && playlistId == null && playerPreferences.playlistMode.get()) {
      val path = parsePathFromIntent(intent)
      if (path != null) {
        generatePlaylistFromFolder(path)
      }
    }

    // Extract fileName early so it's available when video loads
    fileName = getFileName(intent)
    if (fileName.isBlank()) {
      fileName = intent.data?.lastPathSegment ?: "Unknown Video"
    }
    mediaIdentifier = getMediaIdentifier(intent, fileName)

    val isAudioMode = intent.getBooleanExtra("is_audio_mode", false) ||
      FileTypeUtils.isAudioFileName(fileName) ||
      (intent.data?.let { FileTypeUtils.isAudioFileName(it.lastPathSegment ?: "") } == true)
    val mediaArtist = intent.getStringExtra("media_artist") ?: ""
    val albumTitle = intent.getStringExtra("album_title") ?: ""
    val albumArtUriString = intent.getStringExtra("album_art_uri")
    val albumArtUri = albumArtUriString?.let { runCatching { Uri.parse(it) }.getOrNull() }
    val audioTitle = intent.getStringExtra("title") ?: intent.getStringExtra("media_title") ?: fileName
    viewModel.setAudioMode(isAudioMode, audioTitle, mediaArtist, albumTitle, albumArtUri)

    // Set HTTP headers (including referer) BEFORE playing the file
    setHttpHeadersFromExtras(intent.extras)

    val rawIntentUri = intent.data ?: parsePathFromIntent(intent)?.let { Uri.parse(it) }
    currentRawUri = rawIntentUri

    getPlayableUri(intent)?.let { uri ->
      if (!BuildConfig.ENABLE_YOUTUBE_PLAYBACK && YouTubeExtractor.isYouTubeUrl(uri)) {
        Toast.makeText(this, R.string.youtube_not_supported_playstore, Toast.LENGTH_LONG).show()
        finish()
        return@let
      }
      currentPlayableUri = uri
      val youtubePlaylistUrl = if (playlistId == null && playlist.isEmpty()) {
        YouTubeExtractor.playlistUrl(uri)
      } else {
        null
      }
      if (youtubePlaylistUrl != null) {
        setupMPV()
        applyDecoderOptionsBeforeLoadfile()
        loadYouTubePlaylist(
          playlistUrl = youtubePlaylistUrl,
          currentVideoUrl = YouTubeExtractor.videoUrl(uri),
          isInitialPlay = true,
        )
      } else if (YouTubeExtractor.isYouTubeUrl(uri)) {
        setupMPV()
        applyDecoderOptionsBeforeLoadfile()
        resolveAndPlayYouTube(uri, isInitialPlay = true)
      } else if (playlistId == null && playlist.isEmpty() && isLocalPlaylistUri(rawIntentUri)) {
        loadLocalM3UAndPlay(
          playlistUri = rawIntentUri!!,
          fallbackUri = uri,
          isAudioMode = isAudioMode,
        )
      } else {
        startStandardPlayback(uri = uri, rawIntentUri = rawIntentUri, isAudioMode = isAudioMode)
      }
    } ?: run {
      setupMPV()
    }

    lifecycleScope.launch {
      viewModel.youtubeQualitySwitchRequest.collect { quality ->
        switchYouTubeQuality(quality)
      }
    }

    // Only set orientation immediately if NOT in Video mode
    // For Video mode, wait for video-params/aspect to become available
    if (isAudioMode) {
      if (!app.aryan447.mpvium.utils.DeviceUtils.isTv(this)) {
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
      }
      window.statusBarColor = android.graphics.Color.TRANSPARENT
      window.navigationBarColor = android.graphics.Color.TRANSPARENT
      try {
        windowInsetsController.apply {
          show(WindowInsetsCompat.Type.statusBars())
          show(WindowInsetsCompat.Type.navigationBars())
        }
      } catch (e: Exception) {
        Log.e(TAG, "Failed to show system bars for audio mode", e)
      }
    } else if (playerPreferences.orientation.get() != PlayerOrientation.Video) {
      setOrientation()
    }

    // Apply persisted shuffle state after playlist is loaded
    viewModel.applyPersistedShuffleState()

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      window.attributes.layoutInDisplayCutoutMode =
        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
    }
  }

  override fun attachBaseContext(newBase: Context?) {
    if (newBase == null) {
      super.attachBaseContext(null)
      return
    }

    val originalConfiguration = newBase.resources.configuration
    val contextToUse =
      if (originalConfiguration.fontScale == 1f) {
        newBase
      } else {
        val updatedConfiguration = Configuration(originalConfiguration).apply { fontScale = 1f }
        val configurationContext = newBase.createConfigurationContext(updatedConfiguration)
        val configurationDisplayMetrics = configurationContext.resources.displayMetrics
        configurationDisplayMetrics.scaledDensity = updatedConfiguration.fontScale * configurationDisplayMetrics.density
        configurationContext
      }

    super.attachBaseContext(contextToUse)
  }

  private fun setupBackPressHandler() {
    onBackPressedDispatcher.addCallback(
      this,
      object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
          handleBackPress()
        }
      },
    )
  }

  private fun handleBackPress() {
    // Dismiss overlays first
    if (viewModel.sheetShown.value != Sheets.None) {
      viewModel.sheetShown.update { Sheets.None }
      viewModel.showControls()
      return
    }

    if (viewModel.panelShown.value != Panels.None) {
      viewModel.panelShown.update { Panels.None }
      viewModel.showControls()
      return
    }

    // When controls are visible on TV or phone, Back dismisses the controls first
    if (viewModel.controlsShown.value) {
      viewModel.hideControls()
      return
    }

    // Check if auto PIP is enabled - enter PIP mode instead of finishing
    if (playerPreferences.autoPiPOnNavigation.get() && isReady) {
      pipHelper.enterPipMode()
      return
    }

    isUserFinishing = true
    finish()
  }

  private fun setupPlayerControls() {
    val isTv = app.aryan447.mpvium.utils.DeviceUtils.isTv(this)
    binding.controls.setContent {
      androidx.compose.runtime.CompositionLocalProvider(
        app.aryan447.mpvium.ui.utils.LocalIsTv provides isTv,
      ) {
        val currentPos = viewModel.pos
        val totalDuration = viewModel.duration
        androidx.compose.runtime.LaunchedEffect(currentPos, totalDuration) {
          val p = currentPos ?: 0
          val d = totalDuration ?: 0
          if (d > 20 && (d - p) in 1..20) {
            prewarmNextPlaylistItemIfNeeded()
          }
        }
        MpviumTheme {
          PlayerControls(
            viewModel = viewModel,
            onBackPress = {
              isUserFinishing = true
              finish()
            },
            modifier = Modifier,
          )
        }
      }
    }
  }

  /**
   * Initializes the Picture-in-Picture helper.
   */
  private fun setupPipHelper() {
    pipHelper = MPVPipHelper(activity = this, mpvView = player)
  }

  private fun setupAudio() {
    if (MpvPlayer.isReady) {
      audioPreferences.audioChannels.get().let {
        runCatching {
          MpvConfigWriter.setPropertyString(it.property, it.value)
        }.onFailure { e ->
          Log.e(TAG, "Error setting audio channels: ${it.property}=${it.value}", e)
        }
      }
    }

    if (!serviceBound) {
      audioFocusRequest =
        AudioFocusRequest
          .Builder(AudioManager.AUDIOFOCUS_GAIN)
          .setAudioAttributes(
            AudioAttributes
              .Builder()
              .setUsage(AudioAttributes.USAGE_MEDIA)
              .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
              .build(),
          ).setOnAudioFocusChangeListener(audioFocusChangeListener)
          .setAcceptsDelayedFocusGain(true)
          .setWillPauseWhenDucked(true)
          .build()
      requestAudioFocus()
    }
  }

  /**
   * @return true if audio focus was granted immediately, false otherwise
   */
  override fun requestAudioFocus(): Boolean {
    val req = audioFocusRequest ?: return false
    val result = audioManager.requestAudioFocus(req)
    return when (result) {
      AudioManager.AUDIOFOCUS_REQUEST_GRANTED -> {
        restoreAudioFocus = {}
        true
      }

      AudioManager.AUDIOFOCUS_REQUEST_DELAYED -> {
        restoreAudioFocus = { requestAudioFocus() }
        false
      }

      else -> {
        restoreAudioFocus = {}
        false
      }
    }
  }

  override fun onUserLeaveHint() {
    super.onUserLeaveHint()
    // Enter PIP mode when user presses home button if auto PIP is enabled
    if (playerPreferences.autoPiPOnNavigation.get() && isReady && !isFinishing) {
      pipHelper.enterPipMode()
    }
  }

  override fun onDestroy() {
    Log.d(TAG, "PlayerActivity onDestroy")
    MediaPlaybackService.playbackActionListener = null

    runCatching {
      // OPTIMIZATION: Prevent any further UI updates or callbacks
      isReady = false

      // Only stop the service if we're not doing manual background playback
      if ((isUserFinishing || isFinishing) && !isManualBackgroundPlayback) {
        if (serviceBound) {
          runCatching { unbindService(serviceConnection) }
          serviceBound = false
        }
        stopService(Intent(this, MediaPlaybackService::class.java))
        mediaPlaybackService = null
      }

      // Wait for any pending save operation to complete before destroying MPV
      // This prevents the race condition where the save coroutine tries to access
      // MPV properties after player.destroy() has been called
      savePlaybackStateJob?.let { job ->
        Log.d(TAG, "Waiting for save playback state job to complete...")
        runCatching {
          // Use runBlocking to ensure we wait for the job to finish
          // This is safe here as onDestroy is already on the main thread
          kotlinx.coroutines.runBlocking {
            job.join()
          }
        }
        Log.d(TAG, "Save playback state job completed")
      }

      cleanupMPV()
      cleanupMedia3()
      cleanupAudio()
      cleanupReceivers()
      releaseMediaSession()

      if (isFinishing || isUserFinishing) {
        onTaskRemovedCheckpoint = null
      }
    }.onFailure { e ->
      Log.e(TAG, "Error during onDestroy", e)
    }

    super.onDestroy()
  }

  private fun cleanupMedia3() {
    if (!isMedia3Engine) return
    periodicCheckpointJob?.cancel()
    periodicCheckpointJob = null
    endBackgroundPlayback()
    if (!isFinishing || isManualBackgroundPlayback) return
    runCatching {
      media3Player.release()
      isMedia3Engine = false
    }.onFailure { e ->
      Log.e(TAG, "Error cleaning up Media3", e)
    }
  }

  private fun cleanupMPV() {
    if (!mpvInitialized) return

    player.isExiting = true

    periodicCheckpointJob?.cancel()
    periodicCheckpointJob = null
    trackObserverJob?.cancel()
    trackObserverJob = null

    // Stop media notification service when activity is destroyed
    endBackgroundPlayback()

    // Don't cleanup MPV if we're doing manual background playback
    if (!isFinishing || isManualBackgroundPlayback) return

    runCatching {
      MpvPlayer.mpv.removeObserver(playerObserver)

      if (isReady) {
        // Pause playback first to reduce thread activity
        MpvPlayer.mpv.setPropertyBoolean("pause", true)

        // Send quit command to gracefully shut down MPV
        MpvPlayer.mpv.command("quit")

        // Wait briefly for MPV to process quit and clean up internal threads
        // This prevents race conditions where hardware UI threads try to access
        // mutexes/queues that are destroyed by player.destroy()
        // We use a short blocking wait here as onDestroy is already on the main thread
        // and this ensures proper cleanup before activity destruction
        Thread.sleep(100)
      }

      // Now safe to destroy MPV as internal threads have had time to shut down
      player.destroy()
      MpvPlayer.detach(player.mpv)
      mpvInitialized = false
    }.onFailure { e ->
      Log.e(TAG, "Error cleaning up MPV", e)
    }
  }

  override fun abandonAudioFocus() {
    if (restoreAudioFocus != {}) {
      audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
      restoreAudioFocus = {}
    }
  }

  private fun cleanupAudio() {
    abandonAudioFocus()
  }

  private fun cleanupReceivers() {
    if (noisyReceiverRegistered) {
      runCatching {
        unregisterReceiver(noisyReceiver)
        noisyReceiverRegistered = false
      }
    }
  }

  override fun onPause() {
    runCatching {
      val isInPip = isInPictureInPictureMode
      val isAudio = viewModel.isAudioMode.value
      val shouldPause = (!isAudio && !audioPreferences.automaticBackgroundPlayback.get() && !isManualBackgroundPlayback) ||
                        (isUserFinishing && !isManualBackgroundPlayback)

      // Save playback state BEFORE pausing or stopping MPV (command("stop") resets time-pos)
      saveVideoPlaybackState(fileName)

      // OPTIMIZATION: Stop playback immediately if finishing to reduce cleanup overhead
      if (isFinishing && !isManualBackgroundPlayback) {
        viewModel.pause()
        // Tell MPV to stop processing to reduce busywork during cleanup
        if (!isMedia3Engine && MpvPlayer.isReady) {
          MpvPlayer.mpv.command("stop")
        }
      } else if (!isInPip && shouldPause) {
        wasPlayingBeforePause = !(viewModel.paused ?: true)
        viewModel.pause()
      }

      // Restore UI immediately when user is finishing for instant feedback
      if (isUserFinishing && !isInPip && !isManualBackgroundPlayback) {
        restoreSystemUI()
      }

      // Keep the Continue Watching widget fresh with the just-saved position.
      ContinueWatchingWidgetProvider.refreshAll(this)
    }.onFailure { e ->
      Log.e(TAG, "Error during onPause", e)
    }

    super.onPause()
  }

  override fun finish() {
    runCatching {
      // Capture and persist live playback position BEFORE tearing down service or marking !isReady
      saveVideoPlaybackState(fileName)

      // Don't restore UI during normal finish to prevent flickering
      // System will handle UI restoration automatically
      isReady = false

      // Clean up service when finishing
      if (serviceBound || mediaPlaybackService != null) {
        endBackgroundPlayback()
      }

      setReturnIntent()
    }.onFailure { e ->
      Log.e(TAG, "Error during finish", e)
    }

    super.finish()
  }

  // finishAndRemoveTask() was added in API 21, but since our minSdk is 26, it's always available
  override fun finishAndRemoveTask() {
    runCatching {
      isUserFinishing = true
      // Capture and persist live playback position BEFORE tearing down service or marking !isReady
      saveVideoPlaybackState(fileName)

      // Don't restore UI during normal finish to prevent flickering
      // System will handle UI restoration automatically
      isReady = false

      // Clean up service when finishing
      if (serviceBound || mediaPlaybackService != null) {
        endBackgroundPlayback()
      }

      setReturnIntent()
    }.onFailure { e ->
      Log.e(TAG, "Error during finishAndRemoveTask", e)
    }

    super.finishAndRemoveTask()
  }

  override fun onStop() {
    runCatching {
      pipHelper.onStop()
      saveVideoPlaybackState(fileName)

      if (noisyReceiverRegistered) {
        unregisterReceiver(noisyReceiver)
        noisyReceiverRegistered = false
      }

      // Handle background playback based on preferences
      val shouldAllowBackgroundPlayback = isManualBackgroundPlayback ||
                                          audioPreferences.automaticBackgroundPlayback.get()

      // Pause playback if background playback is not enabled and user is finishing
      if (!shouldAllowBackgroundPlayback && (isUserFinishing || isFinishing)) {
        viewModel.pause()
      }

      viewModel.updateCachePolling(false)
    }.onFailure { e ->
      Log.e(TAG, "Error during onStop", e)
    }

    super.onStop()
  }

  override fun onTrimMemory(level: Int) {
    super.onTrimMemory(level)
    if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
      if (fileName.isNotBlank()) {
        saveVideoPlaybackState(fileName)
      }
    }
  }

  override fun onStart() {
    super.onStart()

    runCatching {
      setupWindowFlags()
      setupSystemUI()

      if (!noisyReceiverRegistered) {
        val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        registerReceiver(noisyReceiver, filter)
        noisyReceiverRegistered = true
      }

      if (playerPreferences.rememberBrightness.get()) {
        val brightness = playerPreferences.defaultBrightness.get()
        if (brightness != BRIGHTNESS_NOT_SET) {
          viewModel.changeBrightnessTo(brightness)
        }
      }

      // Reset manual background playback flag when returning to foreground
      isManualBackgroundPlayback = false

      viewModel.updateCachePolling(viewModel.controlsShown.value || viewModel.seekBarShown.value)
    }.onFailure { e ->
      Log.e(TAG, "Error during onStart", e)
    }
  }

  private fun setupWindowFlags() {
    pipHelper.updatePictureInPictureParams()
    WindowCompat.setDecorFitsSystemWindows(window, false)
    window.setFlags(
      WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
      WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
    )
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
  }

  private fun setupSystemUI() {
    if (viewModel.isAudioMode.value) {
      window.statusBarColor = android.graphics.Color.TRANSPARENT
      window.navigationBarColor = android.graphics.Color.TRANSPARENT
      try {
        windowInsetsController.apply {
          show(WindowInsetsCompat.Type.statusBars())
          show(WindowInsetsCompat.Type.navigationBars())
        }
      } catch (e: Exception) {
        Log.e(TAG, "Failed to setup audio mode system UI insets", e)
      }
      return
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      window.attributes.layoutInDisplayCutoutMode =
        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
    }

    // Set status bar color for when it will be shown (with controls)
    if (playerPreferences.showSystemStatusBar.get()) {
      window.statusBarColor = android.graphics.Color.parseColor("#80000000") // Semi-transparent black
    }

    // Always start with status bar hidden - it will show when controls are shown
    try {
      windowInsetsController.apply {
        hide(WindowInsetsCompat.Type.statusBars())
        hide(WindowInsetsCompat.Type.navigationBars())
        systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
      }
    } catch (e: Exception) {
      Log.e(TAG, "Failed to setup system UI insets", e)
    }

    // Don't use LOW_PROFILE if we plan to show status bar with controls
    // LOW_PROFILE causes only icons to show without background
    @Suppress("DEPRECATION")
    binding.root.systemUiVisibility =
      View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
        View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
        View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
        if (playerPreferences.showSystemStatusBar.get()) 0 else View.SYSTEM_UI_FLAG_LOW_PROFILE
  }

  private fun restoreSystemUI() {
    // Clear flags first for immediate effect
    window.clearFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

    // Set cutout mode before showing bars for smoother transition
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      window.attributes.layoutInDisplayCutoutMode =
        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT
    }

    // Update window insets configuration
    WindowCompat.setDecorFitsSystemWindows(window, true)

    // Restore default behavior and show bars in one go
    try {
      windowInsetsController.apply {
        systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
        show(WindowInsetsCompat.Type.systemBars())
        show(WindowInsetsCompat.Type.navigationBars())
      }
    } catch (e: Exception) {
      Log.e(TAG, "Failed to restore system UI insets", e)
    }
  }

  /**
   * Initializes the MPV player with the necessary paths and observers.
   */
  private fun startWithMpv(uri: String) {
    isMedia3Engine = false
    binding.media3Player.visibility = View.GONE
    binding.player.visibility = View.VISIBLE
    if (!mpvInitialized) {
      setupMPV()
    }
    if (pendingMedia3Headers.isNotEmpty()) {
      val headersString = pendingMedia3Headers
        .map { "${it.key}: ${it.value.replace(",", "\\,")}" }
        .joinToString(",")
      MpvConfigWriter.setPropertyString("http-header-fields", headersString)
      pendingMedia3Headers["User-Agent"]?.let { MpvConfigWriter.setPropertyString("user-agent", it) }
    }
    if (subtitlesPreferences.subtitleScope.get() == SubtitleScope.PER_TITLE && fileName.isNotBlank()) {
      val key = subtitleProfileRepository.resolveKey(fileName, intent.data?.path ?: intent.data?.toString())
      val profile = subtitleProfileRepository.getProfile(key)
      if (profile != null) {
        MpvConfigWriter.setPropertyFloat("sub-scale", profile.subScale)
        MpvConfigWriter.setPropertyInt("sub-pos", profile.subPos)
        MpvConfigWriter.setPropertyInt("secondary-sub-pos", (profile.subPos - 10).coerceIn(0, 110))
      }
    }
    applyDecoderOptionsBeforeLoadfile()
    applySeekCacheOptionsBeforeLoadfile(uri)
    player.playFile(uri)
  }

  private fun startWithMedia3(uri: Uri, startPositionMs: Long = 0L, startPaused: Boolean = false) {
    isMedia3Engine = true
    binding.player.visibility = View.GONE
    binding.media3Player.visibility = View.VISIBLE
    media3Player.initialize(pendingMedia3Headers)
    viewModel.attachMedia3Backend(media3Player)

    media3Player.onFirstFrameRendered = {
      isReady = true
      media3Player.onFirstFrameRendered = null
      onMedia3FileLoaded(uri)
    }
    media3Player.onPlaybackEnded = {
      handleMedia3PlaybackEnded()
    }
    media3Player.onPlaybackError = { message ->
      Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    media3Player.playUri(
      uri = uri,
      title = fileName.ifBlank { null },
      startPositionMs = startPositionMs,
      startPaused = startPaused,
    )
    // Also trigger state restoration once prepared
    lifecycleScope.launch(Dispatchers.IO) {
      val state = if (mediaIdentifier.isNotBlank()) {
        playbackStateRepository.getVideoDataByTitle(mediaIdentifier)
      } else {
        null
      }
      withContext(Dispatchers.Main) {
        if (state != null) {
          lastSavedPositions[mediaIdentifier] = state.lastPosition
          lastSavedCheckpointPosition = state.lastPosition
          if (startPositionMs == 0L && playerPreferences.savePositionOnQuit.get() && state.lastPosition > 0) {
            media3Player.seekToSeconds(state.lastPosition.toFloat())
          }
          media3Player.setPlaybackSpeed(state.playbackSpeed.toFloat())
          media3Player.setVideoZoom(state.videoZoom)
          viewModel.setVideoZoom(state.videoZoom)
        } else {
          val zoomPreference = playerPreferences.defaultVideoZoom.get()
          media3Player.setVideoZoom(zoomPreference)
          viewModel.setVideoZoom(zoomPreference)
        }
        val savedAspect = playerPreferences.defaultVideoAspect.get()
        viewModel.changeVideoAspect(savedAspect, showUpdate = false)
      }
    }
  }

  private fun onMedia3FileLoaded(uri: Uri) {
    startBackgroundPlayback()
    viewModel.clearABLoop()
    viewModel.setMediaTitle(fileName, uri.path ?: uri.toString())
    setOrientation()
    startPeriodicCheckpoint()
    lifecycleScope.launch(Dispatchers.IO) {
      if (playlist.isNotEmpty() && playlistIndex in playlist.indices) {
        saveRecentlyPlayedForUri(playlist[playlistIndex], fileName)
      } else {
        saveRecentlyPlayed()
      }
    }
    updateMediaSessionMetadata(
      title = fileName,
      durationMs = (media3Player.durationSeconds.value ?: 0) * 1000L,
    )
  }

  private fun handleMedia3PlaybackEnded() {
    when {
      viewModel.shouldRepeatCurrentFile() -> {
        media3Player.seekToSeconds(0f)
        media3Player.setPaused(false)
      }
      hasNext() -> {
        playNext()
      }
      viewModel.shouldRepeatPlaylist() && playlist.isNotEmpty() -> {
        playlistIndex = 0
        playPlaylistItem(0)
      }
      else -> {
        finishAndRemoveTask()
      }
    }
  }

  fun switchPlaybackEngine(
    targetEngine: PlaybackEngine,
    startPositionMs: Long? = null,
    startPaused: Boolean? = null,
  ) {
    val useMedia3 = when (targetEngine) {
      PlaybackEngine.Media3 -> true
      PlaybackEngine.MPV -> false
      PlaybackEngine.Auto -> return
    }
    if (useMedia3 == isMedia3Engine) return

    val savedPosMs = startPositionMs ?: ((viewModel.pos ?: 0) * 1000L)
    val wasPaused = startPaused ?: (viewModel.paused ?: false)

    if (useMedia3) {
      val uri = currentRawUri ?: currentPlayableUri?.let { Uri.parse(it) } ?: return
      if (mpvInitialized) {
        runCatching {
          MpvPlayer.mpv.removeObserver(playerObserver)
          MpvPlayer.mpv.setPropertyBoolean("pause", true)
          MpvPlayer.mpv.command("quit")
          player.destroy()
          MpvPlayer.detach(player.mpv)
          mpvInitialized = false
        }
      }
      startWithMedia3(uri, startPositionMs = savedPosMs, startPaused = wasPaused)
    } else {
      val playableUri = currentPlayableUri ?: currentRawUri?.toString() ?: return
      if (isMedia3Engine) {
        media3Player.release()
        isMedia3Engine = false
      }
      startWithMpv(playableUri)
      if (savedPosMs > 0L) {
        lifecycleScope.launch {
          delay(400)
          if (mpvInitialized && !player.isExiting) {
            MpvPlayer.mpv.setPropertyInt("time-pos", (savedPosMs / 1000L).toInt())
            MpvPlayer.mpv.setPropertyBoolean("pause", wasPaused)
          }
        }
      }
    }
  }

  private fun setupMPV() {
    // Copy essential files FIRST, before MPV initialization
    runCatching {
      Utils.copyAssets(this@PlayerActivity)
      syncFromUserMpvDirectory()
      Log.d(TAG, "MPV config and scripts prepared successfully")
    }.onFailure { e ->
      Log.e(TAG, "Error copying MPV config and scripts", e)
    }

    // Publish the view's MPV instance and attach ViewModel observer
    MpvPlayer.attach(player.mpv)
    player.initialize(filesDir.path, cacheDir.path)
    mpvInitialized = true
    isMedia3Engine = false
    viewModel.attachMpvBackend()
    Log.d(TAG, "MPV initialized")

    // Add observer after initialization
    MpvPlayer.mpv.addObserver(playerObserver)

    // Track mpv.conf ownership changes so the next file starts with the
    // options the user handed over to their configuration.
    lifecycleScope.launch {
      advancedPreferences.mpvConfOverrides.changes().collect { values ->
        MpvConfigOwnershipPolicy.configure(values)
      }
    }
  }

  /**
   * Syncs ALL MPV assets from the user's configured MPV directory to internal storage.
   * Handles: mpv.conf, input.conf, scripts/, script-opts/, shaders/, fonts/
   *
   * Uses case-insensitive subfolder matching and falls back to root scanning
   * if standard subfolders don't exist. Falls back to preferences-based config
   * if no user directory is configured.
   */
  private fun syncFromUserMpvDirectory() {
    val mpvConfStorageUri = advancedPreferences.mpvConfStorageUri.get()

    // Try to open the user's MPV directory
    val tree = if (mpvConfStorageUri.isNotBlank()) {
      runCatching {
        DocumentFile.fromTreeUri(this, mpvConfStorageUri.toUri())
      }.getOrNull()?.takeIf { it.exists() && it.canRead() }
    } else null

    if (tree != null) {
      Log.d(TAG, "Syncing from user MPV directory: ${tree.uri}")
      syncConfigFiles(tree)
      syncFonts(tree)
      syncScripts(tree)
      Log.d(TAG, "Full MPV directory sync completed")
    } else {
      // Fallback: use preferences-based config (no user directory set)
      Log.d(TAG, "No MPV directory configured, using preferences fallback")
      copyMPVConfigFromPreferences()
      pruneDisabledScripts()
    }

    // Normalize any existing .txt files in internal scripts directory to .lua/.js
    runCatching {
      val internalScriptsDir = File(filesDir, "scripts")
      if (internalScriptsDir.exists()) {
        internalScriptsDir.listFiles()?.forEach { file ->
          if (file.isFile && file.name.endsWith(".txt", ignoreCase = true)) {
            val normalized = ScriptFileHelper.normalizeScriptName(file.name)
            if (normalized != null && normalized != file.name) {
              val dest = File(internalScriptsDir, normalized)
              if (!dest.exists()) {
                file.renameTo(dest)
                Log.d(TAG, "Normalized script filename: ${file.name} -> $normalized")
              }
            }
          }
        }
      }
    }
  }

  // ==================== Config Files Sync ====================

  /**
   * Syncs mpv.conf and input.conf from the user's MPV directory.
   * Also caches the content in preferences for the config editor.
   */
  private fun syncConfigFiles(tree: DocumentFile) {
    for (configName in listOf("mpv.conf", "input.conf")) {
      runCatching {
        val configFile = findFileCaseInsensitive(tree, configName)
        if (configFile != null && configFile.exists() && configFile.canRead()) {
          contentResolver.openInputStream(configFile.uri)?.use { input ->
            val content = input.bufferedReader().readText()
            File(filesDir, configName).writeText(content)
            // Cache in preferences for the config editor
            when (configName) {
              "mpv.conf" -> advancedPreferences.mpvConf.set(content)
              "input.conf" -> advancedPreferences.inputConf.set(content)
            }
            Log.d(TAG, "Synced config: $configName (${content.length} chars)")
          }
        } else {
          // Config not in directory, fall back to preferences
          val prefContent = when (configName) {
            "mpv.conf" -> advancedPreferences.mpvConf.get()
            "input.conf" -> advancedPreferences.inputConf.get()
            else -> ""
          }
          File(filesDir, configName).apply {
            if (!exists()) createNewFile()
            if (prefContent.isNotBlank()) writeText(prefContent)
          }
          Log.d(TAG, "Config not found in directory, used preferences: $configName")
        }
      }.onFailure { e ->
        Log.e(TAG, "Error syncing config: $configName", e)
      }
    }
  }

  // ==================== Fonts Sync ====================

  /**
   * Syncs font files (.ttf, .otf, .ttc, .woff, .woff2) from the user's MPV directory.
   * Looks in fonts/ subfolder first (case-insensitive), falls back to root.
   * Also syncs from the subtitle preferences font folder if set.
   */
  private fun syncFonts(tree: DocumentFile) {
    val internalFontsDir = File(filesDir, "fonts")
    internalFontsDir.mkdirs()

    val fontsSubdir = findSubdirCaseInsensitive(tree, "fonts")
    val sourceDir = fontsSubdir ?: tree
    val fontExtensions = setOf("ttf", "otf", "ttc", "woff", "woff2")
    var count = 0

    sourceDir.listFiles().forEach { file ->
      if (!file.isFile) return@forEach
      val name = file.name ?: return@forEach
      val ext = name.substringAfterLast('.', "").lowercase()
      if (ext !in fontExtensions) return@forEach

      val target = File(internalFontsDir, name)
      // Skip if font already exists (fonts can be large)
      if (target.exists()) return@forEach

      runCatching {
        contentResolver.openInputStream(file.uri)?.use { input ->
          target.outputStream().use { output ->
            input.copyTo(output)
          }
          count++
          Log.d(TAG, "Synced font: $name")
        }
      }.onFailure { e ->
        Log.e(TAG, "Error syncing font: $name", e)
      }
    }

    // Also sync from subtitle preferences font folder if set
    runCatching {
      val fontsFolderUri = subtitlesPreferences.fontsFolder.get()
      if (fontsFolderUri.isNotBlank()) {
        val destDir = fileManager.fromPath("${filesDir.path}/fonts")
        if (!fileManager.exists(destDir)) {
          fileManager.createDir(fileManager.fromPath(filesDir.path), "fonts")
        }
        val fontsDir = fileManager.fromUri(fontsFolderUri.toUri())
        if (fontsDir != null && fileManager.exists(fontsDir)) {
          fileManager.copyDirectoryWithContent(fontsDir, destDir, false)
        }
      }
    }.onFailure { e ->
      Log.e(TAG, "Error syncing subtitle fonts: ${e.message}")
    }

    Log.d(TAG, "Fonts sync: $count file(s) from MPV directory")
  }

  // ==================== Scripts Sync ====================

  /**
   * Syncs Lua/JS scripts from the user's MPV directory into internal storage
   * (mpv auto-loads `<config>/scripts`). Honors the Enable scripts toggle and
   * the per-script disabled list from Manage scripts.
   */
  private fun syncScripts(tree: DocumentFile) {
    val internalScriptsDir = File(filesDir, "scripts")
    internalScriptsDir.mkdirs()

    if (!advancedPreferences.enableScripts.get()) {
      internalScriptsDir.listFiles()?.forEach { it.delete() }
      Log.d(TAG, "Scripts disabled, cleared internal scripts dir")
      return
    }

    val disabled = advancedPreferences.disabledScripts.get()
    val scriptsSubdir = findSubdirCaseInsensitive(tree, "scripts")
    val sourceDir = scriptsSubdir ?: tree
    var count = 0

    sourceDir.listFiles().forEach { file ->
      if (!file.isFile) return@forEach
      val name = file.name ?: return@forEach
      val normalizedName = ScriptFileHelper.normalizeScriptName(name) ?: return@forEach
      if (normalizedName in disabled || name in disabled) return@forEach
      runCatching {
        contentResolver.openInputStream(file.uri)?.use { input ->
          File(internalScriptsDir, normalizedName).outputStream().use { output ->
            input.copyTo(output)
          }
          count++
          Log.d(TAG, "Synced script: $normalizedName")
        }
      }.onFailure { e ->
        Log.e(TAG, "Error syncing script: $name", e)
      }
    }

    pruneDisabledScripts()
    Log.d(TAG, "Scripts sync: $count file(s) from MPV directory")
  }

  /**
   * Removes disabled scripts (and everything when scripts are toggled off)
   * from internal storage so mpv does not auto-load them.
   */
  private fun pruneDisabledScripts() {
    runCatching {
      val internalScriptsDir = File(filesDir, "scripts")
      if (!internalScriptsDir.exists()) return
      if (!advancedPreferences.enableScripts.get()) {
        internalScriptsDir.listFiles()?.forEach { it.delete() }
        return
      }
      val disabled = advancedPreferences.disabledScripts.get()
      if (disabled.isEmpty()) return
      disabled.forEach { name ->
        File(internalScriptsDir, name).takeIf { it.exists() }?.delete()
      }
    }.onFailure { e ->
      Log.e(TAG, "Error pruning scripts", e)
    }
  }

  private fun isScriptFileName(name: String): Boolean {
    val ext = name.substringAfterLast('.', "").lowercase()
    return ext == "lua" || ext == "js"
  }

  // ==================== Helpers ====================

  /**
   * Fallback: copies config from preferences when no user MPV directory is set.
   */
  private fun copyMPVConfigFromPreferences() {
    runCatching {
      File(filesDir, "mpv.conf").apply {
        if (!exists()) createNewFile()
        val content = advancedPreferences.mpvConf.get()
        if (content.isNotBlank()) writeText(content)
      }
      File(filesDir, "input.conf").apply {
        if (!exists()) createNewFile()
        val content = advancedPreferences.inputConf.get()
        if (content.isNotBlank()) writeText(content)
      }
      // Ensure fonts directory exists even without user dir
      File(filesDir, "fonts").mkdirs()
    }.onFailure { e ->
      Log.e(TAG, "Error creating fallback config files", e)
    }
  }

  /**
   * Finds a subdirectory by name (case-insensitive) within a DocumentFile.
   */
  private fun findSubdirCaseInsensitive(parent: DocumentFile, name: String): DocumentFile? =
    parent.listFiles().firstOrNull {
      it.isDirectory && it.name?.equals(name, ignoreCase = true) == true
    }

  /**
   * Finds a file by name (case-insensitive) within a DocumentFile.
   */
  private fun findFileCaseInsensitive(parent: DocumentFile, name: String): DocumentFile? =
    parent.listFiles().firstOrNull {
      it.isFile && it.name?.equals(name, ignoreCase = true) == true
    }

  override fun onResume() {
    super.onResume()
    updateVolume()
    syncDecoderPreferenceIfChanged()
  }

  /**
   * Updates the volume level to match the system volume.
   *
   * This method updates the current volume level by getting the current system volume
   * and adjusting the MPV volume accordingly. It ensures that the MPV volume is set
   * to the maximum allowed value if the system volume is lower than the maximum.
   */
  private fun updateVolume() {
    val systemVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
    val previousVolume = viewModel.currentVolume.value
    viewModel.currentVolume.update {
      systemVolume.also { volume ->
        if (volume < viewModel.maxVolume && (systemVolume != previousVolume || viewModel.preciseVolume.value == null)) {
          viewModel.changeMPVVolumeTo(MAX_MPV_VOLUME)
        }
      }
    }
    if (systemVolume != previousVolume) {
      viewModel.preciseVolume.value = null
    }
  }

  /**
   * Processes intent extras to set initial playback position, subtitles, and HTTP headers.
   *
   * This method checks the intent extras for the following keys:
   * - "position": The initial playback position in seconds.
   * - "subs": A list of subtitle URIs to add.
   * - "subs.enable": A list of subtitle URIs to enable.
   * - "headers": A list of HTTP headers to set for network playback.
   *
   * @param extras Bundle containing intent extras
   */
  private fun setIntentExtras(extras: Bundle?) {
    if (extras == null) return

    extras.getInt("position", POSITION_NOT_SET).takeIf { it != POSITION_NOT_SET }?.let {
      MpvPlayer.mpv.setPropertyInt("time-pos", it / MILLISECONDS_TO_SECONDS)
    }

    addSubtitlesFromExtras(extras)
    setHttpHeadersFromExtras(extras)
  }

  /**
   * Adds subtitle tracks from intent extras.
   *
   * This method checks the intent extras for the "subs" key, which contains a list
   * of subtitle URIs to add. It also checks for the "subs.enable" key, which contains
   * a list of subtitle URIs to enable.
   *
   * @param extras Bundle containing subtitle URIs
   */
  private fun addSubtitlesFromExtras(extras: Bundle) {
    if (!extras.containsKey("subs")) return

    val subList = Utils.getParcelableArray<Uri>(extras, "subs")
    val subsToEnable = Utils.getParcelableArray<Uri>(extras, "subs.enable")

    lifecycleScope.launch(Dispatchers.Default) {
      for (suburi in subList) {
        val subfile = suburi.resolveUri(this@PlayerActivity) ?: continue
        val flag = if (subsToEnable.any { it == suburi }) "select" else "auto"

        Log.v(TAG, "Adding subtitles from intent extras: $subfile")
        MpvPlayer.mpv.command("sub-add", subfile, flag)
      }
    }
  }

  /**
   * Sets HTTP headers from intent extras for network playback.
   *
   * This method checks the intent extras for the "headers" key, which contains a list
   * of HTTP headers to set. It sets the User-Agent header and any additional headers
   * specified in the list.
   *
   * Also automatically adds Referer header based on the URL origin if not already provided.
   *
   * @param extras Bundle containing HTTP headers
   */
  private fun setHttpHeadersFromExtras(extras: Bundle?) {
    // Build header map starting with auto-detected referer
    val headerMap = mutableMapOf<String, String>()

    // Automatically extract and set referer domain from the URL
    val uri = extractUriFromIntent(intent)
    if (uri != null && HttpUtils.isNetworkStream(uri)) {
      HttpUtils.extractRefererDomain(uri)?.let { referer ->
        headerMap["Referer"] = referer
        Log.d(TAG, "Auto-detected Referer: $referer")
      }
    }

    // Process headers from extras (these can override the auto-detected referer)
    extras?.getStringArray("headers")?.let { headers ->
      if (headers.isEmpty()) return@let

      if (headers[0].startsWith("User-Agent", ignoreCase = true)) {
        pendingMedia3Headers["User-Agent"] = headers[1]
        if (mpvInitialized && !isMedia3Engine) {
          MpvPlayer.mpv.setPropertyString("user-agent", headers[1])
        }
      }

      if (headers.size > 2) {
        headers
          .asSequence()
          .drop(2)
          .chunked(2)
          .filter { it.size == 2 }
          .forEach { (key, value) ->
            headerMap[key] = value
          }
      }
    }

    pendingMedia3Headers.clear()
    pendingMedia3Headers.putAll(headerMap)

    // Set all headers in MPV if already initialized
    if (headerMap.isNotEmpty() && mpvInitialized && !isMedia3Engine) {
      val headersString = headerMap
        .map { "${it.key}: ${it.value.replace(",", "\\,")}" }
        .joinToString(",")

      MpvPlayer.mpv.setPropertyString("http-header-fields", headersString)
      Log.d(TAG, "Set HTTP headers: $headersString")
    }
  }

  /**
   * Sets HTTP headers for a specific URI (used for playlist items).
   * Automatically extracts and sets the Referer header based on the URI origin.
   *
   * @param uri The URI to extract referer from and set headers for
   */
  private fun setHttpHeadersForUri(uri: Uri) {
    if (!HttpUtils.isNetworkStream(uri)) return

    val headerMap = mutableMapOf<String, String>()

    // Automatically extract and set referer domain from the URI
    HttpUtils.extractRefererDomain(uri)?.let { referer ->
      headerMap["Referer"] = referer
      Log.d(TAG, "Auto-detected Referer for playlist item: $referer")
    }

    // Set all headers in MPV
    if (headerMap.isNotEmpty()) {
      val headersString = headerMap
        .map { "${it.key}: ${it.value.replace(",", "\\,")}" }
        .joinToString(",")

      MpvPlayer.mpv.setPropertyString("http-header-fields", headersString)
      Log.d(TAG, "Set HTTP headers for playlist item: $headersString")
    }
  }

  /**
   * Parses the file path from the intent.
   *
   * This method checks the intent action and data to determine the file path.
   * It supports the following actions:
   * - ACTION_VIEW: The file path is contained in the intent data.
   * - ACTION_SEND: The file path is contained in the intent extras.
   *
   * @param intent The intent containing the file URI
   * @return The resolved file path, or null if not found
   */
  private fun parsePathFromIntent(intent: Intent): String? =
    when (intent.action) {
      Intent.ACTION_VIEW -> intent.data?.resolveUri(this)
      Intent.ACTION_SEND -> parsePathFromSendIntent(intent)
      else -> intent.getStringExtra("uri") ?: intent.data?.resolveUri(this)
    }

  /**
   * Parses the file path from a SEND intent.
   *
   * This method checks the intent extras for the file path.
   *
   * @param intent The SEND intent
   * @return The resolved file path, or null if not found
   */
  private fun parsePathFromSendIntent(intent: Intent): String? =
    if (intent.hasExtra(Intent.EXTRA_STREAM)) {
      val uri = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
        intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
      } else {
        @Suppress("DEPRECATION")
        intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
      }
      uri?.resolveUri(this@PlayerActivity)
    } else {
      intent.getStringExtra(Intent.EXTRA_TEXT)?.let { text ->
        HttpUtils.extractUrlFromSharedText(text)?.toUri()?.let { uri ->
          if (uri.isHierarchical && !uri.isRelative) {
            uri.resolveUri(this)
          } else {
            null
          }
        }
      }
    }

  /**
   * Extracts and resolves the file name from the intent.
   *
   * @param intent The intent containing the file URI
   * @return The display name of the file, or empty string if not found
   */
  private fun getFileName(intent: Intent): String {
    // First check if a custom title/filename was provided via intent extras
    intent.getStringExtra("title")?.let { return it }
    intent.getStringExtra("filename")?.let { return it }

    val uri = extractUriFromIntent(intent) ?: return ""

    // Try content resolver first for content:// URIs
    getDisplayNameFromUri(uri)?.let { return it }

    // Extract filename from URL/URI
    return extractFileNameFromUri(uri)
  }

  /**
   * Extracts filename from URI, handling URL encoding and network URLs properly.
   * For network streams, returns a temporary name that will be updated async via HTTP headers.
   *
   * @param uri The URI to extract filename from
   * @return The extracted filename
   */
  private fun extractFileNameFromUri(uri: Uri): String {
    if (YouTubeExtractor.isYouTubeUrl(uri.toString())) {
      return getString(R.string.youtube_stream_title)
    }

    // For HTTP/HTTPS URLs, extract from path (will be updated async via HTTP headers)
    if (HttpUtils.isNetworkStream(uri)) {
      // Get the last path segment and decode URL encoding
      val path = uri.path ?: return uri.host ?: "Network Stream"
      val lastSegment = path.substringAfterLast("/")

      if (lastSegment.isNotBlank()) {
        // Decode URL encoding (e.g., %20 -> space)
        return try {
          java.net.URLDecoder.decode(lastSegment, "UTF-8")
            .substringBefore("?") // Remove query parameters
            .substringBefore("#") // Remove fragments (only for network streams)
            .takeIf { it.isNotBlank() } ?: uri.host ?: "Network Stream"
        } catch (e: Exception) {
          lastSegment
            .substringBefore("?")
            .substringBefore("#")
        }
      }

      // If no filename in path, use hostname
      return uri.host ?: "Network Stream"
    }

    // For file:// and content:// URIs - preserve # characters as they're part of the filename
    val lastSegment = uri.lastPathSegment?.substringAfterLast("/") ?: uri.path ?: "Unknown Video"

    // For local files, only decode URL encoding but preserve # characters
    return try {
      java.net.URLDecoder.decode(lastSegment, "UTF-8")
    } catch (e: Exception) {
      lastSegment
    }
  }

  /**
   * Gets the display title for a playlist item URI.
   *
   * @param uri The URI to get the title for
   * @return The display name/title of the file
   */
  internal fun getPlaylistItemTitle(uri: Uri): String {
    youTubePlaylistTitles[uri.toString()]?.let { return it }
    m3uPlaylistTitles[uri.toString()]?.let { return it }

    // Try content resolver first for content:// URIs
    getDisplayNameFromUri(uri)?.let { return it }

    // Extract filename from URL/URI
    return extractFileNameFromUri(uri)
  }

  /**
   * Plays a playlist item by index.
   *
   * @param index The index of the playlist item to play
   */
  internal fun playPlaylistItem(index: Int) {
    consecutivePlaybackErrors = 0
    if (index in playlist.indices) {
      loadPlaylistItem(index)
    }
  }

  /**
   * Extracts the URI from the intent based on intent type.
   *
   * @param intent The intent to extract URI from
   * @return The extracted URI, or null if not found
   */
  private fun extractUriFromIntent(intent: Intent): Uri? =
    if (intent.type?.startsWith("text/") == true) {
      intent.getStringExtra(Intent.EXTRA_TEXT)?.let { HttpUtils.extractUrlFromSharedText(it)?.toUri() }
    } else {
      intent.data ?: if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
        intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
      } else {
        @Suppress("DEPRECATION")
        intent.getParcelableExtra(Intent.EXTRA_STREAM)
      }
    }

  /**
   * Queries the content resolver to get the display name for a URI.
   *
   * @param uri The URI to query
   * @return The display name, or null if not found
   */
  private fun getDisplayNameFromUri(uri: Uri): String? =
    runCatching {
      contentResolver
        .query(
          uri,
          arrayOf(MediaStore.MediaColumns.DISPLAY_NAME),
          null,
          null,
          null,
        )?.use { cursor ->
          if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.onFailure { e ->
      Log.e(TAG, "Error getting display name from URI", e)
    }.getOrNull()

  /**
   * Converts the intent URI to a playable URI string for MPV.
   *
   * @param intent The intent containing the file URI
   * @return A playable URI string, or null if unable to resolve
   */
  private fun getPlayableUri(intent: Intent): String? {
    val uri = parsePathFromIntent(intent) ?: return null
    return if (uri.startsWith("content://")) {
      uri.toUri().openContentFd(this)
    } else {
      uri
    }
  }

  /**
   * Handles device configuration changes.
   *
   * @param newConfig The new configuration
   */
  override fun onConfigurationChanged(newConfig: Configuration) {
    super.onConfigurationChanged(newConfig)
    if (isReady) {
      handleConfigurationChange()
    }
  }

  /**
   * Handles configuration changes by updating video aspect ratio.
   */
  private fun handleConfigurationChange() {
    if (!isInPictureInPictureMode) {
      // Configuration changes don't affect aspect ratio
    } else {
      viewModel.hideControls()
    }
  }

  // ==================== MPV Event Observers ====================

  /**
   * Observer callback for MPV property changes (Long values).
   * Handles video width and height changes.
   *
   * @param property The property name that changed
   * @param value The new Long value
   */
  @Suppress("UnusedParameter")
  internal fun onObserverEvent(
    property: String,
    value: Long,
  ) {
    when (property) {
      "video-params/w",
      "video-params/h" -> {
        // Safety check: don't access MPV during cleanup
        if (!mpvInitialized || player.isExiting || isFinishing) return

        val aspect = player.getVideoOutAspect()
        Log.d(TAG, "Video dimension changed: $property, aspect: $aspect")
        viewModel.onVideoDimensionsChanged()
        pipHelper.updatePictureInPictureParams()
        // Update orientation when video dimensions change (fixes Video orientation mode)
        if (playerPreferences.orientation.get() == PlayerOrientation.Video && aspect != null) {
          setOrientation()
        }

        // Re-apply Anime4K shaders (check for resolution limit)
        player.applyAnime4KShaders()
      }
    }
  }

  /**
   * Observer callback for MPV property changes (Boolean values).
   * Handles pause state and end-of-file events.
   *
   * @param property The property name that changed
   * @param value The new Boolean value
   */
  internal fun onObserverEvent(
    property: String,
    value: Boolean,
  ) {
    when (property) {
      "pause" -> {
        handlePauseStateChange(value)
        // Ensure isReady is set when playback starts
        if (!value && !isReady) {
          isReady = true
        }
      }
      "eof-reached" -> handleEndOfFile(value)
    }
  }

  /**
   * Handles pause state changes by managing screen-on flag and MediaSession state.
   *
   * @param isPaused true if playback is paused, false if playing
   */
  private fun handlePauseStateChange(isPaused: Boolean) {
    if (isPaused) {
      // Only clear keep-screen-on if the preference is NOT enabled
      if (!playerPreferences.keepScreenOnWhenPaused.get()) {
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
      }
    } else {
      window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
    updateMediaSessionPlaybackState(!isPaused)
    runCatching {
      if (isInPictureInPictureMode) {
        pipHelper.updatePictureInPictureParams()
      }
    }.onFailure { /* Silently ignore PiP update failures */ }
  }

  /**
   * Handles end-of-file event by playing next in playlist if available, otherwise finishing activity if configured.
   *
   * @param isEof true if end of file reached
   */
  private fun handleEndOfFile(isEof: Boolean) {
    if (isEof) {
      // Check if we should repeat the current file
      if (viewModel.shouldRepeatCurrentFile()) {
        MpvPlayer.mpv.command("seek", "0", "absolute")
        viewModel.unpause()
        return
      }

      // Handle playlist playback
      if (playlist.isNotEmpty()) {
        val hasNextItem = if (viewModel.shuffleEnabled.value) {
          shuffledPosition < shuffledIndices.size - 1
        } else {
          playlistIndex < playlist.size - 1
        }

        // Check if autoplay next video is enabled (always auto-advance in audio mode)
        val autoplayEnabled = viewModel.isAudioMode.value || playerPreferences.autoplayNextVideo.get()

        if (hasNextItem && (autoplayEnabled || viewModel.shouldRepeatPlaylist())) {
          // Play next item in playlist
          playNext()
        } else if (viewModel.shouldRepeatPlaylist()) {
          // At end of playlist with repeat ALL: restart from beginning
          if (viewModel.shuffleEnabled.value) {
            // Regenerate shuffle order and start from beginning
            generateShuffledIndices()
            shuffledPosition = 0
            playlistIndex = shuffledIndices[0]
            loadPlaylistItem(playlistIndex)
          } else {
            // Normal mode: restart from index 0
            playlistIndex = 0
            loadPlaylistItem(0)
          }
        } else if (playerPreferences.closeAfterReachingEndOfVideo.get()) {
          // No autoplay or no next item, end of playlist: close if setting is enabled
          finishAndRemoveTask()
        }
        // If autoplay is off and closeAfterReachingEndOfVideo is off, just stay on current video
      } else {
        // Single video playback (no playlist)
        if (playerPreferences.closeAfterReachingEndOfVideo.get()) {
          finishAndRemoveTask()
        }
      }
    }
  }

  /**
   * Observer callback for MPV property changes (MPVNode values).
   *
   * This method is called when an MPV property (with MPVNode value) changes.
   * Extend this method to handle properties as needed.
   *
   * @param property The property name that changed
   * @param value The new MPVNode value
   */
  internal fun onObserverEvent(
    property: String,
    value: MPVNode,
  ) {
    // Currently no MPVNode properties are handled
  }

  /**
   * Observer callback for MPV property changes (Double values).
   *
   * This method is called when an MPV property (with Double value) changes.
   * Extend this method to handle properties as needed.
   *
   * @param property The property name that changed
   * @param value The new Double value
   */
  internal fun onObserverEvent(
    property: String,
    value: Double,
  ) {
    // Handle Double properties
    when (property) {
      "video-params/aspect" -> {
        // Safety check: don't access MPV during cleanup
        if (!mpvInitialized || player.isExiting || isFinishing) return

        val aspect = player.getVideoOutAspect()
        Log.d(TAG, "video-params/aspect changed: $aspect")
        pipHelper.updatePictureInPictureParams()
        // Update orientation when video aspect ratio changes (fixes Video orientation mode)
        // BUT: Don't update if aspect is being overridden (stretch/custom aspect mode)
        // to prevent infinite orientation switching loop
        val aspectOverride = MpvPlayer.mpv.getPropertyDouble("video-aspect-override") ?: -1.0
        if (playerPreferences.orientation.get() == PlayerOrientation.Video &&
            aspect != null &&
            aspectOverride <= 0.0) {
          setOrientation()
        }
      }
    }
  }

  /**
   * Observer callback for MPV property changes (String values).
   *
   * This method is called when an MPV property (with String value) changes.
   * Extend this method to handle properties as needed.
   *
   * @param property The property name that changed
   * @param value The new String value
   */
  internal fun onObserverEvent(
    property: String,
    value: String,
  ) {
    // Currently no String properties are handled
  }

  /**
   * Observer callback for MPV property changes (no value parameter).
   * Handles properties with no value parameter.
   *
   * @param property The property name that changed
   */
  internal fun onObserverEvent(property: String) {
    // Currently no properties use this signature
  }

  /**
   * Handles MPV core events such as file loaded and playback restart.
   *
   * Called by the player when critical playback events occur.
   *
   * @param eventId The MPV event ID
   */
  internal fun event(eventId: Int, data: MPVNode? = null) {
    when (eventId) {
      MPV.mpvEvent.MPV_EVENT_FILE_LOADED -> {
        consecutivePlaybackErrors = 0
        pendingHardwareDecodeCheck = true
        handleFileLoaded()
        player.syncSurfaceFrameRate()
        isReady = true
      }

      MPV.mpvEvent.MPV_EVENT_PLAYBACK_RESTART -> {
        player.isExiting = false
        player.syncSurfaceFrameRate()
        if (!isReady) {
          isReady = true
        }
        // First restart of a file: a frame has been decoded, so hwdec-current
        // and the resume position are settled.
        if (pendingHardwareDecodeCheck) {
          pendingHardwareDecodeCheck = false
          maybeHandOffHevcToMedia3()
        }
      }

      MPV.mpvEvent.MPV_EVENT_END_FILE -> {
        handleEndFileEvent(data)
      }
    }
  }

  /** Set on each file load; consumed by the first PLAYBACK_RESTART. */
  private var pendingHardwareDecodeCheck = false

  /**
   * Playback engine **Auto**: when the user wants hardware decoding but mpv
   * fell back to software for an HEVC file, and Android reports a hardware
   * HEVC decoder for it, continue the file on Media3 from the same position.
   *
   * MediaTek chips (e.g. Helio G99) decode HEVC in hardware through the
   * platform codec stack, yet mpv's MediaCodec path can fail to engage them,
   * which left HW and HW+ silently running on the CPU.
   */
  private fun maybeHandOffHevcToMedia3() {
    if (isMedia3Engine || !mpvInitialized || player.isExiting) return
    if (decoderPreferences.playbackEngine.get() != PlaybackEngine.Auto) return
    if (viewModel.isAudioMode.value || isCurrentStreamYouTube) return
    // The live value, so an in-player switch to SW is respected.
    val requestedHwdec = MpvPlayer.mpv.getPropertyString("hwdec").orEmpty()
    if (requestedHwdec.isBlank() || requestedHwdec == Decoder.SW.value) return
    val codec = MpvPlayer.mpv.getPropertyString("current-tracks/video/codec").orEmpty()
    if (!codec.equals("hevc", ignoreCase = true)) return
    val hwdecCurrent = MpvPlayer.mpv.getPropertyString("hwdec-current").orEmpty()
    if (hwdecCurrent.isNotBlank() && hwdecCurrent != "no") return

    val width = MpvPlayer.mpv.getPropertyInt("video-params/w") ?: MpvPlayer.mpv.getPropertyInt("width") ?: 0
    val height = MpvPlayer.mpv.getPropertyInt("video-params/h") ?: MpvPlayer.mpv.getPropertyInt("height") ?: 0
    val tenBit = MpvPlayer.mpv.getPropertyString("video-params/pixelformat").orEmpty().contains("10")
    val hardwareDecoder = app.aryan447.mpvium.utils.media.HardwareCodecSupport
      .findHardwareHevcDecoder(width, height, tenBit)
    Log.i(
      TAG,
      "HEVC hwdec check: hwdec=$requestedHwdec, hwdec-current=$hwdecCurrent, ${width}x$height, " +
        "10bit=$tenBit, platform decoder=$hardwareDecoder",
    )
    if (hardwareDecoder == null) return

    val positionMs = ((MpvPlayer.mpv.getPropertyDouble("time-pos") ?: 0.0) * 1000.0).toLong().coerceAtLeast(0L)
    val paused = MpvPlayer.mpv.getPropertyBoolean("pause") ?: false
    Toast.makeText(this, R.string.player_hevc_hardware_handoff, Toast.LENGTH_SHORT).show()
    switchPlaybackEngine(PlaybackEngine.Media3, startPositionMs = positionMs, startPaused = paused)
  }

  private fun handleEndFileEvent(data: MPVNode?) {
    val reason = runCatching { data?.get("reason")?.asInt() }.getOrNull()
    val error = runCatching { data?.get("error")?.asInt() }.getOrNull()
    val isError = reason == 4L || (error != null && error < 0L)

    if (isError) {
      Log.w(TAG, "File playback failed with error (reason=$reason, error=$error): $fileName")
      if (playlist.isNotEmpty() && playlist.size > 1) {
        consecutivePlaybackErrors++
        if (consecutivePlaybackErrors < playlist.size) {
          Log.i(
            TAG,
            "Auto-advancing to next video after failure ($consecutivePlaybackErrors/${playlist.size})",
          )
          Toast.makeText(
            this,
            getString(R.string.playback_failed_next, fileName),
            Toast.LENGTH_SHORT,
          ).show()
          playNext()
        } else {
          Log.e(TAG, "All items in playlist failed to play")
          consecutivePlaybackErrors = 0
          Toast.makeText(
            this,
            R.string.playback_failed_all,
            Toast.LENGTH_LONG,
          ).show()
        }
      }
    }
  }

  /**
   * Handles the file loaded event from MPV.
   * Initializes playback state, loads saved playback data, restores custom settings,
   * applies user preferences, and sets up metadata and media session.
   */
  private fun handleFileLoaded() {
    // Extract fileName from intent only if not already set
    // This preserves fileName set in onNewIntent or onCreate
    if (fileName.isBlank()) {
      fileName = getFileName(intent)
      // Ensure fileName is not blank - use a fallback if necessary
      if (fileName.isBlank()) {
        fileName = intent.data?.lastPathSegment ?: "Unknown Video"
      }
      mediaIdentifier = getMediaIdentifier(intent, fileName)
    } else if (mediaIdentifier.isBlank()) {
      // If fileName was already set, but mediaIdentifier is missing, set it for safety
      mediaIdentifier = getMediaIdentifier(intent, fileName)
    }

    // Start media notification service (like YouTube - always show notification)
    startBackgroundPlayback()

    val configuredDecoder = decoderPreferences.effectiveDefaultDecoder(app.aryan447.mpvium.utils.DeviceUtils.isTv(this))
    val activeHwdec = MpvPlayer.mpv.getPropertyString("hwdec")
    val hwdecCurrent = MpvPlayer.mpv.getPropertyString("hwdec-current")
    val videoCodec = MpvPlayer.mpv.getPropertyString("video-codec")
    Log.i(TAG, "Playback started - Decoder Diagnostics: configured=${configuredDecoder.name}, hwdec=$activeHwdec, hwdec-current=$hwdecCurrent, video-codec=$videoCodec")

    if (isReady) {
      MpvPlayer.mpv.setPropertyString("start", "none")
    }
    pendingYouTubeResumePaused?.let { paused ->
      pendingYouTubeResumePaused = null
      if (isReady) {
        MpvPlayer.mpv.setPropertyBoolean("pause", paused)
      }
    }
    val ytAudioUrl = pendingYouTubeAudioUrl
    pendingYouTubeAudioUrl = null
    if (!ytAudioUrl.isNullOrBlank()) {
      lifecycleScope.launch(Dispatchers.Default) {
        MpvPlayer.mpv.command("audio-add", ytAudioUrl, "select")
      }
    }
    if (!isCurrentStreamYouTube) {
      val preferredQuality = playerPreferences.defaultStreamQuality.get()
      if (preferredQuality != StreamQuality.Auto) {
        viewModel.applyVideoTrackQuality(preferredQuality)
      }
    }
    if (isCurrentStreamYouTube && fileName.isNotBlank()) {
      MpvPlayer.mpv.setPropertyString("force-media-title", fileName)
    }

    // Reset AB loop values when video changes
    viewModel.clearABLoop()

    setIntentExtras(intent.extras)

    lifecycleScope.launch(Dispatchers.IO) {
      // Load playback state (will skip track restoration if preferred language configured)
      val hasState = loadVideoPlaybackState(fileName)

      // Apply track selection logic (defaults only apply when no saved state)
      trackSelector.onFileLoaded(hasState)

      // Apply default zoom only if there's no saved state
      if (!hasState) {
        withContext(Dispatchers.Main) {
          val zoomPreference = playerPreferences.defaultVideoZoom.get()
          MpvConfigWriter.setPropertyDouble("video-zoom", zoomPreference.toDouble())
          viewModel.setVideoZoom(zoomPreference)
        }
      }

      // Apply saved aspect ratio setting
      withContext(Dispatchers.Main) {
        val savedAspect = playerPreferences.defaultVideoAspect.get()
        val savedCustomRatio = playerPreferences.defaultCustomAspectRatio.get()

        if (savedCustomRatio > 0) {
          // Apply custom aspect ratio
          viewModel.setCustomAspectRatio(savedCustomRatio)
        } else {
          // Apply standard aspect mode (Fit, Crop, or Stretch)
          viewModel.changeVideoAspect(savedAspect, showUpdate = false)
        }
      }
    }

    // Save to recently played when video actually loads and plays
    lifecycleScope.launch(Dispatchers.IO) {
      if (playlist.isNotEmpty()) {
        // For playlist items, save using the current URI
        // All items are loaded, so playlistIndex is the direct index
        if (playlistIndex >= 0 && playlistIndex < playlist.size) {
          saveRecentlyPlayedForUri(playlist[playlistIndex], fileName)
        } else {
          Log.w(TAG, "Cannot save recently played: invalid playlist index $playlistIndex (playlist size: ${playlist.size})")
        }
      } else {
        // For non-playlist videos, use the original saveRecentlyPlayed
        saveRecentlyPlayed()
      }
    }

    // Only set orientation immediately if NOT in Video mode
    // For Video mode, wait for video-params/aspect to become available
    if (playerPreferences.orientation.get() != PlayerOrientation.Video) {
      setOrientation()
    } else {
      // For Video mode, try to set orientation after a short delay to ensure
      // video dimensions are available
      lifecycleScope.launch {
        kotlinx.coroutines.delay(100)
        if (mpvInitialized && !player.isExiting && !isFinishing) {
          val aspect = player.getVideoOutAspect()
          Log.d(TAG, "handleFileLoaded - Video mode, aspect after delay: $aspect")
          if (aspect != null && aspect > 0) {
            setOrientation()
          }
        }
      }
    }

    applySubtitlePreferences()

    // Don't force media-title for m3u/m3u8 streams - let MPV provide it
    if (!isCurrentStreamM3U()) {
      MpvPlayer.mpv.setPropertyString("force-media-title", fileName)
      viewModel.setMediaTitle(fileName, intent.data?.path ?: intent.data?.toString())
    }

    viewModel.unpause()

    startPeriodicCheckpoint()
    setupTrackChangeObserver()

    if (subtitlesPreferences.autoloadMatchingSubtitles.get()) {
      lifecycleScope.launch {
        // For network files played via proxy (SMB/WebDAV/FTP), use the original network file path
        val networkFilePath = intent.getStringExtra("network_file_path")
        val networkConnectionId = intent.getLongExtra("network_connection_id", -1L)

        if (networkFilePath != null && networkConnectionId != -1L) {
          // Pass network file path and connection ID for subtitle discovery
          SubtitleOps.autoloadSubtitles(
            videoFilePath = networkFilePath,
            videoFileName = fileName,
            networkConnectionId = networkConnectionId,
          )
        } else {
          // Regular file or direct network stream
          val filePath = parsePathFromIntent(intent)
          if (filePath != null) {
            SubtitleOps.autoloadSubtitles(
              videoFilePath = filePath,
              videoFileName = fileName,
            )
          }
        }
      }
    }

    updateMediaSessionMetadata(
      title = fileName,
      durationMs = (MpvPlayer.mpv.getPropertyDouble("duration")?.times(1000))?.toLong() ?: 0L,
    )
    updateMediaSessionPlaybackState(isPlaying = true)

    // Asynchronously fetch better filename from HTTP headers for network streams
    fetchNetworkStreamTitle()
  }

  /**
   * Fetches a better title from HTTP headers for network streams asynchronously.
   * Updates the title in UI, MPV, and media session if a better name is found.
   */
  private fun fetchNetworkStreamTitle() {
    lifecycleScope.launch(Dispatchers.IO) {
      try {
        val uri = extractUriFromIntent(intent)
        if (uri == null || !HttpUtils.isNetworkStream(uri) || isCurrentStreamYouTube) {
          return@launch
        }

        // Skip fetching for m3u/m3u8 streams - let MPV provide the title
        if (isCurrentStreamM3U()) {
          Log.d(TAG, "Skipping title fetch for m3u/m3u8 stream: $uri")
          return@launch
        }

        // Skip fetching if title was provided in intent extras (e.g. from Jellyfin or other external launchers)
        // This prevents overwriting the correct title with a generic filename from the URL (like "stream")
        if (intent.hasExtra("title") || intent.hasExtra("filename")) {
          Log.d(TAG, "Skipping title fetch because title was explicitly provided in intent: $fileName")
          return@launch
        }

        // Skip fetching for local proxy URLs (SMB/WebDAV/FTP files)
        // These already have correct filename from intent extras
        val host = uri.host?.lowercase()
        if (host == "127.0.0.1" || host == "localhost" || host == "0.0.0.0") {
          Log.d(TAG, "Skipping title fetch for local proxy URL: $uri")
          return@launch
        }

        val url = uri.toString()
        Log.d(TAG, "Fetching title from network stream: $url")

        val betterFilename = HttpUtils.extractFilenameFromUrl(url)
        if (betterFilename != null && betterFilename.isNotBlank() &&
          betterFilename != fileName &&
          betterFilename != uri.host &&
          betterFilename != "Network Stream"
        ) {

          Log.d(TAG, "Found better filename from HTTP headers: $betterFilename")

          // Update fileName
          fileName = betterFilename

          // DO NOT update mediaIdentifier - keep the original identifier for playback state consistency
          // The URI hash in mediaIdentifier ensures position is saved/loaded correctly even if filename changes

          // Update MPV title
          withContext(Dispatchers.Main) {
            MpvPlayer.mpv.setPropertyString("force-media-title", fileName)
            viewModel.setMediaTitle(fileName)

            // Update media session
            val durationMs = (MpvPlayer.mpv.getPropertyDouble("duration")?.times(1000))?.toLong() ?: 0L
            updateMediaSessionMetadata(
              title = fileName,
              durationMs = durationMs,
            )

            // Update background service if connected
            if (serviceBound && mediaPlaybackService != null) {
              val artist = runCatching { MpvPlayer.mpv.getPropertyString("metadata/artist") }.getOrNull() ?: ""
              val thumbnail = runCatching { MpvPlayer.mpv.grabThumbnail(1080) }.getOrNull()
              mediaPlaybackService?.setMediaInfo(title = fileName, artist = artist, thumbnail = thumbnail)
            }
          }

          // Update recently played with the parsed video title, duration, and file size
          val filePath = when (uri.scheme) {
            "file" -> uri.path ?: uri.toString()
            "content" -> {
              contentResolver.query(
                uri,
                arrayOf(MediaStore.MediaColumns.DATA),
                null,
                null,
                null,
              )?.use { cursor ->
                if (cursor.moveToFirst()) {
                  val columnIndex = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
                  if (columnIndex != -1) cursor.getString(columnIndex) else null
                } else null
              } ?: uri.toString()
            }

            else -> uri.toString()
          }

          // Get duration and file size from MPV
          val updatedDuration = runCatching {
            (MpvPlayer.mpv.getPropertyDouble("duration") ?: 0.0).times(1000).toLong()
          }.getOrDefault(0L)

          val updatedFileSize = runCatching {
            // Try multiple properties to get file size
            MpvPlayer.mpv.getPropertyDouble("file-size")?.toLong()
              ?: MpvPlayer.mpv.getPropertyDouble("stream-end")?.toLong()
              ?: 0L
          }.getOrDefault(0L)

          // Get video resolution from MPV
          val updatedWidth = runCatching {
            MpvPlayer.mpv.getPropertyInt("width") ?: MpvPlayer.mpv.getPropertyInt("video-params/w") ?: 0
          }.getOrDefault(0)

          val updatedHeight = runCatching {
            MpvPlayer.mpv.getPropertyInt("height") ?: MpvPlayer.mpv.getPropertyInt("video-params/h") ?: 0
          }.getOrDefault(0)

          // Update metadata without thumbnail
          runCatching {
            RecentlyPlayedOps.updateVideoMetadata(
              filePath,
              fileName,
              updatedDuration,
              updatedFileSize,
              updatedWidth,
              updatedHeight,
            )
            Log.d(
              TAG,
              "Updated recently played metadata: $fileName (duration: ${updatedDuration}ms, size: ${updatedFileSize}B, resolution: ${updatedWidth}x${updatedHeight}) for $filePath",
            )
          }.onFailure { e ->
            Log.e(TAG, "Error updating video metadata in recently played", e)
          }
        }
      } catch (e: Exception) {
        Log.e(TAG, "Error fetching network stream title", e)
      }
    }
  }

  /**
   * Applies all saved subtitle preferences when a file is loaded.
   * This ensures subtitle customizations (font, colors, position, etc.) persist across videos.
   */
  private fun applySubtitlePreferences() {
    // Typography settings
    MpvConfigWriter.setPropertyString("sub-font", subtitlesPreferences.font.get())
    MpvConfigWriter.setPropertyString("secondary-sub-font", subtitlesPreferences.font.get())
    MpvConfigWriter.setPropertyInt("sub-font-size", subtitlesPreferences.fontSize.get())
    MpvConfigWriter.setPropertyBoolean("sub-bold", subtitlesPreferences.bold.get())
    MpvConfigWriter.setPropertyBoolean("sub-italic", subtitlesPreferences.italic.get())
    MpvConfigWriter.setPropertyString("sub-justify", subtitlesPreferences.justification.get().value)
    MpvConfigWriter.setPropertyString("sub-border-style", subtitlesPreferences.borderStyle.get().value)
    MpvConfigWriter.setPropertyInt("sub-outline-size", subtitlesPreferences.borderSize.get())
    val contrastBoost = subtitlesPreferences.contrastBoost.get()
    MpvConfigWriter.setPropertyInt(
      "sub-shadow-offset",
      if (contrastBoost) 2 else subtitlesPreferences.shadowOffset.get(),
    )

    // Color settings
    MpvConfigWriter.setPropertyString("sub-color", subtitlesPreferences.textColor.get().toColorHexString())
    MpvConfigWriter.setPropertyString("sub-border-color", subtitlesPreferences.borderColor.get().toColorHexString())
    MpvConfigWriter.setPropertyString(
      "sub-back-color",
      if (contrastBoost) "#99000000" else subtitlesPreferences.backgroundColor.get().toColorHexString(),
    )

    // Miscellaneous settings
    val overrideAssSubs = subtitlesPreferences.overrideAssSubs.get()
    MpvConfigWriter.setPropertyString("sub-ass-override", if (overrideAssSubs) "force" else "scale")
    MpvConfigWriter.setPropertyString("secondary-sub-ass-override", if (overrideAssSubs) "force" else "scale")

    val scaleByWindow = subtitlesPreferences.scaleByWindow.get()
    val scaleValue = if (scaleByWindow) "yes" else "no"
    MpvConfigWriter.setPropertyString("sub-scale-by-window", scaleValue)
    MpvConfigWriter.setPropertyString("sub-use-margins", scaleValue)

    val effectiveScale: Float
    val effectivePos: Int
    if (subtitlesPreferences.subtitleScope.get() == SubtitleScope.PER_TITLE) {
      val filePath = intent.data?.path ?: intent.data?.toString()
      val key = subtitleProfileRepository.resolveKey(fileName, filePath)
      val profile = subtitleProfileRepository.getProfile(key)
      if (profile != null) {
        effectiveScale = profile.subScale
        effectivePos = profile.subPos
      } else {
        effectiveScale = subtitlesPreferences.subScale.get()
        effectivePos = subtitlesPreferences.subPos.get()
      }
    } else {
      effectiveScale = subtitlesPreferences.subScale.get()
      effectivePos = subtitlesPreferences.subPos.get()
    }

    MpvConfigWriter.setPropertyFloat("sub-scale", effectiveScale)
    MpvConfigWriter.setPropertyInt("sub-pos", effectivePos)
    MpvConfigWriter.setPropertyInt("secondary-sub-pos", (effectivePos - 10).coerceIn(0, 110))

    Log.d(TAG, "Applied subtitle preferences")
  }

  /**
   * Helper extension function to convert Int color to hex string for MPV
   */
  @OptIn(ExperimentalStdlibApi::class)
  private fun Int.toColorHexString() = "#" + this.toHexString().uppercase()

  /**
   * Saves the current playback state to the database.
   *
   * Uses applicationScope to save state safely across activity lifecycles.
   *
   * @param mediaTitle The title of the media being played
   */
  private fun captureLivePositionSeconds(): Int {
    val livePos = if (isMedia3Engine) {
      Media3PlayerHolder.current?.precisePositionSeconds?.value?.toInt()
    } else if (MpvPlayer.isReady) {
      runCatching {
        MpvPlayer.mpv.getPropertyDouble("time-pos")?.toInt()
          ?: MpvPlayer.mpv.getPropertyInt("time-pos")
      }.getOrNull()
    } else {
      null
    }
    return livePos?.takeIf { it > 0 } ?: viewModel.pos ?: 0
  }

  private fun captureLiveDurationSeconds(): Int {
    val liveDur = if (isMedia3Engine) {
      Media3PlayerHolder.current?.durationSeconds?.value
    } else if (MpvPlayer.isReady) {
      runCatching {
        MpvPlayer.mpv.getPropertyDouble("duration")?.toInt()
          ?: MpvPlayer.mpv.getPropertyInt("duration")
      }.getOrNull()
    } else {
      null
    }
    return liveDur?.takeIf { it > 0 } ?: viewModel.duration ?: 0
  }

  private fun saveVideoPlaybackState(mediaTitle: String): Job? {
    val snapshotIdentifier = mediaIdentifier
    if (snapshotIdentifier.isBlank()) return null

    // Snapshot live playback values on the main thread before launching IO work
    val snapshotPos = captureLivePositionSeconds()
    val snapshotDuration = captureLiveDurationSeconds()
    if (snapshotPos <= 0 && (lastSavedPositions[snapshotIdentifier] ?: 0) > 0 && (isFinishing || isUserFinishing || !isReady)) {
      return null
    }
    if (snapshotPos > 0) {
      lastSavedPositions[snapshotIdentifier] = snapshotPos
    }
    val snapshotSid = if (!isMedia3Engine && MpvPlayer.isReady) player.sid else 0
    val snapshotSecondarySid = if (!isMedia3Engine && MpvPlayer.isReady) player.secondarySid else 0
    val snapshotAid = if (!isMedia3Engine && MpvPlayer.isReady) player.aid else 0
    val snapshotExternalSubs = viewModel.externalSubtitles.joinToString("|")
    val snapshotWatchedThreshold = browserPreferences.watchedThreshold.get()
    val snapshotSavePositionEnabled = playerPreferences.savePositionOnQuit.get()

    // Snapshot MPV properties on main thread to avoid accessing MPV after destruction on IO thread
    val snapshotSpeed = if (isMedia3Engine) {
      (viewModel.playbackSpeedFlow.value ?: 1f).toDouble()
    } else {
      runCatching { MpvPlayer.mpv.getPropertyDouble("speed") }.getOrNull() ?: DEFAULT_PLAYBACK_SPEED
    }
    val snapshotVideoZoom = if (isMedia3Engine) {
      viewModel.videoZoom.value
    } else {
      runCatching { MpvPlayer.mpv.getPropertyDouble("video-zoom")?.toFloat() }.getOrNull() ?: 0f
    }
    val snapshotSubDelay = if (isMedia3Engine) 0 else runCatching {
      ((MpvPlayer.mpv.getPropertyDouble("sub-delay") ?: 0.0) * MILLISECONDS_TO_SECONDS).toInt()
    }.getOrNull() ?: 0
    val snapshotSubSpeed = if (isMedia3Engine) DEFAULT_SUB_SPEED else runCatching {
      MpvPlayer.mpv.getPropertyDouble("sub-speed")
    }.getOrNull() ?: DEFAULT_SUB_SPEED
    val snapshotAudioDelay = if (isMedia3Engine) 0 else runCatching {
      ((MpvPlayer.mpv.getPropertyDouble("audio-delay") ?: 0.0) * MILLISECONDS_TO_SECONDS).toInt()
    }.getOrNull() ?: 0

    // Launch new save job in applicationScope + NonCancellable so activity destruction cannot abort it
    // Do NOT cancel previous jobs, allowing ongoing writes to complete cleanly
    val job = applicationScope.launch(kotlinx.coroutines.NonCancellable) {
      runCatching {
        val oldState = playbackStateRepository.getVideoDataByTitle(snapshotIdentifier)
        val previousPosition = oldState?.lastPosition ?: lastSavedPositions[snapshotIdentifier]

        Log.d(TAG, "Saving playback state for: $mediaTitle (identifier: $snapshotIdentifier, pos: $snapshotPos, duration: $snapshotDuration)")

        val lastPosition = PlaybackCheckpointDecider.calculateSavePosition(
          currentPosition = snapshotPos,
          duration = snapshotDuration,
          lastSavedPosition = previousPosition,
          savePositionEnabled = snapshotSavePositionEnabled,
        )

        val duration = snapshotDuration
        val timeRemaining = if (duration > lastPosition) duration - lastPosition else 0

        playbackStateRepository.upsert(
          PlaybackStateEntity(
            mediaTitle = snapshotIdentifier,
            lastPosition = lastPosition,
            playbackSpeed = snapshotSpeed,
            videoZoom = snapshotVideoZoom,
            sid = snapshotSid,
            secondarySid = snapshotSecondarySid,
            subDelay = snapshotSubDelay,
            subSpeed = snapshotSubSpeed,
            aid = snapshotAid,
            audioDelay = snapshotAudioDelay,
            timeRemaining = timeRemaining,
            externalSubtitles = snapshotExternalSubs,
            hasBeenWatched = run {
              val watchedThreshold = snapshotWatchedThreshold
              val durationSeconds = duration.toFloat()
              val currentPos = snapshotPos

              // Check if we are at the end (effectively watched)
              // Using a small buffer (1s) to account for float inaccuracies or near-end stops
              val isFinished = (durationSeconds > 0) && (currentPos >= durationSeconds - 1)

              val progress = if (durationSeconds > 0) currentPos.toFloat() / durationSeconds else 0f
              val isCurrentlyWatched = progress >= (watchedThreshold / 100f)

              // Also check lastPosition in case we are saving partway through (though lastPosition might be 0 if finished)
              val oldProgress = if (durationSeconds > 0) lastPosition.toFloat() / durationSeconds else 0f
              val wasWatchedThisSession = oldProgress >= (watchedThreshold / 100f)

              isCurrentlyWatched || isFinished || wasWatchedThisSession || (oldState?.hasBeenWatched == true)
            },
            lastWatchedAt = System.currentTimeMillis(),
          ),
        )

        // Keep last successfully written value
        lastSavedPositions[snapshotIdentifier] = lastPosition
        lastSavedCheckpointPosition = lastPosition

        // Capture a resume frame snapshot for local files so Continue Watching
        // cards show the exact scene where the user left off.
        val snapPath = viewModel.currentFilePath.orEmpty().ifBlank { intent.data?.toString().orEmpty() }
        if (snapPath.isNotBlank()) {
          runCatching {
            thumbnailRepository.updateResumeSnapshot(snapPath, lastPosition)
          }
        }

        val newlyWatched = run {
          val watchedThreshold = snapshotWatchedThreshold
          val durationSeconds = duration.toFloat()
          val currentPos = snapshotPos
          val isFinished = (durationSeconds > 0) && (currentPos >= durationSeconds - 1)
          val progress = if (durationSeconds > 0) currentPos.toFloat() / durationSeconds else 0f
          val isCurrentlyWatched = progress >= (watchedThreshold / 100f)
          val oldProgress = if (durationSeconds > 0) lastPosition.toFloat() / durationSeconds else 0f
          val wasWatchedThisSession = oldProgress >= (watchedThreshold / 100f)
          (isCurrentlyWatched || isFinished || wasWatchedThisSession) && (oldState?.hasBeenWatched != true)
        }
        if (newlyWatched) {
          MediaLibraryEvents.postRecentlyMarkedWatched(
            mediaIdentifier = snapshotIdentifier,
            previousPosition = previousPosition ?: 0,
          )
        }

        // Notify after the latest position is persisted so episode/detail
        // screens refresh with the newly saved remaining time instead of
        // racing ahead with a stale read.
        MediaLibraryEvents.notifyChanged()
      }.onFailure { e ->
        Log.e(TAG, "Error saving playback state", e)
      }
    }
    savePlaybackStateJob = job
    return job
  }

  /**
   * Calculates the position to save based on user preferences.
   *
   * If "savePositionOnQuit" is not enabled, returns the previous saved position or 0.
   * If enabled, saves the current playback position unless at end of video.
   *
   * @param oldState Previous playback state if it exists
   * @return Position in seconds to save
   */
  private fun calculateSavePosition(oldState: PlaybackStateEntity?): Int {
    val pos = captureLivePositionSeconds()
    val duration = captureLiveDurationSeconds()
    return PlaybackCheckpointDecider.calculateSavePosition(
      currentPosition = pos,
      duration = duration,
      lastSavedPosition = oldState?.lastPosition ?: lastSavedPositions[mediaIdentifier],
      savePositionEnabled = playerPreferences.savePositionOnQuit.get(),
    )
  }

  /**
   * Loads and applies saved playback state from the database.
   *
   * @param mediaTitle The title of the media being played
   * @return true if saved state was found and applied, false otherwise
   */
  private suspend fun loadVideoPlaybackState(mediaTitle: String): Boolean {
    if (mediaIdentifier.isBlank()) return false

    return runCatching {
      val state = playbackStateRepository.getVideoDataByTitle(mediaIdentifier)
      if (state != null) {
        lastSavedPositions[mediaIdentifier] = state.lastPosition
        lastSavedCheckpointPosition = state.lastPosition
      }

      applyPlaybackState(state)
      applyDefaultSettings(state)

      state != null
    }.onFailure { e ->
      Log.e(TAG, "Error loading playback state", e)
    }.getOrDefault(false)
  }

  /**
   * Starts a periodic checkpoint coroutine while media is playing.
   * Runs in applicationScope so background/PiP playback keeps checkpointing.
   */
  private fun startPeriodicCheckpoint() {
    periodicCheckpointJob?.cancel()
    periodicCheckpointJob = applicationScope.launch {
      while (isActive) {
        val intervalSeconds = playerPreferences.savePositionInterval.get().seconds
        delay(intervalSeconds * 1000L)

        if (player.isExiting || fileName.isBlank() || mediaIdentifier.isBlank()) continue

        val isPlaying = !(viewModel.paused ?: true)
        val savePositionEnabled = playerPreferences.savePositionOnQuit.get()

        withContext(Dispatchers.Main) {
          if (player.isExiting || fileName.isBlank() || mediaIdentifier.isBlank()) return@withContext
          val currentPos = captureLivePositionSeconds()
          val currentDuration = captureLiveDurationSeconds()
          if (PlaybackCheckpointDecider.shouldPeriodicCheckpoint(
              isPlaying = isPlaying,
              currentPosition = currentPos,
              duration = currentDuration,
              lastSavedPosition = lastSavedCheckpointPosition,
              savePositionEnabled = savePositionEnabled,
            )
          ) {
            saveVideoPlaybackState(fileName)
          }
        }
      }
    }
  }

  /**
   * Observes track changes to checkpoint user selection (aid, sid, secondarySid)
   * into the database without creating duplicate rows.
   */
  private fun setupTrackChangeObserver() {
    trackObserverJob?.cancel()
    trackObserverJob = lifecycleScope.launch {
      var lastAid: Int? = null
      var lastSid: Int? = null
      var lastSecSid: Int? = null
      var isInitial = true

      MpvPlayer.mpv.propFlow<MPVNode>("track-list").collect { _ ->
        if (!mpvInitialized || player.isExiting || isFinishing) return@collect
        if (fileName.isBlank() || mediaIdentifier.isBlank()) return@collect

        val currentAid = player.aid
        val currentSid = player.sid
        val currentSecSid = player.secondarySid

        if (isInitial) {
          lastAid = currentAid
          lastSid = currentSid
          lastSecSid = currentSecSid
          isInitial = false
          return@collect
        }

        if (currentAid != lastAid || currentSid != lastSid || currentSecSid != lastSecSid) {
          lastAid = currentAid
          lastSid = currentSid
          lastSecSid = currentSecSid
          Log.d(TAG, "Track changed (aid=$currentAid, sid=$currentSid, secondarySid=$currentSecSid) - saving checkpoint")
          saveVideoPlaybackState(fileName)
        }
      }
    }
  }

  /**
   * Applies saved playback state to MPV.
   *
   * Restores subtitle delay, audio delay, audio and track selections, and playback speed.
   * Also restores saved time position if enabled.
   *
   * @param state The saved playback state entity
   */
  private fun applyPlaybackState(state: PlaybackStateEntity?) {
    if (state == null) return

    val subDelay = state.subDelay / DELAY_DIVISOR
    val audioDelay = state.audioDelay / DELAY_DIVISOR

    // Restore external subtitles first
    if (state.externalSubtitles.isNotBlank()) {
      val externalSubUris = state.externalSubtitles.split("|").filter { it.isNotBlank() }
      Log.d(TAG, "Restoring ${externalSubUris.size} external subtitle(s)")

      for (subUri in externalSubUris) {
        viewModel.addSubtitle(Uri.parse(subUri), select = false, silent = true)
      }
    }

    // Always restore subtitle and audio tracks from saved state
    // User's manual selection has highest priority
    if (state.sid > 0) {
      player.sid = state.sid
      Log.d(TAG, "Restored primary subtitle track: ${state.sid} (user selection)")
    }

    if (state.secondarySid > 0) {
      player.secondarySid = state.secondarySid
      Log.d(TAG, "Restored secondary subtitle track: ${state.secondarySid} (user selection)")
    }

    if (state.aid > 0) {
      player.aid = state.aid
      Log.d(TAG, "Restored audio track: ${state.aid} (user selection)")
    }

    MpvConfigWriter.setPropertyDouble("sub-delay", subDelay)
    MpvConfigWriter.setPropertyDouble("speed", state.playbackSpeed)
    MpvConfigWriter.setPropertyDouble("audio-delay", audioDelay)
    MpvConfigWriter.setPropertyDouble("sub-speed", state.subSpeed)

    // Restore video zoom from saved state
    MpvConfigWriter.setPropertyDouble("video-zoom", state.videoZoom.toDouble())
    viewModel.setVideoZoom(state.videoZoom)

    if (playerPreferences.savePositionOnQuit.get() && state.lastPosition != 0) {
      val savedPos = state.lastPosition
      val rewindSeconds = if (playerPreferences.timeAwareResumeRewind.get()) {
        calculateContextRewindSeconds(
          lastPosition = savedPos,
          lastWatchedAtMs = state.lastWatchedAt,
          nowMs = System.currentTimeMillis(),
        )
      } else {
        0
      }
      val resumedPos = (savedPos - rewindSeconds).coerceAtLeast(0)
      val actualRewind = savedPos - resumedPos
      MpvPlayer.mpv.setPropertyInt("time-pos", resumedPos)
      if (actualRewind > 0) {
        viewModel.showResumeContextRewind(
          savedPosition = savedPos,
          rewoundSeconds = actualRewind,
        )
      }
    }
  }

  private fun calculateContextRewindSeconds(
    lastPosition: Int,
    lastWatchedAtMs: Long,
    nowMs: Long,
  ): Int {
    if (lastPosition <= 0 || lastWatchedAtMs <= 0L) return 0
    val elapsedMs = (nowMs - lastWatchedAtMs).coerceAtLeast(0L)
    return when {
      elapsedMs < 60_000L -> 0
      elapsedMs < 3_600_000L -> 3
      elapsedMs < 86_400_000L -> 5
      else -> 10
    }
  }

  /**
   * Applies default settings when no saved state exists.
   *
   * Sets subtitle speed to user default if not present in saved state.
   *
   * @param state The saved playback state entity (null if no saved state)
   */
  private fun applyDefaultSettings(state: PlaybackStateEntity?) {
    if (state == null) {
      val defaultSubSpeed = subtitlesPreferences.defaultSubSpeed.get().toDouble()
      MpvConfigWriter.setPropertyDouble("sub-speed", defaultSubSpeed)
    }
  }

  /**
   * Saves the currently playing file to recently played history.
   *
   * Handles various URI schemes and infers launch source.
   */
  private suspend fun saveRecentlyPlayed() {
    runCatching {
      val uri = extractUriFromIntent(intent)

      if (uri == null) {
        Log.w(TAG, "Cannot save recently played: URI is null")
        return@runCatching
      }

      if (uri.scheme == null) {
        Log.w(TAG, "Cannot save recently played: URI has null scheme: $uri")
        return@runCatching
      }

      val networkFilePath = uri.getQueryParameter("network_path")
        ?: (if (uri == extractUriFromIntent(intent)) intent.getStringExtra("network_file_path") else null)

      val filePath =
        if (networkFilePath != null) {
          networkFilePath
        } else {
          when (uri.scheme) {
            "file" -> {
              uri.path ?: uri.toString()
            }

            "content" -> {
              contentResolver
                .query(
                  uri,
                  arrayOf(MediaStore.MediaColumns.DATA),
                  null,
                  null,
                  null,
                )?.use { cursor ->
                  if (cursor.moveToFirst()) {
                    val columnIndex = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
                    if (columnIndex != -1) cursor.getString(columnIndex) else null
                  } else {
                    null
                  }
                } ?: uri.toString()
            }

            else -> {
              uri.toString()
            }
          }
        }

      val launchSource =
        when {
          intent.getStringExtra("launch_source") != null -> intent.getStringExtra("launch_source")
          intent.action == Intent.ACTION_SEND -> "share"
          else -> "normal"
        }

      // Get parsed video title from MPV
      val videoTitle = runCatching {
        MpvPlayer.mpv.getPropertyString("media-title")
      }.getOrNull()?.takeIf { it.isNotBlank() && it != fileName }

      // Get duration and file size from MPV
      val duration = runCatching {
        (MpvPlayer.mpv.getPropertyDouble("duration") ?: 0.0).times(1000).toLong()
      }.getOrDefault(0L)

      val fileSize = runCatching {
        // Try multiple properties to get file size
        MpvPlayer.mpv.getPropertyDouble("file-size")?.toLong()
          ?: MpvPlayer.mpv.getPropertyDouble("stream-end")?.toLong()
          ?: 0L
      }.getOrDefault(0L)

      // Get video resolution from MPV
      val width = runCatching {
        MpvPlayer.mpv.getPropertyInt("width") ?: MpvPlayer.mpv.getPropertyInt("video-params/w") ?: 0
      }.getOrDefault(0)

      val height = runCatching {
        MpvPlayer.mpv.getPropertyInt("height") ?: MpvPlayer.mpv.getPropertyInt("video-params/h") ?: 0
      }.getOrDefault(0)

      RecentlyPlayedOps.addRecentlyPlayed(
        filePath = filePath,
        fileName = fileName,
        videoTitle = videoTitle,
        duration = duration,
        fileSize = fileSize,
        width = width,
        height = height,
        launchSource = launchSource,
      )

      Log.d(TAG, "Saved recently played: $filePath")
      Log.d(TAG, "  - fileName: $fileName")
      Log.d(TAG, "  - videoTitle: $videoTitle")
      Log.d(TAG, "  - duration: ${duration}ms")
      Log.d(TAG, "  - size: ${fileSize}B")
      Log.d(TAG, "  - resolution: ${width}x${height}")
      Log.d(TAG, "  - source: $launchSource")
    }.onFailure { e ->
      Log.e(TAG, "Error saving recently played", e)
    }
  }

  // ==================== Intent and Result Management ====================

  /**
   * Sets the result intent with current playback position and duration.
   * Called when activity is finishing to return data to caller.
   */
  private fun setReturnIntent() {
    Log.d(TAG, "Setting return intent")

    val resultIntent =
      Intent(RESULT_INTENT).apply {
        viewModel.pos?.let { putExtra("position", it * MILLISECONDS_TO_SECONDS) }
        viewModel.duration?.let { putExtra("duration", it * MILLISECONDS_TO_SECONDS) }
      }

    setResult(RESULT_OK, resultIntent)
  }

  /**
   * Handles new intents to load a different file without recreating the activity.
   *
   * @param intent The new intent
   */
  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)

    // Save outgoing video state before switching media
    if (fileName.isNotBlank()) {
      saveVideoPlaybackState(fileName)
    }

    // Update the intent first so getFileName uses the new intent data
    setIntent(intent)

    val incomingPath = parsePathFromIntent(intent)
    val incomingPlaylistUrl = YouTubeExtractor.playlistUrl(incomingPath)
    val incomingVideoUrl = YouTubeExtractor.videoUrl(incomingPath)

    // Check if this intent has playlist information
    val hasPlaylistExtras = intent.hasExtra("playlist_id") ||
      intent.hasExtra("playlist")

    // Load playlist from intent extras first (fast path)
    val playlistFromIntent = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
      intent.getParcelableArrayListExtra("playlist", Uri::class.java) ?: emptyList()
    } else {
      @Suppress("DEPRECATION")
      intent.getParcelableArrayListExtra("playlist") ?: emptyList()
    }

    // Only update playlist state if we have new playlist information
    // This prevents losing the playlist when coming back from notification/PiP
    if (hasPlaylistExtras || playlistFromIntent.isNotEmpty()) {
      clearYouTubePlaylistState()
      val newPlaylistId = intent.getIntExtra("playlist_id", -1).takeIf { it != -1 }
      playlistId = newPlaylistId
      playlistIndex = intent.getIntExtra("playlist_index", 0)
      playlistWindowOffset = 0
      playlistTotalCount = -1
      playlist = playlistFromIntent
    }

    // A YouTube playlist link replaces any playlist the player was showing.
    if (incomingPlaylistUrl != null) {
      playlistId = null
      isM3uPlaylist = false
      m3uPlaylistTitles.clear()
    }

    // If playlist is empty but playlist_id is provided, load from database
    if (playlist.isEmpty() && playlistId != null) {
      lifecycleScope.launch(Dispatchers.IO) {
        val pid = playlistId ?: return@launch
        try {
          val totalCount = playlistRepository.getPlaylistItemCount(pid)
          val items = playlistRepository.getPlaylistItemsAsUris(pid)
          withContext(Dispatchers.Main) {
            playlist = items
            playlistTotalCount = totalCount
            Log.d(TAG, "onNewIntent: Loaded ${items.size} items from playlist $pid")
          }
        } catch (e: Exception) {
          Log.e(TAG, "onNewIntent: Failed to load playlist from database", e)
        }
      }
    }

    // Auto-generate playlist from folder if playlist mode is enabled and no playlist_id
    if (playlist.isEmpty() && playlistId == null && playerPreferences.playlistMode.get()) {
      val path = parsePathFromIntent(intent)
      if (path != null) {
        generatePlaylistFromFolder(path)
      }
    }

    // Extract the new fileName before loading the file
    fileName = getFileName(intent)
    if (fileName.isBlank()) {
      fileName = intent.data?.lastPathSegment ?: "Unknown Video"
    }
    mediaIdentifier = getMediaIdentifier(intent, fileName)

    val isAudioMode = intent.getBooleanExtra("is_audio_mode", false) ||
      FileTypeUtils.isAudioFileName(fileName) ||
      (intent.data?.let { FileTypeUtils.isAudioFileName(it.lastPathSegment ?: "") } == true)
    if (isAudioMode) {
      val mediaArtist = intent.getStringExtra("media_artist") ?: ""
      val albumTitle = intent.getStringExtra("album_title") ?: ""
      val albumArtUriString = intent.getStringExtra("album_art_uri")
      val albumArtUri = albumArtUriString?.let { runCatching { Uri.parse(it) }.getOrNull() }
      val audioTitle = intent.getStringExtra("title") ?: intent.getStringExtra("media_title") ?: fileName
      viewModel.setAudioMode(true, audioTitle, mediaArtist, albumTitle, albumArtUri)
      requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
      window.statusBarColor = android.graphics.Color.TRANSPARENT
      window.navigationBarColor = android.graphics.Color.TRANSPARENT
      try {
        windowInsetsController.apply {
          show(WindowInsetsCompat.Type.statusBars())
          show(WindowInsetsCompat.Type.navigationBars())
        }
      } catch (e: Exception) {
        Log.e(TAG, "Failed to show system bars in onNewIntent", e)
      }
    }

    // Set HTTP headers (including referer) BEFORE loading the new file
    setHttpHeadersFromExtras(intent.extras)

    // Load the new file
    getPlayableUri(intent)?.let { uri ->
      if (!BuildConfig.ENABLE_YOUTUBE_PLAYBACK && YouTubeExtractor.isYouTubeUrl(uri)) {
        Toast.makeText(this, R.string.youtube_not_supported_playstore, Toast.LENGTH_LONG).show()
        return@let
      }
      applyDecoderOptionsBeforeLoadfile()
      if (incomingPlaylistUrl != null) {
        loadYouTubePlaylist(
          playlistUrl = incomingPlaylistUrl,
          currentVideoUrl = incomingVideoUrl,
          isInitialPlay = false,
        )
      } else if (YouTubeExtractor.isYouTubeUrl(uri)) {
        resetYouTubePlaylistStateIfNeeded()
        resolveAndPlayYouTube(uri, isInitialPlay = false)
      } else {
        resetYouTubePlaylistStateIfNeeded()
        youtubeResolveJob?.cancel()
        pendingYouTubeAudioUrl = null
        isCurrentStreamYouTube = false
        currentYouTubeUrl = null
        pendingYouTubeResumePaused = null
        viewModel.updateStreamSourceState(
          isYouTube = false,
          isNetwork = HttpUtils.isNetworkStream(Uri.parse(uri)),
        )
        applySeekCacheOptionsBeforeLoadfile(uri)
        // Avoid blocking UI thread while mpv opens network streams (e.g., HLS).
        lifecycleScope.launch(Dispatchers.Default) {
          MpvPlayer.mpv.command("loadfile", uri)
        }
      }
    }
  }

  private fun switchYouTubeQuality(quality: StreamQuality) {
    val url = currentYouTubeUrl ?: return
    val resumePos = runCatching { MpvPlayer.mpv.getPropertyDouble("time-pos") }.getOrNull()
    val wasPaused = runCatching { MpvPlayer.mpv.getPropertyBoolean("pause") }.getOrNull()
    resolveAndPlayYouTube(
      youtubeUrl = url,
      isInitialPlay = false,
      qualityOverride = quality,
      useCache = true,
      resumePositionSeconds = resumePos,
      resumePaused = wasPaused,
    )
  }

  private fun resolveAndPlayYouTube(
    youtubeUrl: String,
    isInitialPlay: Boolean,
    qualityOverride: StreamQuality? = null,
    useCache: Boolean = false,
    resumePositionSeconds: Double? = null,
    resumePaused: Boolean? = null,
  ) {
    youtubeResolveJob?.cancel()
    isCurrentStreamYouTube = true
    currentYouTubeUrl = youtubeUrl
    pendingYouTubeAudioUrl = null
    pendingYouTubeResumePaused = resumePaused
    val targetQuality = qualityOverride ?: playerPreferences.defaultStreamQuality.get()
    youtubeResolveJob = lifecycleScope.launch {
      val result = YouTubeExtractor.resolve(
        url = youtubeUrl,
        quality = targetQuality,
        useCache = useCache,
      )
      result.onSuccess { resolved ->
        resolved.title?.let { title ->
          fileName = title
          viewModel.setMediaTitle(title)
          if (isReady) {
            MpvPlayer.mpv.setPropertyString("force-media-title", title)
          }
        }
        viewModel.updateStreamSourceState(
          isYouTube = true,
          isNetwork = true,
          availableHeights = resolved.availableHeights,
          activeHeight = resolved.selectedHeight,
        )
        pendingYouTubeAudioUrl = resolved.audioUrl
        applySeekCacheOptionsBeforeLoadfile(resolved.videoUrl)
        if (isReady) {
          if (resumePositionSeconds != null && resumePositionSeconds > 0.0) {
            MpvPlayer.mpv.setPropertyString("start", resumePositionSeconds.toString())
          } else {
            MpvPlayer.mpv.setPropertyString("start", "none")
          }
        }
        if (isInitialPlay && !player.isSurfaceReady) {
          player.playFile(resolved.videoUrl)
        } else {
          withContext(Dispatchers.Default) {
            MpvPlayer.mpv.command("loadfile", resolved.videoUrl)
          }
        }
      }.onFailure {
        pendingYouTubeResumePaused = null
        Toast.makeText(
          this@PlayerActivity,
          R.string.youtube_playback_failed,
          Toast.LENGTH_LONG,
        ).show()
        if (isInitialPlay) {
          finish()
        }
      }
    }
  }

  /**
   * Loads a YouTube playlist into the player queue and starts playback.
   *
   * Pages are appended as they arrive so the first video can start without
   * waiting for a long playlist to finish resolving. When [currentVideoUrl] is
   * provided (a watch link with a `list` parameter) that video plays at its
   * place in the playlist; otherwise the first entry starts.
   */
  private fun loadYouTubePlaylist(
    playlistUrl: String,
    currentVideoUrl: String?,
    isInitialPlay: Boolean,
  ) {
    if (currentYouTubePlaylistUrl == playlistUrl && playlist.isNotEmpty()) {
      // Same playlist delivered again (notification, PiP return): keep the
      // queue and position instead of refetching and restarting.
      if (currentVideoUrl != null) {
        val index = playlist.indexOfFirst {
          YouTubeExtractor.isSameVideo(it.toString(), currentVideoUrl)
        }
        if (index >= 0) playlistIndex = index
        resolveAndPlayYouTube(currentVideoUrl, isInitialPlay)
      }
      return
    }

    youtubePlaylistJob?.cancel()
    isYouTubePlaylist = true
    currentYouTubePlaylistUrl = playlistUrl
    youTubePlaylistTitles.clear()
    playlist = emptyList()
    playlistIndex = 0
    playlistTotalCount = 0
    shuffledIndices = emptyList()
    shuffledPosition = 0

    if (currentVideoUrl != null) {
      resolveAndPlayYouTube(currentVideoUrl, isInitialPlay)
    }

    youtubePlaylistJob = lifecycleScope.launch {
      var startedPlayback = currentVideoUrl != null
      try {
        YouTubeExtractor.playlistPages(playlistUrl).collect { page ->
          val entries = page.entries
          if (entries.isEmpty()) return@collect

          entries.forEach { entry ->
            youTubePlaylistTitles[entry.url] = entry.title
          }
          playlist = playlist + entries.map { it.url.toUri() }
          playlistTotalCount = playlist.size

          if (currentVideoUrl != null) {
            val index = playlist.indexOfFirst {
              YouTubeExtractor.isSameVideo(it.toString(), currentVideoUrl)
            }
            if (index >= 0) playlistIndex = index
          }

          if (!startedPlayback) {
            startedPlayback = true
            playlistIndex = 0
            resolveAndPlayYouTube(playlist[0].toString(), isInitialPlay = true)
          }

          viewModel.refreshPlaylistItems()
        }
      } catch (e: Exception) {
        Log.e(TAG, "Failed to load YouTube playlist: $playlistUrl", e)
      }

      if (playlist.isEmpty()) {
        if (!startedPlayback) {
          Toast.makeText(
            this@PlayerActivity,
            R.string.youtube_playlist_failed,
            Toast.LENGTH_LONG,
          ).show()
          if (isInitialPlay) finish()
        }
      } else {
        if (viewModel.shuffleEnabled.value) {
          onShuffleToggled(true)
        }
        viewModel.refreshPlaylistItems()
      }
    }
  }

  /**
   * Starts a YouTube video selected from the player queue.
   *
   * Resolving a watch URL is asynchronous, so the regular playlist path that
   * hands a URI straight to libmpv cannot be used here.
   */
  private fun loadYouTubePlaylistItem(uri: Uri) {
    val url = uri.toString()
    fileName = youTubePlaylistTitles[url] ?: getString(R.string.youtube_stream_title)
    mediaIdentifier = getMediaIdentifierFromUri(uri, fileName)
    viewModel.setMediaTitle(fileName)
    applyDecoderOptionsBeforeLoadfile()
    resolveAndPlayYouTube(url, isInitialPlay = false)
    viewModel.refreshPlaylistItems()
  }

  /**
   * Clears YouTube playlist bookkeeping without touching the queue. Used when
   * another playlist (custom, M3U, folder) becomes authoritative.
   */
  private fun clearYouTubePlaylistState() {
    youtubePlaylistJob?.cancel()
    youtubePlaylistJob = null
    currentYouTubePlaylistUrl = null
    isYouTubePlaylist = false
    youTubePlaylistTitles.clear()
  }

  /**
   * Drops a YouTube queue when a standalone video or local file replaces it.
   */
  private fun resetYouTubePlaylistStateIfNeeded() {
    if (!isYouTubePlaylist) return
    clearYouTubePlaylistState()
    playlist = emptyList()
    playlistIndex = 0
    playlistTotalCount = -1
    shuffledIndices = emptyList()
    shuffledPosition = 0
  }

  // ==================== Picture-in-Picture Management ====================

  /**
   * Called when Picture-in-Picture mode changes.
   * Updates UI visibility and window configuration.
   *
   * @param isInPictureInPictureMode true if entering PiP, false if exiting
   * @param newConfig The new configuration
   */
  override fun onPictureInPictureModeChanged(
    isInPictureInPictureMode: Boolean,
    newConfig: Configuration,
  ) {
    super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)

    pipHelper.onPictureInPictureModeChanged(isInPictureInPictureMode)

    binding.controls.alpha = if (isInPictureInPictureMode) 0f else 1f

    runCatching {
      if (isInPictureInPictureMode) {
        enterPipUIMode()
      } else {
        exitPipUIMode()
      }
    }.onFailure { e ->
      Log.e(TAG, "Error handling PiP mode change", e)
    }
  }

  /**
   * Configures window for Picture-in-Picture mode.
   * Shows system UI and navigation bars.
   */
  private fun enterPipUIMode() {
    window.clearFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
    WindowCompat.setDecorFitsSystemWindows(window, true)
    try {
      windowInsetsController.apply {
        show(WindowInsetsCompat.Type.systemBars())
        show(WindowInsetsCompat.Type.navigationBars())
      }
    } catch (e: Exception) {
      Log.e(TAG, "Failed to show system bars for PiP mode", e)
    }
  }

  /**
   * Restores window configuration when exiting Picture-in-Picture mode.
   * Hides system UI for immersive playback.
   */
  private fun exitPipUIMode() {
    setupWindowFlags()
    setupSystemUI()
  }

  /**
   * Enters Picture-in-Picture mode and hides all overlay controls.
   */
  fun enterPipModeHidingOverlay() {
    runCatching {
      enterPipUIMode()
    }.onFailure { e ->
      Log.e(TAG, "Error entering PiP mode with hidden overlay", e)
    }

    binding.controls.alpha = 0f

    pipHelper.enterPipMode()
  }

  // ==================== Orientation Management ====================

  /**
   * Sets the screen orientation based on user preferences.
   *
   * IMPORTANT: Preferences are the single source of truth for orientation.
   * This method applies the preference value when videos load.
   * The rotation button temporarily overrides this without changing preferences.
   *
   * For "Video" orientation mode, this will wait for video-params/aspect to update
   * to the correct orientation, starting with landscape as fallback.
   */
  private fun setOrientation() {
    if (app.aryan447.mpvium.utils.DeviceUtils.isTv(this)) {
      requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
      return
    }

    if (viewModel.isAudioMode.value) {
      requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
      return
    }

    val orientationPref = playerPreferences.orientation.get()

    requestedOrientation =
      when (orientationPref) {
        PlayerOrientation.Free -> ActivityInfo.SCREEN_ORIENTATION_SENSOR
        PlayerOrientation.Video -> {
          // For video orientation, check if aspect is available
          val aspect = runCatching { player.getVideoOutAspect() }.getOrNull()
          Log.d(TAG, "setOrientation - Video mode: aspect=$aspect")
          if (aspect == null || aspect <= 0.0) {
            // Aspect not available yet - wait for video-params/aspect update
            Log.d(TAG, "setOrientation - Aspect not available, defaulting to landscape")
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
          } else {
            // Aspect available - set correct orientation now
            val orientation = if (aspect > 1.0) {
              Log.d(TAG, "setOrientation - Aspect $aspect > 1.0, setting landscape")
              ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
              Log.d(TAG, "setOrientation - Aspect $aspect <= 1.0, setting portrait")
              ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            }
            orientation
          }
        }
        PlayerOrientation.Portrait -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        PlayerOrientation.ReversePortrait -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT
        PlayerOrientation.SensorPortrait -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        PlayerOrientation.Landscape -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        PlayerOrientation.ReverseLandscape -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
        PlayerOrientation.SensorLandscape -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
      }
  }

  // ==================== Key Event Handling ====================

  /**
   * Handles hardware key down events for player control.
   * Supports D-pad navigation, media keys, and volume controls.
   *
   * @param keyCode The key code
   * @param event The key event
   * @return true if event was handled, false otherwise
   */
  /**
   * System-volume steps per hardware key press (Settings > Audio).
   */
  private var clarifyLongPressConsumed = false

  private fun volumeStep(): Int = audioPreferences.volumeStep.get().coerceAtLeast(1)

  override fun onKeyLongPress(
    keyCode: Int,
    event: KeyEvent?,
  ): Boolean {
    val isNoSheetOpen = viewModel.sheetShown.value == Sheets.None && viewModel.panelShown.value == Panels.None
    val areControlsVisible = viewModel.controlsShown.value
    if (!areControlsVisible && isNoSheetOpen) {
      val clarifyKey = gesturePreferences.tvRemoteClarifyKey.get()
      if ((keyCode == KeyEvent.KEYCODE_DPAD_LEFT && clarifyKey == TvClarifyKey.LongPressLeft) ||
        ((keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER) &&
          clarifyKey == TvClarifyKey.LongPressCenter)
      ) {
        clarifyLongPressConsumed = true
        viewModel.triggerClarifyRewind()
        return true
      }
    }
    return super.onKeyLongPress(keyCode, event)
  }

  @Suppress("ReturnCount", "CyclomaticComplexMethod", "LongMethod")
  override fun onKeyDown(
    keyCode: Int,
    event: KeyEvent?,
  ): Boolean {
    val isNoSheetOpen = viewModel.sheetShown.value == Sheets.None && viewModel.panelShown.value == Panels.None
    val areControlsVisible = viewModel.controlsShown.value
    val isTv = app.aryan447.mpvium.utils.DeviceUtils.isTv(this)

    if (viewModel.tvChapterStripIndex.value != null) {
      when (keyCode) {
        KeyEvent.KEYCODE_DPAD_LEFT -> {
          viewModel.moveTvChapterStripSelection(-1)
          return true
        }
        KeyEvent.KEYCODE_DPAD_RIGHT -> {
          viewModel.moveTvChapterStripSelection(1)
          return true
        }
        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
          viewModel.confirmTvChapterStripSelection()
          return true
        }
        KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE -> {
          viewModel.hideTvChapterStrip()
          return true
        }
      }
    }

    if (areControlsVisible) {
      viewModel.keepControlsAlive()
    }

    when (keyCode) {
      KeyEvent.KEYCODE_DPAD_UP -> {
        if (!areControlsVisible && isNoSheetOpen) {
          if (isTv && viewModel.showTvChapterStrip()) {
            return true
          }
          viewModel.showControls()
          return true
        }
        return super.onKeyDown(keyCode, event)
      }

      KeyEvent.KEYCODE_DPAD_DOWN -> {
        if (!areControlsVisible && isNoSheetOpen) {
          viewModel.showControls()
          return true
        }
        return super.onKeyDown(keyCode, event)
      }

      KeyEvent.KEYCODE_DPAD_RIGHT -> {
        if (!isNoSheetOpen) {
          return super.onKeyDown(keyCode, event)
        }

        if (!areControlsVisible) {
          viewModel.handleRightDoubleTap()
          return true
        }
        return super.onKeyDown(keyCode, event)
      }

      KeyEvent.KEYCODE_DPAD_LEFT -> {
        if (!isNoSheetOpen) {
          return super.onKeyDown(keyCode, event)
        }

        if (!areControlsVisible) {
          if (gesturePreferences.tvRemoteClarifyKey.get() == TvClarifyKey.LongPressLeft) {
            if (event?.repeatCount == 0) {
              clarifyLongPressConsumed = false
              event.startTracking()
            }
            return true
          }
          viewModel.handleLeftDoubleTap()
          return true
        }
        return super.onKeyDown(keyCode, event)
      }

      KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
        if (!isNoSheetOpen) {
          return super.onKeyDown(keyCode, event)
        }
        if (!areControlsVisible) {
          if (gesturePreferences.tvRemoteClarifyKey.get() == TvClarifyKey.LongPressCenter) {
            if (event?.repeatCount == 0) {
              clarifyLongPressConsumed = false
              event.startTracking()
            }
            return true
          }
          viewModel.pauseUnpause()
          viewModel.showControls()
          return true
        }
        return super.onKeyDown(keyCode, event)
      }

      KeyEvent.KEYCODE_CAPTIONS -> {
        if (isNoSheetOpen && gesturePreferences.tvRemoteClarifyKey.get() == TvClarifyKey.CaptionsButton) {
          viewModel.triggerClarifyRewind()
          return true
        }
        return super.onKeyDown(keyCode, event)
      }

      KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_INFO -> {
        if (areControlsVisible) {
          viewModel.hideControls()
        } else {
          viewModel.showControls()
        }
        return true
      }

      KeyEvent.KEYCODE_VOLUME_MUTE -> {
        MpvPlayer.mpv.command("cycle", "mute")
        return true
      }

      KeyEvent.KEYCODE_SPACE -> {
        viewModel.pauseUnpause()
        return true
      }

      KeyEvent.KEYCODE_VOLUME_UP -> {
        viewModel.changeVolumeBy(volumeStep())
        viewModel.displayVolumeSlider()
        return true
      }

      KeyEvent.KEYCODE_VOLUME_DOWN -> {
        viewModel.changeVolumeBy(-volumeStep())
        viewModel.displayVolumeSlider()
        return true
      }

      KeyEvent.KEYCODE_MEDIA_STOP -> {
        finishAndRemoveTask()
        return true
      }

      KeyEvent.KEYCODE_HEADSETHOOK,
      KeyEvent.KEYCODE_MEDIA_PLAY,
      KeyEvent.KEYCODE_MEDIA_PAUSE,
      KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
        viewModel.handleMediaPlay()
        return true
      }

      KeyEvent.KEYCODE_MEDIA_PREVIOUS,
      KeyEvent.KEYCODE_CHANNEL_DOWN -> {
        viewModel.handleMediaPrevious()
        return true
      }

      KeyEvent.KEYCODE_MEDIA_NEXT,
      KeyEvent.KEYCODE_CHANNEL_UP -> {
        viewModel.handleMediaNext()
        return true
      }

      KeyEvent.KEYCODE_MEDIA_REWIND -> {
        viewModel.handleLeftDoubleTap()
        return true
      }

      KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
        viewModel.handleRightDoubleTap()
        return true
      }

      else -> {
        if (isNoSheetOpen) {
          event?.let { player.onKey(it) }
        }
        return super.onKeyDown(keyCode, event)
      }
    }
  }

  /**
   * Handles hardware key up events for player control.
   *
   * @param keyCode The key code
   * @param event The key event
   * @return true if event was handled, false otherwise
   */
  override fun onKeyUp(
    keyCode: Int,
    event: KeyEvent?,
  ): Boolean {
    when (keyCode) {
      KeyEvent.KEYCODE_HEADSETHOOK,
      KeyEvent.KEYCODE_MEDIA_PLAY,
      KeyEvent.KEYCODE_MEDIA_PAUSE,
      KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
      KeyEvent.KEYCODE_MEDIA_PREVIOUS,
      KeyEvent.KEYCODE_MEDIA_NEXT,
      KeyEvent.KEYCODE_MEDIA_REWIND,
      KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,
      KeyEvent.KEYCODE_MEDIA_STOP,
      KeyEvent.KEYCODE_CHANNEL_UP,
      KeyEvent.KEYCODE_CHANNEL_DOWN -> return true
      else -> {
        val isNoSheetOpen = viewModel.sheetShown.value == Sheets.None && viewModel.panelShown.value == Panels.None
        val areControlsVisible = viewModel.controlsShown.value
        val isDpadKey = when (keyCode) {
          KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
          KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
          KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
          KeyEvent.KEYCODE_NUMPAD_ENTER -> true
          else -> false
        }
        // Prevent key release from triggering mpv bindings (like seek 10 on RIGHT) while navigating sheets or controls
        if (!isNoSheetOpen || (areControlsVisible && isDpadKey)) {
          return super.onKeyUp(keyCode, event)
        }
        val clarifyKey = gesturePreferences.tvRemoteClarifyKey.get()
        if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT && clarifyKey == TvClarifyKey.LongPressLeft) {
          if (event?.isCanceled != true && !clarifyLongPressConsumed) {
            viewModel.handleLeftDoubleTap()
          }
          clarifyLongPressConsumed = false
          return true
        }
        if ((keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER) &&
          clarifyKey == TvClarifyKey.LongPressCenter
        ) {
          if (event?.isCanceled != true && !clarifyLongPressConsumed) {
            viewModel.pauseUnpause()
            viewModel.showControls()
          }
          clarifyLongPressConsumed = false
          return true
        }
        event?.let {
          if (player.onKey(it)) return true
        }
        return super.onKeyUp(keyCode, event)
      }
    }
  }

  // ==================== System UI Management ====================

  /**
   * Restores system UI to normal state (shows status and navigation bars).
   * Called when finishing the activity to return to normal Android UI.
   */

  // ==================== MediaSession ====================

  /**
   * Initializes MediaSession for integration with system media controls.
   * Supports Android Auto, Wear OS, Bluetooth controls, and notification controls.
   */
  private fun setupMediaSession() {
    runCatching {
      mediaSession =
        MediaSession(this, TAG).apply {
          setCallback(
            object : MediaSession.Callback() {
              override fun onPlay() {
                viewModel.unpause()
                updateMediaSessionPlaybackState(isPlaying = true)
              }

              override fun onPause() {
                viewModel.pause()
                updateMediaSessionPlaybackState(isPlaying = false)
              }

              override fun onSeekTo(pos: Long) {
                viewModel.seekTo((pos / 1000).toInt())
                updateMediaSessionPlaybackState(isPlaying = viewModel.paused == false)
              }
            },
          )
          isActive = true
        }
      playbackStateBuilder =
        PlaybackState
          .Builder()
          .setActions(
            PlaybackState.ACTION_PLAY or
              PlaybackState.ACTION_PAUSE or
              PlaybackState.ACTION_PLAY_PAUSE or
              PlaybackState.ACTION_SEEK_TO,
          )
      mediaSessionInitialized = true
    }.onFailure { e ->
      Log.e(TAG, "Failed to initialize MediaSession", e)
      mediaSessionInitialized = false
    }
  }

  /**
   * Updates MediaSession playback state (playing/paused).
   *
   * @param isPlaying true if currently playing, false if paused
   */
  private fun updateMediaSessionPlaybackState(isPlaying: Boolean) {
    if (!mediaSessionInitialized) return
    runCatching {
      val state = if (isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
      val positionMs = (viewModel.pos ?: 0) * 1000L
      mediaSession.setPlaybackState(
        playbackStateBuilder
          .setState(state, positionMs, if (isPlaying) 1.0f else 0f)
          .build(),
      )
    }.onFailure { e -> Log.e(TAG, "Error updating playback state", e) }
  }

  /**
   * Updates MediaSession metadata (title, duration, etc.).
   *
   * @param title The media title
   * @param durationMs The media duration in milliseconds
   */
  private fun updateMediaSessionMetadata(
    title: String,
    durationMs: Long,
  ) {
    if (!mediaSessionInitialized) return
    runCatching {
      val metadata =
        MediaMetadata
          .Builder()
          .putString(MediaMetadata.METADATA_KEY_TITLE, title)
          .putLong(MediaMetadata.METADATA_KEY_DURATION, durationMs)
          .build()
      mediaSession.setMetadata(metadata)
    }.onFailure { e -> Log.e(TAG, "Error updating metadata", e) }
  }

  /**
   * Releases MediaSession resources.
   * Called during activity cleanup.
   */
  private fun releaseMediaSession() {
    if (!mediaSessionInitialized) return
    runCatching {
      mediaSession.isActive = false
      mediaSession.release()
    }.onFailure { e -> Log.e(TAG, "Error releasing MediaSession", e) }
    mediaSessionInitialized = false
  }

  // ==================== Background Playback Service ====================

  /**
   * Service connection for binding to background playback service.
   */
  private val serviceConnection =
    object : ServiceConnection {
      override fun onServiceConnected(
        name: ComponentName?,
        service: IBinder?,
      ) {
        val binder = service as? MediaPlaybackService.MediaPlaybackBinder ?: return
        mediaPlaybackService = binder.getService()
        serviceBound = true
        Log.d(TAG, "Service connected")
      }

      override fun onServiceDisconnected(name: ComponentName?) {
        Log.d(TAG, "Service disconnected")
        mediaPlaybackService = null
        serviceBound = false
      }
    }

  /**
   * Starts the background playback service and binds to it.
   *
   * This should only be called if a video is loaded and playback is initialized.
   * Responsible for starting and binding to the MediaPlaybackService, which
   * handles background playback.
   */
  private fun startBackgroundPlayback() {
    if (fileName.isBlank() || !isReady) {
      Log.w(TAG, "Cannot start background playback: video not ready")
      return
    }

    // Prevent starting service multiple times
    if (serviceBound) {
      Log.d(TAG, "Service already bound, skipping start")
      return
    }

    Log.d(TAG, "Starting background playback for: $fileName")

    // Ensure notification channel exists
    MediaPlaybackService.createNotificationChannel(this)

    MediaPlaybackService.playbackActionListener = object : MediaPlaybackService.PlaybackActionListener {
      override fun onSkipToNext() { runOnUiThread { playNext() } }
      override fun onSkipToPrevious() { runOnUiThread { playPrevious() } }
    }

    // Get media info before starting service
    val artist = viewModel.audioArtist.value.ifBlank {
      runCatching { MpvPlayer.mpv.getPropertyString("metadata/artist") }.getOrNull() ?: ""
    }
    val albumArtUri = viewModel.audioArtUri.value
    val album = viewModel.audioAlbum.value
    val albumKey = if (album.isNotBlank() || artist.isNotBlank()) {
      LocalAlbum.createId(album, artist)
    } else ""
    val albumArtBitmap = if (albumArtUri != null) {
      runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          contentResolver.loadThumbnail(albumArtUri, android.util.Size(512, 512), null)
        } else {
          contentResolver.openInputStream(albumArtUri)?.use { android.graphics.BitmapFactory.decodeStream(it) }
        }
      }.getOrNull()
    } else if (albumKey.isNotBlank()) {
      audioArtworkStore.getFromMemory(albumKey, 512)
    } else null
    val thumbnail = albumArtBitmap ?: runCatching { MpvPlayer.mpv.grabThumbnail(1080) }.getOrNull()

    // Pass media info via intent extras
    val intent = Intent(this, MediaPlaybackService::class.java).apply {
      putExtra("media_title", fileName)
      putExtra("media_artist", artist)
    }

    // Store thumbnail in companion object for service to access
    MediaPlaybackService.thumbnail = thumbnail

    if (viewModel.isAudioMode.value && (album.isNotBlank() || artist.isNotBlank())) {
      lifecycleScope.launch(Dispatchers.IO) {
        val loaded = audioArtworkStore.loadArtwork(album, artist, albumArtUri = albumArtUri, maxDimension = 512)
        if (loaded != null) {
          MediaPlaybackService.thumbnail = loaded
          if (serviceBound && mediaPlaybackService != null) {
            mediaPlaybackService?.setMediaInfo(
              title = fileName,
              artist = artist,
              thumbnail = loaded,
            )
          }
        }
      }
    }

    try {
      startForegroundService(intent)
      bindService(intent, serviceConnection, BIND_AUTO_CREATE)
      Log.d(TAG, "Service start and bind initiated")
    } catch (e: SecurityException) {
      Log.w(TAG, "POST_NOTIFICATIONS permission not granted, continuing without foreground notification", e)
      runCatching { bindService(intent, serviceConnection, BIND_AUTO_CREATE) }
    } catch (e: Exception) {
      Log.e(TAG, "Error starting/binding service", e)
    }
  }

  /**
   * Stops the background playback service and unbinds from it.
   *
   * Called when the activity is destroyed to remove the notification.
   */
  private fun endBackgroundPlayback() {
    Log.d(TAG, "Ending background playback service")

    if (serviceBound) {
      try {
        unbindService(serviceConnection)
        Log.d(TAG, "Service unbound successfully")
      } catch (e: Exception) {
        Log.e(TAG, "Error unbinding service", e)
      }
      serviceBound = false
    }

    // Stop the service which will trigger its onDestroy and cleanup
    try {
      stopService(Intent(this, MediaPlaybackService::class.java))
      Log.d(TAG, "Stop service command sent")
    } catch (e: Exception) {
      Log.e(TAG, "Error stopping service", e)
    }

    mediaPlaybackService = null
  }

  /**
   * Manually triggers background playback when the user clicks the background playback button.
   * This works independently of the automaticBackgroundPlayback preference.
   */
  fun triggerBackgroundPlayback() {
    if (fileName.isBlank() || !isReady) {
      Log.w(TAG, "Cannot trigger background playback: video not ready")
      return
    }

    Log.d(TAG, "User triggered background playback")

    // Set flag to enable background playback (same logic as automatic)
    isManualBackgroundPlayback = true

    // Restore system UI before going to background
    restoreSystemUI()

    // Move to background by going to home screen (same behavior as automatic)
    val intent = Intent(Intent.ACTION_MAIN).apply {
      addCategory(Intent.CATEGORY_HOME)
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    startActivity(intent)
  }

  // ==================== PlayerHost ====================
  override val context: Context
    get() = this
  override val windowInsetsController: WindowInsetsControllerCompat
    get() = WindowCompat.getInsetsController(window, window.decorView)
  override val hostWindow: android.view.Window
    get() = window
  override val hostWindowManager: WindowManager
    get() = windowManager
  override val hostContentResolver: android.content.ContentResolver
    get() = contentResolver
  override val audioManager: AudioManager
    get() = getSystemService(AUDIO_SERVICE) as AudioManager
  override var hostRequestedOrientation: Int
    get() = requestedOrientation
    set(value) {
      requestedOrientation = value
    }

  // ==================== Playlist Management ====================

  /**
   * Check if there's a next video in the playlist
   */
  fun hasNext(): Boolean {
    if (playlist.isEmpty()) return false

    // With repeat ALL, there's always a "next" (loops back to beginning)
    if (viewModel.shouldRepeatPlaylist()) return true

    // Use total count if we're doing windowed loading, otherwise use playlist size
    val effectiveSize = if (playlistTotalCount > 0) playlistTotalCount else playlist.size

    return if (viewModel.shuffleEnabled.value) {
      shuffledPosition < shuffledIndices.size - 1
    } else {
      playlistIndex < effectiveSize - 1
    }
  }

  /**
   * Check if there's a previous video in the playlist
   */
  fun hasPrevious(): Boolean {
    if (playlist.isEmpty()) return false

    // With repeat ALL, there's always a "previous" (loops back to end)
    if (viewModel.shouldRepeatPlaylist()) return true

    return if (viewModel.shuffleEnabled.value) {
      shuffledPosition > 0
    } else {
      playlistIndex > 0
    }
  }

  /**
   * Generate shuffled indices for the playlist
   */
  private fun generateShuffledIndices() {
    if (playlist.isEmpty()) return

    // Create a list of all indices except the current one
    val indices = playlist.indices.filter { it != playlistIndex }.toMutableList()
    indices.shuffle()

    // Put current index at the beginning
    shuffledIndices = listOf(playlistIndex) + indices
    shuffledPosition = 0
  }

  /**
   * Called when shuffle is toggled on/off
   */
  fun onShuffleToggled(enabled: Boolean) {
    if (enabled && playlist.isNotEmpty()) {
      generateShuffledIndices()
    } else {
      shuffledIndices = emptyList()
      shuffledPosition = 0
    }
  }

  /**
   * Play the next video in the playlist
   */
  fun playNext() {
    if (app.aryan447.mpvium.utils.media.PlaybackQueueStore.hasPending()) {
      val queued = app.aryan447.mpvium.utils.media.PlaybackQueueStore.drainAll()
      if (playlist.isEmpty()) {
        val currentUri = intent.data
        playlist = if (currentUri != null) listOf(currentUri) + queued else queued
        playlistIndex = 0
      } else {
        val insertAt = (playlistIndex + 1).coerceIn(0, playlist.size)
        playlist = playlist.toMutableList().apply { addAll(insertAt, queued) }
      }
      viewModel.refreshPlaylistItems()
    }
    if (playlist.isEmpty()) return

    // Use total count if we're doing windowed loading, otherwise use playlist size
    val effectiveSize = if (playlistTotalCount > 0) playlistTotalCount else playlist.size

    if (viewModel.shuffleEnabled.value) {
      // Initialize shuffle if not done yet
      if (shuffledIndices.isEmpty()) {
        generateShuffledIndices()
      }

      // Move to next position
      if (shuffledPosition < shuffledIndices.size - 1) {
        shuffledPosition++
        playlistIndex = shuffledIndices[shuffledPosition]
        loadPlaylistItem(playlistIndex)
      } else if (viewModel.shouldRepeatPlaylist()) {
        // At end of shuffled playlist with repeat ALL: regenerate and restart
        generateShuffledIndices()
        shuffledPosition = 0
        playlistIndex = shuffledIndices[0]
        loadPlaylistItem(playlistIndex)
      }
    } else {
      // Normal sequential playback
      if (playlistIndex < effectiveSize - 1) {
        playlistIndex++
        loadPlaylistItem(playlistIndex)
      } else if (viewModel.shouldRepeatPlaylist()) {
        // At end of playlist with repeat ALL: restart from beginning
        playlistIndex = 0
        loadPlaylistItem(0)
      }
    }
  }

  /**
   * Play the previous video in the playlist
   */
  fun playPrevious() {
    if (playlist.isEmpty()) return

    // Use total count if we're doing windowed loading, otherwise use playlist size
    val effectiveSize = if (playlistTotalCount > 0) playlistTotalCount else playlist.size

    if (viewModel.shuffleEnabled.value) {
      // Initialize shuffle if not done yet
      if (shuffledIndices.isEmpty()) {
        generateShuffledIndices()
      }

      // Move to previous position
      if (shuffledPosition > 0) {
        shuffledPosition--
        playlistIndex = shuffledIndices[shuffledPosition]
        loadPlaylistItem(playlistIndex)
      } else if (viewModel.shouldRepeatPlaylist()) {
        // At beginning of shuffled playlist with repeat ALL: go to end
        shuffledPosition = shuffledIndices.size - 1
        playlistIndex = shuffledIndices[shuffledPosition]
        loadPlaylistItem(playlistIndex)
      }
    } else {
      // Normal sequential playback
      if (playlistIndex > 0) {
        playlistIndex--
        loadPlaylistItem(playlistIndex)
      } else if (viewModel.shouldRepeatPlaylist()) {
        // At beginning of playlist with repeat ALL: go to last item
        playlistIndex = effectiveSize - 1
        loadPlaylistItem(playlistIndex)
      }
    }
  }

  /**
   * Load a playlist item by index
   */
  private fun loadPlaylistItem(index: Int) {
    // All items are loaded - just validate index and load directly
    if (index < 0 || index >= playlist.size) {
      Log.e(TAG, "Invalid playlist index: $index (playlist size: ${playlist.size})")
      return
    }
    loadPlaylistItemInternal(index)
  }

  private data class PrewarmedPlaylistItem(
    val index: Int,
    val uri: Uri,
    val fileName: String,
    val mediaIdentifier: String,
  )

  @Volatile
  private var prewarmedNextItem: PrewarmedPlaylistItem? = null
  private var prewarmedForSourceIndex: Int = -1

  private fun prewarmNextPlaylistItemIfNeeded() {
    if (!hasNext() || playlist.isEmpty()) return
    if (prewarmedForSourceIndex == playlistIndex) return
    val nextIdx = resolveNextPlaylistIndex() ?: return
    val nextUri = playlist.getOrNull(nextIdx) ?: return
    prewarmedForSourceIndex = playlistIndex
    lifecycleScope.launch(Dispatchers.IO) {
      runCatching {
        val nextName = getFileNameFromUri(nextUri)
        val nextId = getMediaIdentifierFromUri(nextUri, nextName)
        playbackStateRepository.getVideoDataByTitle(nextId)
        prewarmedNextItem = PrewarmedPlaylistItem(
          index = nextIdx,
          uri = nextUri,
          fileName = nextName,
          mediaIdentifier = nextId,
        )
      }
    }
  }

  private fun resolveNextPlaylistIndex(): Int? {
    if (playlist.isEmpty()) return null
    val effectiveSize = if (playlistTotalCount > 0) playlistTotalCount else playlist.size
    return if (viewModel.shuffleEnabled.value) {
      if (shuffledIndices.isEmpty()) return null
      if (shuffledPosition < shuffledIndices.size - 1) {
        shuffledIndices[shuffledPosition + 1]
      } else if (viewModel.shouldRepeatPlaylist()) {
        shuffledIndices.firstOrNull()
      } else {
        null
      }
    } else {
      if (playlistIndex < effectiveSize - 1) {
        playlistIndex + 1
      } else if (viewModel.shouldRepeatPlaylist()) {
        0
      } else {
        null
      }
    }
  }

  /**
   * Internal method to load a playlist item
   */
  private fun loadPlaylistItemInternal(index: Int) {
    if (index < 0 || index >= playlist.size) {
      Log.e(TAG, "Invalid playlist index: $index (playlist size: ${playlist.size})")
      return
    }

    // Save current video's playback state before switching
    if (fileName.isNotBlank()) {
      saveVideoPlaybackState(fileName)
    }

    val uri = playlist[index]

    // Update playlist index
    playlistIndex = index

    if (YouTubeExtractor.isYouTubeUrl(uri.toString())) {
      prewarmedNextItem = null
      prewarmedForSourceIndex = -1
      loadYouTubePlaylistItem(uri)
      return
    }

    val playableUri = uri.openContentFd(this) ?: uri.toString()

    // Reuse pre-warmed metadata if available for instant transition
    val cached = prewarmedNextItem?.takeIf { it.index == index && it.uri == uri }
    fileName = cached?.fileName ?: getFileNameFromUri(uri)
    mediaIdentifier = cached?.mediaIdentifier ?: getMediaIdentifierFromUri(uri, fileName)
    prewarmedNextItem = null
    prewarmedForSourceIndex = -1

    if (viewModel.isAudioMode.value) {
      viewModel.setAudioMode(
        enabled = true,
        title = fileName,
        artist = viewModel.audioArtist.value,
        album = viewModel.audioAlbum.value,
        artUri = viewModel.audioArtUri.value,
      )
      val curAlbum = viewModel.audioAlbum.value
      val curArtist = viewModel.audioArtist.value
      val curKey = if (curAlbum.isNotBlank() || curArtist.isNotBlank()) LocalAlbum.createId(curAlbum, curArtist) else ""
      if (curKey.isNotBlank()) {
        audioArtworkStore.getFromMemory(curKey, 512)?.let {
          MediaPlaybackService.thumbnail = it
        }
      }
      mediaPlaybackService?.setMediaInfo(
        title = fileName,
        artist = curArtist,
        thumbnail = MediaPlaybackService.thumbnail,
      )
      if (curKey.isNotBlank()) {
        lifecycleScope.launch(Dispatchers.IO) {
          val loaded = audioArtworkStore.loadArtwork(curAlbum, curArtist, albumArtUri = viewModel.audioArtUri.value, maxDimension = 512)
          if (loaded != null) {
            MediaPlaybackService.thumbnail = loaded
            if (serviceBound && mediaPlaybackService != null) {
              mediaPlaybackService?.setMediaInfo(
                title = fileName,
                artist = curArtist,
                thumbnail = loaded,
              )
            }
          }
        }
      }
    }

    // Set HTTP headers (including referer) for network streams
    setHttpHeadersForUri(uri)

    // Update playlist play history if this is a custom playlist
    playlistId?.let { id ->
      lifecycleScope.launch(Dispatchers.IO) {
        val filePath = when (uri.scheme) {
          "file" -> uri.path ?: uri.toString()
          "content" -> {
            contentResolver.query(
              uri,
              arrayOf(MediaStore.MediaColumns.DATA),
              null,
              null,
              null,
            )?.use { cursor ->
              if (cursor.moveToFirst()) {
                val columnIndex = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
                if (columnIndex != -1) cursor.getString(columnIndex) else null
              } else null
            } ?: uri.toString()
          }

          else -> uri.toString()
        }

        runCatching {
          playlistRepository.updatePlayHistory(id, filePath)
          Log.d(TAG, "Updated playlist history for: $filePath in playlist $id")
        }.onFailure { e ->
          Log.e(TAG, "Error updating playlist history", e)
        }
      }
    }

    if (subtitlesPreferences.subtitleScope.get() == SubtitleScope.PER_TITLE && fileName.isNotBlank()) {
      val key = subtitleProfileRepository.resolveKey(fileName, uri.path ?: uri.toString())
      val profile = subtitleProfileRepository.getProfile(key)
      val pos = profile?.subPos ?: subtitlesPreferences.subPos.get()
      val scale = profile?.subScale ?: subtitlesPreferences.subScale.get()
      MpvConfigWriter.setPropertyFloat("sub-scale", scale)
      MpvConfigWriter.setPropertyInt("sub-pos", pos)
      MpvConfigWriter.setPropertyInt("secondary-sub-pos", (pos - 10).coerceIn(0, 110))
    }

    if (isMedia3Engine) {
      currentRawUri = uri
      currentPlayableUri = playableUri
      media3Player.playUri(uri, title = fileName)
      viewModel.refreshPlaylistItems()
      return
    }

    if (app.aryan447.mpvium.utils.media.PipeUrlParser.hasPipeParams(uri.toString()) &&
      decoderPreferences.playbackEngine.get() != PlaybackEngine.MPV
    ) {
      currentRawUri = uri
      currentPlayableUri = playableUri
      startWithMedia3(uri)
      viewModel.refreshPlaylistItems()
      return
    }

    // Load the new video
    // Avoid blocking UI thread while mpv opens network streams (e.g., HLS).
    applyDecoderOptionsBeforeLoadfile()
    applySeekCacheOptionsBeforeLoadfile(playableUri)
    lifecycleScope.launch(Dispatchers.Default) {
      MpvPlayer.mpv.command("loadfile", playableUri)
    }

    // Update media title (this will trigger UI update)
    // Don't force media-title for m3u/m3u8 streams unless we have an explicit EXTINF title
    val hasExplicitM3uTitle = m3uPlaylistTitles.containsKey(uri.toString())
    val isM3U = !hasExplicitM3uTitle && (uri.toString().lowercase().contains(".m3u8") || uri.toString().lowercase().contains(".m3u"))
    if (!isM3U) {
      MpvPlayer.mpv.setPropertyString("force-media-title", fileName)
      viewModel.setMediaTitle(fileName, uri.path ?: uri.toString())
    }

    // Update media session metadata
    lifecycleScope.launch {
      kotlinx.coroutines.delay(100) // Wait for MPV to load the file
      val durationMs = (MpvPlayer.mpv.getPropertyDouble("duration")?.times(1000))?.toLong() ?: 0L
      updateMediaSessionMetadata(
        title = fileName,
        durationMs = durationMs,
      )
      // Refresh playlist items to update the currently playing indicator
      viewModel.refreshPlaylistItems()
    }
  }

  /**
   * Get file name from URI (used for playlist items)
   */
  private fun getFileNameFromUri(uri: Uri): String {
    youTubePlaylistTitles[uri.toString()]?.let { return it }
    m3uPlaylistTitles[uri.toString()]?.let { return it }
    getDisplayNameFromUri(uri)?.let { return it }
    return extractFileNameFromUri(uri)
  }

  /**
   * Get the current video title for controls display.
   * Used as a fallback when MPV hasn't set the media-title property yet.
   * For m3u/m3u8 streams, returns the raw media-title from MPV instead of parsing.
   */
  fun getTitleForControls(): String {
    // For m3u/m3u8 streams, use MPV's raw media-title directly
    if (isCurrentStreamM3U()) {
      val rawTitle = MpvPlayer.mpv.getPropertyString("media-title")
      if (!rawTitle.isNullOrBlank()) {
        return rawTitle
      }
    }
    return fileName
  }

  /**
   * Check if the currently playing media is an m3u or m3u8 stream.
   * Checks both the intent URI and the current playlist item if playing from a playlist.
   */
  private fun isCurrentStreamM3U(): Boolean {
    // First check the intent URI
    val uri = extractUriFromIntent(intent)
    if (uri != null && isUriM3U(uri)) {
      return true
    }

    // Also check the current playlist item if playing from a playlist
    if (playlist.isNotEmpty() && playlistIndex >= 0 && playlistIndex < playlist.size) {
      return isUriM3U(playlist[playlistIndex])
    }

    return false
  }

  /**
   * Check if a specific URI is an m3u or m3u8 file/stream.
   */
  private fun isUriM3U(uri: Uri): Boolean {
    val lowerUrl = uri.toString().lowercase()
    return lowerUrl.contains(".m3u8") || lowerUrl.contains(".m3u") ||
      lowerUrl.endsWith(".m3u8") || lowerUrl.endsWith(".m3u")
  }

  /**
   * Save recently played for a specific URI
   */
  private suspend fun saveRecentlyPlayedForUri(
    uri: Uri,
    name: String,
  ) {
    runCatching {
      val networkFilePath = uri.getQueryParameter("network_path")
        ?: (if (uri == extractUriFromIntent(intent)) intent.getStringExtra("network_file_path") else null)

      val filePath =
        if (networkFilePath != null) {
          networkFilePath
        } else {
          when (uri.scheme) {
            "file" -> {
              uri.path ?: uri.toString()
            }

            "content" -> {
              contentResolver
                .query(
                  uri,
                  arrayOf(MediaStore.MediaColumns.DATA),
                  null,
                  null,
                  null,
                )?.use { cursor ->
                  if (cursor.moveToFirst()) {
                    val columnIndex = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
                    if (columnIndex != -1) cursor.getString(columnIndex) else null
                  } else {
                    null
                  }
                } ?: uri.toString()
            }

            else -> {
              uri.toString()
            }
          }
        }

      // Get parsed video title from MPV
      val videoTitle = runCatching {
        MpvPlayer.mpv.getPropertyString("media-title")
      }.getOrNull()?.takeIf { it.isNotBlank() && it != name }

      // Get duration and file size from MPV
      val duration = runCatching {
        (MpvPlayer.mpv.getPropertyDouble("duration") ?: 0.0).times(1000).toLong()
      }.getOrDefault(0L)

      val fileSize = runCatching {
        // Try multiple properties to get file size
        MpvPlayer.mpv.getPropertyDouble("file-size")?.toLong()
          ?: MpvPlayer.mpv.getPropertyDouble("stream-end")?.toLong()
          ?: 0L
      }.getOrDefault(0L)

      // Get video resolution from MPV
      val width = runCatching {
        MpvPlayer.mpv.getPropertyInt("width") ?: MpvPlayer.mpv.getPropertyInt("video-params/w") ?: 0
      }.getOrDefault(0)

      val height = runCatching {
        MpvPlayer.mpv.getPropertyInt("height") ?: MpvPlayer.mpv.getPropertyInt("video-params/h") ?: 0
      }.getOrDefault(0)

      RecentlyPlayedOps.addRecentlyPlayed(
        filePath = filePath,
        fileName = name,
        videoTitle = videoTitle,
        duration = duration,
        fileSize = fileSize,
        width = width,
        height = height,
        launchSource = "playlist",
        playlistId = playlistId,
      )

      Log.d(TAG, "Saved recently played (playlist): $filePath")
      Log.d(TAG, "  - fileName: $name")
      Log.d(TAG, "  - videoTitle: $videoTitle")
      Log.d(TAG, "  - duration: ${duration}ms")
      Log.d(TAG, "  - size: ${fileSize}B")
      Log.d(TAG, "  - resolution: ${width}x${height}")
      Log.d(TAG, "  - playlistId: $playlistId")
    }.onFailure { e ->
      Log.e(TAG, "Error saving recently played for playlist item", e)
    }
  }

  /**
   * Generate a unique identifier for this media for playback state/history.
   *
   * For local/offline files, uses fileName (display name or path).
   * For network streams via proxy (SMB/WebDAV/FTP), uses the stable network file path from intent extras.
   * For other network URIs (http/https/rtmp/etc.), uses a hash of the URI string to distinguish different streams.
   */
  private fun getMediaIdentifier(intent: Intent, fileName: String): String {
    // Check if this is a network file played via proxy (SMB/WebDAV/FTP)
    // Use the stable network file path instead of the temporary proxy URL
    val networkFilePath = intent.getStringExtra("network_file_path")
      ?: intent.data?.getQueryParameter("network_path")
    val networkConnectionId = intent.getLongExtra("network_connection_id", -1L).takeIf { it != -1L }
      ?: intent.data?.getQueryParameter("connection_id")?.toLongOrNull() ?: -1L

    if (networkFilePath != null && networkConnectionId != -1L) {
      // For network files via proxy: use connection ID + file path for stable identifier
      val identifier = "network_${networkConnectionId}_${networkFilePath.hashCode()}"
      Log.d(
        TAG,
        "Using network file identifier: $identifier (connection: $networkConnectionId, path: $networkFilePath)",
      )
      return identifier
    }

    val uri = extractUriFromIntent(intent)
    return if (uri != null && (uri.scheme?.startsWith("http") == true || uri.scheme == "rtmp" || uri.scheme == "ftp" || uri.scheme == "rtsp" || uri.scheme == "mms")) {
      // For remote protocols: hash the URI so position is per-episode or per-stream.
      "${fileName}_${uri.toString().hashCode()}"
    } else {
      // For local/file uris and unknown: just use fileName.
      fileName
    }
  }

  /**
   * Generate a unique identifier for this media from a URI and name.
   *
   * For local/offline files, uses fileName (display name or path).
   * For network URIs (http/https/rtmp/etc.), uses a hash of the URI string to distinguish different streams.
   */
  private fun getMediaIdentifierFromUri(uri: Uri, fileName: String): String {
    val networkFilePath = uri.getQueryParameter("network_path")
    val networkConnectionId = uri.getQueryParameter("connection_id")?.toLongOrNull()
    if (networkFilePath != null && networkConnectionId != null && networkConnectionId != -1L) {
      val identifier = "network_${networkConnectionId}_${networkFilePath.hashCode()}"
      Log.d(
        TAG,
        "Using network file identifier from URI: $identifier (connection: $networkConnectionId, path: $networkFilePath)",
      )
      return identifier
    }

    return if (uri.scheme?.startsWith("http") == true || uri.scheme == "rtmp" || uri.scheme == "ftp" || uri.scheme == "rtsp" || uri.scheme == "mms") {
      "${fileName}_${uri.toString().hashCode()}"
    } else {
      fileName
    }
  }

  /**
   * Applies decoder preferences (HW/SW) to MPV before loading a video file on TV devices.
   * This guarantees that any changes made in Settings or previously are
   * strictly applied to the player instance, even when PlayerActivity is reused
   * via singleTask / onNewIntent. Non-TV devices preserve their standard behavior.
   */
  internal fun applyDecoderOptionsBeforeLoadfile() {
    if (!app.aryan447.mpvium.utils.DeviceUtils.isTv(this)) return
    val configuredDecoder = decoderPreferences.effectiveDefaultDecoder(app.aryan447.mpvium.utils.DeviceUtils.isTv(this))
    if (configuredDecoder == Decoder.SW) {
      MpvPlayer.mpv.setOptionString("hwdec", "no")
      MpvPlayer.mpv.setPropertyString("hwdec", "no")
      MpvPlayer.mpv.setPropertyString("hwdec-codecs", "")
    } else {
      MpvPlayer.mpv.setOptionString("hwdec", configuredDecoder.defaultHwdec)
      MpvPlayer.mpv.setPropertyString("hwdec", configuredDecoder.defaultHwdec)
      MpvPlayer.mpv.setPropertyString("hwdec-codecs", "all")
    }
    Log.i(TAG, "Applied TV decoder options before loadfile: ${configuredDecoder.name} (hwdec=${configuredDecoder.defaultHwdec})")
  }

  internal fun applyDecoder(decoder: Decoder) {
    if (app.aryan447.mpvium.utils.DeviceUtils.isTv(this)) {
      decoderPreferences.defaultDecoder.set(decoder)
      if (decoder == Decoder.SW) {
        MpvPlayer.mpv.setPropertyString("hwdec", "no")
        MpvPlayer.mpv.setPropertyString("hwdec-codecs", "")
      } else {
        MpvPlayer.mpv.setPropertyString("hwdec", decoder.value)
        MpvPlayer.mpv.setPropertyString("hwdec-codecs", "all")
      }
      // Re-initialize video track to drop MediaCodec and immediately bind FFmpeg software decoder (or vice-versa)
      val currentVid = MpvPlayer.mpv.getPropertyInt("vid") ?: 1
      if (currentVid > 0) {
        MpvPlayer.mpv.setPropertyString("vid", "no")
        MpvPlayer.mpv.setPropertyInt("vid", currentVid)
      }
      Log.i(TAG, "Switched TV decoder to ${decoder.name} (hwdec=${decoder.value}) and reloaded video track $currentVid")
    } else {
      MpvPlayer.mpv.setPropertyString("hwdec", decoder.value)
    }
  }

  private fun syncDecoderPreferenceIfChanged() {
    if (!app.aryan447.mpvium.utils.DeviceUtils.isTv(this) || !mpvInitialized || !isReady) return
    val configured = decoderPreferences.effectiveDefaultDecoder(isTv = true)
    val currentHwdec = MpvPlayer.mpv.getPropertyString("hwdec")
    val targetHwdec = if (configured == Decoder.SW) "no" else configured.defaultHwdec
    if (currentHwdec != targetHwdec) {
      Log.i(TAG, "Syncing TV decoder preference onResume: current=$currentHwdec -> target=$targetHwdec")
      applyDecoder(configured)
    }
  }

  private fun applySeekCacheOptionsBeforeLoadfile(uriString: String) {
    if (!advancedPreferences.leanSeekCache.get()) return

    val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val memoryClass = activityManager?.memoryClass ?: 256
    val isLowRam = activityManager?.isLowRamDevice ?: false

    val uri = runCatching { Uri.parse(uriString) }.getOrNull()
    val scheme = uri?.scheme?.lowercase() ?: ""
    val isNetwork = scheme.startsWith("http") || scheme == "rtmp" || scheme == "ftp" ||
      scheme == "rtsp" || scheme == "smb" || scheme == "dav" || scheme == "webdav"

    val fileSizeBytes = if (!isNetwork && scheme == "file") {
      runCatching { File(uri?.path ?: "").length() }.getOrNull()?.takeIf { it > 0 }
    } else {
      null
    }

    val profile = SeekCacheResolver.resolve(
      SeekCacheResolver.Input(
        memoryClassMb = memoryClass,
        isLowRamDevice = isLowRam,
        sourceType = if (isNetwork) SeekCacheResolver.SourceType.Network else SeekCacheResolver.SourceType.Local,
        fileSizeBytes = fileSizeBytes,
      ),
    )

    MpvConfigWriter.setOptionString("demuxer-max-bytes", "${profile.demuxerMaxBytes}")
    MpvConfigWriter.setOptionString("demuxer-max-back-bytes", "${profile.demuxerMaxBackBytes}")
    MpvConfigWriter.setOptionString("demuxer-readahead-secs", "${profile.demuxerReadaheadSecs.roundToInt()}")
    MpvConfigWriter.setOptionString("cache-secs", "${profile.cacheSecs.roundToInt()}")
    MpvConfigWriter.setOptionString("stream-buffer-size", "${profile.streamBufferSize}")

    runCatching {
      MpvConfigWriter.setPropertyLong("demuxer-max-bytes", profile.demuxerMaxBytes)
      MpvConfigWriter.setPropertyLong("demuxer-max-back-bytes", profile.demuxerMaxBackBytes)
      MpvConfigWriter.setPropertyDouble("demuxer-readahead-secs", profile.demuxerReadaheadSecs)
      MpvConfigWriter.setPropertyDouble("cache-secs", profile.cacheSecs)
    }

    if (advancedPreferences.verboseLogging.get()) {
      Log.i(
        TAG,
        "SeekCache: source=${profile.sourceType}, forward=${profile.demuxerMaxBytes / (1024 * 1024)}MB, " +
          "back=${profile.demuxerMaxBackBytes / (1024 * 1024)}MB, readahead=${profile.demuxerReadaheadSecs.roundToInt()}s, " +
          "cache-secs=${profile.cacheSecs.roundToInt()}s, safeBudget=${profile.safeCombinedBudgetBytes / (1024 * 1024)}MB",
      )
    }
  }

  private fun generatePlaylistFromFolder(currentPath: String) {
    lifecycleScope.launch(Dispatchers.IO) {
      runCatching {
        val currentFile = File(currentPath)
        if (!currentFile.exists()) return@runCatching

        val launchSource = intent.getStringExtra("launch_source") ?: ""
        val isSeriesLaunch = launchSource == "speed_binge_resume" ||
          launchSource == "series_detail_play" ||
          launchSource == "series_episode_click"

        if (isSeriesLaunch) {
          val library = libraryIndexRepository.library.value ?: libraryIndexRepository.getLibrary()
          val normalizedCurrentPath = currentFile.absolutePath
          val matchingSeries = library.series.firstOrNull { series ->
            series.seasons.values.flatten().any { ep ->
              ep.video.path == currentPath || ep.video.path == normalizedCurrentPath
            }
          }
          if (matchingSeries != null) {
            val allEpisodes = matchingSeries.seasons.values.flatten()
            if (allEpisodes.size > 1) {
              val seriesPlaylist = allEpisodes.map { ep ->
                val epFile = File(ep.video.path)
                if (epFile.exists()) epFile.toUri() else ep.video.uri
              }
              val seriesIndex = allEpisodes.indexOfFirst { ep ->
                ep.video.path == currentPath || ep.video.path == normalizedCurrentPath
              }
              if (seriesIndex != -1) {
                withContext(Dispatchers.Main) {
                  playlist = seriesPlaylist
                  playlistIndex = seriesIndex
                  Log.d(TAG, "Auto-playlist generated from series '${matchingSeries.title}': ${playlist.size} episodes")
                  if (viewModel.shuffleEnabled.value) {
                    onShuffleToggled(true)
                  }
                }
                return@runCatching
              }
            }
            return@runCatching
          }
        }

        val parentFolder = currentFile.parentFile ?: return@runCatching

        val videoExtensions = FileTypeUtils.VIDEO_EXTENSIONS

        val files = parentFolder.listFiles { file ->
          file.isFile &&
            FileTypeUtils.isVideoFile(file) &&
            !FileFilterUtils.shouldSkipFile(file)
        } ?: return@runCatching

        val siblingFiles = if (launchSource == "video_list" || launchSource == "recently_played_button" || launchSource == "first_video_button") {
          val videoSortType = browserPreferences.videoSortType.get()
          val videoSortOrder = browserPreferences.videoSortOrder.get()
          val bucketId = parentFolder.absolutePath.replace("\\", "/")
          val videosInFolder =
            app.aryan447.mpvium.repository.MediaFileRepository.getVideosForBuckets(
              context,
              setOf(bucketId)
            )
          val sortedVideos = app.aryan447.mpvium.utils.sort.SortUtils.sortVideos(videosInFolder, videoSortType, videoSortOrder)
          sortedVideos.mapNotNull { video -> files.find { it.absolutePath == video.path } }
        } else {
          files.sortedWith { f1, f2 -> app.aryan447.mpvium.utils.sort.SortUtils.NaturalOrderComparator.DEFAULT.compare(f1.name, f2.name) }
        }

        if (siblingFiles.size <= 1) return@runCatching

        val newPlaylist = siblingFiles.map { it.toUri() }

        val newIndex = siblingFiles.indexOfFirst { it.absolutePath == currentFile.absolutePath }

        if (newIndex != -1) {
          withContext(Dispatchers.Main) {
            playlist = newPlaylist
            playlistIndex = newIndex
            Log.d(TAG, "Auto-playlist generated: ${playlist.size} videos")
            // Re-initialize shuffle now that playlist is available
            if (viewModel.shuffleEnabled.value) {
              onShuffleToggled(true)
            }
          }
        }
      }.onFailure { e ->
        Log.e(TAG, "Failed to auto-generate playlist", e)
      }
    }
  }

  private fun isLocalPlaylistUri(uri: Uri?): Boolean {
    if (uri == null) return false
    val scheme = uri.scheme?.lowercase()
    if (scheme != null && scheme != "file" && scheme != "content") return false
    if (FileTypeUtils.isPlaylistFileName(fileName) || FileTypeUtils.isPlaylistFileName(uri.toString())) {
      return true
    }
    val mime = intent.type?.lowercase()
    return mime in setOf(
      "audio/x-mpegurl",
      "application/x-mpegurl",
      "audio/mpegurl",
      "application/vnd.apple.mpegurl",
    )
  }

  private fun loadLocalM3UAndPlay(
    playlistUri: Uri,
    fallbackUri: String,
    isAudioMode: Boolean,
  ) {
    lifecycleScope.launch {
      val parsed = withContext(Dispatchers.IO) {
        runCatching {
          val content = contentResolver.openInputStream(playlistUri)?.use { input ->
            input.bufferedReader(Charsets.UTF_8).readText()
          } ?: return@runCatching null
          if (app.aryan447.mpvium.utils.media.M3UParser.isHlsManifest(content)) {
            return@runCatching null
          }
          app.aryan447.mpvium.utils.media.M3UParser.parseContent(content, fileName.ifBlank { playlistUri.toString() })
        }.getOrNull()
      }

      if (isFinishing || isDestroyed) return@launch

      if (parsed is app.aryan447.mpvium.utils.media.M3UParseResult.Success && parsed.items.isNotEmpty()) {
        isM3uPlaylist = true
        m3uPlaylistTitles.clear()
        parsed.items.forEach { item ->
          item.title?.takeIf { it.isNotBlank() }?.let { title ->
            m3uPlaylistTitles[item.url] = title
          }
        }
        val uris = parsed.items.map { it.url.toUri() }
        playlist = uris
        playlistIndex = 0
        playlistTotalCount = uris.size

        val firstUri = uris[0]
        val firstPlayable = firstUri.openContentFd(this@PlayerActivity) ?: firstUri.toString()
        currentRawUri = firstUri
        currentPlayableUri = firstPlayable
        fileName = getFileNameFromUri(firstUri)
        mediaIdentifier = getMediaIdentifierFromUri(firstUri, fileName)
        viewModel.setMediaTitle(fileName, firstUri.toString())
        viewModel.refreshPlaylistItems()
        if (viewModel.shuffleEnabled.value) {
          onShuffleToggled(true)
        }
        startStandardPlayback(uri = firstPlayable, rawIntentUri = firstUri, isAudioMode = isAudioMode)
      } else {
        startStandardPlayback(uri = fallbackUri, rawIntentUri = playlistUri, isAudioMode = isAudioMode)
      }
    }
  }

  private fun startStandardPlayback(
    uri: String,
    rawIntentUri: Uri?,
    isAudioMode: Boolean,
  ) {
    youtubeResolveJob?.cancel()
    pendingYouTubeAudioUrl = null
    isCurrentStreamYouTube = false
    currentYouTubeUrl = null
    pendingYouTubeResumePaused = null
    viewModel.updateStreamSourceState(
      isYouTube = false,
      isNetwork = HttpUtils.isNetworkStream(Uri.parse(uri)),
    )

    val configuredEngine = decoderPreferences.playbackEngine.get()
    val hasPipeParams = app.aryan447.mpvium.utils.media.PipeUrlParser.hasPipeParams(rawIntentUri?.toString() ?: uri)
    val extraDv = intent.getBooleanExtra("is_dolby_vision", false)
    when {
      isAudioMode || configuredEngine == PlaybackEngine.MPV -> {
        startWithMpv(uri)
      }
      configuredEngine == PlaybackEngine.Media3 ||
        (configuredEngine == PlaybackEngine.Auto && (extraDv || hasPipeParams)) -> {
        startWithMedia3(rawIntentUri ?: Uri.parse(uri))
      }
      else -> {
        // PlaybackEngine.Auto: probe for Dolby Vision before selecting the engine
        val probeUri = rawIntentUri ?: Uri.parse(uri)
        lifecycleScope.launch {
          val isDv = DolbyVisionDetector.isDolbyVision(
            this@PlayerActivity,
            probeUri,
            pendingMedia3Headers.takeIf { it.isNotEmpty() },
          )
          if (isFinishing || isDestroyed) return@launch
          if (isDv) {
            startWithMedia3(probeUri)
          } else {
            startWithMpv(uri)
          }
        }
      }
    }
  }

  /**
   * Check if the current playlist is an M3U playlist (sourced from database).
   */
  fun isCurrentPlaylistM3U(): Boolean = isM3uPlaylist

  /**
   * Check if the current playlist was built from a YouTube playlist link.
   */
  fun isCurrentPlaylistYouTube(): Boolean = isYouTubePlaylist


  companion object {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lastSavedPositions = ConcurrentHashMap<String, Int>()

    @Volatile
    internal var onTaskRemovedCheckpoint: (() -> Unit)? = null

    /**
     * Intent action used to return playback result data to the calling activity.
     */
    private const val RESULT_INTENT = "app.aryan447.mpvium.ui.player.PlayerActivity.result"

    /**
     * Constant for "brightness not set".
     */
    private const val BRIGHTNESS_NOT_SET = -1f

    /**
     * Constant used when playback position is not set.
     */
    private const val POSITION_NOT_SET = 0

    /**
     * Maximum volume for MPV in percent.
     */
    private const val MAX_MPV_VOLUME = 100

    /**
     * Milliseconds-to-seconds conversion factor.
     */
    private const val MILLISECONDS_TO_SECONDS = 1000

    /**
     * Factor to divide subtitle and audio delays to convert from ms to seconds.
     */
    private const val DELAY_DIVISOR = 1000.0

    /**
     * Default playback speed (1.0 = normal).
     */
    private const val DEFAULT_PLAYBACK_SPEED = 1.0

    /**
     * Default subtitle speed (1.0 = normal).
     */
    private const val DEFAULT_SUB_SPEED = 1.0

    /**
     * General tag for logging from PlayerActivity.
     */
    const val TAG = "mpvium"
  }
}
