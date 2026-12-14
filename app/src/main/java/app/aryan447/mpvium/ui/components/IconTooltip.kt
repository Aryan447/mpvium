package app.aryan447.mpvium.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import app.aryan447.mpvium.ui.theme.glassButtonContentColor
import app.aryan447.mpvium.ui.theme.glassMenuContainerColor

/**
 * Wraps an icon-only control in a Material 3 [TooltipBox] so long-pressing
 * (or hovering/focusing) reveals its label when no text is shown inline.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconTooltipBox(
  tooltipText: String?,
  enabled: Boolean = true,
  anchorPosition: TooltipAnchorPosition = TooltipAnchorPosition.Above,
  content: @Composable () -> Unit,
) {
  if (!enabled || tooltipText.isNullOrBlank()) {
    content()
    return
  }
  TooltipBox(
    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(anchorPosition),
    tooltip = {
      PlainTooltip(
        containerColor = glassMenuContainerColor(TooltipDefaults.plainTooltipContainerColor),
        contentColor = glassButtonContentColor(TooltipDefaults.plainTooltipContentColor),
      ) {
        Text(tooltipText)
      }
    },
    state = rememberTooltipState(),
    content = content,
  )
}
