package app.aryan447.mpvium.ui.browser.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.preferences.MediaLayoutMode
import app.aryan447.mpvium.ui.theme.GlassKind
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.glassButtonContainerColor
import app.aryan447.mpvium.ui.theme.glassButtonContentColor
import app.aryan447.mpvium.ui.theme.glassChrome
import app.aryan447.mpvium.ui.theme.glassIsDark
import app.aryan447.mpvium.ui.theme.glassSurfaceStyle
import app.aryan447.mpvium.ui.theme.rememberGlassBackdrop

/**
 * Shared tap-to-toggle icon button for switching between Grid and List layouts.
 * Matches the tonal icon-button style used by library sort controls and supports glass themes.
 */
@Composable
fun MediaLayoutToggle(
  mode: MediaLayoutMode,
  onToggle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  val isGrid = mode == MediaLayoutMode.GRID
  val icon = if (isGrid) Icons.AutoMirrored.Filled.ViewList else Icons.Filled.GridView
  val contentDescription = stringResource(
    if (isGrid) R.string.action_switch_to_list else R.string.action_switch_to_grid
  )

  val isGlass = LocalGlass.current
  val backdrop = rememberGlassBackdrop()
  val glassStyle = glassSurfaceStyle(isDark = glassIsDark(), kind = GlassKind.Chip)

  FilledTonalIconButton(
    onClick = {
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      onToggle()
    },
    modifier = modifier
      .size(40.dp)
      .glassChrome(
        state = backdrop,
        style = glassStyle,
        shape = CircleShape,
        enabled = isGlass,
        rim = true,
      ),
    colors = IconButtonDefaults.filledTonalIconButtonColors(
      containerColor = if (isGlass) {
        Color.Transparent
      } else {
        glassButtonContainerColor(MaterialTheme.colorScheme.secondaryContainer)
      },
      contentColor = glassButtonContentColor(MaterialTheme.colorScheme.onSecondaryContainer),
    ),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      modifier = Modifier.size(20.dp),
    )
  }
}
