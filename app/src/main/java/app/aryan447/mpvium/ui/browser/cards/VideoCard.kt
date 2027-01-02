package app.aryan447.mpvium.ui.browser.cards

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.PlayArrow
import app.aryan447.mpvium.utils.storage.FileTypeUtils
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import app.aryan447.mpvium.ui.theme.AppTheme
import app.aryan447.mpvium.ui.theme.GlassKind
import app.aryan447.mpvium.ui.theme.LocalAppTheme
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.glassChrome
import app.aryan447.mpvium.ui.theme.glassIsDark
import app.aryan447.mpvium.ui.theme.glassSurfaceStyle
import app.aryan447.mpvium.ui.theme.rememberGlassBackdrop
import app.aryan447.mpvium.ui.theme.cinemaFilmStrip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import app.aryan447.mpvium.R
import app.aryan447.mpvium.domain.media.model.Video
import app.aryan447.mpvium.domain.thumbnail.ThumbnailRepository
import app.aryan447.mpvium.ui.splash.LocalSplashFinished
import app.aryan447.mpvium.preferences.AppearancePreferences
import app.aryan447.mpvium.preferences.BrowserPreferences
import app.aryan447.mpvium.preferences.preference.collectAsState
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import app.aryan447.mpvium.ui.browser.components.MotionPreviewOverlay
import app.aryan447.mpvium.ui.browser.components.rememberMotionPreviewActive
import app.aryan447.mpvium.ui.utils.tvFocusHighlight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import kotlin.math.roundToInt

@Composable
fun VideoCard(
  video: Video,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  isRecentlyPlayed: Boolean = false,
  onLongClick: (() -> Unit)? = null,
  isSelected: Boolean = false,
  progressPercentage: Float? = null,
  isOldAndUnplayed: Boolean = false,
  isWatched: Boolean = false,
  onThumbClick: () -> Unit = {},
  isGridMode: Boolean = false,
  gridColumns: Int = 1,
  showSubtitleIndicator: Boolean = true,
  overrideShowSizeChip: Boolean? = null,
  overrideShowResolutionChip: Boolean? = null,
  useFolderNameStyle: Boolean = false,
  allowThumbnailGeneration: Boolean = true,
) {
  val appearancePreferences = koinInject<AppearancePreferences>()
  val browserPreferences = koinInject<BrowserPreferences>()
  val unlimitedNameLines by appearancePreferences.unlimitedNameLines.collectAsState()
  val showThumbnails by browserPreferences.showVideoThumbnails.collectAsState()
  val showSizeChipPref by browserPreferences.showSizeChip.collectAsState()
  val showResolutionChipPref by browserPreferences.showResolutionChip.collectAsState()
  val showFramerateInResolution by browserPreferences.showFramerateInResolution.collectAsState()
  val showProgressBar by browserPreferences.showProgressBar.collectAsState()
  val showDateChip by browserPreferences.showDateChip.collectAsState()
  val showUnplayedOldVideoLabel by appearancePreferences.showUnplayedOldVideoLabel.collectAsState()
  val unplayedOldVideoDays by appearancePreferences.unplayedOldVideoDays.collectAsState()
  val manualNewVideos by browserPreferences.manualNewVideos.collectAsState()
  val maxLines = if (unlimitedNameLines) Int.MAX_VALUE else 2
  val isCinema = LocalAppTheme.current == AppTheme.Cinema

  // Manual "Mark as New" forces the NEW badge even for older files. Automatic
  // NEW still requires the file to be within the recency threshold.
  val isManuallyMarkedNew = remember(manualNewVideos, video.path) {
    manualNewVideos.contains(video.path)
  }
  val showNewBadge = remember(
    showUnplayedOldVideoLabel,
    isOldAndUnplayed,
    isManuallyMarkedNew,
    video.dateModified,
    unplayedOldVideoDays,
  ) {
    showUnplayedOldVideoLabel && isOldAndUnplayed &&
      (isManuallyMarkedNew || isWithinNewThreshold(video.dateModified, unplayedOldVideoDays))
  }

  // Use override parameters if provided, otherwise use preferences
  val showSizeChip = overrideShowSizeChip ?: showSizeChipPref
  val showResolutionChip = overrideShowResolutionChip ?: showResolutionChipPref
  val motionPreviewEnabled by appearancePreferences.motionPreviewEnabled.collectAsState()
  val cardInteraction = remember { MutableInteractionSource() }
  val thumbInteraction = remember { MutableInteractionSource() }
  val isCardMotionActive = rememberMotionPreviewActive(
    interactionSource = cardInteraction,
    enabled = motionPreviewEnabled && showThumbnails,
  )
  val isThumbMotionActive = rememberMotionPreviewActive(
    interactionSource = thumbInteraction,
    enabled = motionPreviewEnabled && showThumbnails,
  )
  val motionPreviewActive = isCardMotionActive || isThumbMotionActive

  val isGlass = LocalGlass.current
  val useGlassCard = isGlass && !isSelected
  val cardBackdrop = rememberGlassBackdrop()
  val cardGlassStyle = glassSurfaceStyle(isDark = glassIsDark(), kind = GlassKind.Card)
  val glassShape = RoundedCornerShape(14.dp)

  Card(
    modifier = modifier
      .fillMaxWidth()
      .tvFocusHighlight(
        shape = if (isGlass) glassShape else CardDefaults.shape,
        interactionSource = cardInteraction,
        scale = 1.03f,
      )
      .glassChrome(
        state = cardBackdrop,
        style = cardGlassStyle,
        shape = glassShape,
        enabled = useGlassCard,
        rim = true,
      )
      .combinedClickable(
        interactionSource = cardInteraction,
        indication = null,
        onClick = onClick,
        onLongClick = onLongClick,
      ),
    shape = if (isGlass) glassShape else CardDefaults.shape,
    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
  ) {
    if (isGridMode) {
      // GRID LAYOUT - Vertical arrangement
      Column(
        modifier = Modifier
          . fillMaxWidth()
          .background(
            if (isSelected) {
              MaterialTheme.colorScheme.tertiary. copy(alpha = 0.3f)
            } else {
              Color. Transparent
            },
          )
          .padding(12.dp),
        horizontalAlignment = if (gridColumns == 1) Alignment.Start else Alignment.CenterHorizontally,
      ) {
        val thumbnailRepository = koinInject<ThumbnailRepository>()
        val thumbWidthDp = 160.dp
        val aspect = 16f / 9f
        val thumbWidthPx = with(LocalDensity.current) { thumbWidthDp.roundToPx() }
        val thumbHeightPx = (thumbWidthPx / aspect).roundToInt()

        val thumbnailKey =
          remember(video.id, video.dateModified, video.size, thumbWidthPx, thumbHeightPx) {
            thumbnailRepository.thumbnailKey(video, thumbWidthPx, thumbHeightPx)
          }

        var thumbnail by remember(thumbnailKey) {
          mutableStateOf(thumbnailRepository.getThumbnailFromMemory(video, thumbWidthPx, thumbHeightPx))
        }

        // Update thumbnail when the repository emits that this key became ready (folder prefetch or any other source).
        LaunchedEffect(thumbnailKey) {
          thumbnailRepository.thumbnailReadyKeys
            .filter { it == thumbnailKey }
            .collect {
              thumbnail = thumbnailRepository.getThumbnailFromMemory(video, thumbWidthPx, thumbHeightPx)
            }
        }

        val isPlaylistFile = remember(video.displayName) { FileTypeUtils.isPlaylistFileName(video.displayName) }

        // Optional immediate generation (used on screens that don't run folder-wide sequential generation).
        val isSplashFinished = LocalSplashFinished.current
        LaunchedEffect(thumbnailKey, allowThumbnailGeneration, showThumbnails, isPlaylistFile, isSplashFinished) {
          if (isSplashFinished && thumbnail == null && showThumbnails && !isPlaylistFile) {
            thumbnail =
              withContext(Dispatchers.IO) {
                if (allowThumbnailGeneration) {
                  thumbnailRepository.getThumbnail(video, thumbWidthPx, thumbHeightPx)
                } else {
                  thumbnailRepository.getCachedThumbnail(video, thumbWidthPx, thumbHeightPx)
                }
              }
          }
        }

        // Thumbnail
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .then(if (isCinema) Modifier.cinemaFilmStrip(enabled = true) else Modifier)
            .combinedClickable(
              interactionSource = thumbInteraction,
              indication = null,
              onClick = onThumbClick,
              onLongClick = onLongClick,
            ),
          contentAlignment = Alignment.Center,
        ) {
          if (isPlaylistFile) {
            Icon(
              Icons.AutoMirrored.Filled.PlaylistPlay,
              contentDescription = "Playlist",
              modifier = Modifier.size(48.dp),
              tint = MaterialTheme.colorScheme.primary,
            )
          } else if (showThumbnails) {
            thumbnail?.let {
              Image(
                bitmap = it.asImageBitmap(),
                contentDescription = "Thumbnail",
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
              )
            } ?: run {
              Icon(
                Icons.Filled.PlayArrow,
                contentDescription = "Play",
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.secondary,
              )
            }
            MotionPreviewOverlay(
              video = video,
              active = motionPreviewActive,
              modifier = Modifier.matchParentSize(),
            )
          } else {
            Icon(
              Icons.Filled.PlayArrow,
              contentDescription = "Play",
              modifier = Modifier.size(48.dp),
              tint = MaterialTheme.colorScheme.secondary,
            )
          }

          // Show "NEW" label for unplayed videos if enabled (top-left corner).
          // Automatic NEW requires a recently modified file; manual "Mark as New"
          // forces the badge regardless of age (see showNewBadge above).
          if (showNewBadge) {
            Box(
              modifier =
                Modifier
                  .align(Alignment.TopStart)
                  .padding(6.dp)
                  .clip(RoundedCornerShape(4.dp))
                  .background(Color(0xFFD32F2F)) // Warning red color
                  .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
              Text(
                text = stringResource(R.string.video_label_new),
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = FontWeight.Bold,
                ),
                color = Color.White,
              )
            }
          }


          // Duration overlay
          Box(
            modifier = Modifier
              .align(Alignment. BottomEnd)
              .padding(6.dp)
              .clip(RoundedCornerShape(4.dp))
              .background(Color.Black.copy(alpha = 0.65f))
              .padding(horizontal = 6.dp, vertical = 2.dp),
          ) {
            Text(
              text = video. durationFormatted,
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
            )
          }

          // Progress bar
          if (progressPercentage != null && showProgressBar) {
            Box(
              modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(4.dp),
            ) {
              Box(modifier = Modifier.matchParentSize().background(Color.Black. copy(alpha = 0.6f)))
              Box(
                modifier = Modifier
                  .fillMaxHeight()
                  . fillMaxWidth(progressPercentage)
                  .background(MaterialTheme.colorScheme.primary),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Title below thumbnail
        Text(
          text = video.displayName,
          style = if (useFolderNameStyle) {
            MaterialTheme.typography.titleSmall
          } else {
            if (gridColumns == 1) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall
          }.let { baseStyle ->
            if (isRecentlyPlayed) baseStyle.copy(fontStyle = FontStyle.Italic) else baseStyle
          },
          color = if (isRecentlyPlayed) {
            MaterialTheme.colorScheme.tertiary
          } else if (isWatched) {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
          } else {
            MaterialTheme.colorScheme.onSurface
          },
          maxLines = maxLines,
          overflow = TextOverflow. Ellipsis,
          textAlign = if (useFolderNameStyle) {
            TextAlign.Center
          } else {
            if (gridColumns == 1) TextAlign.Start else TextAlign.Center
          },
        )
        if (gridColumns == 1) {
          Spacer(modifier = Modifier.height(4.dp))
          FlowRow(
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)
          ) {
            if (showSubtitleIndicator) {
              if (video.hasEmbeddedSubtitles && video.subtitleCodec.isNotBlank()) {
                video.subtitleCodec.split(" ").forEach { codec ->
                  Text(
                    text = codec,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                      .background(
                        MaterialTheme.colorScheme.primary,
                        RoundedCornerShape(8.dp),
                      )
                      .padding(horizontal = 8.dp, vertical = 4.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                  )
                }
              }
            }
            if (showSizeChip && video.sizeFormatted != "0 B" && video.sizeFormatted != "--") {
              Text(
                video.sizeFormatted,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                  .background(
                    MaterialTheme.colorScheme.surfaceContainerHigh,
                    RoundedCornerShape(8.dp),
                  )
                  .padding(horizontal = 8.dp, vertical = 4.dp),
                color = MaterialTheme.colorScheme.onSurface,
              )
            }

            val fpsOnly = video.resolution.substringAfter("@", "")
            val hasFps = fpsOnly.isNotEmpty()

            if (showResolutionChip) {
              if (video.resolution != "--") {
                 val displayResolution = if (showFramerateInResolution) {
                   video.resolution
                 } else {
                   video.resolution.substringBefore("@")
                 }

                 Text(
                   displayResolution,
                   style = MaterialTheme.typography.labelSmall,
                   modifier = Modifier
                     .background(
                       MaterialTheme.colorScheme.surfaceContainerHigh,
                       RoundedCornerShape(8.dp),
                     )
                     .padding(horizontal = 8.dp, vertical = 4.dp),
                   color = MaterialTheme.colorScheme.onSurface,
                 )
              }
            } else if (showFramerateInResolution && hasFps) {
                 Text(
                   "$fpsOnly FPS",
                   style = MaterialTheme.typography.labelSmall,
                   modifier = Modifier
                     .background(
                       MaterialTheme.colorScheme.surfaceContainerHigh,
                       RoundedCornerShape(8.dp),
                     )
                     .padding(horizontal = 8.dp, vertical = 4.dp),
                   color = MaterialTheme.colorScheme.onSurface,
                 )
            }

            if (showDateChip && video.dateModified > 0) {
              Text(
                formatDate(video.dateModified),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                  .background(
                    MaterialTheme.colorScheme.surfaceContainerHigh,
                    RoundedCornerShape(8.dp),
                  )
                  .padding(horizontal = 8.dp, vertical = 4.dp),
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }
    } else {
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .background(
              if (isSelected) {
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f)
              } else {
                Color.Transparent
              },
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val thumbnailRepository = koinInject<ThumbnailRepository>()
        // Rectangular thumbnail (16:9) with fixed width; height derives from aspect ratio
        val thumbWidthDp = 128.dp
        val aspect = 16f / 9f
        val thumbWidthPx = with(LocalDensity.current) { thumbWidthDp.roundToPx() }
        val thumbHeightPx = (thumbWidthPx / aspect).roundToInt()

        // Load thumbnail with optimized state management
        // Key includes video identity to prevent reloading same thumbnail
        val thumbnailKey =
          remember(video.id, video.dateModified, video.size, thumbWidthPx, thumbHeightPx) {
            thumbnailRepository.thumbnailKey(video, thumbWidthPx, thumbHeightPx)
          }

        // Try to get from memory cache immediately (synchronous, no flicker)
        var thumbnail by remember(thumbnailKey) {
          mutableStateOf(thumbnailRepository.getThumbnailFromMemory(video, thumbWidthPx, thumbHeightPx))
        }

        // Update thumbnail when the repository emits that this key became ready (folder prefetch or any other source).
        LaunchedEffect(thumbnailKey) {
          thumbnailRepository.thumbnailReadyKeys
            .filter { it == thumbnailKey }
            .collect {
              thumbnail = thumbnailRepository.getThumbnailFromMemory(video, thumbWidthPx, thumbHeightPx)
            }
        }

        val isPlaylistFile = remember(video.displayName) { FileTypeUtils.isPlaylistFileName(video.displayName) }

        // Optional immediate generation (used on screens that don't run folder-wide sequential generation).
        val isSplashFinished = LocalSplashFinished.current
        LaunchedEffect(thumbnailKey, allowThumbnailGeneration, showThumbnails, isPlaylistFile, isSplashFinished) {
          if (isSplashFinished && thumbnail == null && showThumbnails && !isPlaylistFile) {
            thumbnail =
              withContext(Dispatchers.IO) {
                if (allowThumbnailGeneration) {
                  thumbnailRepository.getThumbnail(video, thumbWidthPx, thumbHeightPx)
                } else {
                  thumbnailRepository.getCachedThumbnail(video, thumbWidthPx, thumbHeightPx)
                }
              }
          }
        }

        Box(
          modifier =
            Modifier
              .width(thumbWidthDp)
              .aspectRatio(aspect)
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.surfaceContainerHigh)
              .then(if (isCinema) Modifier.cinemaFilmStrip(enabled = true) else Modifier)
              .combinedClickable(
                interactionSource = thumbInteraction,
                indication = null,
                onClick = onThumbClick,
                onLongClick = onLongClick,
              ),
          contentAlignment = Alignment.Center,
        ) {
          if (isPlaylistFile) {
            Icon(
              Icons.AutoMirrored.Filled.PlaylistPlay,
              contentDescription = "Playlist",
              modifier = Modifier.size(48.dp),
              tint = MaterialTheme.colorScheme.primary,
            )
          } else if (showThumbnails) {
            thumbnail?.let {
              Image(
                bitmap = it.asImageBitmap(),
                contentDescription = "Thumbnail",
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
              )
            } ?: run {
              Icon(
                Icons.Filled.PlayArrow,
                contentDescription = "Play",
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.secondary,
              )
            }
            MotionPreviewOverlay(
              video = video,
              active = motionPreviewActive,
              modifier = Modifier.matchParentSize(),
            )
          } else {
            Icon(
              Icons.Filled.PlayArrow,
              contentDescription = "Play",
              modifier = Modifier.size(48.dp),
              tint = MaterialTheme.colorScheme.secondary,
            )
          }

          // Show "NEW" label for unplayed videos if enabled (top-left corner).
          // Automatic NEW requires a recently modified file; manual "Mark as New"
          // forces the badge regardless of age (see showNewBadge above).
          if (showNewBadge) {
            Box(
              modifier =
                Modifier
                  .align(Alignment.TopStart)
                  .padding(6.dp)
                  .clip(RoundedCornerShape(4.dp))
                  .background(Color(0xFFD32F2F)) // Warning red color
                  .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
              Text(
                text = stringResource(R.string.video_label_new),
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = FontWeight.Bold,
                ),
                color = Color.White,
              )
            }
          }


          // Duration timestamp overlay at bottom-right of the thumbnail
          Box(
            modifier =
              Modifier
                .align(Alignment.BottomEnd)
                .padding(6.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.Black.copy(alpha = 0.65f))
                .padding(horizontal = 6.dp, vertical = 2.dp),
          ) {
            Text(
              text = video.durationFormatted,
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
            )
          }

          // Progress bar at bottom of thumbnail
          if (progressPercentage != null && showProgressBar) {
            Box(
              modifier =
                Modifier
                  .align(Alignment.BottomCenter)
                  .fillMaxWidth()
                  .height(4.dp),
            ) {
              // Background (unwatched portion)
              Box(
                modifier =
                  Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = 0.6f)),
              )
              // Progress (watched portion)
              Box(
                modifier =
                  Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progressPercentage)
                    .background(MaterialTheme.colorScheme.primary),
              )
            }
          }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(
          modifier = Modifier.weight(1f),
        ) {
          Text(
            video.displayName,
            style = if (useFolderNameStyle) {
              MaterialTheme.typography.titleMedium
            } else {
              MaterialTheme.typography.titleSmall
            }.let { baseStyle ->
              if (isRecentlyPlayed) baseStyle.copy(fontStyle = FontStyle.Italic) else baseStyle
            },
            color = if (isRecentlyPlayed) {
              MaterialTheme.colorScheme.tertiary
            } else if (isWatched) {
              MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            } else {
              MaterialTheme.colorScheme.onSurface
            },
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(4.dp))
          FlowRow(
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)
          ) {
            if (showSubtitleIndicator) {
              if (video.hasEmbeddedSubtitles && video.subtitleCodec.isNotBlank()) {
                video.subtitleCodec.split(" ").forEach { codec ->
                  Text(
                    text = codec,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                      .background(
                        MaterialTheme.colorScheme.primary,
                        RoundedCornerShape(8.dp),
                      )
                      .padding(horizontal = 8.dp, vertical = 4.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                  )
                }
              }
            }
            if (showSizeChip && video.sizeFormatted != "0 B" && video.sizeFormatted != "--") {
              Text(
                video.sizeFormatted,
                style = MaterialTheme.typography.labelSmall,
                modifier =
                  Modifier
                    .background(
                      MaterialTheme.colorScheme.surfaceContainerHigh,
                      RoundedCornerShape(8.dp),
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            // Resolution and Framerate logic (List view)
            val fpsOnly = video.resolution.substringAfter("@", "")
            val hasFps = fpsOnly.isNotEmpty()

            if (showResolutionChip) {
              if (video.resolution != "--") {
                val displayResolution = if (showFramerateInResolution) {
                  video.resolution
                } else {
                  video.resolution.substringBefore("@")
                }

                Text(
                  displayResolution,
                  style = MaterialTheme.typography.labelSmall,
                  modifier =
                    Modifier
                      .background(
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        RoundedCornerShape(8.dp),
                      )
                      .padding(horizontal = 8.dp, vertical = 4.dp),
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            } else if (showFramerateInResolution && hasFps) {
              // Resolution is hidden, but framerate is enabled -> show only framerate
              Text(
                "$fpsOnly FPS",
                style = MaterialTheme.typography.labelSmall,
                modifier =
                  Modifier
                    .background(
                      MaterialTheme.colorScheme.surfaceContainerHigh,
                      RoundedCornerShape(8.dp),
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                color = MaterialTheme.colorScheme.onSurface,
              )
            }

            if (showDateChip && video.dateModified > 0) {
              Text(
                formatDate(video.dateModified),
                style = MaterialTheme.typography.labelSmall,
                modifier =
                  Modifier
                    .background(
                      MaterialTheme.colorScheme.surfaceContainerHigh,
                      RoundedCornerShape(8.dp),
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }
    }
  }
}

private fun formatDate(timestampSeconds: Long): String {
  val sdf = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
  return sdf.format(java.util.Date(timestampSeconds * 1000))
}

private fun isWithinNewThreshold(
  dateModifiedSeconds: Long,
  thresholdDays: Int,
): Boolean {
  if (dateModifiedSeconds <= 0) return false
  val currentTime = System.currentTimeMillis()
  val videoAge = currentTime - (dateModifiedSeconds * 1000) // dateModified is in seconds
  val thresholdMillis = thresholdDays * 24 * 60 * 60 * 1000L
  return videoAge <= thresholdMillis
}
