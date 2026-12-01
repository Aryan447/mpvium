package app.aryan447.mpvium.ui.player.controls.components.sheets

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import app.aryan447.mpvium.ui.player.TrackNode
import app.aryan447.mpvium.ui.preferences.SettingsTileShape
import app.aryan447.mpvium.ui.theme.spacing
import app.aryan447.mpvium.ui.utils.LocalIsTv
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

private data class SubtitleTrackGroup(
  val titleRes: Int,
  val tracks: List<TrackNode>,
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SubtitlesSheet(
  tracks: ImmutableList<TrackNode>,
  onToggleSubtitle: (Int) -> Unit,
  isSubtitleSelected: (Int) -> Boolean,
  onAddSubtitle: () -> Unit,
  onOpenSubtitleSettings: () -> Unit,
  onOpenSubtitleDelay: () -> Unit,
  onRemoveSubtitle: (Int) -> Unit,
  onOpenOnlineSearch: () -> Unit,
  onDismissRequest: () -> Unit,
  onForgetSubtitleSettings: (() -> Unit)? = null,
  externalSubtitleLabel: (TrackNode) -> String? = { null },
  modifier: Modifier = Modifier,
) {
  val groups = remember(tracks) {
    val internal = tracks.filter { it.external != true }
    val external = tracks.filter { it.external == true }
    buildList {
      if (internal.isNotEmpty()) {
        add(SubtitleTrackGroup(R.string.player_sheets_embedded_subtitles, internal))
      }
      if (external.isNotEmpty()) {
        val titleRes = if (internal.isNotEmpty()) {
          R.string.player_sheets_external_subtitles
        } else {
          R.string.player_sheets_local_subtitles
        }
        add(SubtitleTrackGroup(titleRes, external))
      }
    }.toImmutableList()
  }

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

  GenericTracksSheet(
    tracks = groups,
    onDismissRequest = onDismissRequest,
    header = {
      Column {
        PlayerSheetHeader(
          title = stringResource(R.string.pref_subtitles),
          actions = {
            SheetActionButton(
              icon = Icons.Default.Search,
              contentDescription = stringResource(R.string.search),
              onClick = onOpenOnlineSearch,
            )
            SheetActionButton(
              icon = Icons.Default.Palette,
              contentDescription = stringResource(R.string.player_sheets_subtitles_settings_title),
              onClick = onOpenSubtitleSettings,
            )
            SheetActionButton(
              icon = Icons.Default.MoreTime,
              contentDescription = stringResource(R.string.player_sheets_sub_delay_card_title),
              onClick = onOpenSubtitleDelay,
            )
          },
        )
        AddTrackRow(
          title = stringResource(R.string.player_sheets_add_ext_sub),
          onClick = onAddSubtitle,
          focusRequester = initialFocusRequester,
        )
        Spacer(modifier = Modifier.height(MaterialTheme.spacing.extraSmall))
      }
    },
    track = { group ->
      Column(
        modifier = Modifier.padding(top = MaterialTheme.spacing.smaller),
      ) {
        PlayerSheetSectionHeader(title = stringResource(group.titleRes))
        PlayerSheetGroupCard {
          group.tracks.forEachIndexed { index, track ->
            SubtitleTrackRow(
              title = externalSubtitleLabel(track) ?: getTrackTitle(track),
              isSelected = isSubtitleSelected(track.id),
              isExternal = track.external == true,
              onToggle = { onToggleSubtitle(track.id) },
              onRemove = { onRemoveSubtitle(track.id) },
            )
            if (index < group.tracks.lastIndex) {
              PlayerSheetDivider(startInset = 56.dp)
            }
          }
        }
      }
    },
    footer = {
      if (onForgetSubtitleSettings != null) {
        Spacer(modifier = Modifier.height(MaterialTheme.spacing.medium))
        val haptic = LocalHapticFeedback.current
        val scheme = MaterialTheme.colorScheme
        var isForgetFocused by remember { mutableStateOf(false) }
        val containerColor by animateColorAsState(
          targetValue = if (isForgetFocused) scheme.errorContainer else scheme.errorContainer.copy(alpha = 0.45f),
          animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
          label = "forgetSubtitleContainer",
        )

        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MaterialTheme.spacing.medium)
            .onFocusChanged { isForgetFocused = it.isFocused }
            .clip(SettingsTileShape)
            .then(
              if (isForgetFocused) {
                Modifier.border(BorderStroke(2.dp, scheme.error), SettingsTileShape)
              } else {
                Modifier
              },
            )
            .clickable {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              onForgetSubtitleSettings()
            },
          shape = SettingsTileShape,
          color = containerColor,
        ) {
          Row(
            modifier = Modifier.padding(
              horizontal = MaterialTheme.spacing.medium,
              vertical = MaterialTheme.spacing.small,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
          ) {
            Icon(
              Icons.Default.RestartAlt,
              contentDescription = null,
              modifier = Modifier.size(22.dp),
              tint = scheme.onErrorContainer,
            )
            Text(
              text = stringResource(R.string.player_sheets_forget_subtitle_settings),
              style = MaterialTheme.typography.bodyLarge,
              fontWeight = FontWeight.Medium,
              color = scheme.onErrorContainer,
              modifier = Modifier.weight(1f),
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
fun SubtitleTrackRow(
  title: String,
  isSelected: Boolean,
  isExternal: Boolean,
  onToggle: () -> Unit,
  onRemove: () -> Unit,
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
    label = "subtitleRowContainer",
  )
  val contentColor by animateColorAsState(
    targetValue = when {
      isFocused -> scheme.onPrimaryContainer
      isSelected -> scheme.onSecondaryContainer
      else -> scheme.onSurface
    },
    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
    label = "subtitleRowContent",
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
      .clickable(
        role = Role.Checkbox,
        onClick = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          onToggle()
        },
      )
      .padding(horizontal = 20.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
  ) {
    Checkbox(
      checked = isSelected,
      onCheckedChange = null,
      colors = CheckboxDefaults.colors(
        checkedColor = if (isFocused) scheme.primary else scheme.onSecondaryContainer,
        checkmarkColor = if (isFocused) scheme.onPrimary else scheme.secondaryContainer,
        uncheckedColor = scheme.onSurfaceVariant,
      ),
    )
    Text(
      text = title,
      style = MaterialTheme.typography.bodyLarge,
      fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
      color = contentColor,
      modifier = Modifier.weight(1f),
    )
    if (isExternal) {
      var isDeleteFocused by remember { mutableStateOf(false) }
      val errorColor = scheme.error
      IconButton(
        onClick = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          onRemove()
        },
        modifier = Modifier
          .size(36.dp)
          .onFocusChanged { isDeleteFocused = it.isFocused }
          .clip(CircleShape)
          .background(if (isDeleteFocused) errorColor.copy(alpha = 0.25f) else Color.Transparent)
          .then(
            if (isDeleteFocused) {
              Modifier.border(BorderStroke(2.dp, errorColor), CircleShape)
            } else {
              Modifier
            },
          ),
      ) {
        Icon(
          Icons.Default.Delete,
          contentDescription = stringResource(R.string.player_sheets_remove_subtitle),
          tint = if (isDeleteFocused) errorColor else contentColor.copy(alpha = 0.75f),
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}
