package app.aryan447.mpvium.ui.player.controls.components.sheets

import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.ui.player.Decoder
import kotlinx.collections.immutable.persistentListOf

@Composable
fun DecodersSheet(
  selectedDecoder: Decoder,
  onSelect: (Decoder) -> Unit,
  onDismissRequest: () -> Unit,
) {
  val decoders = remember { Decoder.entries.minusElement(Decoder.Auto) }

  GenericTracksSheet(
    tracks = persistentListOf(decoders),
    header = {
      PlayerSheetHeader(title = stringResource(R.string.pref_decoder))
    },
    track = { group ->
      PlayerSheetGroupCard(
        modifier = Modifier.selectableGroup(),
      ) {
        group.forEachIndexed { index, decoder ->
          AudioTrackRow(
            title = stringResource(R.string.player_sheets_decoder_formatted, decoder.title, decoder.value),
            isSelected = selectedDecoder == decoder,
            onClick = { onSelect(decoder) },
          )
          if (index < group.lastIndex) {
            PlayerSheetDivider(startInset = 56.dp)
          }
        }
      }
    },
    onDismissRequest = onDismissRequest,
  )
}
