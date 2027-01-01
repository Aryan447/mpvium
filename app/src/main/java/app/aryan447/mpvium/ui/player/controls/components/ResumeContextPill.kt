package app.aryan447.mpvium.ui.player.controls.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.ui.player.controls.LocalPlayerColors
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.playerGlass
import app.aryan447.mpvium.ui.theme.playerGlassTint
import app.aryan447.mpvium.ui.theme.spacing

/**
 * Subtle 2-second floating pill shown when Time-Aware Resume Context Rewind
 * steps playback back; tapping or pressing D-Pad Select jumps to the exact
 * originally saved position.
 */
@Composable
fun ResumeContextPill(
  rewoundSeconds: Int,
  onJumpToSavedPosition: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  val colors = LocalPlayerColors.current
  val isGlass = LocalGlass.current
  val pillShape = RoundedCornerShape(50)
  val interactionSource = remember { MutableInteractionSource() }
  val isFocused by interactionSource.collectIsFocusedAsState()

  Surface(
    onClick = {
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      onJumpToSavedPosition()
    },
    interactionSource = interactionSource,
    modifier = modifier
      .playerGlass(pillShape, enabled = isGlass, tint = playerGlassTint())
      .clip(pillShape),
    shape = pillShape,
    color = if (isGlass) Color.Transparent else colors.chipFill,
    contentColor = if (isGlass) Color.White else colors.chipContent,
    tonalElevation = if (isGlass) 0.dp else 4.dp,
    shadowElevation = when {
      isGlass -> 0.dp
      isFocused -> 6.dp
      else -> 2.dp
    },
    border = when {
      isFocused -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
      isGlass -> null
      else -> BorderStroke(1.dp, colors.controlBorder)
    },
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(
        horizontal = MaterialTheme.spacing.medium,
        vertical = MaterialTheme.spacing.smaller,
      ),
    ) {
      Icon(
        imageVector = Icons.Outlined.History,
        contentDescription = null,
        tint = if (isGlass) Color.White else colors.chipIconContent,
        modifier = Modifier
          .padding(end = MaterialTheme.spacing.extraSmall)
          .size(18.dp),
      )
      Text(
        text = stringResource(R.string.player_resume_context_rewind, rewoundSeconds),
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
