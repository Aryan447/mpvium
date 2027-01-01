package app.aryan447.mpvium.ui.player.controls

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.aryan447.mpvium.preferences.preference.collectAsState
import app.aryan447.mpvium.ui.player.Decoder
import app.aryan447.mpvium.ui.player.Panels
import app.aryan447.mpvium.ui.player.Sheets
import app.aryan447.mpvium.ui.player.TrackNode
import app.aryan447.mpvium.ui.player.controls.components.sheets.AspectRatioSheet
import app.aryan447.mpvium.ui.player.controls.components.sheets.AudioTracksSheet
import app.aryan447.mpvium.ui.player.controls.components.sheets.ChaptersSheet
import app.aryan447.mpvium.ui.player.controls.components.sheets.SidePeekDrawer
import app.aryan447.mpvium.ui.player.controls.components.sheets.SidePeekTab
import app.aryan447.mpvium.ui.player.controls.components.sheets.shouldUseSidePeekDrawer
import app.aryan447.mpvium.ui.player.controls.components.sheets.DecodersSheet
import app.aryan447.mpvium.ui.player.controls.components.sheets.ExplainSheet
import app.aryan447.mpvium.ui.player.controls.components.sheets.FrameNavigationSheet
import app.aryan447.mpvium.ui.player.controls.components.sheets.MoreSheet
import app.aryan447.mpvium.ui.player.controls.components.sheets.PlaybackSpeedSheet
import app.aryan447.mpvium.ui.player.controls.components.sheets.PlaylistSheet
import app.aryan447.mpvium.ui.player.controls.components.sheets.SubtitlesSheet
import app.aryan447.mpvium.ui.player.controls.components.sheets.OnlineSubtitleSearchSheet
import app.aryan447.mpvium.ui.player.controls.components.sheets.StreamQualitySheet
import app.aryan447.mpvium.ui.player.controls.components.sheets.VideoZoomSheet
import app.aryan447.mpvium.utils.media.MediaInfoParser
import dev.vivvvek.seeker.Segment
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import org.koin.compose.koinInject
import androidx.compose.runtime.collectAsState as composeCollectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import app.aryan447.mpvium.R
import app.aryan447.mpvium.ui.player.PlayerUpdates
import `is`.xyz.mpv.MPV
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import app.aryan447.mpvium.ui.player.MpvPlayer

@Composable
fun PlayerSheets(
  sheetShown: Sheets,
  viewModel: app.aryan447.mpvium.ui.player.PlayerViewModel,
  // subtitles sheet
  subtitles: ImmutableList<TrackNode>,
  onAddSubtitle: (Uri) -> Unit,
  onToggleSubtitle: (Int) -> Unit,
  isSubtitleSelected: (Int) -> Boolean,
  onRemoveSubtitle: (Int) -> Unit,
  // audio sheet
  audioTracks: ImmutableList<TrackNode>,
  onAddAudio: (Uri) -> Unit,
  onSelectAudio: (TrackNode) -> Unit,
  // chapters sheet
  chapter: Segment?,
  chapters: ImmutableList<Segment>,
  onSeekToChapter: (Int) -> Unit,
  // Decoders sheet
  decoder: Decoder,
  onUpdateDecoder: (Decoder) -> Unit,
  // Speed sheet
  speed: Float,
  speedPresets: List<Float>,
  onSpeedChange: (Float) -> Unit,
  onAddSpeedPreset: (Float) -> Unit,
  onRemoveSpeedPreset: (Float) -> Unit,
  onResetSpeedPresets: () -> Unit,
  onMakeDefaultSpeed: (Float) -> Unit,
  onResetDefaultSpeed: () -> Unit,
  // More sheet
  sleepTimerTimeRemaining: Int,
  onStartSleepTimer: (Int) -> Unit,
  onOpenPanel: (Panels) -> Unit,
  onShowSheet: (Sheets) -> Unit,
  onDismissRequest: () -> Unit,
) {
  when (sheetShown) {
    Sheets.None -> {}
    Sheets.SubtitleTracks -> {
      val subtitlesPicker =
        rememberLauncherForActivityResult(
          ActivityResultContracts.OpenDocument(),
        ) {
          if (it == null) return@rememberLauncherForActivityResult
          onAddSubtitle(it)
        }

      val context = LocalContext.current
      val coroutineScope = rememberCoroutineScope()
      val subtitlesPreferences = koinInject<app.aryan447.mpvium.preferences.SubtitlesPreferences>()
      val subtitleProfileRepository = koinInject<app.aryan447.mpvium.repository.subtitle.SubtitleProfileRepository>()
      val savedPickerPath = subtitlesPreferences.pickerPath.get()

      val currentMediaTitle = viewModel.currentMediaTitle
      val matchToName = if (currentMediaTitle.isNotBlank()) {
          // Remove extension if present to improve matching
          currentMediaTitle.substringBeforeLast(".")
      } else null

      var showFilePicker by remember { mutableStateOf(false) }

      if (showFilePicker) {
          app.aryan447.mpvium.ui.browser.dialogs.FilePickerDialog(
              isOpen = true,
              currentPath = savedPickerPath ?: android.os.Environment.getExternalStorageDirectory().absolutePath,
              onDismiss = { showFilePicker = false },
              onPathChanged = { path ->
                  if (path != null) {
                      subtitlesPreferences.pickerPath.set(path)
                  }
              },
              onFileSelected = { path ->
                  showFilePicker = false
                   onAddSubtitle(Uri.parse("file://$path"))
              },
              onSystemPickerRequest = {
                  showFilePicker = false
                  subtitlesPicker.launch(
                    arrayOf(
                      "text/plain",
                      "text/srt",
                      "text/vtt",
                      "application/x-subrip",
                      "application/x-subtitle",
                      "text/x-ssa",
                      "*/*",
                    ),
                  )
              },
              matchToName = matchToName
          )
      }

      val contrastBoostEnabled by subtitlesPreferences.contrastBoost.collectAsState()

      SubtitlesSheet(
        tracks = subtitles.toImmutableList(),
        onToggleSubtitle = onToggleSubtitle,
        isSubtitleSelected = isSubtitleSelected,
        onAddSubtitle = { showFilePicker = true },
        onRemoveSubtitle = onRemoveSubtitle,
        onOpenSubtitleSettings = { onOpenPanel(Panels.SubtitleSettings) },
        onOpenSubtitleDelay = { onOpenPanel(Panels.SubtitleDelay) },
        onOpenOnlineSearch = { onShowSheet(Sheets.OnlineSubtitleSearch) },
        contrastBoostEnabled = contrastBoostEnabled,
        onToggleContrastBoost = {
          viewModel.setSubtitleContrastBoost(!contrastBoostEnabled)
        },
        externalSubtitleLabel = { track ->
          track.externalFilename?.let(viewModel::externalSubtitleLabelFor)
        },
        onForgetSubtitleSettings = {
          val mediaTitle = viewModel.currentMediaTitle.ifBlank { MpvPlayer.mpvOrNull?.getPropertyString("media-title") ?: "" }
          val filePath = viewModel.currentFilePath ?: MpvPlayer.mpvOrNull?.getPropertyString("path")
          val key = subtitleProfileRepository.resolveKey(mediaTitle, filePath)
          coroutineScope.launch(Dispatchers.IO) {
            subtitleProfileRepository.deleteProfile(key)
            val defaultPos = subtitlesPreferences.subPos.get()
            val defaultScale = subtitlesPreferences.subScale.get()
            MpvPlayer.mpvOrNull?.let { mpv ->
              mpv.setPropertyInt("sub-pos", defaultPos)
              mpv.setPropertyInt("secondary-sub-pos", (defaultPos - 10).coerceIn(0, 110))
              mpv.setPropertyFloat("sub-scale", defaultScale)
            }
            withContext(Dispatchers.Main) {
              android.widget.Toast.makeText(
                context,
                R.string.toast_subtitle_settings_forgotten,
                android.widget.Toast.LENGTH_SHORT
              ).show()
              viewModel.playerUpdate.update {
                PlayerUpdates.SubtitlePosition(defaultPos, isReset = true)
              }
            }
          }
        },
        onDismissRequest = onDismissRequest
      )
    }

    Sheets.OnlineSubtitleSearch -> {
      val isSearching by viewModel.isSearchingSub.composeCollectAsState()
      val isDownloading by viewModel.isDownloadingSub.composeCollectAsState()
      val downloadingUrls by viewModel.downloadingSubtitleUrls.composeCollectAsState()
      val results by viewModel.wyzieSearchResults.composeCollectAsState()
      val isOnlineSectionExpanded by viewModel.isOnlineSectionExpanded.composeCollectAsState()

      // Media Search / Autocomplete
      val mediaResults by viewModel.mediaSearchResults.composeCollectAsState()
      val isSearchingMedia by viewModel.isSearchingMedia.composeCollectAsState()

      // TV Show / Seasons / Episodes
      val selectedMedia by viewModel.selectedMedia.composeCollectAsState()
      val selectedTvShow by viewModel.selectedTvShow.composeCollectAsState()
      val isFetchingTvDetails by viewModel.isFetchingTvDetails.composeCollectAsState()
      val selectedSeason by viewModel.selectedSeason.composeCollectAsState()
      val seasonEpisodes by viewModel.seasonEpisodes.composeCollectAsState()
      val isFetchingEpisodes by viewModel.isFetchingEpisodes.composeCollectAsState()
      val selectedEpisode by viewModel.selectedEpisode.composeCollectAsState()

      OnlineSubtitleSearchSheet(
        onDismissRequest = onDismissRequest,
        onDownloadOnline = { viewModel.downloadSubtitle(it) },
        isSearching = isSearching,
        isDownloading = isDownloading,
        downloadingUrls = downloadingUrls,
        searchResults = results.toImmutableList(),
        isOnlineSectionExpanded = isOnlineSectionExpanded,
        onToggleOnlineSection = { viewModel.toggleOnlineSection() },
        mediaTitle = viewModel.currentMediaTitle,
        // Autocomplete & Series Selection
        mediaSearchResults = mediaResults.toImmutableList(),
        isSearchingMedia = isSearchingMedia,
        onSearchMedia = { query ->
          // Parse both the user's search query and the original filename
          val queryInfo = MediaInfoParser.parse(query)
          val fileInfo = MediaInfoParser.parse(viewModel.currentMediaTitle)

          // Use clean title from query for TMDB search (strip S01E05 noise)
          val searchTitle = queryInfo.title.ifBlank { query }
          viewModel.searchMedia(searchTitle)

          // Priority: TMDB selection > query parsed > file parsed
          val s = selectedSeason?.season_number
            ?: queryInfo.season
            ?: if (selectedMedia == null) fileInfo.season else null
          val e = selectedEpisode?.episode_number
            ?: queryInfo.episode
            ?: if (selectedMedia == null) fileInfo.episode else null
          val y = queryInfo.year
            ?: selectedMedia?.releaseYear
            ?: if (selectedMedia == null) fileInfo.year else null
          viewModel.searchSubtitles(searchTitle, s, e, y)
        },
        onSelectMedia = { viewModel.selectMedia(it) },
        selectedMedia = selectedMedia,
        selectedTvShow = selectedTvShow,
        isFetchingTvDetails = isFetchingTvDetails,
        selectedSeason = selectedSeason,
        onSelectSeason = { viewModel.selectSeason(it) },
        seasonEpisodes = seasonEpisodes.toImmutableList(),
        isFetchingEpisodes = isFetchingEpisodes,
        selectedEpisode = selectedEpisode,
        onSelectEpisode = { viewModel.selectEpisode(it) },
        onClearMediaSelection = { viewModel.clearMediaSelection() }
      )
    }

    Sheets.AudioTracks -> {
      val audioPicker =
        rememberLauncherForActivityResult(
          ActivityResultContracts.OpenDocument(),
        ) {
          if (it == null) return@rememberLauncherForActivityResult
          onAddAudio(it)
        }
      AudioTracksSheet(
        tracks = audioTracks,
        onSelect = onSelectAudio,
        onAddAudioTrack = { audioPicker.launch(arrayOf("*/*")) },
        onOpenDelayPanel = { onOpenPanel(Panels.AudioDelay) },
        onDismissRequest,
      )
    }

    Sheets.Chapters -> {
      if (shouldUseSidePeekDrawer()) {
        LaunchedEffect(Unit) {
          viewModel.refreshPlaylistItems()
        }
        val playlist by viewModel.playlistItems.collectAsState()
        val currentPos = viewModel.pos
        val totalDuration = viewModel.duration
        SidePeekDrawer(
          initialTab = SidePeekTab.Chapters,
          chapters = chapters,
          currentChapter = chapter,
          currentPositionSeconds = currentPos ?: 0,
          durationSeconds = totalDuration ?: 0,
          playlist = playlist.toImmutableList(),
          onSelectChapter = onSeekToChapter,
          onSelectPlaylistItem = { item -> viewModel.playPlaylistItem(item.index) },
          onDismissRequest = onDismissRequest,
        )
      } else if (chapter == null) {
        LaunchedEffect(Unit) {
          onDismissRequest()
        }
      } else {
        ChaptersSheet(
          chapters,
          currentChapter = chapter,
          onClick = { onSeekToChapter(chapters.indexOf(it)) },
          onDismissRequest,
        )
      }
    }

    Sheets.Decoders -> {
      val isMedia3Active by viewModel.isMedia3Active.composeCollectAsState()
      val context = androidx.compose.ui.platform.LocalContext.current
      DecodersSheet(
        selectedDecoder = decoder,
        onSelect = onUpdateDecoder,
        onDismissRequest = onDismissRequest,
        isMedia3Active = isMedia3Active,
        onSwitchEngine = { engine ->
          (context as? app.aryan447.mpvium.ui.player.PlayerActivity)?.switchPlaybackEngine(engine)
          onDismissRequest()
        },
      )
    }

    Sheets.More -> {
      val isYouTube by viewModel.isYouTubeStream.composeCollectAsState()
      val isNetwork by viewModel.isNetworkStream.composeCollectAsState()
      val videoTracks by viewModel.videoTracks.composeCollectAsState()
      val currentQuality by viewModel.currentStreamQuality.composeCollectAsState()
      val showStreamQuality = isYouTube || isNetwork || videoTracks.size > 1
      MoreSheet(
        remainingTime = sleepTimerTimeRemaining,
        onStartTimer = onStartSleepTimer,
        onDismissRequest = onDismissRequest,
        onEnterFiltersPanel = { onOpenPanel(Panels.VideoFilters) },
        onAnime4KChanged = { },
        onOpenSheet = onShowSheet,
        onToggleDarkRoomComfort = viewModel::setDarkRoomComfort,
        showStreamQuality = showStreamQuality,
        currentQualityLabel = if (showStreamQuality) {
          androidx.compose.ui.res.stringResource(currentQuality.titleRes)
        } else {
          null
        },
      )
    }

    Sheets.StreamQuality -> {
      val currentQuality by viewModel.currentStreamQuality.composeCollectAsState()
      val availableHeights by viewModel.availableYouTubeHeights.composeCollectAsState()
      val activeHeight by viewModel.activeYouTubeHeight.composeCollectAsState()
      val isYouTube by viewModel.isYouTubeStream.composeCollectAsState()
      val isMedia3Active by viewModel.isMedia3Active.composeCollectAsState()
      val isMedia3AutoQuality by viewModel.isMedia3AutoQuality.composeCollectAsState()
      val videoTracks by viewModel.videoTracks.composeCollectAsState()
      val trackHeights = remember(videoTracks) {
        videoTracks.mapNotNull { it.demuxH?.toInt()?.takeIf { h -> h > 0 } }.distinct().sortedDescending()
      }
      val effectiveHeights = if (isYouTube) availableHeights else trackHeights
      StreamQualitySheet(
        selectedQuality = currentQuality,
        onSelectQuality = viewModel::selectStreamQuality,
        onDismissRequest = onDismissRequest,
        availableHeights = effectiveHeights,
        activeHeight = activeHeight,
        hasMultipleQualities = isYouTube || videoTracks.size > 1,
        media3Tracks = if (isMedia3Active) videoTracks else emptyList(),
        isMedia3AutoQuality = isMedia3AutoQuality,
        onSelectMedia3Track = if (isMedia3Active) viewModel::selectMedia3VideoTrack else null,
      )
    }

    Sheets.PlaybackSpeed -> {
      PlaybackSpeedSheet(
        speed,
        onSpeedChange = onSpeedChange,
        speedPresets = speedPresets,
        onAddSpeedPreset = onAddSpeedPreset,
        onRemoveSpeedPreset = onRemoveSpeedPreset,
        onResetPresets = onResetSpeedPresets,
        onMakeDefault = onMakeDefaultSpeed,
        onResetDefault = onResetDefaultSpeed,
        onDismissRequest = onDismissRequest,
      )
    }

    Sheets.VideoZoom -> {
      val videoZoom by viewModel.videoZoom.composeCollectAsState()
      VideoZoomSheet(
        videoZoom = videoZoom,
        onSetVideoZoom = viewModel::setVideoZoom,
        onResetVideoPan = viewModel::resetVideoPan,
        onDismissRequest = onDismissRequest,
      )
    }

    Sheets.AspectRatios -> {
      val playerPreferences = koinInject<app.aryan447.mpvium.preferences.PlayerPreferences>()
      val customRatiosSet by playerPreferences.customAspectRatios.collectAsState()
      val currentRatio by viewModel.currentAspectRatio.composeCollectAsState()
      val customRatios =
        customRatiosSet.mapNotNull { str ->
          val parts = str.split("|")
          if (parts.size == 2) {
            app.aryan447.mpvium.ui.player.controls.components.sheets.AspectRatio(
              label = parts[0],
              ratio = parts[1].toDoubleOrNull() ?: return@mapNotNull null,
              isCustom = true,
            )
          } else {
            null
          }
        }

      AspectRatioSheet(
        currentRatio = currentRatio,
        customRatios = customRatios,
        onSelectRatio = { ratio ->
          if (ratio < 0) {
            // Default selected - apply Fit mode
            viewModel.changeVideoAspect(app.aryan447.mpvium.ui.player.VideoAspect.Fit)
          } else {
            // Custom ratio selected
            viewModel.setCustomAspectRatio(ratio)
          }
        },
        onAddCustomRatio = { label, ratio ->
          playerPreferences.customAspectRatios.set(customRatiosSet + "$label|$ratio")
          viewModel.setCustomAspectRatio(ratio)
        },
        onDeleteCustomRatio = { ratio ->
          val toRemove = "${ratio.label}|${ratio.ratio}"
          playerPreferences.customAspectRatios.set(customRatiosSet - toRemove)
          // If the deleted ratio is currently active, reset to default (Fit)
          if (kotlin.math.abs(currentRatio - ratio.ratio) < 0.01) {
            viewModel.changeVideoAspect(app.aryan447.mpvium.ui.player.VideoAspect.Fit)
          }
        },
        onDismissRequest = onDismissRequest,
      )
    }

    Sheets.FrameNavigation -> {
      if (MpvPlayer.isReady) {
        val currentFrame by viewModel.currentFrame.composeCollectAsState()
        val totalFrames by viewModel.totalFrames.composeCollectAsState()
        FrameNavigationSheet(
          currentFrame = currentFrame,
          totalFrames = totalFrames,
          onUpdateFrameInfo = viewModel::updateFrameInfo,
          onPause = viewModel::pause,
          onUnpause = viewModel::unpause,
          onPauseUnpause = viewModel::pauseUnpause,
          onSeekTo = { position, isExact -> viewModel.seekTo(position, isScrubbing = !isExact) },
          onDismissRequest = onDismissRequest,
        )
      }
    }

    Sheets.Explain -> {
      ExplainSheet(
        viewModel = viewModel,
        onDismissRequest = onDismissRequest,
      )
    }


    Sheets.Playlist -> {
      // Refresh playlist items when sheet is shown
      LaunchedEffect(Unit) {
        viewModel.refreshPlaylistItems()
      }

      // Observe playlist updates
      val playlist by viewModel.playlistItems.collectAsState()
      val playerPreferences = koinInject<app.aryan447.mpvium.preferences.PlayerPreferences>()

      if (shouldUseSidePeekDrawer()) {
        val currentPos = viewModel.pos
        val totalDuration = viewModel.duration
        SidePeekDrawer(
          initialTab = SidePeekTab.Queue,
          chapters = chapters,
          currentChapter = chapter,
          currentPositionSeconds = currentPos ?: 0,
          durationSeconds = totalDuration ?: 0,
          playlist = playlist.toImmutableList(),
          onSelectChapter = onSeekToChapter,
          onSelectPlaylistItem = { item -> viewModel.playPlaylistItem(item.index) },
          onDismissRequest = onDismissRequest,
        )
      } else if (playlist.isNotEmpty()) {
        val playlistImmutable = playlist.toImmutableList()
        val totalCount = viewModel.getPlaylistTotalCount()
        val isM3U = viewModel.isPlaylistM3U()
        PlaylistSheet(
          playlist = playlistImmutable,
          onDismissRequest = onDismissRequest,
          onItemClick = { item ->
            viewModel.playPlaylistItem(item.index)
          },
          totalCount = totalCount,
          isM3UPlaylist = isM3U,
          playerPreferences = playerPreferences,
        )
      }
    }
  }
}
