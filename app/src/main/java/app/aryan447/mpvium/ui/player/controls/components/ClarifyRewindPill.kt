package app.aryan447.mpvium.ui.player.controls.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Subtitles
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

/**
 * Minimal floating indicator shown while "What Did They Say?" Clarify Rewind
 * is active (rewound 8s with subtitles temporarily enabled).
 */
@Composable
fun ClarifyRewindPill(
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  val colors = LocalPlayerColors.current
  val interactionSource = remember { MutableInteractionSource() }
  val isFocused by interactionSource.collectIsFocusedAsState()

  Surface(
    onClick = {
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      onDismiss()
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
        imageVector = Icons.Outlined.Subtitles,
        contentDescription = null,
        tint = colors.chipIconContent,
        modifier = Modifier
          .padding(end = MaterialTheme.spacing.extraSmall)
          .size(18.dp),
      )
      Text(
        text = stringResource(R.string.player_clarify_rewind_active),
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
