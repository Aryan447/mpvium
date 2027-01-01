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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.domain.playbackstate.repository.PlaybackStateRepository
import app.aryan447.mpvium.ui.theme.GlassBackdrop
import app.aryan447.mpvium.ui.theme.GlassKind
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.glassChrome
import app.aryan447.mpvium.ui.theme.glassIsDark
import app.aryan447.mpvium.ui.theme.glassSurfaceStyle
import app.aryan447.mpvium.ui.theme.rememberGlassBackdrop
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
  glassBackdrop: GlassBackdrop? = null,
  onUndone: () -> Unit = {},
) {
  val event by MediaLibraryEvents.recentlyMarkedWatched.collectAsState()
  val playbackStateRepository = koinInject<PlaybackStateRepository>()
  val scope = rememberCoroutineScope()
  val haptic = LocalHapticFeedback.current
  val interactionSource = remember { MutableInteractionSource() }
  val isFocused by interactionSource.collectIsFocusedAsState()
  val scheme = MaterialTheme.colorScheme
  val isGlass = LocalGlass.current
  val resolvedBackdrop = glassBackdrop ?: rememberGlassBackdrop()
  val pillShape = RoundedCornerShape(50)
  val glassStyle = glassSurfaceStyle(isDark = glassIsDark(), kind = GlassKind.Chip)
  val useGlassPill = isGlass && !isFocused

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
        shape = pillShape,
        color = when {
          isFocused -> scheme.primaryContainer
          useGlassPill -> Color.Transparent
          else -> scheme.surfaceContainerHigh
        },
        contentColor = if (isFocused) scheme.onPrimaryContainer else scheme.onSurface,
        border = when {
          isFocused -> BorderStroke(2.dp, scheme.primary)
          useGlassPill -> null
          else -> BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.4f))
        },
        tonalElevation = if (useGlassPill) 0.dp else 6.dp,
        shadowElevation = if (useGlassPill) 0.dp else 6.dp,
        modifier = Modifier
          .glassChrome(
            state = resolvedBackdrop,
            style = glassStyle,
            shape = pillShape,
            enabled = useGlassPill,
            rim = true,
          )
          .clip(pillShape),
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
