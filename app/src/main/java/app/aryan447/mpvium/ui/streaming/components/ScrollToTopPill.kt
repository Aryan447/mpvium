package app.aryan447.mpvium.ui.streaming.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.ui.theme.GlassBackdrop
import app.aryan447.mpvium.ui.theme.GlassKind
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.glassChrome
import app.aryan447.mpvium.ui.theme.glassIsDark
import app.aryan447.mpvium.ui.theme.glassSurfaceStyle
import app.aryan447.mpvium.ui.theme.rememberGlassBackdrop
import app.aryan447.mpvium.ui.theme.spacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Subtle floating "↑ Top" pill shown on long library grids/lists when scrolled past
 * the first screenful, auto-hiding after 2.5s of scroll idle.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BoxScope.ScrollToTopPill(
  gridState: LazyGridState? = null,
  listState: LazyListState? = null,
  bottomPadding: Dp = 16.dp,
  thresholdIndex: Int = 12,
  glassBackdrop: GlassBackdrop? = null,
) {
  val haptic = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val isGlass = LocalGlass.current
  val resolvedBackdrop = glassBackdrop ?: rememberGlassBackdrop()
  val pillShape = RoundedCornerShape(32.dp)
  val glassStyle = glassSurfaceStyle(isDark = glassIsDark(), kind = GlassKind.Chip)

  val isPastThreshold by remember(gridState, listState, thresholdIndex) {
    derivedStateOf {
      when {
        gridState != null -> gridState.firstVisibleItemIndex >= thresholdIndex
        listState != null -> listState.firstVisibleItemIndex >= thresholdIndex
        else -> false
      }
    }
  }
  val isScrollInProgress = gridState?.isScrollInProgress == true || listState?.isScrollInProgress == true

  var idleHidden by remember { mutableStateOf(false) }
  LaunchedEffect(isPastThreshold, isScrollInProgress) {
    if (!isPastThreshold) {
      idleHidden = true
    } else if (isScrollInProgress) {
      idleHidden = false
    } else {
      idleHidden = false
      delay(2500L)
      idleHidden = true
    }
  }

  AnimatedVisibility(
    visible = isPastThreshold && !idleHidden,
    enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
      scaleIn(initialScale = 0.88f, animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()),
    exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
      scaleOut(targetScale = 0.88f, animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()),
    modifier = Modifier
      .align(Alignment.BottomCenter)
      .padding(bottom = bottomPadding),
  ) {
    Surface(
      onClick = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
          gridState?.animateScrollToItem(0)
          listState?.animateScrollToItem(0)
        }
      },
      modifier = Modifier.glassChrome(
        state = resolvedBackdrop,
        style = glassStyle,
        shape = pillShape,
        enabled = isGlass,
        rim = true,
      ),
      shape = pillShape,
      color = if (isGlass) Color.Transparent else MaterialTheme.colorScheme.secondaryContainer,
      contentColor = if (isGlass) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSecondaryContainer,
      tonalElevation = if (isGlass) 0.dp else 6.dp,
      shadowElevation = if (isGlass) 0.dp else 4.dp,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(
          horizontal = MaterialTheme.spacing.medium,
          vertical = MaterialTheme.spacing.smaller,
        ),
      ) {
        Icon(
          imageVector = Icons.Filled.KeyboardArrowUp,
          contentDescription = "Scroll to top",
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "Top",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        )
      }
    }
  }
}
