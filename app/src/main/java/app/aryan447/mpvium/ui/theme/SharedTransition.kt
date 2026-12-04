package app.aryan447.mpvium.ui.theme

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

val LocalNavAnimatedVisibilityScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * Connects a poster card and its detail-screen hero via [SharedTransitionScope.sharedElement]
 * when running inside a [SharedTransitionScope] and Navigation 3 entry.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
fun Modifier.sharedPosterElement(
  key: Any,
  enabled: Boolean = true,
): Modifier =
  if (!enabled) {
    this
  } else {
    composed {
      val sharedScope = LocalSharedTransitionScope.current
      val animatedScope = LocalNavAnimatedVisibilityScope.current
      if (sharedScope != null && animatedScope != null) {
        with(sharedScope) {
          this@composed.sharedElement(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = animatedScope,
          )
        }
      } else {
        this@composed
      }
    }
  }
