package app.aryan447.mpvium.ui.player.controls.components.sheets

import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.presentation.components.PlayerSheet
import app.aryan447.mpvium.ui.player.TrackNode
import app.aryan447.mpvium.ui.preferences.SettingsCardShape
import app.aryan447.mpvium.ui.preferences.SettingsTileShape
import app.aryan447.mpvium.ui.theme.spacing
import kotlinx.collections.immutable.ImmutableList

@Composable
fun <T> GenericTracksSheet(
  tracks: ImmutableList<T>,
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
  lazyListState: LazyListState? = null,
  customMaxWidth: Dp? = null,
  header: @Composable () -> Unit = {},
  track: @Composable (T) -> Unit = {},
  footer: @Composable () -> Unit = {},
) {
  val listState = lazyListState ?: rememberLazyListState()

  PlayerSheet(onDismissRequest, customMaxWidth = customMaxWidth) {
    Column(modifier) {
      header()
      LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = MaterialTheme.spacing.medium),
      ) {
        items(tracks) {
          track(it)
        }
        item {
          footer()
        }
      }
    }
  }
}

@Composable
fun PlayerSheetHeader(
  title: String,
  modifier: Modifier = Modifier,
  actions: @Composable RowScope.() -> Unit = {},
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(
        horizontal = MaterialTheme.spacing.medium,
        vertical = MaterialTheme.spacing.smaller,
      ),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.headlineSmall,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    Row(
      horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      actions()
    }
  }
}

@Composable
fun PlayerSheetSectionHeader(
  title: String,
  modifier: Modifier = Modifier,
) {
  Text(
    text = title.uppercase(),
    style = MaterialTheme.typography.labelMedium,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 0.8.sp,
    color = MaterialTheme.colorScheme.primary,
    modifier = modifier
      .fillMaxWidth()
      .padding(
        horizontal = MaterialTheme.spacing.large,
        vertical = MaterialTheme.spacing.extraSmall,
      ),
  )
}

@Composable
fun PlayerSheetGroupCard(
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit,
) {
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = MaterialTheme.spacing.medium),
    shape = SettingsCardShape,
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      content = content,
    )
  }
}

@Composable
fun PlayerSheetDivider(
  startInset: Dp = 20.dp,
) {
  HorizontalDivider(
    modifier = Modifier.padding(start = startInset),
    thickness = 0.75.dp,
    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
  )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AddTrackRow(
  title: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  focusRequester: FocusRequester? = null,
  actions: @Composable RowScope.() -> Unit = {},
) {
  val haptic = LocalHapticFeedback.current
  val scheme = MaterialTheme.colorScheme
  var isFocused by remember { mutableStateOf(false) }

  val containerColor by animateColorAsState(
    targetValue = if (isFocused) scheme.primaryContainer else scheme.surfaceContainerHigh,
    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
    label = "addTrackContainer",
  )
  val contentColor by animateColorAsState(
    targetValue = if (isFocused) scheme.onPrimaryContainer else scheme.onSurface,
    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
    label = "addTrackContent",
  )

  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(
        horizontal = MaterialTheme.spacing.medium,
        vertical = MaterialTheme.spacing.extraSmall,
      ),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
  ) {
    Surface(
      modifier = Modifier
        .weight(1f)
        .onFocusChanged { isFocused = it.isFocused }
        .clip(SettingsTileShape)
        .then(
          if (isFocused) {
            Modifier.border(BorderStroke(2.dp, scheme.primary), SettingsTileShape)
          } else {
            Modifier
          },
        )
        .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
        .clickable {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          onClick()
        },
      shape = SettingsTileShape,
      color = containerColor,
    ) {
      Row(
        modifier = Modifier.padding(
          horizontal = MaterialTheme.spacing.small,
          vertical = MaterialTheme.spacing.small,
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
      ) {
        Box(
          modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(scheme.secondaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            Icons.Default.Add,
            contentDescription = null,
            tint = scheme.onSecondaryContainer,
            modifier = Modifier.size(20.dp),
          )
        }
        Text(
          text = title,
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.Medium,
          color = contentColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Row(
      horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      actions()
    }
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SheetActionButton(
  icon: ImageVector,
  contentDescription: String?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  var isFocused by remember { mutableStateOf(false) }
  val scheme = MaterialTheme.colorScheme
  val containerColor by animateColorAsState(
    targetValue = if (isFocused) scheme.primaryContainer else scheme.surfaceContainerHighest,
    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
    label = "sheetActionContainer",
  )
  val contentColor by animateColorAsState(
    targetValue = if (isFocused) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
    label = "sheetActionContent",
  )

  FilledTonalIconButton(
    onClick = {
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      onClick()
    },
    colors = IconButtonDefaults.filledTonalIconButtonColors(
      containerColor = containerColor,
      contentColor = contentColor,
    ),
    modifier = modifier
      .onFocusChanged { isFocused = it.isFocused }
      .then(
        if (isFocused) {
          Modifier.border(BorderStroke(2.dp, scheme.primary), CircleShape)
        } else {
          Modifier
        },
      ),
  ) {
    Icon(icon, contentDescription = contentDescription)
  }
}

/**
 * Get a displayable title for a track node.
 * Uses title, language, or a default substitute.
 */
@Composable
fun getTrackTitle(
  track: TrackNode,
): String {
  // Handle external subtitles
  if (track.isSubtitle && track.external == true && track.externalFilename != null) {
    val decoded = Uri.decode(track.externalFilename)
    val fileName = decoded.substringAfterLast("/")
    return stringResource(R.string.player_sheets_track_title_wo_lang, track.id, fileName)
  }

  // Build title from available metadata
  val hasTitle = !track.title.isNullOrBlank()
  val hasLang = !track.lang.isNullOrBlank()

  return when {
    hasTitle && hasLang ->
      stringResource(
        R.string.player_sheets_track_title_w_lang,
        track.id,
        track.title,
        track.lang,
      )
    hasTitle -> stringResource(R.string.player_sheets_track_title_wo_lang, track.id, track.title)
    hasLang -> stringResource(R.string.player_sheets_track_lang_wo_title, track.id, track.lang)
    track.isSubtitle -> stringResource(R.string.player_sheets_chapter_title_substitute_subtitle, track.id)
    track.isAudio -> stringResource(R.string.player_sheets_chapter_title_substitute_audio, track.id)
    else -> ""
  }
}
