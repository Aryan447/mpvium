package app.aryan447.mpvium.ui.player.controls

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOn
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.ShuffleOn
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.ui.draw.rotate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.preferences.PlayerButton
import app.aryan447.mpvium.preferences.PlayerLayout
import app.aryan447.mpvium.preferences.preference.collectAsState
import app.aryan447.mpvium.ui.player.Panels
import app.aryan447.mpvium.ui.player.PlayerActivity
import app.aryan447.mpvium.ui.player.PlayerViewModel
import app.aryan447.mpvium.ui.player.Sheets
import app.aryan447.mpvium.ui.player.VideoAspect
import app.aryan447.mpvium.ui.player.controls.ModernChrome
import app.aryan447.mpvium.ui.player.controls.components.ControlsButton
import app.aryan447.mpvium.ui.player.controls.components.CurrentChapter
import app.aryan447.mpvium.ui.player.controls.components.PlayerPillButton
import app.aryan447.mpvium.ui.theme.spacing
import dev.vivvvek.seeker.Segment
import java.util.Locale

/**
 * Formats a time value in seconds as `MM:SS` (or `H:MM:SS` when >= 1 hour) for on-screen display.
 * Uses [Locale.ROOT] to guarantee ASCII digits on Arabic and Persian locales.
 */
internal fun formatTimestamp(seconds: Double): String {
  val totalSec = seconds.toInt()
  val h = totalSec / 3600
  val m = (totalSec % 3600) / 60
  val s = totalSec % 60
  return if (h > 0) {
    String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s)
  } else {
    String.format(Locale.ROOT, "%02d:%02d", m, s)
  }
}

/**
 * Builds a zero-filled placeholder matching the maximum width of [formatTimestamp]
 * for a given duration, allowing UI elements to reserve space upfront and avoid layout jumps.
 */
internal fun timestampPlaceholder(durationSeconds: Int): String =
  formatTimestamp(durationSeconds.toDouble()).map { if (it.isDigit()) '0' else it }.joinToString("")

/**
 * Point A/B button for the A-B loop control.
 *
 * Displays the formatted [timestamp] (or [label] when unset) with a transparent background
 * until set. Reserves minimum width based on [maxTimestamp] (falling back to `"0:00:00"`
 * when `null` or zero) to prevent layout jumps.
 */
@Composable
private fun ABLoopPointButton(
  label: String,
  timestamp: Double?,
  maxTimestamp: Int?,
  buttonSize: Dp,
  textStyle: TextStyle,
  defaultTextColor: Color,
  activeFillColor: Color,
  activeContentColor: Color,
  onClick: () -> Unit,
) {
  val isSet = timestamp != null
  Surface(
    shape = CircleShape,
    color = if (isSet) activeFillColor else Color.Transparent,
    modifier = Modifier
      .height(buttonSize - 4.dp)
      .widthIn(min = buttonSize - 4.dp)
      .clip(CircleShape)
      .clickable(onClick = onClick),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.padding(horizontal = 8.dp),
    ) {
      Text(
        text = maxTimestamp?.takeIf { it > 0 }?.let { timestampPlaceholder(it) } ?: "0:00:00",
        style = textStyle,
        fontFamily = FontFamily.Monospace,
        maxLines = 1,
        modifier = Modifier
          .alpha(0f)
          .clearAndSetSemantics {},
      )
      Text(
        text = timestamp?.let(::formatTimestamp) ?: label,
        style = textStyle,
        fontFamily = FontFamily.Monospace,
        maxLines = 1,
        color = if (isSet) activeContentColor else defaultTextColor,
      )
    }
  }
}

/**
 * Clear/close button for the A-B loop control.
 * Always has a background in Classic mode.
 */
@Composable
private fun ABLoopCloseButton(
  contentDescription: String,
  buttonSize: Dp,
  isModern: Boolean,
  fillColor: Color,
  borderColor: Color,
  iconTint: Color,
  onClick: () -> Unit,
) {
  Surface(
    shape = CircleShape,
    color = if (isModern) Color.Transparent else fillColor,
    border = if (isModern) null else BorderStroke(1.dp, borderColor),
    modifier = Modifier
      .size(buttonSize - 4.dp)
      .clip(CircleShape)
      .clickable(onClick = onClick),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = Icons.Default.Close,
        contentDescription = contentDescription,
        tint = iconTint,
        modifier = Modifier.size(16.dp),
      )
    }
  }
}

@Composable
fun RenderPlayerButton(
  button: PlayerButton,
  chapters: List<Segment>,
  currentChapter: Int?,
  isPortrait: Boolean,
  isSpeedNonOne: Boolean,
  currentZoom: Float,
  aspect: VideoAspect,
  mediaTitle: String?,
  hideBackground: Boolean,
  decoder: app.aryan447.mpvium.ui.player.Decoder,
  playbackSpeed: Float,
  onBackPress: () -> Unit,
  onOpenSheet: (Sheets) -> Unit,
  onOpenPanel: (Panels) -> Unit,
  viewModel: PlayerViewModel,
  activity: PlayerActivity,
  buttonSize: Dp = 40.dp,
) {
  val clickEvent = LocalPlayerButtonsClickEvent.current
  val colors = LocalPlayerColors.current
  val playerLayout = LocalPlayerLayout.current
  val isModern = playerLayout == PlayerLayout.MODERN || playerLayout == PlayerLayout.ZEN
  val iconButtonSize = if (isModern) 20.dp else buttonSize
  when (button) {
    PlayerButton.BACK_ARROW -> {
      ControlsButton(
        icon = Icons.AutoMirrored.Default.ArrowBack,
        onClick = onBackPress,
        modifier = Modifier.size(iconButtonSize),
      )
    }

    PlayerButton.VIDEO_TITLE -> {
      val playlistModeEnabled = viewModel.hasPlaylistSupport()

      PlayerPillButton(
        onClick = {
          clickEvent()
          onOpenSheet(Sheets.Playlist)
        },
        enabled = playlistModeEnabled,
        hideBackground = hideBackground,
        height = buttonSize,
        modifier = Modifier.widthIn(max = 220.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
          modifier =
            Modifier.padding(
              horizontal = if (hideBackground) {
                MaterialTheme.spacing.extraSmall
              } else {
                MaterialTheme.spacing.medium
              },
              vertical = MaterialTheme.spacing.small,
            ),
        ) {
          viewModel.getPlaylistInfo()?.let { playlistInfo ->
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = if (hideBackground) MaterialTheme.colorScheme.primary.copy(alpha = 0.20f) else Color.Transparent,
              modifier = Modifier.padding(end = MaterialTheme.spacing.extraSmall),
            ) {
              Text(
                text = playlistInfo,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium.copy(
                  fontWeight = FontWeight.SemiBold,
                  shadow = if (hideBackground) Shadow(
                    color = Color.Black.copy(alpha = 0.75f),
                    offset = Offset(0f, 1f),
                    blurRadius = 4f,
                  ) else null,
                ),
                maxLines = 1,
                overflow = TextOverflow.Visible,
                fontFamily = FontFamily.Monospace,
                color = if (hideBackground) colors.activeOnVideoContent else colors.accent,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
          Text(
            text = mediaTitle ?: "",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = if (hideBackground) {
              MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold,
                shadow = Shadow(
                  color = Color.Black.copy(alpha = 0.85f),
                  offset = Offset(0f, 2f),
                  blurRadius = 6f,
                ),
              )
            } else {
              MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
            },
            color = if (hideBackground) colors.onVideoContent else colors.controlContent,
            modifier = Modifier.weight(1f, fill = false),
          )
        }
      }
    }

    PlayerButton.BOOKMARKS_CHAPTERS -> {
      if (chapters.isNotEmpty()) {
        ControlsButton(
          Icons.Default.Bookmarks,
          onClick = { onOpenSheet(Sheets.Chapters) },
          modifier = Modifier.size(iconButtonSize),
        )
      }
    }

    PlayerButton.PLAYBACK_SPEED -> {
      if (isSpeedNonOne) {
        PlayerPillButton(
          onClick = {
            clickEvent()
            onOpenSheet(Sheets.PlaybackSpeed)
          },
          hideBackground = hideBackground,
          height = buttonSize,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isModern) 4.dp else MaterialTheme.spacing.extraSmall),
            modifier = Modifier.padding(
              horizontal = if (isModern) MaterialTheme.spacing.smaller else MaterialTheme.spacing.small,
              vertical = if (isModern) 0.dp else MaterialTheme.spacing.small,
            ),
          ) {
            Icon(
              imageVector = Icons.Default.Speed,
              contentDescription = "Playback Speed",
              tint = if (isModern) colors.accent else if (hideBackground) colors.onVideoContent else colors.accent,
              modifier = Modifier.size(if (isModern) 18.dp else 20.dp),
            )
            Text(
              text = String.format("%.2fx", playbackSpeed),
              maxLines = 1,
              style = if (isModern) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium,
              fontFamily = FontFamily.Monospace,
            )
          }
        }
      } else {
        ControlsButton(
          icon = Icons.Default.Speed,
          onClick = { onOpenSheet(Sheets.PlaybackSpeed) },
          modifier = Modifier.size(iconButtonSize),
        )
      }
    }

    PlayerButton.DECODER -> {
      PlayerPillButton(
        onClick = {
          clickEvent()
          onOpenSheet(Sheets.Decoders)
        },
        hideBackground = hideBackground,
        height = buttonSize,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier =
            Modifier
              .padding(
                horizontal = if (isModern) MaterialTheme.spacing.smaller else MaterialTheme.spacing.medium,
                vertical = if (isModern) 0.dp else MaterialTheme.spacing.small,
              ),
        ) {
          Text(
            text = decoder.title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = if (isModern) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
          )
        }
      }
    }

    PlayerButton.SCREEN_ROTATION -> {
      ControlsButton(
        icon = Icons.Default.ScreenRotation,
        onClick = viewModel::cycleScreenRotations,
        modifier = Modifier.size(iconButtonSize),
      )
    }

    PlayerButton.FRAME_NAVIGATION -> {
      val isExpanded by viewModel.isFrameNavigationExpanded.collectAsState()
      val isSnapshotLoading by viewModel.isSnapshotLoading.collectAsState()
      val context = LocalContext.current

      AnimatedContent(
        targetState = isExpanded,
        transitionSpec = {
          (fadeIn(animationSpec = tween(200)) + expandHorizontally(animationSpec = tween(250)))
            .togetherWith(fadeOut(animationSpec = tween(200)) + shrinkHorizontally(animationSpec = tween(250)))
            .using(SizeTransform(clip = false))
        },
        label = "FrameNavExpandCollapse",
      ) { expanded ->
        if (expanded) {
          Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = if (hideBackground) Color.Transparent else colors.controlFill,
            border = if (hideBackground) null else BorderStroke(1.dp, colors.controlBorder),
            modifier = Modifier.height(buttonSize),
          ) {
            Row(
              horizontalArrangement = Arrangement.spacedBy(2.dp),
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 4.dp),
            ) {
              // Previous frame button
              Surface(
                shape = CircleShape,
                color = Color.Transparent,
                modifier = Modifier
                  .size(buttonSize - 4.dp)
                  .clip(CircleShape)
                  .clickable(onClick = {
                    viewModel.frameStepBackward()
                    viewModel.resetFrameNavigationTimer()
                  }),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Default.FastRewind,
                    contentDescription = "Previous Frame",
                    tint = if (hideBackground) colors.onVideoIconContent else colors.controlIconContent,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }

              // Camera / Loading button
              if (isSnapshotLoading) {
                Surface(
                  shape = CircleShape,
                  color = colors.controlFill,
                  border = BorderStroke(1.dp, colors.controlBorder),
                  modifier = Modifier.size(buttonSize - 4.dp),
                ) {
                  Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(16.dp),
                      strokeWidth = 2.dp,
                      color = if (hideBackground) colors.onVideoContent else colors.accent,
                    )
                  }
                }
              } else {
                @OptIn(ExperimentalFoundationApi::class)
                Surface(
                  shape = CircleShape,
                  color = colors.controlFill,
                  border = BorderStroke(1.dp, colors.controlBorder),
                  modifier = Modifier
                    .size(buttonSize - 4.dp)
                    .clip(CircleShape)
                    .combinedClickable(
                      onClick = {
                        viewModel.takeSnapshot(context)
                        viewModel.resetFrameNavigationTimer()
                      },
                      onLongClick = { onOpenSheet(Sheets.FrameNavigation) },
                    ),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Default.CameraAlt,
                      contentDescription = "Take Screenshot",
                      tint = if (hideBackground) colors.onVideoIconContent else colors.controlIconContent,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
              }

              // Next frame button
              Surface(
                shape = CircleShape,
                color = Color.Transparent,
                modifier = Modifier
                  .size(buttonSize - 4.dp)
                  .clip(CircleShape)
                  .clickable(onClick = {
                    viewModel.frameStepForward()
                    viewModel.resetFrameNavigationTimer()
                  }),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Default.FastForward,
                    contentDescription = "Next Frame",
                    tint = if (hideBackground) colors.onVideoIconContent else colors.controlIconContent,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            }
          }
        } else {
          // Collapsed: Show camera icon button
          ControlsButton(
            icon = Icons.Default.Camera,
            onClick = viewModel::toggleFrameNavigationExpanded,
            onLongClick = { onOpenSheet(Sheets.FrameNavigation) },
            modifier = Modifier.size(iconButtonSize),
          )
        }
      }
    }

    PlayerButton.VIDEO_ZOOM -> {
      if (kotlin.math.abs(currentZoom) >= 0.005f) {
        PlayerPillButton(
          onClick = {
            clickEvent()
            onOpenSheet(Sheets.VideoZoom)
          },
          onLongClick = {
            clickEvent()
            viewModel.resetVideoZoom()
          },
          hideBackground = hideBackground,
          height = buttonSize,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isModern) 4.dp else MaterialTheme.spacing.extraSmall),
            modifier = Modifier.padding(
              horizontal = if (isModern) MaterialTheme.spacing.smaller else MaterialTheme.spacing.small,
              vertical = if (isModern) 0.dp else MaterialTheme.spacing.small,
            ),
          ) {
            Icon(
              imageVector = Icons.Default.ZoomIn,
              contentDescription = "Video Zoom",
              tint = colors.accent,
              modifier = Modifier.size(if (isModern) 18.dp else 20.dp),
            )
            Text(
              text = String.format("%.0f%%", currentZoom * 100),
              maxLines = 1,
              style = if (isModern) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium,
              fontFamily = FontFamily.Monospace,
            )
          }
        }
      } else {
        ControlsButton(
          Icons.Default.ZoomIn,
          onClick = {
            clickEvent()
            onOpenSheet(Sheets.VideoZoom)
          },
          onLongClick = { viewModel.resetVideoZoom() },
          modifier = Modifier.size(iconButtonSize),
        )
      }
    }

    PlayerButton.PICTURE_IN_PICTURE -> {
      ControlsButton(
        Icons.Default.PictureInPictureAlt,
        onClick = { activity.enterPipModeHidingOverlay() },
        modifier = Modifier.size(iconButtonSize),
      )
    }

    PlayerButton.ASPECT_RATIO -> {
      ControlsButton(
        icon =
          when (aspect) {
            VideoAspect.Fit -> Icons.Default.AspectRatio
            VideoAspect.Stretch -> Icons.Default.ZoomOutMap
            VideoAspect.Crop -> Icons.Default.FitScreen
            VideoAspect.DynamicCrop -> ImageVector.vectorResource(R.drawable.ic_dynamic_crop_24)
          },
        onClick = {
          when (aspect) {
            VideoAspect.Fit -> viewModel.changeVideoAspect(VideoAspect.Stretch)
            VideoAspect.Stretch -> viewModel.changeVideoAspect(VideoAspect.Crop)
            VideoAspect.Crop -> viewModel.changeVideoAspect(VideoAspect.DynamicCrop)
            VideoAspect.DynamicCrop -> viewModel.changeVideoAspect(VideoAspect.Fit)
          }
        },
        onLongClick = { onOpenSheet(Sheets.AspectRatios) },
        modifier = Modifier.size(iconButtonSize),
      )
    }

    PlayerButton.LOCK_CONTROLS -> {
      ControlsButton(
        Icons.Default.LockOpen,
        onClick = viewModel::lockControls,
        modifier = Modifier.size(iconButtonSize),
      )
    }

    PlayerButton.AUDIO_TRACK -> {
      ControlsButton(
        Icons.Default.Audiotrack,
        onClick = { onOpenSheet(Sheets.AudioTracks) },
        onLongClick = { onOpenPanel(Panels.AudioDelay) },
        modifier = Modifier.size(iconButtonSize),
      )
    }

    PlayerButton.SUBTITLES -> {
      ControlsButton(
        Icons.Default.Subtitles,
        onClick = { onOpenSheet(Sheets.SubtitleTracks) },
        onLongClick = { onOpenPanel(Panels.SubtitleDelay) },
        modifier = Modifier.size(iconButtonSize),
      )
    }

    PlayerButton.MORE_OPTIONS -> {
      ControlsButton(
        Icons.Default.MoreVert,
        onClick = { onOpenSheet(Sheets.More) },
        onLongClick = { onOpenPanel(Panels.VideoFilters) },
        modifier = Modifier.size(iconButtonSize),
      )
    }

    PlayerButton.EXPLAIN -> {
      ControlsButton(
        Icons.Default.MenuBook,
        onClick = { onOpenSheet(Sheets.Explain) },
        modifier = Modifier.size(iconButtonSize),
      )
    }

    PlayerButton.CURRENT_CHAPTER -> {
      AnimatedVisibility(
        chapters.getOrNull(currentChapter ?: 0) != null,
        enter = fadeIn(),
        exit = fadeOut(),
      ) {
        chapters.getOrNull(currentChapter ?: 0)?.let { chapter ->
          CurrentChapter(
            chapter = chapter,
            onClick = { onOpenSheet(Sheets.Chapters) },
            height = buttonSize,
            hideBackground = hideBackground,
          )
        }
      }
    }

    PlayerButton.REPEAT_MODE -> {
      val repeatMode by viewModel.repeatMode.collectAsState()
      val icon = when (repeatMode) {
        app.aryan447.mpvium.ui.player.RepeatMode.OFF -> Icons.Default.Repeat
        app.aryan447.mpvium.ui.player.RepeatMode.ONE -> Icons.Default.RepeatOne
        app.aryan447.mpvium.ui.player.RepeatMode.ALL -> Icons.Default.RepeatOn
      }
      ControlsButton(
        icon = icon,
        onClick = viewModel::cycleRepeatMode,
        active = repeatMode != app.aryan447.mpvium.ui.player.RepeatMode.OFF,
        modifier = Modifier.size(iconButtonSize),
      )
    }

    PlayerButton.CUSTOM_SKIP -> {
      val playerPreferences = org.koin.compose.koinInject<app.aryan447.mpvium.preferences.PlayerPreferences>()
      ControlsButton(
        icon = Icons.Default.FastForward,
        onClick = { viewModel.seekBy(playerPreferences.customSkipDuration.get()) },
        modifier = Modifier.size(iconButtonSize),
      )
    }

    PlayerButton.CLARIFY_REWIND -> {
      val clarifyActive by viewModel.clarifyRewindActive.collectAsState()
      ControlsButton(
        icon = Icons.Filled.Hearing,
        onClick = viewModel::triggerClarifyRewind,
        active = clarifyActive,
        modifier = Modifier.size(iconButtonSize),
      )
    }

    PlayerButton.SKIP_INTRO,
    PlayerButton.SKIP_RECAP -> {
      val playerPreferences = org.koin.compose.koinInject<app.aryan447.mpvium.preferences.PlayerPreferences>()
      val skipDuration = if (button == PlayerButton.SKIP_INTRO) {
        playerPreferences.skipIntroDuration.get()
      } else {
        playerPreferences.skipRecapDuration.get()
      }
      ControlsButton(
        icon = Icons.Default.FastForward,
        onClick = { viewModel.seekBy(skipDuration) },
        modifier = Modifier.size(iconButtonSize),
      )
    }

    PlayerButton.SHUFFLE -> {
      // Only show shuffle button if there's a playlist (more than one video)
      if (viewModel.hasPlaylistSupport()) {
        val shuffleEnabled by viewModel.shuffleEnabled.collectAsState()
        ControlsButton(
          icon = if (shuffleEnabled) Icons.Default.ShuffleOn else Icons.Default.Shuffle,
          onClick = viewModel::toggleShuffle,
          active = shuffleEnabled,
          modifier = Modifier.size(iconButtonSize),
        )
      }
    }

    PlayerButton.MIRROR -> {
      val isMirrored by viewModel.isMirrored.collectAsState()
      ControlsButton(
        icon = Icons.Default.Flip,
        onClick = viewModel::toggleMirroring,
        active = isMirrored,
        modifier = Modifier.size(iconButtonSize),
      )
    }

    PlayerButton.VERTICAL_FLIP -> {
      val isVerticalFlipped by viewModel.isVerticalFlipped.collectAsState()
      val vFlipColor =
        when {
          isModern && isVerticalFlipped -> colors.accent
          isModern -> ModernChrome.glyph
          isVerticalFlipped && hideBackground -> colors.activeOnVideoContent
          isVerticalFlipped -> colors.activeContent
          hideBackground -> colors.onVideoIconContent
          else -> colors.controlIconContent
        }
      Surface(
        shape = CircleShape,
        color =
          when {
            isModern || hideBackground -> Color.Transparent
            isVerticalFlipped -> colors.activeFill
            else -> colors.controlFill
          },
        contentColor = vFlipColor,
        border = if (isModern || hideBackground) null else BorderStroke(1.dp, colors.controlBorder),
        modifier = Modifier
          .size(iconButtonSize)
          .clip(CircleShape)
          .clickable(onClick = viewModel::toggleVerticalFlip),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Default.Flip,
            contentDescription = "Vertical Flip",
            tint = vFlipColor,
            modifier = Modifier
              .size(20.dp)
              .rotate(90f),
          )
        }
      }
    }

    PlayerButton.AB_LOOP -> {
      val isExpanded by viewModel.isABLoopExpanded.collectAsState()
      val duration by viewModel.durationFlow.collectAsState()
      val loopA by viewModel.abLoopA.collectAsState()
      val loopB by viewModel.abLoopB.collectAsState()

      AnimatedContent(
        targetState = isExpanded,
        transitionSpec = {
          (fadeIn(animationSpec = tween(200)) + expandHorizontally(animationSpec = tween(250)))
            .togetherWith(fadeOut(animationSpec = tween(200)) + shrinkHorizontally(animationSpec = tween(250)))
            .using(SizeTransform(clip = false))
        },
        label = "ABLoopExpandCollapse",
      ) { expanded ->
        if (expanded) {
          val abTextStyle = if (isModern) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge
          val abDefaultTextColor = when {
            isModern -> ModernChrome.glyph
            hideBackground -> colors.onVideoContent
            else -> colors.controlContent
          }
          Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = if (isModern || hideBackground) Color.Transparent else colors.controlFill,
            border = if (isModern || hideBackground) null else BorderStroke(1.dp, colors.controlBorder),
            modifier = Modifier.height(buttonSize),
          ) {
            Row(
              horizontalArrangement = Arrangement.spacedBy(2.dp),
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 4.dp),
            ) {

              ABLoopPointButton(
                label = "A",
                timestamp = loopA,
                maxTimestamp = duration,
                buttonSize = buttonSize,
                textStyle = abTextStyle,
                defaultTextColor = abDefaultTextColor,
                activeFillColor = colors.activeFill,
                activeContentColor = colors.activeContent,
              ) {
                viewModel.setLoopA()
              }

              val hasPoints = loopA != null || loopB != null

              ABLoopCloseButton(
                contentDescription = stringResource(if (hasPoints) R.string.player_ab_clear else R.string.player_ab_collapse),
                buttonSize = buttonSize,
                isModern = isModern,
                fillColor = colors.controlFill,
                borderColor = colors.controlBorder,
                iconTint = if (isModern) ModernChrome.glyph else colors.controlIconContent,
                onClick = viewModel::clearABLoopOrCollapsePanel
              )

              ABLoopPointButton(
                label = "B",
                timestamp = loopB,
                maxTimestamp = duration,
                buttonSize = buttonSize,
                textStyle = abTextStyle,
                defaultTextColor = abDefaultTextColor,
                activeFillColor = colors.activeFill,
                activeContentColor = colors.activeContent,
              ) {
                viewModel.setLoopB()
              }
            }
          }
        } else {
          // Collapsed: Show Autorenew icon
          ControlsButton(
            icon = Icons.Outlined.Autorenew,
            onClick = viewModel::toggleABLoopExpanded,
            title = "AB Loop",
            active = loopA != null && loopB != null,
            modifier = Modifier.size(iconButtonSize),
          )
        }
      }
    }

    PlayerButton.BACKGROUND_PLAYBACK -> {
      ControlsButton(
        icon = Icons.Default.Headset,
        onClick = { activity.triggerBackgroundPlayback() },
        modifier = Modifier.size(iconButtonSize),
      )
    }

    PlayerButton.HOLD_GESTURE_TOGGLE -> {
      val playerPreferences = org.koin.compose.koinInject<app.aryan447.mpvium.preferences.PlayerPreferences>()
      val holdGestureMode by playerPreferences.holdGestureMode.collectAsState()
      val isSpeedBoost = holdGestureMode == app.aryan447.mpvium.ui.player.HoldGestureMode.SpeedBoost
      ControlsButton(
        icon = if (isSpeedBoost) Icons.Default.Speed else Icons.Default.SwapVert,
        onClick = {
          playerPreferences.holdGestureMode.set(
            if (isSpeedBoost) {
              app.aryan447.mpvium.ui.player.HoldGestureMode.BrightnessVolume
            } else {
              app.aryan447.mpvium.ui.player.HoldGestureMode.SpeedBoost
            },
          )
        },
        title = if (isSpeedBoost) "Hold for speed boost" else "Hold for brightness / volume",
        active = isSpeedBoost,
        modifier = Modifier.size(iconButtonSize),
      )
    }

    PlayerButton.STREAM_QUALITY -> {
      ControlsButton(
        icon = button.icon,
        onClick = {
          clickEvent()
          onOpenSheet(Sheets.StreamQuality)
        },
        title = stringResource(R.string.player_quality_title),
        modifier = Modifier.size(iconButtonSize),
      )
    }

    PlayerButton.NONE -> { /* Do nothing */
    }
  }
}

/**
 * Reads [position] (the playback position, polled ~24 times a second while
 * the controls are shown) inside its own restart scope, so each tick only
 * recomposes [content] instead of the whole controls layout around it.
 */
@Composable
internal fun WithLivePosition(
  position: () -> Float,
  content: @Composable (position: Float) -> Unit,
) {
  content(position())
}
