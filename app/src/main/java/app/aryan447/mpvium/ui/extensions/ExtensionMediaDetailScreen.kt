package app.aryan447.mpvium.ui.extensions

import android.app.Application
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.aryan447.mpvium.R
import app.aryan447.mpvium.domain.extensions.ExtensionEpisode
import app.aryan447.mpvium.domain.extensions.ExtensionStream
import app.aryan447.mpvium.domain.extensions.StreamPlayability
import app.aryan447.mpvium.presentation.Screen
import app.aryan447.mpvium.ui.preferences.SettingsTopBar
import app.aryan447.mpvium.ui.streaming.components.StreamingImage
import app.aryan447.mpvium.ui.theme.spacing
import app.aryan447.mpvium.ui.utils.tvFocusHighlight
import kotlinx.serialization.Serializable

@Serializable
data class ExtensionMediaDetailScreen(
  val extensionId: String,
  val mediaType: String,
  val mediaId: String,
  val fallbackTitle: String = "",
  val fallbackPosterUrl: String? = null,
) : Screen {

  @OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val vm: ExtensionMediaDetailViewModel = viewModel(
      key = "detail_${extensionId}_${mediaType}_${mediaId}",
      factory = ExtensionMediaDetailViewModel.factory(
        application = context.applicationContext as Application,
        extensionId = extensionId,
        mediaType = mediaType,
        mediaId = mediaId,
        fallbackTitle = fallbackTitle,
        fallbackPosterUrl = fallbackPosterUrl,
      ),
    )

    val state by vm.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.feedbackMessage) {
      state.feedbackMessage?.let { msg ->
        snackbarHostState.showSnackbar(msg)
        vm.clearFeedback()
      }
    }

    Scaffold(
      containerColor = Color.Transparent,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      topBar = {
        SettingsTopBar(
          title = state.title.ifBlank { mediaId },
          actions = {
            IconButton(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                vm.toggleSavedInLibrary()
              },
            ) {
              Icon(
                imageVector = if (state.isSavedInLibrary) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                contentDescription = stringResource(
                  if (state.isSavedInLibrary) R.string.extensions_remove_from_library
                  else R.string.extensions_save_to_library
                ),
                tint = if (state.isSavedInLibrary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
              )
            }
            IconButton(onClick = vm::refreshStreams) {
              Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.extensions_refresh))
            }
          },
        )
      },
    ) { innerPadding ->
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
        contentAlignment = Alignment.TopCenter,
      ) {
        LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 960.dp),
          contentPadding = PaddingValues(
            start = MaterialTheme.spacing.medium,
            end = MaterialTheme.spacing.medium,
            top = MaterialTheme.spacing.small,
            bottom = MaterialTheme.spacing.larger,
          ),
          verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.medium),
        ) {
          // Header metadata card
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.medium),
            ) {
              Surface(
                modifier = Modifier
                  .width(120.dp)
                  .aspectRatio(2f / 3f),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
              ) {
                StreamingImage(
                  url = state.posterUrl,
                  isSeries = mediaType.equals("series", ignoreCase = true),
                  contentDescription = state.title,
                  modifier = Modifier.fillMaxSize(),
                )
              }

              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
              ) {
                Text(
                  text = state.title.ifBlank { mediaId },
                  style = MaterialTheme.typography.headlineSmall,
                  fontWeight = FontWeight.Bold,
                )
                val detail = state.detail
                val metaLine = listOfNotNull(
                  detail?.releaseInfo,
                  detail?.runtime,
                  detail?.imdbRating?.let { "★ $it" },
                ).joinToString(" • ")
                if (metaLine.isNotBlank()) {
                  Text(
                    text = metaLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (!detail?.genres.isNullOrEmpty()) {
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    detail?.genres?.take(4)?.forEach { CapabilityBadge(it, isType = true) }
                  }
                }
                if (!detail?.description.isNullOrBlank()) {
                  Text(
                    text = detail?.description.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                if (state.isLoadingMeta) {
                  CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                }
                state.metaError?.let { err ->
                  Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                  )
                }
              }
            }
          }

          // Episodes section for series
          val episodes = state.detail?.episodes.orEmpty()
          if (episodes.isNotEmpty()) {
            val seasons = episodes.mapNotNull { it.season }.distinct().sorted()
            item {
              Text(
                text = stringResource(R.string.extensions_episodes_header),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }
            if (seasons.size > 1) {
              item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller)) {
                  items(seasons, key = { it }) { season ->
                    FilterChip(
                      selected = state.selectedSeason == season,
                      onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        vm.selectSeason(season)
                      },
                      label = { Text(stringResource(R.string.extensions_season_label, season)) },
                    )
                  }
                }
              }
            }

            val visibleEpisodes = if (state.selectedSeason != null) {
              episodes.filter { it.season == state.selectedSeason }
            } else {
              episodes
            }
            item {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small)) {
                items(visibleEpisodes, key = { it.id }) { ep ->
                  EpisodeCard(
                    episode = ep,
                    isSelected = state.selectedEpisode?.id == ep.id,
                    onClick = {
                      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                      vm.selectEpisode(ep)
                    },
                  )
                }
              }
            }
          }

          // Streams section
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = stringResource(R.string.extensions_streams_header),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              if (state.isLoadingStreams) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
              }
            }
          }

          if (state.streamErrors.isNotEmpty()) {
            item {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
              ) {
                Column(modifier = Modifier.padding(MaterialTheme.spacing.small)) {
                  state.streamErrors.forEach { err ->
                    Text(
                      text = err,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                  }
                }
              }
            }
          }

          if (!state.isLoadingStreams && state.streams.isEmpty()) {
            item {
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = stringResource(R.string.extensions_streams_empty),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(MaterialTheme.spacing.medium),
                )
              }
            }
          }

          items(
            items = state.streams,
            key = { vm.streamKey(it) },
          ) { stream ->
            val key = vm.streamKey(stream)
            StreamOptionCard(
              stream = stream,
              isResolving = state.resolvingStreamKey == key,
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                vm.resolveAndPlay(stream) { playable ->
                  ExtensionPlaybackLauncher.launch(context, playable)
                }
              },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun EpisodeCard(
  episode: ExtensionEpisode,
  isSelected: Boolean,
  onClick: () -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val shape = RoundedCornerShape(16.dp)
  Surface(
    modifier = Modifier
      .width(200.dp)
      .tvFocusHighlight(shape = shape, interactionSource = interactionSource)
      .clip(shape)
      .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
    shape = shape,
    color = if (isSelected) {
      MaterialTheme.colorScheme.primaryContainer
    } else {
      MaterialTheme.colorScheme.surfaceContainerLow
    },
    border = if (isSelected) {
      BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
      BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
    },
  ) {
    Column(
      modifier = Modifier.padding(MaterialTheme.spacing.small),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      val epTag = episode.episode?.let { stringResource(R.string.extensions_episode_label, it) }
      Text(
        text = listOfNotNull(epTag, episode.title).joinToString(" • "),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      if (!episode.overview.isNullOrBlank()) {
        Text(
          text = episode.overview,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun StreamOptionCard(
  stream: ExtensionStream,
  isResolving: Boolean,
  onClick: () -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val shape = RoundedCornerShape(20.dp)
  val isPlayable = stream.playability == StreamPlayability.DIRECT_URL

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .tvFocusHighlight(shape = shape, interactionSource = interactionSource)
      .clip(shape)
      .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
    shape = shape,
    color = if (isPlayable) {
      MaterialTheme.colorScheme.surfaceContainerLow
    } else {
      MaterialTheme.colorScheme.surfaceContainerLowest
    },
    border = BorderStroke(
      1.dp,
      if (isPlayable) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
      } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
      },
    ),
  ) {
    Row(
      modifier = Modifier.padding(MaterialTheme.spacing.medium),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
    ) {
      Surface(
        modifier = Modifier.size(40.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (isPlayable) {
          MaterialTheme.colorScheme.primaryContainer
        } else {
          MaterialTheme.colorScheme.surfaceContainerHigh
        },
      ) {
        Box(contentAlignment = Alignment.Center) {
          if (isResolving) {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              strokeWidth = 2.dp,
            )
          } else {
            Icon(
              imageVector = when (stream.playability) {
                StreamPlayability.DIRECT_URL -> Icons.Filled.PlayArrow
                StreamPlayability.UNSUPPORTED_EXTERNAL -> Icons.Filled.Link
                else -> Icons.Filled.Warning
              },
              contentDescription = null,
              tint = if (isPlayable) {
                MaterialTheme.colorScheme.onPrimaryContainer
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
            )
          }
        }
      }

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = stream.name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (isPlayable) {
              MaterialTheme.colorScheme.primaryContainer
            } else {
              MaterialTheme.colorScheme.surfaceContainerHighest
            },
          ) {
            Text(
              text = when (stream.playability) {
                StreamPlayability.DIRECT_URL -> stringResource(R.string.extensions_stream_playable)
                StreamPlayability.UNSUPPORTED_TORRENT -> stringResource(R.string.extensions_stream_torrent_unsupported)
                StreamPlayability.UNSUPPORTED_EXTERNAL -> stringResource(R.string.extensions_stream_external_unsupported)
                StreamPlayability.INVALID -> stringResource(R.string.extensions_stream_invalid)
              },
              style = MaterialTheme.typography.labelSmall,
              color = if (isPlayable) {
                MaterialTheme.colorScheme.onPrimaryContainer
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
        }

        if (stream.description.isNotBlank()) {
          Text(
            text = stream.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        if (stream.subtitles.isNotEmpty()) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Subtitles,
              contentDescription = null,
              modifier = Modifier.size(14.dp),
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = stringResource(R.string.extensions_subtitles_count, stream.subtitles.size),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
    }
  }
}
