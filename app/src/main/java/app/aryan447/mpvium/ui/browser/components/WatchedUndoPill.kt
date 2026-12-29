package app.aryan447.mpvium.ui.browser.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.domain.playbackstate.repository.PlaybackStateRepository
import app.aryan447.mpvium.ui.theme.spacing
import app.aryan447.mpvium.utils.media.MediaLibraryEvents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * Quiet 4-second floating pill shown in library/series screens when returning
 * from a video that just crossed the watched threshold, letting the user undo.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WatchedUndoPill(
  modifier: Modifier = Modifier,
  onUndone: () -> Unit = {},
) {
  val event by MediaLibraryEvents.recentlyMarkedWatched.collectAsState()
  val playbackStateRepository = koinInject<PlaybackStateRepository>()
  val scope = rememberCoroutineScope()
  val haptic = LocalHapticFeedback.current
  val interactionSource = remember { MutableInteractionSource() }
  val isFocused by interactionSource.collectIsFocusedAsState()
  val scheme = MaterialTheme.colorScheme

  LaunchedEffect(event) {
    if (event != null) {
      delay(4000L)
      MediaLibraryEvents.clearRecentlyMarkedWatched()
    }
  }

  AnimatedVisibility(
    visible = event != null,
    enter = slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it } +
      fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
    exit = slideOutVertically(MaterialTheme.motionScheme.fastSpatialSpec()) { it } +
      fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
    modifier = modifier
      .fillMaxWidth()
      .windowInsetsPadding(WindowInsets.navigationBars)
      .padding(bottom = MaterialTheme.spacing.medium),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Surface(
        onClick = {
          val target = event ?: return@Surface
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          MediaLibraryEvents.clearRecentlyMarkedWatched()
          scope.launch(Dispatchers.IO) {
            val existing = playbackStateRepository.getVideoDataByTitle(target.mediaIdentifier)
            if (existing != null) {
              playbackStateRepository.upsert(
                existing.copy(
                  hasBeenWatched = false,
                  lastPosition = target.previousPosition,
                ),
              )
              MediaLibraryEvents.notifyChanged()
            }
          }
          onUndone()
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(50),
        color = if (isFocused) scheme.primaryContainer else scheme.surfaceContainerHigh,
        contentColor = if (isFocused) scheme.onPrimaryContainer else scheme.onSurface,
        border = BorderStroke(
          width = if (isFocused) 2.dp else 1.dp,
          color = if (isFocused) scheme.primary else scheme.outlineVariant.copy(alpha = 0.4f),
        ),
        tonalElevation = 6.dp,
        shadowElevation = 6.dp,
        modifier = Modifier.clip(RoundedCornerShape(50)),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(
            horizontal = MaterialTheme.spacing.medium,
            vertical = MaterialTheme.spacing.smaller,
          ),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Undo,
            contentDescription = null,
            tint = scheme.primary,
            modifier = Modifier
              .padding(end = MaterialTheme.spacing.extraSmall)
              .size(18.dp),
          )
          Text(
            text = stringResource(R.string.library_marked_watched_undo),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
          )
        }
      }
    }
  }
}
