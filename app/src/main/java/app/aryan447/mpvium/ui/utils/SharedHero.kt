package app.aryan447.mpvium.ui.utils

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect

/** Shared-element keys linking a Home featured banner to its detail screen hero. */
object SharedHeroKeys {
  fun artwork(itemKey: String) = "featured_hero_artwork_$itemKey"

  fun title(itemKey: String) = "featured_hero_title_$itemKey"
}

/**
 * Morphs this element between screens that use the same [key] (for example the Home
 * featured banner artwork and the detail screen hero). A null [key], or no shared
 * transition scope (previews, embedded panes), leaves the modifier unchanged.
 */
@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Modifier.sharedHeroBounds(key: String?): Modifier {
  if (key == null) return this
  val sharedScope = LocalSharedTransitionScope.current ?: return this
  val visibilityScope = LocalAnimatedVisibilityScope.current ?: return this
  val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Rect>()
  return with(sharedScope) {
    this@sharedHeroBounds.sharedBounds(
      sharedContentState = rememberSharedContentState(key),
      animatedVisibilityScope = visibilityScope,
      boundsTransform = BoundsTransform { _, _ -> spatialSpec },
    )
  }
}
