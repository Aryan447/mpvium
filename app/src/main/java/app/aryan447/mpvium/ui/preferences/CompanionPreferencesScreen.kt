package app.aryan447.mpvium.ui.preferences

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CastConnected
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.domain.companion.CompanionManager
import app.aryan447.mpvium.preferences.CompanionPreferences
import app.aryan447.mpvium.preferences.preference.collectAsState
import app.aryan447.mpvium.presentation.Screen
import app.aryan447.mpvium.ui.companion.CompanionScreen
import app.aryan447.mpvium.ui.theme.spacing
import app.aryan447.mpvium.ui.utils.LocalBackStack
import app.aryan447.mpvium.ui.utils.LocalIsTv
import androidx.compose.foundation.shape.CircleShape
import app.aryan447.mpvium.ui.utils.rememberTvTextFieldState
import app.aryan447.mpvium.ui.utils.tvFocusHighlight
import app.aryan447.mpvium.ui.utils.tvTextFieldControl
import kotlinx.serialization.Serializable
import me.zhanghai.compose.preference.ProvidePreferenceLocals
import org.koin.compose.koinInject

@Serializable
object CompanionPreferencesScreen : Screen {
  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val backstack = LocalBackStack.current
    val prefs = koinInject<CompanionPreferences>()
    val companionManager = koinInject<CompanionManager>()
    val isTv = LocalIsTv.current
    val spacing = MaterialTheme.spacing
    val tvState = rememberTvTextFieldState(isTv)

    val enabled by prefs.enabled.collectAsState()
    val deviceName by prefs.deviceName.collectAsState()
    val shareLibrary by prefs.shareLibraryWithPeers.collectAsState()
    val allowRemote by prefs.allowRemoteControl.collectAsState()
    val requirePin by prefs.requirePin.collectAsState()

    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        SettingsTopBar(
          title = stringResource(R.string.pref_companion_title),
          onBack = { backstack.removeLastOrNull() },
        )
      },
    ) { padding ->
      ProvidePreferenceLocals {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(padding),
          contentAlignment = Alignment.TopCenter,
        ) {
          LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .then(if (isTv) Modifier.widthIn(max = 840.dp) else Modifier),
          contentPadding = PaddingValues(horizontal = spacing.medium, vertical = spacing.small),
          verticalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
          item {
            PreferenceCard {
              HapticSwitchPreference(
                value = enabled,
                onValueChange = { next ->
                  prefs.enabled.set(next)
                  if (next) companionManager.start() else companionManager.stop()
                },
                title = { Text(stringResource(R.string.pref_companion_enable)) },
                summary = { Text(stringResource(R.string.pref_companion_enable_summary)) },
                icon = {
                  PreferenceRowIcon(
                    icon = Icons.Outlined.CastConnected,
                    container = MaterialTheme.colorScheme.primaryContainer,
                    content = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                },
              )
              PreferenceDivider()
              HapticSwitchPreference(
                value = shareLibrary,
                enabled = enabled,
                onValueChange = { prefs.shareLibraryWithPeers.set(it) },
                title = { Text(stringResource(R.string.pref_companion_share_library)) },
                summary = { Text(stringResource(R.string.pref_companion_share_library_summary)) },
                icon = {
                  PreferenceRowIcon(
                    icon = Icons.Outlined.VideoLibrary,
                    container = MaterialTheme.colorScheme.secondaryContainer,
                    content = MaterialTheme.colorScheme.onSecondaryContainer,
                  )
                },
              )
              PreferenceDivider()
              HapticSwitchPreference(
                value = allowRemote,
                enabled = enabled,
                onValueChange = { prefs.allowRemoteControl.set(it) },
                title = { Text(stringResource(R.string.pref_companion_allow_remote)) },
                summary = { Text(stringResource(R.string.pref_companion_allow_remote_summary)) },
                icon = {
                  PreferenceRowIcon(
                    icon = Icons.Outlined.PhoneAndroid,
                    container = MaterialTheme.colorScheme.tertiaryContainer,
                    content = MaterialTheme.colorScheme.onTertiaryContainer,
                  )
                },
              )
              PreferenceDivider()
              HapticSwitchPreference(
                value = requirePin,
                enabled = enabled,
                onValueChange = { prefs.requirePin.set(it) },
                title = { Text(stringResource(R.string.pref_companion_require_pin)) },
                summary = { Text(stringResource(R.string.pref_companion_require_pin_summary)) },
                icon = {
                  PreferenceRowIcon(
                    icon = Icons.Outlined.Lock,
                    container = MaterialTheme.colorScheme.primaryContainer,
                    content = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                },
              )
            }
          }

          item {
            PreferenceCard {
              OutlinedTextField(
                value = deviceName,
                onValueChange = { prefs.deviceName.set(it) },
                label = { Text(stringResource(R.string.pref_companion_device_name)) },
                leadingIcon = { Icon(Icons.Outlined.Devices, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(spacing.medium)
                  .tvTextFieldControl(tvState),
              )
            }
          }

          item {
            val openInteraction = remember { MutableInteractionSource() }
            Button(
              onClick = { backstack.add(CompanionScreen) },
              enabled = enabled,
              interactionSource = openInteraction,
              modifier = Modifier
                .fillMaxWidth()
                .tvFocusHighlight(CircleShape, openInteraction),
            ) {
              Text(stringResource(R.string.pref_companion_open))
            }
          }
        }
      }
      }
    }
  }
}
