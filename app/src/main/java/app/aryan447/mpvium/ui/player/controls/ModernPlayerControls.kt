package app.aryan447.mpvium.ui.player.controls

import android.view.KeyEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import app.aryan447.mpvium.ui.streaming.components.StreamingImage
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeMute
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.outlined.Forward10
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import app.aryan447.mpvium.ui.components.IconTooltipBox
import app.aryan447.mpvium.ui.player.controls.components.IntroSkipChip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import app.aryan447.mpvium.R
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aryan447.mpvium.preferences.AppearancePreferences
import app.aryan447.mpvium.preferences.CustomScriptButton
import app.aryan447.mpvium.preferences.PlayerButton
import app.aryan447.mpvium.preferences.SeekbarStyle
import app.aryan447.mpvium.preferences.preference.collectAsState
import app.aryan447.mpvium.ui.player.Panels
import app.aryan447.mpvium.ui.player.PlayerActivity
import app.aryan447.mpvium.ui.player.PlayerTitleMode
import app.aryan447.mpvium.ui.player.PlayerViewModel
import app.aryan447.mpvium.ui.player.SeekCacheResolver
import app.aryan447.mpvium.ui.player.Sheets
import app.aryan447.mpvium.ui.player.VideoAspect
import app.aryan447.mpvium.ui.player.controls.components.CustomButtonsRow
import app.aryan447.mpvium.ui.player.controls.components.SeekUndoPill
import app.aryan447.mpvium.ui.player.controls.components.transportShadow
import app.aryan447.mpvium.utils.media.EpisodeTitleFormatter
import app.aryan447.mpvium.utils.media.MediaInfoParser
import dev.vivvvek.seeker.Segment
import `is`.xyz.mpv.Utils
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import org.koin.compose.koinInject
import kotlin.math.roundToInt
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.playerGlass
import app.aryan447.mpvium.ui.theme.playerGlassTint

/**
 * Modern player layout: unobstructed video with floating glass controls.
 *
 * Characteristics:
 * - Top-left: Floating dark glass pill with Close (✕) and PiP buttons.
 * - Top-right: Floating dark glass volume capsule with horizontal level slider and speaker icon.
 * - Center screen: Floating circular glass transport controls:
 *     [ Replay 10s (↺10) | Hero Play/Pause | Forward 10s (↻10) ]
 * - Bottom area:
 *     - Bottom-left: Show header. When TV show: Episode name on top line, Series title with chevron (›) on bottom line.
 *                    When Movie: Only the movie title on a single clean line.
 *     - Bottom-right: Floating dark glass actions pill [ Subtitles | Audio waveform | Speed/More ].
 *     - Seekbar: Full-width progress track with chapter dividers and buffer band.
 *     - Timers: Elapsed time on left, remaining duration on right directly underneath the track.
 * - Safely elevated above navigation / gesture insets with .systemGestureExclusion() so horizontal
 *   scrubbing never triggers Android system gestures.
 */
@Composable
fun ModernPlayerControls(
  viewModel: PlayerViewModel,
  onBackPress: () -> Unit,
  onOpenSheet: (Sheets) -> Unit,
  onOpenPanel: (Panels) -> Unit,
  activity: PlayerActivity,
  controlsShown: Boolean,
  areControlsLocked: Boolean,
  isSeeking: Boolean,
  onSeekingChanged: (Boolean) -> Unit,
  resetControlsTimestamp: () -> Unit,
  paused: Boolean,
  position: Float,
  duration: Float,
  isSwipeSeeking: Boolean,
  chapters: ImmutableList<Segment>,
  currentChapter: Int?,
  cacheRanges: ImmutableList<SeekCacheResolver.SeekableRange>,
  forwardCacheDuration: Float,
  isLeanSeekCacheEnabled: Boolean,
  invertDuration: Boolean,
  showEndTime: Boolean = false,
  onToggleInvertDuration: () -> Unit,
  mediaTitle: String = "",
  tmdbEpisodeTitle: String? = null,
  titleLogoUrl: String? = null,
  contentRating: String? = null,
  contentRatingDescriptors: List<String> = emptyList(),
  showContentRating: Boolean = false,
  showEpisodeHeader: Boolean = true,
  titleMode: PlayerTitleMode = PlayerTitleMode.TwoLine,
  topRightButtons: List<PlayerButton> = emptyList(),
  bottomRightButtons: List<PlayerButton> = emptyList(),
  actionButtons: List<PlayerButton> = emptyList(),
  topLeftButtons: List<PlayerButton> = emptyList(),
  amoledMode: Boolean = false,
  showButtonsBackground: Boolean = false,
  showSystemStatusBar: Boolean = false,
  showSystemNavigationBar: Boolean = false,
  reduceBottomPadding: Boolean = false,
  useSkipButtons: Boolean = false,
  tabletBottomOffset: Dp = 0.dp,
  isSpeedNonOne: Boolean = false,
  playbackSpeed: Float = 1f,
  currentZoom: Float = 1f,
  aspect: VideoAspect = VideoAspect.Fit,
  decoder: app.aryan447.mpvium.ui.player.Decoder = app.aryan447.mpvium.ui.player.Decoder.SW,
  playPauseFocusRequester: FocusRequester? = null,
  customButtons: List<CustomScriptButton> = emptyList(),
  reduceMotion: Boolean = false,
  onSeekbarOccupiedHeightChanged: (Float) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  val configuration = LocalConfiguration.current
  val isPortrait = configuration.orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT

  val navBarPadding = WindowInsets.navigationBars.asPaddingValues()
  val navBarBottom = navBarPadding.calculateBottomPadding()
  val systemGesturesPadding = WindowInsets.systemGestures.asPaddingValues()
  val systemGestureBottom = systemGesturesPadding.calculateBottomPadding()

  // Keep the seekbar clear of system navigation and gesture areas,
  // unless the user explicitly enables reduced bottom spacing
  val bottomSafePadding = if (reduceBottomPadding) {
    maxOf(navBarBottom, 16.dp)
  } else {
    val gestureSafeBottom = maxOf(
      systemGestureBottom,
      navBarBottom,
      if (isPortrait) 20.dp else 24.dp,
    )
    gestureSafeBottom + tabletBottomOffset
  }

  val statusBarPadding = WindowInsets.statusBars.asPaddingValues()
  val topSafeInset = if (showSystemStatusBar) statusBarPadding.calculateTopPadding() + 8.dp else 16.dp

  val navBarLeft = navBarPadding.calculateLeftPadding(androidx.compose.ui.unit.LayoutDirection.Ltr)
  val navBarRight = navBarPadding.calculateRightPadding(androidx.compose.ui.unit.LayoutDirection.Ltr)
  val startSafeInset = maxOf(navBarLeft, if (isPortrait) 16.dp else 24.dp)
  val endSafeInset = maxOf(navBarRight, if (isPortrait) 16.dp else 24.dp)

  // Glass swaps the solid pills for clear panes; the rim light replaces the border.
  val isGlass = LocalGlass.current
  val surfaceColor = when {
    isGlass -> playerGlassTint(amoled = amoledMode)
    amoledMode -> Color(0xCC0A0B0E)
    else -> Color(0x9916181D)
  }
  val borderStroke = BorderStroke(1.dp, if (isGlass) Color.Transparent else Color.White.copy(alpha = 0.16f))
  val accidentalSeekUndo by viewModel.accidentalSeekUndo.collectAsState()
  val nextEpisodePrompt by viewModel.nextEpisodePrompt.collectAsState()
  val nextEpisodeRemaining by viewModel.nextEpisodeRemaining.collectAsState()

  // Playlist position is not observable state; keying on these keeps the buttons current
  // when shuffle or repeat changes while playback is paused.
  val shuffleEnabled by viewModel.shuffleEnabled.collectAsState()
  val repeatMode by viewModel.repeatMode.collectAsState()
  val (hasPlaylist, hasPrevious, hasNext) = key(shuffleEnabled, repeatMode) {
    if (useSkipButtons) {
      Triple(viewModel.hasPlaylistSupport(), viewModel.hasPrevious(), viewModel.hasNext())
    } else {
      Triple(false, false, false)
    }
  }
  val topCustomButtons = remember(customButtons) {
    customButtons.filter { it.position.equals("top", ignoreCase = true) }
  }
  val hasTopCustomButtons = topCustomButtons.isNotEmpty()

  // Clean titles & title formatting for Modern player
  val cleanTitle = remember(mediaTitle, tmdbEpisodeTitle, showEpisodeHeader) {
    if (showEpisodeHeader && mediaTitle.isNotBlank()) {
      EpisodeTitleFormatter.resolve(mediaTitle, tmdbEpisodeTitle)
    } else {
      null
    }
  }

  Box(
    modifier = modifier.fillMaxSize(),
  ) {
    // -------------------------------------------------------------
    // TOP BAR: Top-Left Pill [ ✕ | PiP ] & Top-Right Volume Pill
    // -------------------------------------------------------------
    AnimatedVisibility(
      visible = controlsShown && !areControlsLocked,
      enter = slideInVertically(playerControlsEnterAnimationSpec()) { -it } + fadeIn(playerControlsEnterAnimationSpec()),
      exit = slideOutVertically(playerControlsExitAnimationSpec()) { -it } + fadeOut(playerControlsExitAnimationSpec()),
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = topSafeInset, start = startSafeInset, end = endSafeInset),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Top-left Glass Pill + optional Seek Undo pill beside it (8.dp gap matching top-right)
        Row(
          modifier = Modifier.weight(1f, fill = false),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val displayTopLeftButtons = if (topLeftButtons.isNotEmpty()) {
            topLeftButtons
          } else {
            listOf(PlayerButton.BACK_ARROW, PlayerButton.PICTURE_IN_PICTURE)
          }
          Surface(
            modifier = Modifier
              .height(42.dp)
              .playerGlass(RoundedCornerShape(21.dp), enabled = isGlass, tint = surfaceColor),
            shape = RoundedCornerShape(21.dp),
            color = if (LocalGlass.current) Color.Transparent else surfaceColor,
            border = borderStroke,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              displayTopLeftButtons.forEach { button ->
                when (button) {
                  PlayerButton.BACK_ARROW -> {
                    var showCloseQuickMenu by remember { mutableStateOf(false) }
                    Box {
                      ModernActionIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = "Close",
                        onClick = {
                          resetControlsTimestamp()
                          onBackPress()
                        },
                        onLongClick = {
                          resetControlsTimestamp()
                          showCloseQuickMenu = true
                        },
                      )
                      DropdownMenu(
                        expanded = showCloseQuickMenu,
                        onDismissRequest = { showCloseQuickMenu = false },
                      ) {
                        DropdownMenuItem(
                          text = { Text("Minimize to PiP") },
                          leadingIcon = {
                            Icon(Icons.Default.PictureInPictureAlt, contentDescription = null)
                          },
                          onClick = {
                            showCloseQuickMenu = false
                            activity.enterPipModeHidingOverlay()
                          },
                        )
                        DropdownMenuItem(
                          text = { Text("Stop & Mark Watched") },
                          leadingIcon = {
                            Icon(Icons.Default.CheckCircle, contentDescription = null)
                          },
                          onClick = {
                            showCloseQuickMenu = false
                            val dur = viewModel.duration ?: 0
                            if (dur > 0) viewModel.seekTo(dur)
                            onBackPress()
                          },
                        )
                      }
                    }
                  }

                  PlayerButton.PICTURE_IN_PICTURE -> {
                    ModernActionIconButton(
                      icon = Icons.Default.PictureInPictureAlt,
                      contentDescription = "Picture in Picture",
                      onClick = {
                        resetControlsTimestamp()
                        activity.enterPipModeHidingOverlay()
                      },
                    )
                  }

                  else -> {
                    RenderPlayerButton(
                      button = button,
                      chapters = chapters,
                      currentChapter = currentChapter,
                      isPortrait = false,
                      isSpeedNonOne = isSpeedNonOne,
                      currentZoom = currentZoom,
                      aspect = aspect,
                      mediaTitle = null,
                      hideBackground = true,
                      decoder = decoder,
                      playbackSpeed = playbackSpeed,
                      onBackPress = onBackPress,
                      onOpenSheet = { sheet ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        resetControlsTimestamp()
                        onOpenSheet(sheet)
                      },
                      onOpenPanel = { panel ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        resetControlsTimestamp()
                        onOpenPanel(panel)
                      },
                      viewModel = viewModel,
                      activity = activity,
                      buttonSize = 30.dp,
                    )
                  }
                }
              }
            }
          }

          if (!hasTopCustomButtons) {
            androidx.compose.animation.AnimatedVisibility(
              visible = accidentalSeekUndo != null,
              enter = fadeIn(playerControlsEnterAnimationSpec()),
              exit = fadeOut(playerControlsExitAnimationSpec()),
            ) {
              accidentalSeekUndo?.let { undo ->
                SeekUndoPill(
                  deltaSeconds = undo.deltaSeconds,
                  onUndo = viewModel::undoAccidentalSeek,
                  height = 42.dp,
                  shape = RoundedCornerShape(21.dp),
                  containerColor = surfaceColor,
                  glass = isGlass,
                  contentColor = Color.White,
                  borderStroke = borderStroke,
                )
              }
            }

            androidx.compose.animation.AnimatedVisibility(
              visible = showContentRating && !contentRating.isNullOrBlank() && accidentalSeekUndo == null,
              enter = fadeIn(playerControlsEnterAnimationSpec()),
              exit = fadeOut(playerControlsExitAnimationSpec()),
            ) {
              contentRating?.let { rating ->
                app.aryan447.mpvium.ui.streaming.components.PlayerContentRatingPill(
                  rating = rating,
                  descriptors = contentRatingDescriptors,
                  containerColor = surfaceColor,
                  contentColor = Color.White,
                  borderStroke = borderStroke,
                )
              }
            }
          }
        }

        // Top custom controls between [ ✕ | PiP ] and Volume
        if (hasTopCustomButtons) {
          Spacer(modifier = Modifier.width(12.dp))
          CustomButtonsRow(
            buttons = topCustomButtons,
            onExecute = { cmd -> viewModel.executeCustomCommand(cmd) },
            resetControlsTimestamp = resetControlsTimestamp,
            surfaceColor = surfaceColor,
            borderStroke = borderStroke,
            glass = isGlass,
            modifier = Modifier.weight(1f, fill = false),
          )
          Spacer(modifier = Modifier.width(12.dp))
        } else {
          Spacer(modifier = Modifier.width(8.dp))
        }

        // Top-right Expandable Volume & Brightness Controls
        ModernTopRightControls(
          viewModel = viewModel,
          resetControlsTimestamp = resetControlsTimestamp,
          surfaceColor = surfaceColor,
          borderStroke = borderStroke,
        )
      }
    }

    // -------------------------------------------------------------
    // CENTER TRANSPORT CONTROLS: [ ↺10 | ⏮ ]  [ ▶ / ⏸ ]  [ ↻10 | ⏭ ]
    // -------------------------------------------------------------
    AnimatedVisibility(
      visible = controlsShown && !areControlsLocked,
      enter = fadeIn(playerControlsEnterAnimationSpec()),
      exit = fadeOut(playerControlsExitAnimationSpec()),
      modifier = Modifier.align(Alignment.Center),
    ) {
      ModernCenterTransportControls(
        paused = paused,
        onPlayPause = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          resetControlsTimestamp()
          viewModel.handleMediaPlay()
        },
        onRewind = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          resetControlsTimestamp()
          if (useSkipButtons) viewModel.playPrevious() else viewModel.handleMediaPrevious()
        },
        onForward = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          resetControlsTimestamp()
          if (useSkipButtons) viewModel.playNext() else viewModel.handleMediaNext()
        },
        surfaceColor = surfaceColor,
        borderStroke = borderStroke,
        showBackground = showButtonsBackground,
        useSkipButtons = useSkipButtons,
        showSideButtons = !useSkipButtons || hasPlaylist,
        previousEnabled = !useSkipButtons || hasPrevious,
        nextEnabled = !useSkipButtons || hasNext,
        playPauseFocusRequester = playPauseFocusRequester,
      )
    }

    // -------------------------------------------------------------
    // BOTTOM SECTION: Title + Actions + Full-Width Seekbar & Timers
    // -------------------------------------------------------------
    AnimatedVisibility(
      visible = controlsShown && !areControlsLocked,
      enter = slideInVertically(playerControlsEnterAnimationSpec()) { it } + fadeIn(playerControlsEnterAnimationSpec()),
      exit = slideOutVertically(playerControlsExitAnimationSpec()) { it } + fadeOut(playerControlsExitAnimationSpec()),
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(
          start = startSafeInset,
          end = endSafeInset,
          bottom = bottomSafePadding,
        ),
    ) {
      val density = LocalDensity.current
      val bottomSafePaddingPx = with(density) { bottomSafePadding.toPx() }
      var seekbarSectionHeightPx by remember { mutableIntStateOf(0) }
      LaunchedEffect(seekbarSectionHeightPx, bottomSafePaddingPx) {
        if (seekbarSectionHeightPx > 0) {
          onSeekbarOccupiedHeightChanged(seekbarSectionHeightPx + bottomSafePaddingPx)
        }
      }
      val bottomCustomButtons = remember(customButtons) {
        customButtons.filter { !it.position.equals("top", ignoreCase = true) }
      }
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (hasTopCustomButtons) {
          AnimatedVisibility(
            visible = accidentalSeekUndo != null,
            enter = slideInVertically(playerControlsEnterAnimationSpec()) { it / 2 } + fadeIn(playerControlsEnterAnimationSpec()),
            exit = slideOutVertically(playerControlsExitAnimationSpec()) { it / 2 } + fadeOut(playerControlsExitAnimationSpec()),
            modifier = Modifier.align(Alignment.End),
          ) {
            accidentalSeekUndo?.let { undo ->
              SeekUndoPill(
                deltaSeconds = undo.deltaSeconds,
                onUndo = viewModel::undoAccidentalSeek,
                height = 42.dp,
                shape = RoundedCornerShape(21.dp),
                containerColor = surfaceColor,
                glass = isGlass,
                contentColor = Color.White,
                borderStroke = borderStroke,
              )
            }
          }
        }

        // Row above seekbar: Title on left, Custom Buttons in center, Actions pill on right
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          // Title Block (Two-line for TV show / subtitle, or single-line for movie / single-line mode / raw title)
          val hasSubtitle = cleanTitle?.subtitle != null
          val showTwoLines = showEpisodeHeader && titleMode == PlayerTitleMode.TwoLine && hasSubtitle
          val hasPlaylist = viewModel.hasPlaylistSupport()
          val canOpenTitleSheet = hasPlaylist || chapters.isNotEmpty()
          val titleRowClickModifier = if (canOpenTitleSheet) {
            Modifier.clickable {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              resetControlsTimestamp()
              if (hasPlaylist) {
                onOpenSheet(Sheets.Playlist)
              } else if (chapters.isNotEmpty()) {
                onOpenSheet(Sheets.Chapters)
              }
            }
          } else {
            Modifier
          }

          if (showTwoLines && cleanTitle != null && cleanTitle.subtitle != null) {
            Column(
              verticalArrangement = Arrangement.spacedBy(2.dp),
              modifier = Modifier.weight(1f, fill = false),
            ) {
              Text(
                text = cleanTitle.subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(
                  color = Color.White.copy(alpha = 0.80f),
                  fontWeight = FontWeight.Normal,
                  fontSize = 14.sp,
                  shadow = Shadow(color = Color.Black.copy(alpha = 0.6f), blurRadius = 4f),
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = titleRowClickModifier,
              ) {
                PlayerTitleTextOrLogo(
                  title = cleanTitle.title,
                  logoUrl = titleLogoUrl,
                  textStyle = MaterialTheme.typography.titleLarge.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    shadow = Shadow(color = Color.Black.copy(alpha = 0.6f), blurRadius = 6f),
                  ),
                )
                if (canOpenTitleSheet) {
                  Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = "Episodes / Chapters",
                    tint = Color.White.copy(alpha = 0.80f),
                    modifier = Modifier.size(22.dp),
                  )
                }
              }
            }
          } else {
            val displayText = when {
              !showEpisodeHeader || cleanTitle == null -> mediaTitle
              titleMode == PlayerTitleMode.EpisodeOnly -> cleanTitle.detailOnly
              titleMode == PlayerTitleMode.SingleLine -> cleanTitle.singleLine
              else -> cleanTitle.title
            }
            Column(
              modifier = Modifier.weight(1f, fill = false),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = titleRowClickModifier,
              ) {
                PlayerTitleTextOrLogo(
                  title = displayText,
                  logoUrl = if (showEpisodeHeader && cleanTitle != null) titleLogoUrl else null,
                  textStyle = MaterialTheme.typography.titleLarge.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    shadow = Shadow(color = Color.Black.copy(alpha = 0.6f), blurRadius = 6f),
                  ),
                )
                if (canOpenTitleSheet) {
                  Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = "Episodes / Chapters",
                    tint = Color.White.copy(alpha = 0.80f),
                    modifier = Modifier.size(22.dp),
                  )
                }
              }
            }
          }

          // Controls between Title and Bottom-Right actions pill
          if (bottomCustomButtons.isNotEmpty()) {
            Spacer(modifier = Modifier.width(12.dp))
            CustomButtonsRow(
              buttons = bottomCustomButtons,
              onExecute = { cmd -> viewModel.executeCustomCommand(cmd) },
              resetControlsTimestamp = resetControlsTimestamp,
              surfaceColor = surfaceColor,
              borderStroke = borderStroke,
              glass = isGlass,
              modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(modifier = Modifier.width(12.dp))
          }

          // Bottom-Right Actions Pill (or Next Episode chip during ending)
          if (nextEpisodePrompt != null) {
            IntroSkipChip(
              label = stringResource(R.string.player_next_episode),
              detail = stringResource(R.string.player_smart_skip_seconds, nextEpisodeRemaining),
              icon = Icons.Default.SkipNext,
              reduceMotion = reduceMotion,
              onDismiss = viewModel::dismissNextEpisodePrompt,
              onClick = viewModel::triggerNextEpisode,
            )
          } else {
            ModernBottomActionsPill(
              buttons = if (actionButtons.isNotEmpty()) actionButtons else bottomRightButtons,
              onOpenSubtitles = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                resetControlsTimestamp()
                onOpenSheet(Sheets.SubtitleTracks)
              },
              onOpenAudio = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                resetControlsTimestamp()
                onOpenSheet(Sheets.AudioTracks)
              },
              onOpenExplain = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                resetControlsTimestamp()
                onOpenSheet(Sheets.Explain)
              },
              onOpenMore = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                resetControlsTimestamp()
                onOpenSheet(Sheets.More)
              },
              onOpenSheet = onOpenSheet,
              onOpenPanel = onOpenPanel,
              viewModel = viewModel,
              activity = activity,
              chapters = chapters,
              currentChapter = currentChapter,
              surfaceColor = surfaceColor,
              borderStroke = borderStroke,
              resetControlsTimestamp = resetControlsTimestamp,
              isSpeedNonOne = isSpeedNonOne,
              playbackSpeed = playbackSpeed,
              currentZoom = currentZoom,
              aspect = aspect,
              decoder = decoder,
            )
          }
        }

        // Seekbar track and timers
        var wasPlayerAlreadyPaused by remember { mutableStateOf(false) }
        androidx.compose.foundation.layout.Box(
          modifier = Modifier.onSizeChanged { seekbarSectionHeightPx = it.height },
        ) {
          ModernSeekbarSection(
          position = position,
          duration = duration,
          chapters = chapters,
          cacheRanges = cacheRanges,
          isPaused = paused,
          onSeekTo = { target, isScrubbing ->
            resetControlsTimestamp()
            if (isScrubbing) {
              if (!isSeeking) {
                wasPlayerAlreadyPaused = paused
              }
              viewModel.seekTo(target.roundToInt(), isScrubbing = true)
            } else {
              if (wasPlayerAlreadyPaused || paused) {
                viewModel.seekTo(target.roundToInt(), isScrubbing = false)
              } else {
                viewModel.seekToAndResume(target.roundToInt())
              }
            }
          },
          onSeekingChanged = onSeekingChanged,
            invertDuration = invertDuration,
            showEndTime = showEndTime,
            playbackSpeed = playbackSpeed,
            onToggleInvertDuration = onToggleInvertDuration,
          )
        }
      }
    }

    // Fallback SeekUndoPill when controls are hidden during a gesture seek
    AnimatedVisibility(
      visible = !controlsShown && !areControlsLocked && accidentalSeekUndo != null && !hasTopCustomButtons,
      enter = slideInVertically(playerControlsEnterAnimationSpec()) { -it / 2 } + fadeIn(playerControlsEnterAnimationSpec()),
      exit = slideOutVertically(playerControlsExitAnimationSpec()) { -it / 2 } + fadeOut(playerControlsExitAnimationSpec()),
      modifier = Modifier
        .align(Alignment.TopCenter)
        .padding(top = topSafeInset, start = startSafeInset, end = endSafeInset),
    ) {
        accidentalSeekUndo?.let { undo ->
        SeekUndoPill(
          deltaSeconds = undo.deltaSeconds,
          onUndo = viewModel::undoAccidentalSeek,
          height = 42.dp,
          shape = RoundedCornerShape(21.dp),
          containerColor = surfaceColor,
          glass = isGlass,
          contentColor = Color.White,
          borderStroke = borderStroke,
        )
      }
    }

    AnimatedVisibility(
      visible = !controlsShown && !areControlsLocked && nextEpisodePrompt != null,
      enter = slideInVertically { it } + fadeIn(),
      exit = slideOutVertically { it } + fadeOut(),
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(
          end = endSafeInset,
          bottom = bottomSafePadding + 16.dp,
        ),
    ) {
      IntroSkipChip(
        label = stringResource(R.string.player_next_episode),
        detail = stringResource(R.string.player_smart_skip_seconds, nextEpisodeRemaining),
        icon = Icons.Default.SkipNext,
        reduceMotion = reduceMotion,
        onDismiss = viewModel::dismissNextEpisodePrompt,
        onClick = viewModel::triggerNextEpisode,
      )
    }

    AnimatedVisibility(
      visible = !controlsShown && !areControlsLocked && accidentalSeekUndo != null && hasTopCustomButtons,
      enter = slideInVertically(playerControlsEnterAnimationSpec()) { it / 2 } + fadeIn(playerControlsEnterAnimationSpec()),
      exit = slideOutVertically(playerControlsExitAnimationSpec()) { it / 2 } + fadeOut(playerControlsExitAnimationSpec()),
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(
          end = endSafeInset,
          bottom = bottomSafePadding + 96.dp,
        ),
    ) {
        accidentalSeekUndo?.let { undo ->
        SeekUndoPill(
          deltaSeconds = undo.deltaSeconds,
          onUndo = viewModel::undoAccidentalSeek,
          height = 42.dp,
          shape = RoundedCornerShape(21.dp),
          containerColor = surfaceColor,
          glass = isGlass,
          contentColor = Color.White,
          borderStroke = borderStroke,
        )
      }
    }

    AnimatedVisibility(
      visible = !controlsShown && !areControlsLocked && nextEpisodePrompt != null,
      enter = slideInVertically { it } + fadeIn(),
      exit = slideOutVertically { it } + fadeOut(),
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(
          end = endSafeInset,
          bottom = bottomSafePadding + 16.dp,
        ),
    ) {
      IntroSkipChip(
        label = stringResource(R.string.player_next_episode),
        detail = stringResource(R.string.player_smart_skip_seconds, nextEpisodeRemaining),
        icon = Icons.Default.SkipNext,
        reduceMotion = reduceMotion,
        onDismiss = viewModel::dismissNextEpisodePrompt,
        onClick = viewModel::triggerNextEpisode,
      )
    }
  }
}

enum class ModernTopRightTarget {
  VOLUME,
  BRIGHTNESS,
}

/**
 * Top-right expandable controls with Volume (left) and Brightness (right):
 * - When Volume is expanded:
 *     volume expanded (brightness minimized round icon)
 * - When Brightness is expanded:
 *     (volume minimized round icon) brightness expanded
 *
 * Smooth animated transition between the two states:
 * - Volume width animates between 164.dp (expanded) and 42.dp (minimized)
 * - Brightness width animates between 42.dp (minimized) and 164.dp (expanded)
 * - Tapping either minimized button smoothly switches the expanded focus
 * - Scrubbing/dragging either slider dynamically swaps the icon with the live percentage readout
 */
@Composable
fun ModernTopRightControls(
  viewModel: PlayerViewModel,
  resetControlsTimestamp: () -> Unit,
  surfaceColor: Color,
  borderStroke: BorderStroke,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  val appearancePreferences = koinInject<AppearancePreferences>()
  val volumeSliderStyle by appearancePreferences.volumeSliderStyle.collectAsState()
  val brightnessSliderStyle by appearancePreferences.brightnessSliderStyle.collectAsState()
  val currentVolume by viewModel.currentVolume.collectAsState()
  val preciseVolume by viewModel.preciseVolume.collectAsState()
  val maxVolume = viewModel.maxVolume.coerceAtLeast(1)
  var previousVolume by remember { mutableIntStateOf(currentVolume.takeIf { it > 0 } ?: (maxVolume / 2)) }

  val currentBrightness by viewModel.currentBrightness.collectAsState()

  var activeTarget by remember { mutableStateOf(ModernTopRightTarget.VOLUME) }
  var isScrubbingVolume by remember { mutableStateOf(false) }
  var isScrubbingBrightness by remember { mutableStateOf(false) }

  val isVolumeSliderShown by viewModel.isVolumeSliderShown.collectAsState()
  val isBrightnessSliderShown by viewModel.isBrightnessSliderShown.collectAsState()

  var showVolumeNumberTemporarily by remember { mutableStateOf(false) }
  var showBrightnessNumberTemporarily by remember { mutableStateOf(false) }
  var lastObservedVolume by remember { mutableIntStateOf(currentVolume) }
  var lastObservedPreciseVolume by remember { mutableStateOf(preciseVolume) }
  LaunchedEffect(currentVolume, preciseVolume) {
    if (lastObservedVolume != currentVolume || lastObservedPreciseVolume != preciseVolume) {
      lastObservedVolume = currentVolume
      lastObservedPreciseVolume = preciseVolume
      showBrightnessNumberTemporarily = false
      activeTarget = ModernTopRightTarget.VOLUME
      showVolumeNumberTemporarily = true
      delay(1000)
      showVolumeNumberTemporarily = false
    }
  }

  var lastObservedBrightness by remember { mutableFloatStateOf(currentBrightness) }
  LaunchedEffect(currentBrightness) {
    if (kotlin.math.abs(lastObservedBrightness - currentBrightness) > 0.005f) {
      lastObservedBrightness = currentBrightness
      showVolumeNumberTemporarily = false
      activeTarget = ModernTopRightTarget.BRIGHTNESS
      showBrightnessNumberTemporarily = true
      delay(1000)
      showBrightnessNumberTemporarily = false
      if (!isBrightnessSliderShown) {
        activeTarget = ModernTopRightTarget.VOLUME
      }
    }
  }

  LaunchedEffect(isBrightnessSliderShown) {
    if (isBrightnessSliderShown) {
      activeTarget = ModernTopRightTarget.BRIGHTNESS
      showVolumeNumberTemporarily = false
    } else {
      showBrightnessNumberTemporarily = false
      activeTarget = ModernTopRightTarget.VOLUME
    }
  }

  LaunchedEffect(isVolumeSliderShown) {
    if (isVolumeSliderShown) {
      activeTarget = ModernTopRightTarget.VOLUME
      showBrightnessNumberTemporarily = false
    } else {
      showVolumeNumberTemporarily = false
    }
  }

  val isVolumeAdjusting = isScrubbingVolume || showVolumeNumberTemporarily || isVolumeSliderShown
  val isBrightnessAdjusting = isScrubbingBrightness || showBrightnessNumberTemporarily || isBrightnessSliderShown

  val showBrightnessIconOnVolume = isBrightnessAdjusting && !isVolumeAdjusting
  val showVolumeIconOnBrightness = isVolumeAdjusting && !isBrightnessAdjusting

  var volTrackWidthPx by remember { mutableIntStateOf(0) }
  var briTrackWidthPx by remember { mutableIntStateOf(0) }

  val volumeFraction = if (preciseVolume != null) {
    (preciseVolume!!.toFloat() / 100f).coerceIn(0f, 1f)
  } else {
    (currentVolume.toFloat() / maxVolume.toFloat()).coerceIn(0f, 1f)
  }
  val brightnessFraction = currentBrightness.coerceIn(0f, 1f)

  val themePrimary = MaterialTheme.colorScheme.primary

  val speakerIcon = when {
    (preciseVolume ?: currentVolume) == 0 -> Icons.AutoMirrored.Filled.VolumeOff
    preciseVolume != null && preciseVolume!! < 50 -> Icons.AutoMirrored.Filled.VolumeDown
    preciseVolume == null && currentVolume < maxVolume / 2 -> Icons.AutoMirrored.Filled.VolumeDown
    else -> Icons.AutoMirrored.Filled.VolumeUp
  }

  val isVolumeExpanded = activeTarget == ModernTopRightTarget.VOLUME
  val isBrightnessExpanded = !isVolumeExpanded

  val transitionSpec = tween<Dp>(durationMillis = 300, easing = FastOutSlowInEasing)
  val volumeWidth by animateDpAsState(
    targetValue = if (isVolumeExpanded) 164.dp else 42.dp,
    animationSpec = transitionSpec,
    label = "ModernVolumeWidth",
  )
  val brightnessWidth by animateDpAsState(
    targetValue = if (isBrightnessExpanded) 164.dp else 42.dp,
    animationSpec = transitionSpec,
    label = "ModernBrightnessWidth",
  )

  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // 1. Volume (Always Left)
    Surface(
      modifier = Modifier
        .width(volumeWidth)
        .height(42.dp)
        .playerGlass(RoundedCornerShape(21.dp), enabled = LocalGlass.current, tint = surfaceColor)
        .clip(RoundedCornerShape(21.dp))
        .then(
          if (!isVolumeExpanded) {
            Modifier.clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = ripple(bounded = true, radius = 21.dp),
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                resetControlsTimestamp()
                showBrightnessNumberTemporarily = false
                viewModel.isBrightnessSliderShown.value = false
                activeTarget = ModernTopRightTarget.VOLUME
              },
            )
          } else {
            Modifier
          }
        ),
      shape = RoundedCornerShape(21.dp),
      color = if (LocalGlass.current) Color.Transparent else surfaceColor,
      border = borderStroke,
    ) {
      Crossfade(
        targetState = isVolumeExpanded,
        animationSpec = tween(180),
        label = "ModernVolumeContent",
      ) { expanded ->
        if (!expanded) {
          Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = if (showBrightnessIconOnVolume) Icons.Default.BrightnessMedium else speakerIcon,
              contentDescription = if (showBrightnessIconOnVolume) "Brightness" else "Switch to Volume slider",
              tint = Color.White,
              modifier = Modifier.size(20.dp),
            )
          }
        } else {
          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            // Horizontal volume slider track
            Box(
              modifier = Modifier
                .weight(1f)
                .height(24.dp)
                .onSizeChanged { volTrackWidthPx = it.width }
                .pointerInput(maxVolume) {
                  detectTapGestures { offset ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    resetControlsTimestamp()
                    if (volTrackWidthPx > 0) {
                      val fraction = (offset.x / volTrackWidthPx).coerceIn(0f, 1f)
                      val newVol = (fraction * maxVolume).roundToInt()
                      viewModel.changeVolumeTo(newVol)
                      if (newVol > 0) previousVolume = newVol
                      viewModel.displayVolumeSlider()
                    }
                  }
                }
                .pointerInput(maxVolume) {
                  detectDragGestures(
                    onDragStart = { offset ->
                      isScrubbingVolume = true
                      showBrightnessNumberTemporarily = false
                      viewModel.isBrightnessSliderShown.value = false
                      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                      resetControlsTimestamp()
                      if (volTrackWidthPx > 0) {
                        val fraction = (offset.x / volTrackWidthPx).coerceIn(0f, 1f)
                        val newVol = (fraction * maxVolume).roundToInt()
                        viewModel.changeVolumeTo(newVol)
                        if (newVol > 0) previousVolume = newVol
                      }
                    },
                    onDragEnd = {
                      isScrubbingVolume = false
                      viewModel.displayVolumeSlider()
                    },
                    onDragCancel = {
                      isScrubbingVolume = false
                      viewModel.displayVolumeSlider()
                    },
                    onDrag = { change, _ ->
                      change.consume()
                      resetControlsTimestamp()
                      if (volTrackWidthPx > 0) {
                        val fraction = (change.position.x / volTrackWidthPx).coerceIn(0f, 1f)
                        val newVol = (fraction * maxVolume).roundToInt()
                        viewModel.changeVolumeTo(newVol)
                        if (newVol > 0) previousVolume = newVol
                      }
                    },
                  )
                },
              contentAlignment = Alignment.CenterStart,
            ) {
              Canvas(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(5.dp),
              ) {
                val w = size.width
                val h = size.height
                val radius = CornerRadius(h / 2f, h / 2f)

                // Unfilled / remaining track
                drawRoundRect(
                  color = Color.White.copy(alpha = 0.28f),
                  size = size,
                  cornerRadius = radius,
                )

                // Filled active volume with theme primary color (or Glow style)
                val filledWidth = volumeFraction * w
                if (filledWidth > 0.5f) {
                  if (volumeSliderStyle == SeekbarStyle.Glow) {
                    drawGlowActiveBar(
                      filledWidth = filledWidth,
                      trackHeight = h,
                      primaryColor = themePrimary,
                      isInteracting = isVolumeAdjusting,
                    )
                  } else {
                    drawRoundRect(
                      color = themePrimary,
                      size = Size(filledWidth, h),
                      cornerRadius = radius,
                    )
                  }
                }
              }
            }

            // Trailing slot: tap to mute/unmute; shows live % while actively adjusting
            val isMuted = (preciseVolume ?: currentVolume) == 0
            Box(
              modifier = Modifier
                .widthIn(min = 32.dp)
                .height(30.dp)
                .clip(RoundedCornerShape(15.dp))
                .clickable(
                  interactionSource = remember { MutableInteractionSource() },
                  indication = ripple(bounded = true, radius = 16.dp),
                ) {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  resetControlsTimestamp()
                  if (!isMuted) {
                    val savedStep = if (preciseVolume != null) {
                      ((preciseVolume!! / 100f) * maxVolume).roundToInt().coerceAtLeast(1)
                    } else {
                      currentVolume
                    }
                    previousVolume = savedStep
                    viewModel.changeVolumeTo(0)
                  } else {
                    viewModel.changeVolumeTo(previousVolume.takeIf { it > 0 } ?: (maxVolume / 2))
                  }
                },
              contentAlignment = Alignment.Center,
            ) {
              if (isVolumeAdjusting && !isMuted) {
                Text(
                  text = "${(volumeFraction * 100).roundToInt()}%",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = Color.White,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center,
                  ),
                )
              } else {
                Icon(
                  imageVector = speakerIcon,
                  contentDescription = if (isMuted) "Unmute" else "Mute",
                  tint = if (isMuted) themePrimary else Color.White,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }
      }
    }

    // 2. Brightness (Always Right)
    Surface(
      modifier = Modifier
        .width(brightnessWidth)
        .height(42.dp)
        .playerGlass(RoundedCornerShape(21.dp), enabled = LocalGlass.current, tint = surfaceColor)
        .clip(RoundedCornerShape(21.dp))
        .then(
          if (!isBrightnessExpanded) {
            Modifier.clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = ripple(bounded = true, radius = 21.dp),
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                resetControlsTimestamp()
                showVolumeNumberTemporarily = false
                viewModel.isVolumeSliderShown.value = false
                activeTarget = ModernTopRightTarget.BRIGHTNESS
              },
            )
          } else {
            Modifier
          }
        ),
      shape = RoundedCornerShape(21.dp),
      color = if (LocalGlass.current) Color.Transparent else surfaceColor,
      border = borderStroke,
    ) {
      Crossfade(
        targetState = isBrightnessExpanded,
        animationSpec = tween(180),
        label = "ModernBrightnessContent",
      ) { expanded ->
        if (!expanded) {
          Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = if (showVolumeIconOnBrightness) speakerIcon else Icons.Default.BrightnessMedium,
              contentDescription = if (showVolumeIconOnBrightness) "Volume" else "Switch to Brightness slider",
              tint = Color.White,
              modifier = Modifier.size(20.dp),
            )
          }
        } else {
          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            // Horizontal brightness slider track
            Box(
              modifier = Modifier
                .weight(1f)
                .height(24.dp)
                .onSizeChanged { briTrackWidthPx = it.width }
                .pointerInput(Unit) {
                  detectTapGestures { offset ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    resetControlsTimestamp()
                    if (briTrackWidthPx > 0) {
                      val fraction = (offset.x / briTrackWidthPx).coerceIn(0f, 1f)
                      viewModel.changeBrightnessTo(fraction)
                      viewModel.displayBrightnessSlider()
                    }
                  }
                }
                .pointerInput(Unit) {
                  detectDragGestures(
                    onDragStart = { offset ->
                      isScrubbingBrightness = true
                      showVolumeNumberTemporarily = false
                      viewModel.isVolumeSliderShown.value = false
                      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                      resetControlsTimestamp()
                      if (briTrackWidthPx > 0) {
                        val fraction = (offset.x / briTrackWidthPx).coerceIn(0f, 1f)
                        viewModel.changeBrightnessTo(fraction)
                      }
                    },
                    onDragEnd = {
                      isScrubbingBrightness = false
                      viewModel.displayBrightnessSlider()
                    },
                    onDragCancel = {
                      isScrubbingBrightness = false
                      viewModel.displayBrightnessSlider()
                    },
                    onDrag = { change, _ ->
                      change.consume()
                      resetControlsTimestamp()
                      if (briTrackWidthPx > 0) {
                        val fraction = (change.position.x / briTrackWidthPx).coerceIn(0f, 1f)
                        viewModel.changeBrightnessTo(fraction)
                      }
                    },
                  )
                },
              contentAlignment = Alignment.CenterStart,
            ) {
              Canvas(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(5.dp),
              ) {
                val w = size.width
                val h = size.height
                val radius = CornerRadius(h / 2f, h / 2f)

                // Unfilled track
                drawRoundRect(
                  color = Color.White.copy(alpha = 0.28f),
                  size = size,
                  cornerRadius = radius,
                )

                // Filled brightness track with theme primary color (or Glow style)
                val filledWidth = brightnessFraction * w
                if (filledWidth > 0.5f) {
                  if (brightnessSliderStyle == SeekbarStyle.Glow) {
                    drawGlowActiveBar(
                      filledWidth = filledWidth,
                      trackHeight = h,
                      primaryColor = themePrimary,
                      isInteracting = isBrightnessAdjusting,
                    )
                  } else {
                    drawRoundRect(
                      color = themePrimary,
                      size = Size(filledWidth, h),
                      cornerRadius = radius,
                    )
                  }
                }
              }
            }

            // Trailing slot: if scrubbing or brightness changed, display number; otherwise brightness icon
            Box(
              modifier = Modifier.widthIn(min = 28.dp),
              contentAlignment = Alignment.Center,
            ) {
              if (isBrightnessAdjusting) {
                Text(
                  text = "${(brightnessFraction * 100).roundToInt()}%",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = Color.White,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center,
                  ),
                )
              } else {
                Icon(
                  imageVector = Icons.Default.BrightnessMedium,
                  contentDescription = "Brightness",
                  tint = Color.White,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

/**
 * Backward compatibility alias for ModernTopRightControls.
 */
@Composable
fun ModernVolumePill(
  viewModel: PlayerViewModel,
  resetControlsTimestamp: () -> Unit,
  surfaceColor: Color,
  borderStroke: BorderStroke,
  modifier: Modifier = Modifier,
) = ModernTopRightControls(
  viewModel = viewModel,
  resetControlsTimestamp = resetControlsTimestamp,
  surfaceColor = surfaceColor,
  borderStroke = borderStroke,
  modifier = modifier,
)

/**
 * Center floating circular glass transport controls:
 * [ Rewind 10s | Hero Play/Pause | Forward 10s ], or previous / next with [useSkipButtons].
 */
@Composable
fun ModernCenterTransportControls(
  paused: Boolean,
  onPlayPause: () -> Unit,
  onRewind: () -> Unit,
  onForward: () -> Unit,
  surfaceColor: Color,
  borderStroke: BorderStroke,
  showBackground: Boolean = false,
  useSkipButtons: Boolean = false,
  showSideButtons: Boolean = true,
  previousEnabled: Boolean = true,
  nextEnabled: Boolean = true,
  playPauseFocusRequester: FocusRequester? = null,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  val primary = MaterialTheme.colorScheme.primary
  // Glass always seats the transport on panes, like Modern's other pills:
  // without a vignette, bare glyphs would wash out over bright scenes.
  val isGlass = LocalGlass.current
  val hasBackground = showBackground || isGlass

  val playPauseInteraction = remember { MutableInteractionSource() }
  val isPlayPauseFocused by playPauseInteraction.collectIsFocusedAsState()
  val playPauseScale by animateFloatAsState(
    targetValue = if (isPlayPauseFocused) 1.12f else 1f,
    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
    label = "playPauseFocusScale",
  )

  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(22.dp),
  ) {
    if (showSideButtons) {
      ModernTransportSideButton(
        icon = if (useSkipButtons) Icons.Default.SkipPrevious else Icons.Outlined.Replay10,
        contentDescription = stringResource(
          if (useSkipButtons) R.string.pref_gesture_media_previous else R.string.player_rewind_10_seconds,
        ),
        enabled = previousEnabled,
        onClick = onRewind,
        surfaceColor = surfaceColor,
        borderStroke = borderStroke,
        showBackground = showBackground,
        isGlass = isGlass,
      )
    }

    // Play / Pause (Hero button)
    Surface(
      modifier = Modifier
        .size(68.dp)
        .graphicsLayer {
          scaleX = playPauseScale
          scaleY = playPauseScale
        }
        .then(if (playPauseFocusRequester != null) Modifier.focusRequester(playPauseFocusRequester) else Modifier)
        .playerGlass(CircleShape, enabled = isGlass, tint = surfaceColor)
        .clip(CircleShape)
        .focusable(interactionSource = playPauseInteraction)
        .clickable(
          interactionSource = playPauseInteraction,
          indication = ripple(bounded = true, radius = 34.dp),
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onPlayPause()
          },
        )
        .then(
          if (isPlayPauseFocused) {
            Modifier.border(BorderStroke(2.5.dp, primary), CircleShape)
          } else if (isGlass) {
            Modifier
          } else if (showBackground) {
            Modifier.border(borderStroke, CircleShape)
          } else {
            Modifier.background(brush = transportShadow, shape = CircleShape)
          }
        ),
      shape = CircleShape,
      color = if (isPlayPauseFocused) primary.copy(alpha = 0.25f) else if (showBackground && !isGlass) surfaceColor else Color.Transparent,
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = if (paused) Icons.Default.PlayArrow else Icons.Default.Pause,
          contentDescription = if (paused) "Play" else "Pause",
          tint = Color.White,
          modifier = Modifier.size(if (hasBackground) 36.dp else 42.dp),
        )
      }
    }

    if (showSideButtons) {
      ModernTransportSideButton(
        icon = if (useSkipButtons) Icons.Default.SkipNext else Icons.Outlined.Forward10,
        contentDescription = stringResource(
          if (useSkipButtons) R.string.pref_gesture_media_next else R.string.player_forward_10_seconds,
        ),
        enabled = nextEnabled,
        onClick = onForward,
        surfaceColor = surfaceColor,
        borderStroke = borderStroke,
        showBackground = showBackground,
        isGlass = isGlass,
      )
    }
  }
}

/**
 * Circular button flanking play/pause. A disabled button stays focusable, so a remote
 * does not lose its focus ring when the last playlist item is reached.
 */
@Composable
private fun ModernTransportSideButton(
  icon: ImageVector,
  contentDescription: String,
  enabled: Boolean,
  onClick: () -> Unit,
  surfaceColor: Color,
  borderStroke: BorderStroke,
  showBackground: Boolean,
  isGlass: Boolean = false,
) {
  val haptic = LocalHapticFeedback.current
  val primary = MaterialTheme.colorScheme.primary
  val interaction = remember { MutableInteractionSource() }
  val isFocused by interaction.collectIsFocusedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isFocused) 1.12f else 1f,
    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
    label = "transportSideFocusScale",
  )

  Surface(
    modifier = Modifier
      .size(52.dp)
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
      }
      .playerGlass(CircleShape, enabled = isGlass, tint = surfaceColor)
      .clip(CircleShape)
      .focusable(interactionSource = interaction)
      .semantics { if (!enabled) disabled() }
      .clickable(
        interactionSource = interaction,
        indication = if (enabled) ripple(bounded = true, radius = 26.dp) else null,
        onClick = {
          if (enabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
          }
        },
      )
      .then(
        if (isFocused) {
          Modifier.border(BorderStroke(2.5.dp, primary), CircleShape)
        } else if (showBackground) {
          Modifier.border(borderStroke, CircleShape)
        } else {
          Modifier.background(brush = transportShadow, shape = CircleShape)
        }
      ),
    shape = CircleShape,
    color = if (isFocused) primary.copy(alpha = 0.25f) else if (showBackground) surfaceColor else Color.Transparent,
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = if (enabled) Color.White else Color.White.copy(alpha = 0.38f),
        modifier = Modifier.size(if (showBackground) 25.dp else 28.dp),
      )
    }
  }
}

/**
 * Action icon button with focus ring and scale animation for remote D-Pad navigation.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ModernActionIconButton(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  iconSize: androidx.compose.ui.unit.Dp = 20.dp,
  buttonSize: androidx.compose.ui.unit.Dp = 30.dp,
  onLongClick: (() -> Unit)? = null,
) {
  val haptic = LocalHapticFeedback.current
  val interaction = remember { MutableInteractionSource() }
  val isFocused by interaction.collectIsFocusedAsState()
  val primary = MaterialTheme.colorScheme.primary
  val scale by animateFloatAsState(
    targetValue = if (isFocused) 1.18f else 1f,
    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
    label = "actionBtnScale",
  )
  val clickModifier = if (onLongClick != null) {
    Modifier.combinedClickable(
      interactionSource = interaction,
      indication = ripple(bounded = true, radius = buttonSize / 2),
      onClick = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onClick()
      },
      onLongClick = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onLongClick()
      },
    )
  } else {
    Modifier.clickable(
      interactionSource = interaction,
      indication = ripple(bounded = true, radius = buttonSize / 2),
      onClick = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onClick()
      },
    )
  }
  IconTooltipBox(
    tooltipText = contentDescription,
    enabled = onLongClick == null,
  ) {
    Box(
      modifier = modifier
        .size(buttonSize)
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .clip(CircleShape)
        .focusable(interactionSource = interaction)
        .then(clickModifier)
        .then(
          if (isFocused) {
            Modifier
              .background(primary.copy(alpha = 0.35f), CircleShape)
              .border(BorderStroke(2.dp, primary), CircleShape)
          } else {
            Modifier
          }
        ),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = Color.White,
        modifier = Modifier.size(iconSize),
      )
    }
  }
}

/**
 * Bottom-right floating glass actions pill:
 * Features Subtitles, Audio tracks, Explain (core feature), and Menu by default,
 * and dynamically adapts to buttons configured in Landscape Controls.
 */
@Composable
fun ModernBottomActionsPill(
  buttons: List<PlayerButton> = emptyList(),
  onOpenSubtitles: () -> Unit,
  onOpenAudio: () -> Unit,
  onOpenExplain: () -> Unit = {},
  onOpenMore: () -> Unit,
  onOpenSheet: (Sheets) -> Unit = {},
  onOpenPanel: (Panels) -> Unit = {},
  viewModel: PlayerViewModel? = null,
  activity: PlayerActivity? = null,
  chapters: List<Segment> = emptyList(),
  currentChapter: Int? = null,
  surfaceColor: Color,
  borderStroke: BorderStroke,
  resetControlsTimestamp: () -> Unit = {},
  isSpeedNonOne: Boolean = false,
  playbackSpeed: Float = 1f,
  currentZoom: Float = 1f,
  aspect: VideoAspect = VideoAspect.Fit,
  decoder: app.aryan447.mpvium.ui.player.Decoder = app.aryan447.mpvium.ui.player.Decoder.SW,
  customButtons: List<CustomScriptButton> = emptyList(),
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current

  val displayButtons = if (buttons.isNotEmpty()) {
    buttons
  } else {
    listOf(
      PlayerButton.SUBTITLES,
      PlayerButton.AUDIO_TRACK,
      PlayerButton.EXPLAIN,
      PlayerButton.MORE_OPTIONS,
    )
  }

  val isMedia3Active = viewModel?.isMedia3Active?.collectAsState()?.value == true
  val videoTracks = viewModel?.videoTracks?.collectAsState()?.value ?: emptyList()
  val showMedia3QualityButton = isMedia3Active && videoTracks.size > 1 && PlayerButton.STREAM_QUALITY !in displayButtons

  Surface(
    modifier = modifier
      .height(42.dp)
      .playerGlass(RoundedCornerShape(21.dp), enabled = LocalGlass.current, tint = surfaceColor),
    shape = RoundedCornerShape(21.dp),
    color = if (LocalGlass.current) Color.Transparent else surfaceColor,
    border = borderStroke,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      displayButtons.forEach { button ->
        if (button == PlayerButton.MORE_OPTIONS && showMedia3QualityButton) {
          ModernActionIconButton(
            icon = PlayerButton.STREAM_QUALITY.icon,
            contentDescription = androidx.compose.ui.res.stringResource(app.aryan447.mpvium.R.string.player_quality_title),
            onClick = {
              resetControlsTimestamp()
              onOpenSheet(Sheets.StreamQuality)
            },
          )
        }
        when (button) {
          PlayerButton.SUBTITLES -> {
            ModernActionIconButton(
              icon = Icons.Default.Subtitles,
              contentDescription = "Subtitles",
              onClick = onOpenSubtitles,
            )
          }

          PlayerButton.AUDIO_TRACK -> {
            var preMuteVol by remember { mutableIntStateOf(viewModel?.maxVolume?.div(2) ?: 7) }
            ModernActionIconButton(
              icon = Icons.Outlined.GraphicEq,
              contentDescription = "Audio Tracks",
              onClick = onOpenAudio,
              onLongClick = if (viewModel != null) {
                {
                  resetControlsTimestamp()
                  val cur = viewModel.currentVolume.value
                  val precise = viewModel.preciseVolume.value
                  if ((precise ?: cur) > 0) {
                    preMuteVol = if (precise != null) {
                      ((precise / 100f) * viewModel.maxVolume).roundToInt().coerceAtLeast(1)
                    } else {
                      cur
                    }
                    viewModel.changeVolumeTo(0)
                  } else {
                    viewModel.changeVolumeTo(preMuteVol.takeIf { it > 0 } ?: (viewModel.maxVolume / 2))
                  }
                }
              } else {
                null
              },
            )
          }

          PlayerButton.PLAYBACK_SPEED -> {
            ModernActionIconButton(
              icon = Icons.Outlined.Speed,
              contentDescription = "Playback Speed",
              onClick = {
                resetControlsTimestamp()
                onOpenSheet(Sheets.PlaybackSpeed)
              },
              onLongClick = {
                resetControlsTimestamp()
                viewModel?.setPlaybackSpeed(1f)
              },
            )
          }

          PlayerButton.EXPLAIN -> {
            ModernActionIconButton(
              icon = Icons.Outlined.Translate,
              contentDescription = "Explain",
              onClick = onOpenExplain,
            )
          }

          PlayerButton.MORE_OPTIONS -> {
            ModernActionIconButton(
              icon = Icons.Outlined.MoreVert,
              contentDescription = "Menu and More Options",
              onClick = onOpenMore,
            )
          }

          else -> {
            if (viewModel != null && activity != null) {
              RenderPlayerButton(
                button = button,
                chapters = chapters,
                currentChapter = currentChapter,
                isPortrait = false,
                isSpeedNonOne = isSpeedNonOne,
                currentZoom = currentZoom,
                aspect = aspect,
                mediaTitle = null,
                hideBackground = true,
                decoder = decoder,
                playbackSpeed = playbackSpeed,
                onBackPress = {},
                onOpenSheet = { sheet ->
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  resetControlsTimestamp()
                  onOpenSheet(sheet)
                },
                onOpenPanel = { panel ->
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  resetControlsTimestamp()
                  onOpenPanel(panel)
                },
                viewModel = viewModel,
                activity = activity,
                buttonSize = 30.dp,
              )
            } else {
              ModernActionIconButton(
                icon = button.icon,
                contentDescription = button.name,
                onClick = onOpenMore,
              )
            }
          }
        }
      }
    }
  }
}

/**
 * Full-width seekbar track with timers row underneath.
 */
@Composable
fun ModernSeekbarSection(
  position: Float,
  duration: Float,
  chapters: ImmutableList<Segment>,
  cacheRanges: ImmutableList<SeekCacheResolver.SeekableRange>,
  isPaused: Boolean = false,
  onSeekTo: (Float, Boolean) -> Unit,
  onSeekingChanged: (Boolean) -> Unit,
  invertDuration: Boolean,
  showEndTime: Boolean = false,
  playbackSpeed: Float = 1f,
  onToggleInvertDuration: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  var isDragging by remember { mutableStateOf(false) }
  var dragPosition by remember { mutableFloatStateOf(position) }
  var fineScrubMultiplier by remember { mutableFloatStateOf(1f) }

  val effectivePosition = if (isDragging) dragPosition else position

  Column(
    modifier = modifier
      .fillMaxWidth()
      .systemGestureExclusion(),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    if (isDragging && fineScrubMultiplier < 1f) {
      val rateLabel = if (fineScrubMultiplier <= 0.25f) "0.25×" else "0.5×"
      Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
          contentColor = MaterialTheme.colorScheme.onSurface,
          tonalElevation = 4.dp,
        ) {
          Text(
            text = stringResource(R.string.player_fine_scrubbing_label, rateLabel),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }
    }

    // Progress bar
    ModernSeekbarTrack(
      position = position,
      duration = duration,
      chapters = chapters,
      cacheRanges = cacheRanges,
      isPaused = isPaused,
      onSeekTo = onSeekTo,
      onSeekingChanged = { seeking ->
        isDragging = seeking
        if (!seeking) fineScrubMultiplier = 1f
        onSeekingChanged(seeking)
      },
      onDragPositionChange = { dragPosition = it },
      onScrubMultiplierChange = { fineScrubMultiplier = it },
    )

    // Timers row
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Current position timer
      Text(
        text = Utils.prettyTime(effectivePosition.toInt(), false),
        style = MaterialTheme.typography.labelSmall.copy(
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.Medium,
          fontSize = 12.sp,
          color = Color.White.copy(alpha = 0.85f),
          shadow = Shadow(color = Color.Black.copy(alpha = 0.5f), blurRadius = 4f),
        ),
      )

      // Remaining / total duration / end-time timer
      val context = androidx.compose.ui.platform.LocalContext.current
      val rightTimerValue = if (invertDuration) effectivePosition - duration else duration
      val durationFormatted = if (showEndTime && duration > 0f) {
        app.aryan447.mpvium.ui.player.controls.components.formatPlaybackEndTime(
          context = context,
          remainingSeconds = (duration - effectivePosition).coerceAtLeast(0f),
          playbackSpeed = playbackSpeed,
        )
      } else {
        Utils.prettyTime(rightTimerValue.toInt(), invertDuration)
      }

      Text(
        text = durationFormatted,
        style = MaterialTheme.typography.labelSmall.copy(
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.Medium,
          fontSize = 12.sp,
          color = Color.White.copy(alpha = 0.85f),
          shadow = Shadow(color = Color.Black.copy(alpha = 0.5f), blurRadius = 4f),
        ),
        modifier = Modifier
          .clip(RoundedCornerShape(4.dp))
          .clickable {
            onToggleInvertDuration()
          },
      )
    }
  }
}

/**
 * Interactive progress track inside the Modern player layout.
 * Supports Standard, Wavy, and Thick styles, defaulting to Standard.
 * Adapts to theme colors (MaterialTheme.colorScheme.primary) and respects
 * chaptersInSeekbar preference. Supports vertical swipe up for 1x, 2x, 4x, 8x scrubbing speed.
 */
@Composable
fun ModernSeekbarTrack(
  position: Float,
  duration: Float,
  chapters: ImmutableList<Segment>,
  cacheRanges: ImmutableList<SeekCacheResolver.SeekableRange>,
  isPaused: Boolean = false,
  onSeekTo: (Float, Boolean) -> Unit,
  onSeekingChanged: (Boolean) -> Unit,
  onDragPositionChange: (Float) -> Unit = {},
  onScrubMultiplierChange: (Float) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val appearancePreferences = koinInject<AppearancePreferences>()
  val chaptersInSeekbar by appearancePreferences.chaptersInSeekbar.collectAsState()
  val seekbarStyle by appearancePreferences.modernSeekbarStyle.collectAsState()

  var isDragging by remember { mutableStateOf(false) }
  var dragPosition by remember { mutableFloatStateOf(position) }
  var trackWidthPx by remember { mutableIntStateOf(0) }

  val density = LocalDensity.current
  val scrubTierStepPx = with(density) { 48.dp.toPx() }
  val cancelThresholdPx = with(density) { 72.dp.toPx() }
  val haptic = LocalHapticFeedback.current
  var preScrubPosition by remember { mutableFloatStateOf(position) }
  var isScrubCancelled by remember { mutableStateOf(false) }
  var scrubTier by remember { mutableIntStateOf(0) }
  var dragAnchor by remember { mutableFloatStateOf(0f) }
  var scaledDragDxPx by remember { mutableFloatStateOf(0f) }
  var verticalDragPx by remember { mutableFloatStateOf(0f) }
  var lastScrubChapterIndex by remember { mutableIntStateOf(-1) }
  val latestChapters by rememberUpdatedState(chapters)
  val scrubRate = 1 shl scrubTier.coerceIn(0, 3)

  val latestDuration by rememberUpdatedState(duration)
  val latestPosition by rememberUpdatedState(position)
  val latestOnSeekTo by rememberUpdatedState(onSeekTo)
  val latestOnSeekingChanged by rememberUpdatedState(onSeekingChanged)
  val latestOnDragPositionChange by rememberUpdatedState(onDragPositionChange)
  val latestOnScrubMultiplierChange by rememberUpdatedState(onScrubMultiplierChange)

  val displayPosition = if (isDragging) {
    if (isScrubCancelled) preScrubPosition else dragPosition
  } else {
    position
  }
  val playedFraction = if (duration > 0f) (displayPosition / duration).coerceIn(0f, 1f) else 0f

  val isWavy = seekbarStyle == SeekbarStyle.Wavy
  val isThick = seekbarStyle == SeekbarStyle.Thick

  val baseHeight = if (isThick) 7.dp else 5.dp
  val expandedHeight = if (isThick) 10.dp else 7.dp

  val animatedTrackHeight by animateDpAsState(
    targetValue = if (isDragging) expandedHeight else baseHeight,
    animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
    label = "trackHeight",
  )

  // Wave parameters and animation for Wavy style
  var phaseOffset by remember { mutableFloatStateOf(0f) }
  var heightFraction by remember { mutableFloatStateOf(if (isPaused) 0f else 1f) }

  val waveLength = 80f
  val lineAmplitude = 6f
  val phaseSpeed = 10f // px per second
  val transitionPeriods = 1.5f

  LaunchedEffect(isPaused, isDragging, seekbarStyle) {
    if (seekbarStyle != SeekbarStyle.Wavy) {
      heightFraction = 0f
      return@LaunchedEffect
    }

    val shouldFlatten = isPaused || isDragging
    val targetHeight = if (shouldFlatten) 0f else 1f
    val animDuration = if (shouldFlatten) 550 else 800
    val startDelay = if (shouldFlatten) 0L else 60L

    delay(startDelay)

    val animator = Animatable(heightFraction)
    animator.animateTo(
      targetValue = targetHeight,
      animationSpec = tween(
        durationMillis = animDuration,
        easing = LinearEasing,
      ),
    ) {
      heightFraction = value
    }
  }

  LaunchedEffect(isPaused, seekbarStyle) {
    if (isPaused || seekbarStyle != SeekbarStyle.Wavy) return@LaunchedEffect

    var lastFrameTime = withFrameMillis { it }
    while (isActive) {
      withFrameMillis { frameTimeMillis ->
        val deltaTime = (frameTimeMillis - lastFrameTime) / 1000f
        phaseOffset += deltaTime * phaseSpeed
        phaseOffset %= waveLength
        lastFrameTime = frameTimeMillis
      }
    }
  }

  val themePrimary = MaterialTheme.colorScheme.primary
  val seekbarInteraction = remember { MutableInteractionSource() }
  val isSeekbarFocused by seekbarInteraction.collectIsFocusedAsState()

  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(if (isWavy) 30.dp else 24.dp)
      .onSizeChanged { trackWidthPx = it.width }
      .clip(RoundedCornerShape(12.dp))
      .focusable(interactionSource = seekbarInteraction)
      .then(
        if (isSeekbarFocused) {
          Modifier.border(BorderStroke(2.dp, themePrimary.copy(alpha = 0.85f)), RoundedCornerShape(12.dp))
        } else {
          Modifier
        }
      )
      .onKeyEvent { keyEvent ->
        if (keyEvent.type == KeyEventType.KeyDown) {
          val currDuration = latestDuration
          val currPosition = latestPosition
          when (keyEvent.key) {
            Key.DirectionLeft -> {
              if (currDuration > 0f) {
                val step = maxOf(5f, currDuration * 0.01f).coerceAtMost(10f)
                val newPos = (currPosition - step).coerceAtLeast(0f)
                latestOnSeekTo(newPos, false)
                true
              } else false
            }
            Key.DirectionRight -> {
              if (currDuration > 0f) {
                val step = maxOf(5f, currDuration * 0.01f).coerceAtMost(10f)
                val newPos = (currPosition + step).coerceAtMost(currDuration)
                latestOnSeekTo(newPos, false)
                true
              } else false
            }
            else -> false
          }
        } else false
      }
      .pointerInput(Unit) {
        detectTapGestures(
          onTap = { offset ->
            val currDuration = latestDuration
            if (currDuration <= 0f || trackWidthPx <= 0) return@detectTapGestures
            val fraction = (offset.x / trackWidthPx.toFloat()).coerceIn(0f, 1f)
            val target = fraction * currDuration
            latestOnSeekTo(target, false)
          }
        )
      }
      .pointerInput(scrubTierStepPx) {
        detectDragGestures(
          onDragStart = { offset ->
            val currDuration = latestDuration
            if (currDuration <= 0f || trackWidthPx <= 0) return@detectDragGestures
            isDragging = true
            isScrubCancelled = false
            preScrubPosition = latestPosition
            latestOnSeekingChanged(true)
            dragAnchor = (offset.x / trackWidthPx.toFloat()).coerceIn(0f, 1f) * currDuration
            scaledDragDxPx = 0f
            verticalDragPx = 0f
            scrubTier = 0
            dragPosition = dragAnchor
            lastScrubChapterIndex = latestChapters.indexOfLast { it.start <= dragPosition }
            latestOnScrubMultiplierChange(1f)
            latestOnDragPositionChange(dragPosition)
            latestOnSeekTo(dragPosition, true)
          },
          onDragEnd = {
            isDragging = false
            latestOnSeekingChanged(false)
            scrubTier = 0
            latestOnScrubMultiplierChange(1f)
            if (isScrubCancelled) {
              isScrubCancelled = false
              dragPosition = preScrubPosition
              latestOnDragPositionChange(preScrubPosition)
              latestOnSeekTo(preScrubPosition, false)
            } else {
              latestOnSeekTo(dragPosition, false)
            }
          },
          onDragCancel = {
            isDragging = false
            isScrubCancelled = false
            latestOnSeekingChanged(false)
            scrubTier = 0
            latestOnScrubMultiplierChange(1f)
            dragPosition = preScrubPosition
            latestOnDragPositionChange(dragPosition)
          },
          onDrag = { change, dragAmount ->
            change.consume()
            val currDuration = latestDuration
            if (currDuration <= 0f || trackWidthPx <= 0) return@detectDragGestures
            verticalDragPx += dragAmount.y
            val nowCancelled = verticalDragPx > cancelThresholdPx
            if (nowCancelled != isScrubCancelled) {
              isScrubCancelled = nowCancelled
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              if (nowCancelled) {
                latestOnScrubMultiplierChange(1f)
                latestOnDragPositionChange(preScrubPosition)
                latestOnSeekTo(preScrubPosition, true)
                return@detectDragGestures
              }
            }
            if (isScrubCancelled) return@detectDragGestures
            val newTier = ((-verticalDragPx) / scrubTierStepPx).toInt().coerceIn(0, 2)
            val multiplier = when (newTier) {
              1 -> 0.5f
              2 -> 0.25f
              else -> 1f
            }
            if (newTier != scrubTier) {
              scrubTier = newTier
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              latestOnScrubMultiplierChange(multiplier)
            }
            scaledDragDxPx += dragAmount.x * multiplier
            val anchorFraction = dragAnchor.toDouble() / currDuration.toDouble()
            val deltaFraction = scaledDragDxPx.toDouble() / trackWidthPx.toDouble()
            dragPosition = ((anchorFraction + deltaFraction) * currDuration.toDouble())
              .toFloat().coerceIn(0f, currDuration)
            val newChapterIdx = latestChapters.indexOfLast { it.start <= dragPosition }
            if (latestChapters.isNotEmpty() && newChapterIdx != lastScrubChapterIndex) {
              lastScrubChapterIndex = newChapterIdx
              haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            }
            latestOnDragPositionChange(dragPosition)
            latestOnSeekTo(dragPosition, true)
          }
        )
      },
    contentAlignment = Alignment.Center,
  ) {
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(if (isWavy) 30.dp else animatedTrackHeight),
    ) {
      val w = size.width
      val h = size.height
      if (w <= 0f || h <= 0f) return@Canvas

      val centerY = h / 2f
      val playedWidth = playedFraction * w
      val unplayedColor = Color.White.copy(alpha = 0.24f)
      val cacheColor = themePrimary.copy(alpha = 0.40f)

      if (seekbarStyle == SeekbarStyle.Wavy) {
        val strokeWidth = animatedTrackHeight.toPx()

        fun computeAmplitude(x: Float, sign: Float): Float {
          val length = transitionPeriods * waveLength
          val coeff = ((playedWidth + length / 2f - x) / length).coerceIn(0f, 1f)
          return sign * heightFraction * lineAmplitude * coeff
        }

        val path = Path()
        val waveStart = -phaseOffset - waveLength / 2f
        val waveEnd = w

        path.moveTo(waveStart, centerY)
        var currentX = waveStart
        var waveSign = 1f
        var currentAmp = computeAmplitude(currentX, waveSign)
        val dist = waveLength / 2f

        while (currentX < waveEnd) {
          waveSign = -waveSign
          val nextX = currentX + dist
          val midX = currentX + dist / 2f
          val nextAmp = computeAmplitude(nextX, waveSign)

          path.cubicTo(
            midX,
            centerY + currentAmp,
            midX,
            centerY + nextAmp,
            nextX,
            centerY + nextAmp,
          )

          currentAmp = nextAmp
          currentX = nextX
        }

        val gapWidth = 2.dp.toPx()
        val chapterGaps = if (chaptersInSeekbar && duration > 0f && chapters.isNotEmpty()) {
          chapters.mapNotNull { ch ->
            val chFraction = (ch.start / duration).coerceIn(0f, 1f)
            if (chFraction > 0.01f && chFraction < 0.99f) {
              val chX = chFraction * w
              (chX - gapWidth / 2f) to (chX + gapWidth / 2f)
            } else null
          }
        } else emptyList()

        fun drawWavySegment(startX: Float, endX: Float, color: Color) {
          if (endX <= startX) return
          val relevantGaps = chapterGaps
            .filter { (gStart, gEnd) -> gEnd > startX && gStart < endX }
            .sortedBy { it.first }

          val clipTop = lineAmplitude + strokeWidth + 4f
          var curPos = startX
          for ((gStart, gEnd) in relevantGaps) {
            val segEnd = gStart.coerceAtMost(endX)
            if (segEnd > curPos) {
              clipRect(
                left = curPos,
                top = centerY - clipTop,
                right = segEnd,
                bottom = centerY + clipTop,
              ) {
                drawPath(
                  path = path,
                  color = color,
                  style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
              }
            }
            curPos = gEnd.coerceAtLeast(curPos)
          }
          if (curPos < endX) {
            clipRect(
              left = curPos,
              top = centerY - clipTop,
              right = endX,
              bottom = centerY + clipTop,
            ) {
              drawPath(
                path = path,
                color = color,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
              )
            }
          }
        }

        // 1. Unplayed track rail
        drawWavySegment(playedWidth, w, unplayedColor)

        // 2. Cache ranges (buffer band)
        if (duration > 0f) {
          for (range in cacheRanges) {
            val startX = (range.start / duration).coerceIn(0f, 1f) * w
            val endX = (range.end / duration).coerceIn(0f, 1f) * w
            if (endX > startX) {
              drawWavySegment(startX, endX, cacheColor)
            }
          }
        }

        // 3. Played progress
        if (playedWidth > 0.5f) {
          drawWavySegment(0f, playedWidth, themePrimary)
        }

        // 4. Round start cap
        val startAmp = kotlin.math.cos(kotlin.math.abs(waveStart) / waveLength * (2f * kotlin.math.PI.toFloat()))
        drawCircle(
          color = themePrimary,
          radius = strokeWidth / 2f,
          center = Offset(0f, centerY + startAmp * lineAmplitude * heightFraction),
        )

        // 5. Thumb indicator
        if ((isDragging || isSeekbarFocused) && playedWidth > 0.5f) {
          drawCircle(
            color = Color.White,
            radius = (strokeWidth / 2f) + 3.dp.toPx(),
            center = Offset(playedWidth.coerceIn(0f, w), centerY),
          )
          drawCircle(
            color = themePrimary,
            radius = strokeWidth / 2f + 1.dp.toPx(),
            center = Offset(playedWidth.coerceIn(0f, w), centerY),
          )
        } else if (playedWidth > 0.5f) {
          val barHalfHeight = (lineAmplitude * heightFraction + strokeWidth) / 2f + 2.dp.toPx()
          val barWidth = 3.dp.toPx()
          drawLine(
            color = Color.White,
            start = Offset(playedWidth, centerY - barHalfHeight),
            end = Offset(playedWidth, centerY + barHalfHeight),
            strokeWidth = barWidth,
            cap = StrokeCap.Round,
          )
        }
      } else {
        // Standard & Thick styles (exact previous modern player seekbar implementation)
        val cornerRadius = CornerRadius(h / 2f, h / 2f)

        // 1. Unplayed track background
        val bgPath = Path().apply {
          addRoundRect(RoundRect(0f, 0f, w, h, cornerRadius))
        }
        drawPath(bgPath, unplayedColor)

        // 2. Cache ranges (buffer band)
        if (duration > 0f) {
          for (range in cacheRanges) {
            val startFraction = (range.start / duration).coerceIn(0f, 1f)
            val endFraction = (range.end / duration).coerceIn(0f, 1f)
            val startX = startFraction * w
            val endX = endFraction * w
            if (endX > startX) {
              val cachePath = Path().apply {
                addRoundRect(RoundRect(startX, 0f, endX, h, cornerRadius))
              }
              drawPath(cachePath, cacheColor)
            }
          }
        }

        // 3. Played progress track (themed with MaterialTheme.colorScheme.primary)
        val playedWidth = playedFraction * w
        if (playedWidth > 0.5f) {
          if (seekbarStyle == SeekbarStyle.Glow) {
            drawGlowActiveBar(
              filledWidth = playedWidth,
              trackHeight = h,
              primaryColor = themePrimary,
              isInteracting = isDragging || isSeekbarFocused,
            )
          } else {
            val playedPath = Path().apply {
              addRoundRect(RoundRect(0f, 0f, playedWidth, h, cornerRadius))
            }
            drawPath(playedPath, themePrimary)
          }
        }

        // 4. Chapter ticks (gaps) - strictly gated by chaptersInSeekbar preference
        if (chaptersInSeekbar && duration > 0f && chapters.isNotEmpty()) {
          val gapWidth = 2.dp.toPx()
          for (chapter in chapters) {
            val chFraction = (chapter.start / duration).coerceIn(0f, 1f)
            if (chFraction > 0.01f && chFraction < 0.99f) {
              val chX = chFraction * w
              drawRect(
                color = Color.Black.copy(alpha = 0.65f),
                topLeft = Offset(chX - gapWidth / 2f, 0f),
                size = Size(gapWidth, h),
              )
            }
          }
        }

        // 5. Thumb indicator when dragging or focused (Glow uses its luminous tip instead of a dot)
        if (seekbarStyle != SeekbarStyle.Glow && (isDragging || isSeekbarFocused) && playedWidth > 0.5f) {
          drawCircle(
            color = Color.White,
            radius = (h / 2f) + 2.5.dp.toPx(),
            center = Offset(playedWidth.coerceIn(0f, w), h / 2f),
          )
          drawCircle(
            color = themePrimary,
            radius = (h / 2f),
            center = Offset(playedWidth.coerceIn(0f, w), h / 2f),
          )
        }
      }
    }

    // Floating 1x/2x/4x/8x scrub rate popup
    AnimatedVisibility(
      visible = isDragging && scrubTier > 0,
      enter = fadeIn() + scaleIn(),
      exit = fadeOut() + scaleOut(),
      modifier = Modifier
        .align(Alignment.TopCenter)
        .offset {
          val travelPx = (trackWidthPx - 50.dp.roundToPx()).coerceAtLeast(0)
          IntOffset(x = ((playedFraction - 0.5f) * travelPx).roundToInt(), y = (-30).dp.roundToPx())
        },
    ) {
      Box(
        modifier = Modifier
          .background(
            MaterialTheme.colorScheme.inverseSurface,
            RoundedCornerShape(8.dp),
          )
          .padding(horizontal = 8.dp, vertical = 4.dp),
      ) {
        Text(
          text = "${scrubRate}×",
          color = MaterialTheme.colorScheme.inverseOnSurface,
          fontWeight = FontWeight.Bold,
          fontSize = 12.sp,
        )
      }
    }
  }
}

@Composable
internal fun PlayerTitleTextOrLogo(
  title: String,
  logoUrl: String?,
  textStyle: TextStyle,
  modifier: Modifier = Modifier,
  previewLogo: ImageBitmap? = null,
) {
  if (previewLogo != null) {
    Box(
      modifier = modifier,
      contentAlignment = Alignment.CenterStart,
    ) {
      val ratio = (previewLogo.width.toFloat() / previewLogo.height.coerceAtLeast(1)).coerceIn(0.6f, 8f)
      Image(
        bitmap = previewLogo,
        contentDescription = title,
        contentScale = ContentScale.Fit,
        alignment = Alignment.CenterStart,
        modifier = Modifier
          .heightIn(max = 42.dp)
          .widthIn(max = 220.dp)
          .aspectRatio(ratio),
      )
    }
    return
  }
  var rawBitmap by remember(logoUrl) { mutableStateOf<android.graphics.Bitmap?>(null) }
  var trimmedBitmap by remember(logoUrl) { mutableStateOf<android.graphics.Bitmap?>(null) }

  LaunchedEffect(rawBitmap) {
    val bmp = rawBitmap ?: return@LaunchedEffect
    trimmedBitmap = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
      trimTransparentBitmapBounds(bmp)
    }
  }

  Box(
    modifier = modifier,
    contentAlignment = Alignment.CenterStart,
  ) {
    val activeLogo = trimmedBitmap
    if (activeLogo == null || logoUrl.isNullOrBlank()) {
      Text(
        text = title,
        style = textStyle,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    if (!logoUrl.isNullOrBlank()) {
      if (activeLogo == null) {
        // Load logo off-screen without shifting layout until trimmed bounds are ready
        StreamingImage(
          url = logoUrl,
          contentScale = ContentScale.Fit,
          alignment = Alignment.CenterStart,
          contentDescription = null,
          maxDimensionPx = 400,
          showPlaceholder = false,
          onBitmapLoaded = { rawBitmap = it },
          modifier = Modifier
            .size(1.dp)
            .graphicsLayer { alpha = 0f },
        )
      } else {
        val ratio = (activeLogo.width.toFloat() / activeLogo.height.coerceAtLeast(1)).coerceIn(0.6f, 8f)
        Image(
          bitmap = activeLogo.asImageBitmap(),
          contentDescription = title,
          contentScale = ContentScale.Fit,
          alignment = Alignment.CenterStart,
          modifier = Modifier
            .heightIn(max = 24.dp)
            .widthIn(max = 160.dp)
            .aspectRatio(ratio, matchHeightConstraintsFirst = true),
        )
      }
    }
  }
}

private fun trimTransparentBitmapBounds(bitmap: android.graphics.Bitmap): android.graphics.Bitmap {
  if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return bitmap
  val w = bitmap.width
  val h = bitmap.height
  val pixels = IntArray(w * h)
  bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

  var minX = w
  var minY = h
  var maxX = -1
  var maxY = -1

  for (y in 0 until h) {
    val rowOffset = y * w
    for (x in 0 until w) {
      val alpha = (pixels[rowOffset + x] ushr 24) and 0xFF
      if (alpha > 8) {
        if (x < minX) minX = x
        if (x > maxX) maxX = x
        if (y < minY) minY = y
        if (y > maxY) maxY = y
      }
    }
  }

  if (maxX < minX || maxY < minY) return bitmap
  val cropW = maxX - minX + 1
  val cropH = maxY - minY + 1
  if (cropW == w && cropH == h) return bitmap
  return runCatching { android.graphics.Bitmap.createBitmap(bitmap, minX, minY, cropW, cropH) }.getOrDefault(bitmap)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawGlowActiveBar(
  filledWidth: Float,
  trackHeight: Float,
  primaryColor: Color,
  isInteracting: Boolean,
) {
  val centerY = trackHeight / 2f
  val tipCenter = Offset(filledWidth, centerY)

  // Subtle soft edge along the active bar
  val softEdgeH = trackHeight + 4.dp.toPx()
  drawRoundRect(
    color = primaryColor.copy(alpha = 0.16f),
    topLeft = Offset(0f, centerY - softEdgeH / 2f),
    size = Size(filledWidth, softEdgeH),
    cornerRadius = CornerRadius(softEdgeH / 2f),
  )

  // Crisp bar: vibrant primary for most of the track, fading cleanly to white at the tip
  val glowBrush = Brush.horizontalGradient(
    0.0f to primaryColor,
    0.72f to androidx.compose.ui.graphics.lerp(primaryColor, Color.White, 0.12f),
    0.92f to androidx.compose.ui.graphics.lerp(primaryColor, Color.White, 0.72f),
    1.0f to Color.White,
    startX = 0f,
    endX = filledWidth,
  )
  drawRoundRect(
    brush = glowBrush,
    topLeft = Offset(0f, 0f),
    size = Size(filledWidth, trackHeight),
    cornerRadius = CornerRadius(trackHeight / 2f),
  )
}

/**
 * Stateless extraction of [ModernPlayerControls] for previews and Roborazzi screenshots.
 * Renders the exact real Modern player chrome without requiring [PlayerViewModel] or [PlayerActivity].
 */
@Composable
internal fun ModernPlayerControlsPreviewLayout(
  title: String,
  subtitle: String? = null,
  logoUrl: String? = null,
  previewLogo: ImageBitmap? = null,
  paused: Boolean = false,
  positionSeconds: Float = 252f,
  durationSeconds: Float = 596f,
  chapterFractions: List<Float> = emptyList(),
  volumeFraction: Float = 0.72f,
  useGlowStyle: Boolean = false,
  amoledMode: Boolean = false,
  showButtonsBackground: Boolean = false,
  seekUndoDeltaSeconds: Int? = 30,
  skipChipLabel: String? = null,
  skipChipCountdownSeconds: Int? = null,
  showBottomActionsPill: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val surfaceColor = if (amoledMode) Color(0xCC0A0B0E) else Color(0x9916181D)
  val borderStroke = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
  val themePrimary = MaterialTheme.colorScheme.primary
  val playedFraction = if (durationSeconds > 0f) (positionSeconds / durationSeconds).coerceIn(0f, 1f) else 0f

  Box(modifier = modifier.fillMaxSize()) {
    // Edge scrims matching PlayerControls
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            0.0f to Color.Black.copy(alpha = 0.55f),
            0.28f to Color.Transparent,
            0.65f to Color.Transparent,
            1.0f to Color.Black.copy(alpha = 0.75f),
          ),
        ),
    )

    // TOP BAR: [ ✕ | PiP ] + optional SeekUndoPill on left, Volume capsule + Brightness icon on right
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 16.dp, start = 24.dp, end = 24.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          modifier = Modifier.height(42.dp),
          shape = RoundedCornerShape(21.dp),
          color = surfaceColor,
          border = borderStroke,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            ModernActionIconButton(
              icon = Icons.Default.Close,
              contentDescription = "Close",
              onClick = {},
            )
            ModernActionIconButton(
              icon = Icons.Default.PictureInPictureAlt,
              contentDescription = "Picture in Picture",
              onClick = {},
            )
          }
        }

        if (seekUndoDeltaSeconds != null) {
          SeekUndoPill(
            deltaSeconds = seekUndoDeltaSeconds,
            onUndo = {},
            height = 42.dp,
            shape = RoundedCornerShape(21.dp),
            containerColor = surfaceColor,
            contentColor = Color.White,
            borderStroke = borderStroke,
          )
        }
      }

      // Top-right Volume capsule (expanded) + Brightness icon (minimized)
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          modifier = Modifier
            .width(164.dp)
            .height(42.dp),
          shape = RoundedCornerShape(21.dp),
          color = surfaceColor,
          border = borderStroke,
        ) {
          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier
                .weight(1f)
                .height(24.dp),
              contentAlignment = Alignment.CenterStart,
            ) {
              Canvas(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(5.dp),
              ) {
                val w = size.width
                val h = size.height
                val radius = CornerRadius(h / 2f, h / 2f)
                drawRoundRect(
                  color = Color.White.copy(alpha = 0.28f),
                  size = size,
                  cornerRadius = radius,
                )
                val filledWidth = volumeFraction.coerceIn(0f, 1f) * w
                if (filledWidth > 0.5f) {
                  if (useGlowStyle) {
                    drawGlowActiveBar(
                      filledWidth = filledWidth,
                      trackHeight = h,
                      primaryColor = themePrimary,
                      isInteracting = false,
                    )
                  } else {
                    drawRoundRect(
                      color = themePrimary,
                      size = Size(filledWidth, h),
                      cornerRadius = radius,
                    )
                  }
                }
              }
            }
            Box(
              modifier = Modifier
                .widthIn(min = 32.dp)
                .height(30.dp),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = "Mute",
                tint = Color.White,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }

        Surface(
          modifier = Modifier.size(42.dp),
          shape = RoundedCornerShape(21.dp),
          color = surfaceColor,
          border = borderStroke,
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Default.BrightnessMedium,
              contentDescription = "Brightness",
              tint = Color.White,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }
    }

    // CENTER TRANSPORT CONTROLS: [ ↺10 ]  [ ▶ / ⏸ ]  [ ↻10 ]
    ModernCenterTransportControls(
      paused = paused,
      onPlayPause = {},
      onRewind = {},
      onForward = {},
      surfaceColor = surfaceColor,
      borderStroke = borderStroke,
      showBackground = showButtonsBackground,
      modifier = Modifier.align(Alignment.Center),
    )

    // BOTTOM SECTION: Title + Actions/SkipChip + Full-Width Seekbar & Timers
    Column(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (skipChipLabel != null && showBottomActionsPill) {
        IntroSkipChip(
          label = skipChipLabel,
          icon = Icons.Default.SkipNext,
          countdownSeconds = skipChipCountdownSeconds,
          onCancelCountdown = if (skipChipCountdownSeconds != null) ({}) else null,
          onClick = {},
          modifier = Modifier.align(Alignment.End),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(
          verticalArrangement = Arrangement.spacedBy(2.dp),
          modifier = Modifier.weight(1f, fill = false),
        ) {
          if (!subtitle.isNullOrBlank()) {
            Text(
              text = subtitle,
              style = MaterialTheme.typography.bodyMedium.copy(
                color = Color.White.copy(alpha = 0.80f),
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                shadow = Shadow(color = Color.Black.copy(alpha = 0.6f), blurRadius = 4f),
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            PlayerTitleTextOrLogo(
              title = title,
              logoUrl = logoUrl,
              previewLogo = previewLogo,
              textStyle = MaterialTheme.typography.titleLarge.copy(
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                shadow = Shadow(color = Color.Black.copy(alpha = 0.6f), blurRadius = 6f),
              ),
            )
            Icon(
              imageVector = Icons.Filled.ChevronRight,
              contentDescription = "Episodes / Chapters",
              tint = Color.White.copy(alpha = 0.80f),
              modifier = Modifier.size(22.dp),
            )
          }
        }

        if (skipChipLabel != null && !showBottomActionsPill) {
          IntroSkipChip(
            label = skipChipLabel,
            icon = Icons.Default.SkipNext,
            countdownSeconds = skipChipCountdownSeconds,
            onCancelCountdown = if (skipChipCountdownSeconds != null) ({}) else null,
            onClick = {},
          )
        } else if (showBottomActionsPill) {
          ModernBottomActionsPill(
            onOpenSubtitles = {},
            onOpenAudio = {},
            onOpenExplain = {},
            onOpenMore = {},
            surfaceColor = surfaceColor,
            borderStroke = borderStroke,
          )
        }
      }

      // Full-width seekbar + timers matching ModernSeekbarSection / ModernSeekbarTrack
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(
            modifier = Modifier
              .fillMaxWidth()
              .height(5.dp),
          ) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas
            val cornerRadius = CornerRadius(h / 2f, h / 2f)

            drawRoundRect(
              color = Color.White.copy(alpha = 0.24f),
              size = size,
              cornerRadius = cornerRadius,
            )

            val playedWidth = playedFraction * w
            if (playedWidth > 0.5f) {
              if (useGlowStyle) {
                drawGlowActiveBar(
                  filledWidth = playedWidth,
                  trackHeight = h,
                  primaryColor = themePrimary,
                  isInteracting = false,
                )
              } else {
                drawRoundRect(
                  color = themePrimary,
                  size = Size(playedWidth, h),
                  cornerRadius = cornerRadius,
                )
              }
            }

            val gapWidth = 2.dp.toPx()
            for (chFraction in chapterFractions) {
              if (chFraction > 0.01f && chFraction < 0.99f) {
                val chX = chFraction * w
                drawRect(
                  color = Color.Black.copy(alpha = 0.65f),
                  topLeft = Offset(chX - gapWidth / 2f, 0f),
                  size = Size(gapWidth, h),
                )
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = Utils.prettyTime(positionSeconds.toInt(), false),
            style = MaterialTheme.typography.labelSmall.copy(
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.Medium,
              fontSize = 12.sp,
              color = Color.White.copy(alpha = 0.85f),
              shadow = Shadow(color = Color.Black.copy(alpha = 0.5f), blurRadius = 4f),
            ),
          )
          Text(
            text = Utils.prettyTime((positionSeconds - durationSeconds).toInt(), true),
            style = MaterialTheme.typography.labelSmall.copy(
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.Medium,
              fontSize = 12.sp,
              color = Color.White.copy(alpha = 0.85f),
              shadow = Shadow(color = Color.Black.copy(alpha = 0.5f), blurRadius = 4f),
            ),
          )
        }
      }
    }
  }
}

/**
 * Isolated black-background showcase of the Glow style seekbar, volume capsule,
 * and brightness capsule using the exact production [drawGlowActiveBar] renderer.
 */
@Composable
internal fun GlowSlidersPreviewShowcase(
  modifier: Modifier = Modifier,
) {
  val surfaceColor = Color(0xCC0A0B0E)
  val borderStroke = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
  val themePrimary = MaterialTheme.colorScheme.primary

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color.Black)
      .padding(horizontal = 36.dp, vertical = 28.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Top row: Glow Volume capsule + Glow Brightness capsule side-by-side
      Row(
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Glow Volume capsule
        Surface(
          modifier = Modifier
            .width(196.dp)
            .height(44.dp),
          shape = RoundedCornerShape(22.dp),
          color = surfaceColor,
          border = borderStroke,
        ) {
          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier = Modifier
                .weight(1f)
                .height(24.dp),
              contentAlignment = Alignment.CenterStart,
            ) {
              Canvas(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(6.dp),
              ) {
                val radius = CornerRadius(size.height / 2f, size.height / 2f)
                drawRoundRect(
                  color = Color.White.copy(alpha = 0.24f),
                  size = size,
                  cornerRadius = radius,
                )
                drawGlowActiveBar(
                  filledWidth = size.width * 0.74f,
                  trackHeight = size.height,
                  primaryColor = themePrimary,
                  isInteracting = true,
                )
              }
            }
            Icon(
              imageVector = Icons.AutoMirrored.Filled.VolumeUp,
              contentDescription = "Volume",
              tint = Color.White,
              modifier = Modifier.size(20.dp),
            )
          }
        }

        // Glow Brightness capsule
        Surface(
          modifier = Modifier
            .width(196.dp)
            .height(44.dp),
          shape = RoundedCornerShape(22.dp),
          color = surfaceColor,
          border = borderStroke,
        ) {
          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier = Modifier
                .weight(1f)
                .height(24.dp),
              contentAlignment = Alignment.CenterStart,
            ) {
              Canvas(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(6.dp),
              ) {
                val radius = CornerRadius(size.height / 2f, size.height / 2f)
                drawRoundRect(
                  color = Color.White.copy(alpha = 0.24f),
                  size = size,
                  cornerRadius = radius,
                )
                drawGlowActiveBar(
                  filledWidth = size.width * 0.58f,
                  trackHeight = size.height,
                  primaryColor = themePrimary,
                  isInteracting = true,
                )
              }
            }
            Icon(
              imageVector = Icons.Default.BrightnessMedium,
              contentDescription = "Brightness",
              tint = Color.White,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      // Full-width Glow Seekbar with chapter ticks & timers
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(28.dp),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(
            modifier = Modifier
              .fillMaxWidth()
              .height(6.dp),
          ) {
            val w = size.width
            val h = size.height
            val radius = CornerRadius(h / 2f, h / 2f)
            val playedWidth = w * 0.62f

            drawRoundRect(
              color = Color.White.copy(alpha = 0.22f),
              size = size,
              cornerRadius = radius,
            )
            drawGlowActiveBar(
              filledWidth = playedWidth,
              trackHeight = h,
              primaryColor = themePrimary,
              isInteracting = true,
            )
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "06:12",
            style = MaterialTheme.typography.labelSmall.copy(
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.Medium,
              fontSize = 12.sp,
              color = Color.White.copy(alpha = 0.85f),
            ),
          )
          Text(
            text = "-03:44",
            style = MaterialTheme.typography.labelSmall.copy(
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.Medium,
              fontSize = 12.sp,
              color = Color.White.copy(alpha = 0.85f),
            ),
          )
        }
      }
    }
  }
}

/**
 * Isolated black-background showcase of Tap-to-Peek End-Time Clock
 * showing the Standard seekbar with "Ends 9:00 PM" on the right timer.
 */
@Composable
internal fun EndTimeClockPreviewShowcase(
  modifier: Modifier = Modifier,
) {
  val themePrimary = MaterialTheme.colorScheme.primary

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color.Black)
      .padding(horizontal = 36.dp, vertical = 28.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Canvas(
          modifier = Modifier
            .fillMaxWidth()
            .height(5.dp),
        ) {
          val w = size.width
          val h = size.height
          val radius = CornerRadius(h / 2f, h / 2f)
          drawRoundRect(
            color = Color.White.copy(alpha = 0.24f),
            size = size,
            cornerRadius = radius,
          )
          drawRoundRect(
            color = themePrimary,
            size = Size(w * 0.42f, h),
            cornerRadius = radius,
          )
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "04:12",
          style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            color = Color.White.copy(alpha = 0.85f),
          ),
        )
        Text(
          text = "Ends 9:00 PM",
          style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            color = Color.White.copy(alpha = 0.85f),
          ),
        )
      }
    }
  }
}
