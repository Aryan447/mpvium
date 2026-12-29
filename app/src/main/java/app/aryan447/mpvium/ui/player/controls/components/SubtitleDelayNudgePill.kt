package app.aryan447.mpvium.ui.player.controls.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.ui.player.controls.LocalPlayerColors
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.playerGlass
import app.aryan447.mpvium.ui.theme.playerGlassTint
import app.aryan447.mpvium.ui.theme.spacing
import java.util.Locale

/**
 * Compact 4-second floating pill shown after adjusting subtitle delay, letting
 * the user nudge subtitle timing live (-0.5s / +0.5s) while watching dialogue.
 */
@Composable
fun SubtitleDelayNudgePill(
  delaySeconds: Double,
  onNudge: (Double) -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  val colors = LocalPlayerColors.current
  val isGlass = LocalGlass.current
  val pillShape = RoundedCornerShape(50)
  val contentColor = if (isGlass) Color.White else colors.chipContent

  Surface(
    modifier = modifier
      .playerGlass(pillShape, enabled = isGlass, tint = playerGlassTint())
      .clip(pillShape),
    shape = pillShape,
    color = if (isGlass) Color.Transparent else colors.chipFill,
    contentColor = contentColor,
    tonalElevation = if (isGlass) 0.dp else 4.dp,
    shadowElevation = if (isGlass) 0.dp else 2.dp,
    border = if (isGlass) null else BorderStroke(1.dp, colors.controlBorder),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
      modifier = Modifier.padding(
        horizontal = MaterialTheme.spacing.medium,
        vertical = MaterialTheme.spacing.smaller,
      ),
    ) {
      Text(
        text = "-0.5s",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = colors.accent,
        modifier = Modifier
          .clip(RoundedCornerShape(8.dp))
          .clickable {
            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onNudge(-0.5)
          }
          .padding(horizontal = 4.dp, vertical = 2.dp),
      )

      Text(
        text = String.format(Locale.US, "Sub %+.1fs", delaySeconds),
        style = MaterialTheme.typography.labelLarge.copy(
          fontWeight = FontWeight.SemiBold,
          fontFamily = FontFamily.Monospace,
        ),
        color = contentColor,
      )

      Text(
        text = "+0.5s",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = colors.accent,
        modifier = Modifier
          .clip(RoundedCornerShape(8.dp))
          .clickable {
            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onNudge(0.5)
          }
          .padding(horizontal = 4.dp, vertical = 2.dp),
      )
    }
  }
}
