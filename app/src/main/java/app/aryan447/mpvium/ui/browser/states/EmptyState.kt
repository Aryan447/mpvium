package app.aryan447.mpvium.ui.browser.states

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.ui.theme.GlassKind
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.glassChrome
import app.aryan447.mpvium.ui.theme.glassIsDark
import app.aryan447.mpvium.ui.theme.glassSurfaceStyle
import app.aryan447.mpvium.ui.theme.rememberGlassBackdrop

@Composable
fun EmptyState(
  icon: ImageVector,
  title: String,
  message: String,
  modifier: Modifier = Modifier,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  secondaryActionLabel: String? = null,
  onSecondaryAction: (() -> Unit)? = null,
) {
  BrowserStateMessage(
    icon = icon,
    title = title,
    message = message,
    modifier = modifier,
    bottomContent = {
      if ((actionLabel != null && onAction != null) || (secondaryActionLabel != null && onSecondaryAction != null)) {
        Spacer(
          modifier = Modifier.height(20.dp),
        )
        val isGlass = LocalGlass.current
        val actionBackdrop = rememberGlassBackdrop()
        val actionStyle = glassSurfaceStyle(isDark = glassIsDark(), kind = GlassKind.Chip)
        val pillShape = RoundedCornerShape(32.dp)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (actionLabel != null && onAction != null) {
            FilledTonalButton(
              onClick = onAction,
              shape = pillShape,
              modifier = Modifier.glassChrome(
                state = actionBackdrop,
                style = actionStyle,
                shape = pillShape,
                enabled = isGlass,
                rim = true,
              ),
              colors = if (isGlass) {
                ButtonDefaults.filledTonalButtonColors(
                  containerColor = Color.Transparent,
                  contentColor = MaterialTheme.colorScheme.onSurface,
                )
              } else {
                ButtonDefaults.filledTonalButtonColors()
              },
            ) {
              Text(text = actionLabel)
            }
          }
          if (secondaryActionLabel != null && onSecondaryAction != null) {
            OutlinedButton(
              onClick = onSecondaryAction,
              shape = pillShape,
              modifier = Modifier.glassChrome(
                state = actionBackdrop,
                style = actionStyle,
                shape = pillShape,
                enabled = isGlass,
                rim = true,
              ),
            ) {
              Text(text = secondaryActionLabel)
            }
          }
        }
      }
    },
  )
}
