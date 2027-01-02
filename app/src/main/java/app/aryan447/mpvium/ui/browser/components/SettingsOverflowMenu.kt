package app.aryan447.mpvium.ui.browser.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.preferences.MediaLayoutMode
import app.aryan447.mpvium.ui.preferences.PreferencesScreen
import app.aryan447.mpvium.ui.theme.glassMenuContainerColor
import app.aryan447.mpvium.ui.utils.LocalBackStack

/**
 * Top-bar 3-dot menu with a Settings entry, styled like the Home menu.
 *
 * Any navigation tab can be the only one left enabled, so every tab root needs
 * its own way into Settings.
 *
 * [items] adds screen-specific entries above Settings; call the passed lambda
 * to close the menu when one is picked.
 */
@Composable
fun SettingsOverflowMenu(
  modifier: Modifier = Modifier,
  items: @Composable (dismiss: () -> Unit) -> Unit = {},
) {
  val backstack = LocalBackStack.current
  var expanded by remember { mutableStateOf(false) }

  Box(modifier = modifier) {
    IconButton(onClick = { expanded = true }) {
      Icon(
        Icons.Filled.MoreVert,
        contentDescription = stringResource(R.string.more_options),
      )
    }

    DropdownMenu(
      expanded = expanded,
      onDismissRequest = { expanded = false },
      shape = RoundedCornerShape(20.dp),
      containerColor = glassMenuContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
      tonalElevation = 3.dp,
      shadowElevation = 6.dp,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
    ) {
      items { expanded = false }
      DropdownMenuItem(
        text = { Text(stringResource(R.string.settings)) },
        trailingIcon = {
          Icon(Icons.Filled.Settings, contentDescription = null)
        },
        onClick = {
          expanded = false
          backstack.add(PreferencesScreen)
        },
      )
    }
  }
}

/** Grid/list switch for [SettingsOverflowMenu]; the menu counterpart of [MediaLayoutToggle]. */
@Composable
fun MediaLayoutMenuItem(
  mode: MediaLayoutMode,
  onModeChange: (MediaLayoutMode) -> Unit,
  dismiss: () -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  val isGrid = mode == MediaLayoutMode.GRID

  DropdownMenuItem(
    text = {
      Text(
        stringResource(
          if (isGrid) R.string.action_switch_to_list else R.string.action_switch_to_grid,
        ),
      )
    },
    trailingIcon = {
      Icon(
        if (isGrid) Icons.AutoMirrored.Filled.ViewList else Icons.Filled.GridView,
        contentDescription = null,
      )
    },
    onClick = {
      dismiss()
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      onModeChange(if (isGrid) MediaLayoutMode.LIST else MediaLayoutMode.GRID)
    },
  )
}
