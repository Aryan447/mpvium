package app.aryan447.mpvium.ui.player.controls.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.ui.player.controls.LocalPlayerColors
import app.aryan447.mpvium.ui.theme.spacing
import java.util.Locale
import kotlin.math.abs

/**
 * Floating pill shown briefly after a large manual seek (>25s) so the user can
 * jump back to their previous position with a single tap or D-Pad press.
 */
@Composable
fun SeekUndoPill(
  deltaSeconds: Int,
  onUndo: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  val colors = LocalPlayerColors.current
  val interactionSource = remember { MutableInteractionSource() }
  val isFocused by interactionSource.collectIsFocusedAsState()
  val formattedDelta = remember(deltaSeconds) { formatSignedJump(deltaSeconds) }

  Surface(
    onClick = {
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      onUndo()
    },
    interactionSource = interactionSource,
    modifier = modifier.clip(RoundedCornerShape(50)),
    shape = RoundedCornerShape(50),
    color = colors.chipFill,
    contentColor = colors.chipContent,
    tonalElevation = 4.dp,
    shadowElevation = if (isFocused) 6.dp else 2.dp,
    border = BorderStroke(
      width = if (isFocused) 2.dp else 1.dp,
      color = if (isFocused) MaterialTheme.colorScheme.primary else colors.controlBorder,
    ),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(
        horizontal = MaterialTheme.spacing.medium,
        vertical = MaterialTheme.spacing.smaller,
      ),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Filled.Undo,
        contentDescription = null,
        tint = colors.chipIconContent,
        modifier = Modifier
          .padding(end = MaterialTheme.spacing.extraSmall)
          .size(18.dp),
      )
      Text(
        text = stringResource(R.string.player_seek_undo_label, formattedDelta),
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

private fun formatSignedJump(deltaSeconds: Int): String {
  val sign = if (deltaSeconds >= 0) "+" else "-"
  val absSec = abs(deltaSeconds)
  val hours = absSec / 3600
  val minutes = (absSec % 3600) / 60
  val seconds = absSec % 60
  return if (hours > 0) {
    String.format(Locale.US, "%s%d:%02d:%02d", sign, hours, minutes, seconds)
  } else {
    String.format(Locale.US, "%s%d:%02d", sign, minutes, seconds)
  }
}
