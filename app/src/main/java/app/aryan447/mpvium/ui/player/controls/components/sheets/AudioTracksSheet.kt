package app.aryan447.mpvium.ui.player.controls.components.sheets

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.preferences.AudioChannels
import app.aryan447.mpvium.preferences.AudioPreferences
import app.aryan447.mpvium.preferences.preference.collectAsState
import app.aryan447.mpvium.ui.player.TrackNode
import app.aryan447.mpvium.ui.theme.glassFilterChipColors
import app.aryan447.mpvium.ui.theme.spacing
import app.aryan447.mpvium.ui.utils.LocalIsTv
import `is`.xyz.mpv.MPV
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.koin.compose.koinInject
import app.aryan447.mpvium.ui.player.MpvPlayer

@Composable
fun AudioTracksSheet(
  tracks: ImmutableList<TrackNode>,
  onSelect: (TrackNode) -> Unit,
  onAddAudioTrack: () -> Unit,
  onOpenDelayPanel: () -> Unit,
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val audioPreferences = koinInject<AudioPreferences>()
  val audioChannels by audioPreferences.audioChannels.collectAsState()
  val haptic = LocalHapticFeedback.current

  val isTv = LocalIsTv.current
  val initialFocusRequester = remember { FocusRequester() }

  LaunchedEffect(isTv) {
    if (isTv) {
      kotlinx.coroutines.delay(100)
      try {
        initialFocusRequester.requestFocus()
      } catch (_: Exception) {}
    }
  }

  val groups = remember(tracks) {
    if (tracks.isEmpty()) persistentListOf() else persistentListOf(tracks)
  }

  GenericTracksSheet(
    tracks = groups,
    onDismissRequest = onDismissRequest,
    header = {
      Column {
        PlayerSheetHeader(
          title = stringResource(R.string.pref_audio),
          actions = {
            SheetActionButton(
              icon = Icons.Default.MoreTime,
              contentDescription = stringResource(R.string.player_sheets_audio_delay_card_title),
              onClick = onOpenDelayPanel,
            )
          },
        )
        AddTrackRow(
          title = stringResource(R.string.player_sheets_add_ext_audio),
          onClick = onAddAudioTrack,
          focusRequester = initialFocusRequester,
        )
        Spacer(modifier = Modifier.height(MaterialTheme.spacing.smaller))
      }
    },
    track = { group ->
      PlayerSheetGroupCard(
        modifier = Modifier.selectableGroup(),
      ) {
        group.forEachIndexed { index, node ->
          AudioTrackRow(
            title = getTrackTitle(node),
            isSelected = node.isSelected,
            onClick = { onSelect(node) },
          )
          if (index < group.lastIndex) {
            PlayerSheetDivider(startInset = 56.dp)
          }
        }
      }
    },
    footer = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = MaterialTheme.spacing.medium),
      ) {
        PlayerSheetSectionHeader(title = stringResource(id = R.string.pref_audio_channels))
        Spacer(modifier = Modifier.height(MaterialTheme.spacing.extraSmall))
        LazyRow(
          contentPadding = PaddingValues(horizontal = MaterialTheme.spacing.medium),
          horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
        ) {
          items(AudioChannels.entries) { channel ->
            FilterChip(
              selected = audioChannels == channel,
              onClick = {
                if (audioChannels != channel) {
                  haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                }
                audioPreferences.audioChannels.set(channel)
                if (channel == AudioChannels.ReverseStereo) {
                  MpvPlayer.mpv.setPropertyString(AudioChannels.AutoSafe.property, AudioChannels.AutoSafe.value)
                } else {
                  MpvPlayer.mpv.setPropertyString(AudioChannels.ReverseStereo.property, "")
                }
                MpvPlayer.mpv.setPropertyString(channel.property, channel.value)
              },
              label = { Text(text = stringResource(id = channel.title)) },
              leadingIcon = null,
              colors = glassFilterChipColors(),
            )
          }
        }
      }
    },
    modifier = modifier,
  )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AudioTrackRow(
  title: String,
  isSelected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  val scheme = MaterialTheme.colorScheme
  var isFocused by remember { mutableStateOf(false) }

  val containerColor by animateColorAsState(
    targetValue = when {
      isFocused -> scheme.primaryContainer
      isSelected -> scheme.secondaryContainer
      else -> Color.Transparent
    },
    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
    label = "audioRowContainer",
  )
  val contentColor by animateColorAsState(
    targetValue = when {
      isFocused -> scheme.onPrimaryContainer
      isSelected -> scheme.onSecondaryContainer
      else -> scheme.onSurface
    },
    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
    label = "audioRowContent",
  )

  Row(
    modifier = modifier
      .fillMaxWidth()
      .onFocusChanged { isFocused = it.isFocused || it.hasFocus }
      .background(containerColor)
      .then(
        if (isFocused) {
          Modifier.border(BorderStroke(2.dp, scheme.primary), RoundedCornerShape(12.dp))
        } else {
          Modifier
        },
      )
      .selectable(
        selected = isSelected,
        onClick = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          onClick()
        },
        role = Role.RadioButton,
      )
      .padding(horizontal = 20.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
  ) {
    RadioButton(
      selected = isSelected,
      onClick = null,
      colors = RadioButtonDefaults.colors(
        selectedColor = if (isFocused) scheme.onPrimaryContainer else scheme.onSecondaryContainer,
        unselectedColor = scheme.onSurfaceVariant,
      ),
    )
    Text(
      text = title,
      style = MaterialTheme.typography.bodyLarge,
      fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
      color = contentColor,
      modifier = Modifier.weight(1f),
    )
  }
}
