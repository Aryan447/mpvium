package app.aryan447.mpvium.ui.player.controls.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.ui.player.controls.LocalPlayerColors
import app.aryan447.mpvium.ui.theme.spacing
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.Preview

@Composable
fun IntroSkipChip(
  label: String,
  modifier: Modifier = Modifier,
  detail: String? = null,
  icon: ImageVector = Icons.Default.FastForward,
  countdownSeconds: Int? = null,
  onCancelCountdown: (() -> Unit)? = null,
  onClick: () -> Unit = {},
) {
  val haptic = LocalHapticFeedback.current
  val colors = LocalPlayerColors.current
  Surface(
    onClick = {
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      onClick()
    },
    modifier = modifier.clip(RoundedCornerShape(50)),
    shape = RoundedCornerShape(50),
    color = colors.chipFill,
    contentColor = colors.chipContent,
    tonalElevation = 4.dp,
    shadowElevation = 2.dp,
    border = BorderStroke(1.dp, colors.controlBorder),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier
        .padding(horizontal = MaterialTheme.spacing.medium, vertical = MaterialTheme.spacing.smaller),
    ) {
      if (countdownSeconds != null) {
        CircularProgressIndicator(
          progress = { (countdownSeconds / 3f).coerceIn(0f, 1f) },
          color = colors.accent,
          trackColor = colors.controlBorder,
          strokeWidth = 2.dp,
          modifier = Modifier
            .padding(end = MaterialTheme.spacing.smaller)
            .size(16.dp),
        )
      } else {
        Icon(
          icon,
          contentDescription = null,
          tint = colors.chipIconContent,
          modifier = Modifier.padding(end = MaterialTheme.spacing.extraSmall),
        )
      }
      Text(
        text = when {
          countdownSeconds != null -> "$label in ${countdownSeconds}s"
          detail != null -> "$label • $detail"
          else -> label
        },
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (countdownSeconds != null && onCancelCountdown != null) {
        Icon(
          imageVector = Icons.Default.Close,
          contentDescription = "Cancel auto-skip",
          tint = colors.chipContent.copy(alpha = 0.78f),
          modifier = Modifier
            .padding(start = MaterialTheme.spacing.smaller)
            .clip(CircleShape)
            .clickable {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              onCancelCountdown()
            }
            .size(16.dp),
        )
      }
    }
  }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun IntroSkipChipPreview() {
  MaterialTheme(colorScheme = darkColorScheme()) {
    IntroSkipChip(
      label = "Skip Intro",
    )
  }
}
