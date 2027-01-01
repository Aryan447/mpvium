package app.aryan447.mpvium.ui.player.controls.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerBasedShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.ui.player.controls.LocalPlayerColors
import app.aryan447.mpvium.ui.theme.playerGlass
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
  height: Dp = Dp.Unspecified,
  shape: Shape = RoundedCornerShape(50),
  containerColor: Color = Color.Unspecified,
  contentColor: Color = Color.Unspecified,
  borderStroke: BorderStroke? = null,
  glass: Boolean = false,
) {
  val haptic = LocalHapticFeedback.current
  val colors = LocalPlayerColors.current
  val interactionSource = remember { MutableInteractionSource() }
  val isFocused by interactionSource.collectIsFocusedAsState()
  val formattedDelta = remember(deltaSeconds) { formatSignedJump(deltaSeconds) }
  val resolvedContainerColor = containerColor.takeOrElse { colors.chipFill }
  val resolvedContentColor = contentColor.takeOrElse { colors.chipContent }
  val resolvedIconColor = contentColor.takeOrElse { colors.chipIconContent }
  val glassShape = (shape as? CornerBasedShape)?.takeIf { glass }
  val resolvedBorder = when {
    isFocused -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    glassShape != null -> null
    borderStroke != null -> borderStroke
    else -> BorderStroke(1.dp, colors.controlBorder)
  }

  Surface(
    onClick = {
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      onUndo()
    },
    interactionSource = interactionSource,
    modifier = modifier
      .then(if (height != Dp.Unspecified) Modifier.height(height) else Modifier)
      .then(
        if (glassShape != null) {
          Modifier.playerGlass(glassShape, enabled = true, tint = resolvedContainerColor)
        } else {
          Modifier
        },
      )
      .clip(shape),
    shape = shape,
    color = if (glassShape != null) Color.Transparent else resolvedContainerColor,
    contentColor = resolvedContentColor,
    tonalElevation = if (glassShape != null) 0.dp else 4.dp,
    shadowElevation = when {
      glassShape != null -> 0.dp
      isFocused -> 6.dp
      else -> 2.dp
    },
    border = resolvedBorder,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(
        horizontal = MaterialTheme.spacing.medium,
        vertical = if (height != Dp.Unspecified) 0.dp else MaterialTheme.spacing.smaller,
      ),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Filled.Undo,
        contentDescription = null,
        tint = resolvedIconColor,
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
