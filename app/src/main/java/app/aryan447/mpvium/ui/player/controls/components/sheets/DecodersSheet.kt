package app.aryan447.mpvium.ui.player.controls.components.sheets

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.aryan447.mpvium.R
import app.aryan447.mpvium.ui.player.Decoder
import app.aryan447.mpvium.ui.player.PlaybackEngine
import app.aryan447.mpvium.ui.theme.spacing
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

@Composable
fun DecodersSheet(
  selectedDecoder: Decoder,
  onSelect: (Decoder) -> Unit,
  onDismissRequest: () -> Unit,
  isMedia3Active: Boolean = false,
  onSwitchEngine: ((PlaybackEngine) -> Unit)? = null,
) {
  val decoders = if (isMedia3Active) {
    persistentListOf()
  } else {
    Decoder.entries.minusElement(Decoder.Auto).toImmutableList()
  }

  GenericTracksSheet(
    decoders,
    header = {
      if (onSwitchEngine != null) {
        Column {
          Text(
            text = stringResource(R.string.pref_playback_engine),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(
              horizontal = MaterialTheme.spacing.medium,
              vertical = MaterialTheme.spacing.smaller,
            ),
          )
          AudioTrackRow(
            title = stringResource(R.string.pref_playback_engine_mpv),
            isSelected = !isMedia3Active,
            onClick = { onSwitchEngine(PlaybackEngine.MPV) },
          )
          AudioTrackRow(
            title = stringResource(R.string.pref_playback_engine_media3),
            isSelected = isMedia3Active,
            onClick = { onSwitchEngine(PlaybackEngine.Media3) },
          )
          if (!isMedia3Active) {
            HorizontalDivider(
              modifier = Modifier.padding(vertical = MaterialTheme.spacing.extraSmall),
            )
          }
        }
      }
    },
    track = {
      AudioTrackRow(
        title = stringResource(R.string.player_sheets_decoder_formatted, it.title, it.value),
        isSelected = selectedDecoder == it,
        onClick = { onSelect(it) },
      )
    },
    onDismissRequest = onDismissRequest,
  )
}
