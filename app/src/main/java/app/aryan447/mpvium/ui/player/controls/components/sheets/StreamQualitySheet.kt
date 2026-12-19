package app.aryan447.mpvium.ui.player.controls.components.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.ui.player.StreamQuality
import app.aryan447.mpvium.ui.player.TrackNode
import app.aryan447.mpvium.ui.theme.spacing
import app.aryan447.mpvium.ui.utils.LocalIsTv
import kotlinx.collections.immutable.toImmutableList

private data class Media3QualityOption(
  val trackId: Int?, // null = Auto
  val title: String,
  val subtitle: String? = null,
  val isSelected: Boolean = false,
)

@Composable
fun StreamQualitySheet(
  selectedQuality: StreamQuality,
  onSelectQuality: (StreamQuality) -> Unit,
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
  availableHeights: List<Int> = emptyList(),
  activeHeight: Int? = null,
  hasMultipleQualities: Boolean = true,
  media3Tracks: List<TrackNode> = emptyList(),
  isMedia3AutoQuality: Boolean = true,
  onSelectMedia3Track: ((Int?) -> Unit)? = null,
) {
  val isTv = LocalIsTv.current
  val initialFocusRequester = remember { FocusRequester() }
  val maxAvailableHeight = remember(availableHeights) { availableHeights.maxOrNull() }

  LaunchedEffect(isTv) {
    if (isTv) {
      kotlinx.coroutines.delay(100)
      try {
        initialFocusRequester.requestFocus()
      } catch (_: Exception) {
      }
    }
  }

  if (onSelectMedia3Track != null && media3Tracks.size > 1) {
    val activeTrack = media3Tracks.firstOrNull { it.selected == true }
    val activeTrackHeight = activeTrack?.demuxH?.toInt()?.takeIf { it > 0 }
    val sortedTracks = remember(media3Tracks) {
      media3Tracks.sortedWith(
        compareByDescending<TrackNode> { it.demuxH ?: 0L }
          .thenByDescending { it.demuxBitrate ?: 0L },
      )
    }
    val options = remember(sortedTracks, isMedia3AutoQuality, activeTrackHeight) {
      buildList {
        add(
          Media3QualityOption(
            trackId = null,
            title = "Auto",
            subtitle = activeTrackHeight?.let { "Currently ${it}p" },
            isSelected = isMedia3AutoQuality,
          ),
        )
        sortedTracks.forEach { track ->
          val height = track.demuxH?.takeIf { it > 0 }
          val fps = track.demuxFps?.takeIf { it > 0.0 }?.toInt()
          val bitrateMbps = track.demuxBitrate?.takeIf { it > 0 }?.let {
            String.format(java.util.Locale.US, "%.1f Mbps", it / 1_000_000.0)
          }
          val title = when {
            height != null && fps != null && fps > 35 -> "${height}p${fps}"
            height != null -> "${height}p"
            !track.title.isNullOrBlank() -> track.title
            else -> "Track ${track.id}"
          }
          val details = listOfNotNull(
            if (track.demuxW != null && track.demuxH != null) "${track.demuxW}x${track.demuxH}" else null,
            bitrateMbps,
          ).joinToString(" • ").ifEmpty { null }
          add(
            Media3QualityOption(
              trackId = track.id,
              title = title,
              subtitle = details,
              isSelected = !isMedia3AutoQuality && track.selected == true,
            ),
          )
        }
      }.toImmutableList()
    }

    GenericTracksSheet(
      tracks = options,
      onDismissRequest = onDismissRequest,
      header = {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(
              horizontal = MaterialTheme.spacing.medium,
              vertical = MaterialTheme.spacing.small,
            ),
          verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
        ) {
          Text(
            text = stringResource(R.string.player_quality_title),
            style = MaterialTheme.typography.titleLarge,
          )
        }
      },
      track = { option ->
        StreamQualityRow(
          title = option.title,
          subtitle = option.subtitle,
          isSelected = option.isSelected,
          enabled = true,
          onClick = {
            onSelectMedia3Track(option.trackId)
            onDismissRequest()
          },
          modifier = if (option.isSelected) {
            Modifier.focusRequester(initialFocusRequester)
          } else {
            Modifier
          },
        )
      },
      modifier = modifier,
    )
    return
  }

  GenericTracksSheet(
    tracks = StreamQuality.entries.toImmutableList(),
    onDismissRequest = onDismissRequest,
    header = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(
            horizontal = MaterialTheme.spacing.medium,
            vertical = MaterialTheme.spacing.small,
          ),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
      ) {
        Text(
          text = stringResource(R.string.player_quality_title),
          style = MaterialTheme.typography.titleLarge,
        )
        if (!hasMultipleQualities) {
          Text(
            text = stringResource(R.string.player_quality_single_stream_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
    track = { quality ->
      val isAvailable = when {
        quality == StreamQuality.Auto || quality == StreamQuality.Highest || quality == StreamQuality.DataSaver -> true
        maxAvailableHeight == null -> true
        else -> (quality.maxHeight ?: 0) <= maxAvailableHeight
      }

      val subtitle = when {
        !isAvailable -> stringResource(R.string.player_quality_unavailable)
        quality == StreamQuality.Auto && activeHeight != null ->
          stringResource(R.string.player_quality_auto_playing, activeHeight)
        quality == StreamQuality.Auto ->
          stringResource(R.string.player_quality_auto_summary)
        quality == StreamQuality.Highest && maxAvailableHeight != null ->
          stringResource(R.string.player_quality_highest_playing, maxAvailableHeight)
        quality == StreamQuality.Highest ->
          stringResource(R.string.player_quality_highest_summary)
        quality == StreamQuality.DataSaver ->
          stringResource(R.string.player_quality_data_saver_summary)
        else -> null
      }

      StreamQualityRow(
        title = stringResource(quality.titleRes),
        subtitle = subtitle,
        isSelected = selectedQuality == quality,
        enabled = isAvailable,
        onClick = {
          if (selectedQuality != quality) {
            onSelectQuality(quality)
          }
          onDismissRequest()
        },
        modifier = if (quality == selectedQuality) {
          Modifier.focusRequester(initialFocusRequester)
        } else {
          Modifier
        },
      )
    },
    modifier = modifier,
  )
}

@Composable
private fun StreamQualityRow(
  title: String,
  subtitle: String?,
  isSelected: Boolean,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  var isFocused by remember { mutableStateOf(false) }
  val primary = MaterialTheme.colorScheme.primary

  Row(
    modifier = modifier
      .fillMaxWidth()
      .alpha(if (enabled) 1f else 0.45f)
      .onFocusChanged { isFocused = it.isFocused || it.hasFocus }
      .clip(RoundedCornerShape(12.dp))
      .background(if (isFocused) primary.copy(alpha = 0.15f) else Color.Transparent)
      .then(
        if (isFocused) {
          Modifier.border(BorderStroke(2.dp, primary), RoundedCornerShape(12.dp))
        } else {
          Modifier
        },
      )
      .clickable(
        enabled = enabled,
        onClick = {
          if (!isSelected) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          }
          onClick()
        },
      )
      .padding(
        horizontal = MaterialTheme.spacing.medium,
        vertical = MaterialTheme.spacing.extraSmall,
      ),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
  ) {
    RadioButton(
      selected = isSelected,
      onClick = if (enabled) {
        {
          if (!isSelected) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          }
          onClick()
        }
      } else {
        null
      },
      enabled = enabled,
    )
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Normal,
        fontStyle = if (isSelected) FontStyle.Italic else FontStyle.Normal,
      )
      if (subtitle != null) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
