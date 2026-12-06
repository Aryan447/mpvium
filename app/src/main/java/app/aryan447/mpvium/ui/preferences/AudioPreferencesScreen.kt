package app.aryan447.mpvium.ui.preferences

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Headset
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import app.aryan447.mpvium.R
import app.aryan447.mpvium.preferences.AudioChannels
import app.aryan447.mpvium.preferences.AudioPreferences
import app.aryan447.mpvium.preferences.preference.collectAsState
import app.aryan447.mpvium.presentation.Screen
import kotlinx.serialization.Serializable
import me.zhanghai.compose.preference.ProvidePreferenceLocals
import me.zhanghai.compose.preference.SliderPreference
import me.zhanghai.compose.preference.TextFieldPreference
import org.koin.compose.koinInject

@Serializable
object AudioPreferencesScreen : Screen {
  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val preferences = koinInject<AudioPreferences>()

    val listState = rememberLazyListState()
    val highlightState = rememberSettingsHighlightState(
      screen = AudioPreferencesScreen,
      listState = listState,
      keyToIndex = mapOf(
        "audio.general" to 1,
        "audio.preferred_languages" to 1,
        "audio.pitch_correction" to 3,
        "audio.volume_normalization" to 3,
        "audio.night_dialogue_boost" to 3,
        "audio.background_playback" to 3,
        "audio.channels" to 3,
        "audio.volume_boost_cap" to 5,
        "audio.volume_step" to 5,
        "audio.volume_min_limit" to 5,
        "audio.volume_max_limit" to 5,
      ),
    )

    Scaffold(
      topBar = {
        SettingsTopBar(title = stringResource(R.string.pref_audio))
      },
    ) { padding ->
      ProvidePreferenceLocals {
        LazyColumn(
          state = listState,
          modifier =
            Modifier
              .fillMaxSize()
              .padding(padding),
        ) {
          item {
            PreferenceSectionHeader(title = "Language", count = 1)
          }

          item {
            PreferenceCard(
              modifier = Modifier.settingsHighlightTarget(
                state = highlightState,
                key = "audio.general",
                isCard = true,
              ),
            ) {
          val preferredLanguages by preferences.preferredLanguages.collectAsState()
          TextFieldPreference(
            modifier = Modifier.settingsHighlightTarget(
              state = highlightState,
              key = "audio.preferred_languages",
            ),
            value = preferredLanguages,
            onValueChange = { preferences.preferredLanguages.set(it) },
            textToValue = { it },
            icon = { PreferenceRowIcon(icon = Icons.Outlined.Translate) },
            title = { Text(stringResource(R.string.pref_preferred_languages)) },
            summary = {
                if (preferredLanguages.isNotBlank()) {
                  Text(
                    preferredLanguages,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                } else {
                  Text(
                    stringResource(R.string.not_set_video_default),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              },
            textField = { value, onValueChange, _ ->
              Column {
                Text(stringResource(R.string.pref_audio_preferred_language))
                TextField(
                  value,
                  onValueChange,
                  modifier = Modifier.fillMaxWidth(),
                )
              }
            },
          )
            }
          }

          item {
            PreferenceSectionHeader(title = "Output", count = 4)
          }

          item {
            PreferenceCard {
          val audioPitchCorrection by preferences.audioPitchCorrection.collectAsState()
          HapticSwitchPreference(
            modifier = Modifier.settingsHighlightTarget(
              state = highlightState,
              key = "audio.pitch_correction",
            ),
            value = audioPitchCorrection,
            onValueChange = { preferences.audioPitchCorrection.set(it) },
            icon = { PreferenceRowIcon(icon = Icons.Outlined.Tune) },
            title = { Text(stringResource(R.string.pref_audio_pitch_correction_title)) },
            summary = {
              Text(
                stringResource(R.string.pref_audio_pitch_correction_summary),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            },
          )

          PreferenceDivider()
          val volumeNormalization by preferences.volumeNormalization.collectAsState()
          HapticSwitchPreference(
            modifier = Modifier.settingsHighlightTarget(
              state = highlightState,
              key = "audio.volume_normalization",
            ),
            value = volumeNormalization,
            onValueChange = { preferences.volumeNormalization.set(it) },
            icon = { PreferenceRowIcon(icon = Icons.Outlined.GraphicEq) },
            title = { Text(stringResource(R.string.pref_audio_volume_normalization_title)) },
            summary = {
              Text(
                stringResource(R.string.pref_audio_volume_normalization_summary),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            },
          )

          PreferenceDivider()
          val nightDialogueBoost by preferences.nightDialogueBoost.collectAsState()
          HapticSwitchPreference(
            modifier = Modifier.settingsHighlightTarget(
              state = highlightState,
              key = "audio.night_dialogue_boost",
            ),
            value = nightDialogueBoost,
            onValueChange = { preferences.nightDialogueBoost.set(it) },
            icon = { PreferenceRowIcon(icon = Icons.Outlined.GraphicEq) },
            title = { Text(stringResource(R.string.pref_audio_night_dialogue_title)) },
            summary = {
              Text(
                stringResource(R.string.pref_audio_night_dialogue_summary),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            },
          )

          PreferenceDivider()
          val automaticBackgroundPlayback by preferences.automaticBackgroundPlayback.collectAsState()
          HapticSwitchPreference(
            modifier = Modifier.settingsHighlightTarget(
              state = highlightState,
              key = "audio.background_playback",
            ),
            value = automaticBackgroundPlayback,
            onValueChange = { preferences.automaticBackgroundPlayback.set(it) },
            icon = { PreferenceRowIcon(icon = Icons.Outlined.PlaylistPlay) },
            title = { Text(stringResource(R.string.background_playback_title)) },
          )

          PreferenceDivider()
          val audioChannel by preferences.audioChannels.collectAsState()
          ExpressiveListPreference(
            modifier = Modifier.settingsHighlightTarget(
              state = highlightState,
              key = "audio.channels",
            ),
            value = audioChannel,
            onValueChange = { preferences.audioChannels.set(it) },
            values = AudioChannels.entries,
            valueToText = { AnnotatedString(context.getString(it.title)) },
            icon = { PreferenceRowIcon(icon = Icons.Outlined.Headset) },
            title = { Text(text = stringResource(id = R.string.pref_audio_channels)) },
            summary = {
              Text(
                text = context.getString(audioChannel.title),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            },
          )
            }
          }

          item {
            PreferenceSectionHeader(title = "Volume", count = 4)
          }

          item {
            PreferenceCard {
          val volumeBoostCap by preferences.volumeBoostCap.collectAsState()
          SliderPreference(
            modifier = Modifier.settingsHighlightTarget(
              state = highlightState,
              key = "audio.volume_boost_cap",
            ),
            value = volumeBoostCap.toFloat(),
            onValueChange = { preferences.volumeBoostCap.set(it.toInt()) },
            icon = { PreferenceRowIcon(icon = Icons.Outlined.VolumeUp) },
            title = { Text(stringResource(R.string.pref_audio_volume_boost_cap)) },
            valueRange = 0f..200f,
            summary = {
              Text(
                if (volumeBoostCap == 0) {
                  stringResource(R.string.generic_disabled)
                } else {
                  volumeBoostCap.toString()
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            },
            onSliderValueChange = { preferences.volumeBoostCap.set(it.toInt()) },
            sliderValue = volumeBoostCap.toFloat(),
          )

          PreferenceDivider()
          val volumeStep by preferences.volumeStep.collectAsState()
          SliderPreference(
            modifier = Modifier.settingsHighlightTarget(
              state = highlightState,
              key = "audio.volume_step",
            ),
            value = volumeStep.toFloat(),
            onValueChange = { preferences.volumeStep.set(it.toInt()) },
            icon = { PreferenceRowIcon(icon = Icons.Outlined.Settings) },
            title = { Text(stringResource(R.string.pref_audio_volume_step_title)) },
            valueRange = 1f..5f,
            valueSteps = 3,
            summary = {
              Text(
                stringResource(R.string.pref_audio_volume_step_summary, volumeStep),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            },
            onSliderValueChange = { preferences.volumeStep.set(it.toInt()) },
            sliderValue = volumeStep.toFloat(),
          )

          PreferenceDivider()
          val volumeMinLimit by preferences.volumeMinLimit.collectAsState()
          SliderPreference(
            modifier = Modifier.settingsHighlightTarget(
              state = highlightState,
              key = "audio.volume_min_limit",
            ),
            value = volumeMinLimit.toFloat(),
            onValueChange = { preferences.volumeMinLimit.set(it.toInt()) },
            icon = { PreferenceRowIcon(icon = Icons.Outlined.VolumeOff) },
            title = { Text(stringResource(R.string.pref_audio_volume_min_limit_title)) },
            valueRange = 0f..100f,
            summary = {
              Text(
                stringResource(R.string.pref_audio_volume_min_limit_summary, volumeMinLimit),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            },
            onSliderValueChange = { preferences.volumeMinLimit.set(it.toInt()) },
            sliderValue = volumeMinLimit.toFloat(),
          )

          PreferenceDivider()
          val volumeMaxLimit by preferences.volumeMaxLimit.collectAsState()
          SliderPreference(
            modifier = Modifier.settingsHighlightTarget(
              state = highlightState,
              key = "audio.volume_max_limit",
            ),
            value = volumeMaxLimit.toFloat(),
            onValueChange = { preferences.volumeMaxLimit.set(it.toInt()) },
            icon = { PreferenceRowIcon(icon = Icons.Outlined.VolumeUp) },
            title = { Text(stringResource(R.string.pref_audio_volume_max_limit_title)) },
            valueRange = 0f..100f,
            summary = {
              Text(
                stringResource(R.string.pref_audio_volume_max_limit_summary, volumeMaxLimit),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            },
            onSliderValueChange = { preferences.volumeMaxLimit.set(it.toInt()) },
            sliderValue = volumeMaxLimit.toFloat(),
          )
            }
          }
        }
      }
    }
  }
}
