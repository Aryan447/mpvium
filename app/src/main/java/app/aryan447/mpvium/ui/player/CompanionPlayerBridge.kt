package app.aryan447.mpvium.ui.player

import app.aryan447.mpvium.domain.anime4k.Anime4KManager
import app.aryan447.mpvium.domain.companion.CompanionChapterInfo
import app.aryan447.mpvium.domain.companion.CompanionCommand
import app.aryan447.mpvium.domain.companion.CompanionChapterInfo
import app.aryan447.mpvium.domain.companion.CompanionCommandResult
import app.aryan447.mpvium.domain.companion.CompanionManager
import app.aryan447.mpvium.domain.companion.CompanionMediaInfoSummary
import app.aryan447.mpvium.domain.companion.CompanionPlaybackState
import app.aryan447.mpvium.domain.companion.CompanionQueueItem
import app.aryan447.mpvium.domain.companion.CompanionTrackInfo
import app.aryan447.mpvium.preferences.DecoderPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Bridges an active [PlayerViewModel] session with [CompanionManager] so a paired phone
 * can observe live playback state, tracks, MediaInfo, and execute remote commands.
 */
class CompanionPlayerBridge(
  private val viewModel: PlayerViewModel,
  private val host: PlayerHost,
  private val scope: CoroutineScope,
  private val companionManager: CompanionManager,
  private val decoderPreferences: DecoderPreferences,
  private val anime4kManager: Anime4KManager,
) : CompanionManager.CompanionHostController {

  private var publishJob: Job? = null
  private var sleepTimerJob: Job? = null
  private val queue = mutableListOf<CompanionQueueItem>()
  private var activeTitle: String = ""
  private var activeSubtitle: String = ""
  private var activeMediaId: String = ""
  private var activeStreamUrl: String = ""
  private var privateAudioActive: Boolean = false
  @Volatile
  private var sleepTimerRemainingSec: Int = 0

  fun attach() {
    companionManager.registerHostController(this)
    publishJob?.cancel()
    publishJob = scope.launch(Dispatchers.IO) {
      while (isActive) {
        if (companionManager.isRunning.value && MpvPlayer.isReady) {
          runCatching { companionManager.updateHostPlaybackState(buildPlaybackState()) }
        }
        delay(900)
      }
    }
  }

  fun updateActiveMediaMeta(
    title: String,
    subtitle: String = "",
    mediaId: String = "",
    streamUrl: String = "",
  ) {
    activeTitle = title
    activeSubtitle = subtitle
    activeMediaId = mediaId
    activeStreamUrl = streamUrl
    if (companionManager.isRunning.value && MpvPlayer.isReady) {
      scope.launch(Dispatchers.IO) {
        runCatching { companionManager.updateHostPlaybackState(buildPlaybackState()) }
      }
    }
  }

  fun detach() {
    publishJob?.cancel()
    publishJob = null
    sleepTimerJob?.cancel()
    sleepTimerJob = null
    sleepTimerRemainingSec = 0
    companionManager.unregisterHostController(this)
  }

  override fun executeCompanionCommand(command: CompanionCommand): CompanionCommandResult {
    if (!MpvPlayer.isReady) {
      return CompanionCommandResult(success = false, message = "Player not ready")
    }

    scope.launch(Dispatchers.Main) {
      when (command.action) {
        CompanionCommand.ACTION_PLAY_PAUSE -> viewModel.pauseUnpause()
        CompanionCommand.ACTION_PLAY -> MpvPlayer.mpv.setPropertyBoolean("pause", false)
        CompanionCommand.ACTION_PAUSE -> MpvPlayer.mpv.setPropertyBoolean("pause", true)
        CompanionCommand.ACTION_SEEK_TO -> {
          val sec = command.intValue ?: command.doubleValue?.toInt() ?: 0
          viewModel.seekTo(sec, exact = true)
        }
        CompanionCommand.ACTION_SEEK_BY -> {
          val offset = command.intValue ?: 0
          viewModel.seekBy(offset)
        }
        CompanionCommand.ACTION_NEXT -> viewModel.playNext()
        CompanionCommand.ACTION_PREVIOUS -> viewModel.playPrevious()
        CompanionCommand.ACTION_SET_VOLUME -> {
          val vol = (command.intValue ?: 50).coerceIn(0, viewModel.maxVolume)
          viewModel.changeVolumeTo(vol)
        }
        CompanionCommand.ACTION_TOGGLE_MUTE -> {
          val currentlyMuted = MpvPlayer.mpv.getPropertyBoolean("mute") ?: false
          MpvPlayer.mpv.setPropertyBoolean("mute", !currentlyMuted)
        }
        CompanionCommand.ACTION_SET_SPEED -> {
          val speed = (command.floatValue ?: 1.0f).coerceIn(0.25f, 4.0f)
          MpvPlayer.mpv.setPropertyDouble("speed", speed.toDouble())
        }
        CompanionCommand.ACTION_SET_AUDIO_TRACK -> {
          val id = command.intValue ?: 1
          if (id < 0) {
            MpvPlayer.mpv.setPropertyString("aid", "no")
          } else {
            MpvPlayer.mpv.setPropertyInt("aid", id)
          }
        }
        CompanionCommand.ACTION_SET_SUB_TRACK -> {
          val id = command.intValue ?: -1
          if (id < 0) {
            MpvPlayer.mpv.setPropertyString("sid", "no")
          } else {
            MpvPlayer.mpv.setPropertyInt("sid", id)
          }
        }
        CompanionCommand.ACTION_SET_SUB_DELAY -> {
          val delay = command.doubleValue ?: 0.0
          MpvPlayer.mpv.setPropertyDouble("sub-delay", delay)
        }
        CompanionCommand.ACTION_LOAD_SUBTITLE_URL -> {
          val url = command.stringValue?.takeIf { it.isNotBlank() } ?: return@launch
          MpvPlayer.mpv.command("sub-add", url, "select")
        }
        CompanionCommand.ACTION_SET_ANIME4K -> {
          val modeStr = command.stringValue ?: "OFF"
          val qualityStr = command.extraValue ?: decoderPreferences.anime4kQuality.get()
          val mode = runCatching { Anime4KManager.Mode.valueOf(modeStr) }.getOrDefault(Anime4KManager.Mode.OFF)
          val quality = runCatching { Anime4KManager.Quality.valueOf(qualityStr) }.getOrDefault(Anime4KManager.Quality.BALANCED)
          decoderPreferences.anime4kMode.set(mode.name)
          decoderPreferences.anime4kQuality.set(quality.name)
          decoderPreferences.enableAnime4K.set(mode != Anime4KManager.Mode.OFF)
          if (mode == Anime4KManager.Mode.OFF) {
            MpvPlayer.mpv.setPropertyString("glsl-shaders", "")
          } else if (anime4kManager.initialize()) {
            val chain = anime4kManager.getShaderChain(mode, quality)
            MpvPlayer.mpv.setPropertyString("glsl-shaders", chain)
          }
        }
        CompanionCommand.ACTION_SET_ASPECT -> {
          val aspect = runCatching { VideoAspect.valueOf(command.stringValue ?: "") }
            .getOrDefault(VideoAspect.Fit)
          viewModel.changeVideoAspect(aspect, showUpdate = true)
        }
        CompanionCommand.ACTION_SKIP_INTRO -> viewModel.skipIntro()
        CompanionCommand.ACTION_QUEUE_ADD -> {
          val title = command.extraValue ?: "Queued Video"
          val url = command.stringValue ?: ""
          if (url.isNotBlank()) {
            queue.add(
              CompanionQueueItem(
                id = System.currentTimeMillis().toString(),
                title = title,
                streamUrl = url,
                isFromPeer = true,
              ),
            )
          }
        }
        CompanionCommand.ACTION_QUEUE_CLEAR -> queue.clear()
        CompanionCommand.ACTION_PRIVATE_AUDIO_START -> {
          privateAudioActive = true
          MpvPlayer.mpv.setPropertyBoolean("mute", true)
        }
        CompanionCommand.ACTION_PRIVATE_AUDIO_STOP -> {
          privateAudioActive = false
          MpvPlayer.mpv.setPropertyBoolean("mute", false)
        }
        CompanionCommand.ACTION_STOP_PLAYBACK -> {
          MpvPlayer.mpv.command("stop")
        }
        CompanionCommand.ACTION_JUMP_CHAPTER -> {
          val index = command.intValue ?: 0
          MpvPlayer.mpv.setPropertyInt("chapter", index)
        }
        CompanionCommand.ACTION_SET_SLEEP_TIMER -> {
          val minutes = command.intValue ?: 0
          startOrCancelSleepTimer(minutes)
        }
      }
      companionManager.updateHostPlaybackState(buildPlaybackState())
    }
    return CompanionCommandResult(success = true)
  }

  private fun buildPlaybackState(): CompanionPlaybackState {
    val mpv = MpvPlayer.mpv
    val isPaused = mpv.getPropertyBoolean("pause") ?: true
    val pos = mpv.getPropertyDouble("time-pos") ?: 0.0
    val dur = mpv.getPropertyDouble("duration") ?: 0.0
    val speed = (mpv.getPropertyDouble("speed") ?: 1.0).toFloat()
    val isMuted = mpv.getPropertyBoolean("mute") ?: false
    val subDelay = mpv.getPropertyDouble("sub-delay") ?: 0.0
    val mediaTitle = mpv.getPropertyString("media-title")?.takeIf { it.isNotBlank() } ?: activeTitle
    val path = mpv.getPropertyString("path").orEmpty()

    val audioList = viewModel.audioTracks.value.map { track ->
      CompanionTrackInfo(
        id = track.id,
        title = track.title?.takeIf { it.isNotBlank() } ?: "Audio ${track.id}",
        lang = track.lang.orEmpty(),
        codec = track.codec.orEmpty(),
        isSelected = track.selected ?: false,
        isDefault = track.default ?: false,
        isExternal = track.external ?: false,
      )
    }

    val subList = viewModel.subtitleTracks.value.map { track ->
      CompanionTrackInfo(
        id = track.id,
        title = track.title?.takeIf { it.isNotBlank() } ?: "Subtitle ${track.id}",
        lang = track.lang.orEmpty(),
        codec = track.codec.orEmpty(),
        isSelected = track.selected ?: false,
        isDefault = track.default ?: false,
        isExternal = track.external ?: false,
      )
    }

    val w = mpv.getPropertyInt("video-params/w") ?: 0
    val h = mpv.getPropertyInt("video-params/h") ?: 0
    val vCodec = mpv.getPropertyString("video-format").orEmpty()
    val aCodec = mpv.getPropertyString("audio-codec-name").orEmpty()
    val aChannels = mpv.getPropertyString("audio-params/channel-count").orEmpty()
    val primaries = mpv.getPropertyString("video-params/primaries").orEmpty()
    val gamma = mpv.getPropertyString("video-params/gamma").orEmpty()
    val fpsVal = mpv.getPropertyDouble("container-fps") ?: 0.0
    val bitrateBps = mpv.getPropertyDouble("video-bitrate") ?: 0.0

    val hdrLabel = when {
      gamma.contains("pq", ignoreCase = true) || gamma.contains("st2084", ignoreCase = true) -> "HDR10 / PQ"
      gamma.contains("hlg", ignoreCase = true) -> "HLG"
      primaries.contains("bt.2020", ignoreCase = true) -> "BT.2020"
      else -> "SDR"
    }

    val mediaInfo = if (w > 0 && h > 0) {
      CompanionMediaInfoSummary(
        resolution = "${w}×${h}",
        videoCodec = vCodec.uppercase(Locale.US),
        audioCodec = aCodec.uppercase(Locale.US),
        audioChannels = if (aChannels.isNotBlank()) "${aChannels}ch" else "",
        hdrFormat = hdrLabel,
        container = path.substringAfterLast('.', "").uppercase(Locale.US).take(6),
        bitrate = if (bitrateBps > 0) String.format(Locale.US, "%.1f Mbps", bitrateBps / 1_000_000.0) else "",
        fps = if (fpsVal > 0) String.format(Locale.US, "%.2f fps", fpsVal) else "",
      )
    } else {
      null
    }

    return CompanionPlaybackState(
      isPlaying = !isPaused && dur > 0.0,
      isPaused = isPaused,
      hasActiveMedia = dur > 0.0 || mediaTitle.isNotBlank(),
      mediaId = activeMediaId,
      title = mediaTitle,
      subtitle = activeSubtitle,
      positionSec = pos,
      durationSec = dur,
      volume = viewModel.currentVolume.value,
      maxVolume = viewModel.maxVolume,
      isMuted = isMuted,
      speed = speed,
      subDelaySec = subDelay,
      anime4kMode = decoderPreferences.anime4kMode.get(),
      anime4kQuality = decoderPreferences.anime4kQuality.get(),
      aspectMode = "Fit",
      audioTracks = audioList,
      subtitleTracks = subList,
      mediaInfo = mediaInfo,
      queue = queue.toList(),
      chapters = viewModel.chapters.value.mapIndexed { idx, seg ->
        CompanionChapterInfo(
          index = idx,
          title = seg.name,
          timeSec = seg.start.toDouble(),
        )
      },
      sleepTimerRemainingSec = sleepTimerRemainingSec,
      privateAudioActive = privateAudioActive,
      activeStreamUrl = activeStreamUrl.ifBlank { path },
    )
  }

  private fun startOrCancelSleepTimer(minutes: Int) {
    sleepTimerJob?.cancel()
    sleepTimerJob = null
    if (minutes == 0) {
      sleepTimerRemainingSec = 0
      return
    }
    if (minutes < 0) {
      sleepTimerRemainingSec = -1
      sleepTimerJob = scope.launch(Dispatchers.Main) {
        while (MpvPlayer.isReady) {
          val pos = MpvPlayer.mpv.getPropertyDouble("time-pos") ?: 0.0
          val dur = MpvPlayer.mpv.getPropertyDouble("duration") ?: 0.0
          if (dur > 10.0 && pos >= dur - 1.5) {
            MpvPlayer.mpv.setPropertyBoolean("pause", true)
            sleepTimerRemainingSec = 0
            break
          }
          delay(1000)
        }
      }
      return
    }
    sleepTimerRemainingSec = minutes * 60
    sleepTimerJob = scope.launch(Dispatchers.Main) {
      while (sleepTimerRemainingSec > 0) {
        delay(1000)
        sleepTimerRemainingSec -= 1
      }
      if (MpvPlayer.isReady) {
        MpvPlayer.mpv.setPropertyBoolean("pause", true)
      }
      sleepTimerRemainingSec = 0
    }
  }
}
