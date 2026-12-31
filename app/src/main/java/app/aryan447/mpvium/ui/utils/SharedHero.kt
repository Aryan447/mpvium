package app.aryan447.mpvium.ui.utils

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.ContentScale

/** Shared-element keys linking a Home featured banner to its detail screen hero. */
object SharedHeroKeys {
  fun artwork(itemKey: String) = "featured_hero_artwork_$itemKey"

  fun title(itemKey: String) = "featured_hero_title_$itemKey"

  fun metadata(itemKey: String) = "featured_hero_metadata_$itemKey"

  fun actions(itemKey: String) = "featured_hero_actions_$itemKey"

  fun playButton(itemKey: String) = "featured_hero_play_$itemKey"
}

/**
 * Morphs this element between screens that use the same [key] (for example the Home
 * featured banner artwork and the detail screen hero). A null [key], or no shared
 * transition scope (previews, embedded panes), leaves the modifier unchanged.
 */
@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Modifier.sharedHeroBounds(
  key: String?,
  zIndexInOverlay: Float = 0f,
  resizeMode: SharedTransitionScope.ResizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
    contentScale = ContentScale.FillWidth,
    alignment = Alignment.Center,
  ),
): Modifier {
  if (key == null) return this
  val sharedScope = LocalSharedTransitionScope.current ?: return this
  val visibilityScope = LocalAnimatedVisibilityScope.current ?: return this
  val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Rect>()
  val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
  return with(sharedScope) {
    this@sharedHeroBounds.sharedBounds(
      sharedContentState = rememberSharedContentState(key),
      animatedVisibilityScope = visibilityScope,
      enter = fadeIn(animationSpec = effectsSpec),
      exit = fadeOut(animationSpec = effectsSpec),
      boundsTransform = BoundsTransform { _, _ -> spatialSpec },
      resizeMode = resizeMode,
      zIndexInOverlay = zIndexInOverlay,
    )
  }
}

/**
 * Keeps non-shared hero chrome (such as the detail top bar) above the shared artwork
 * overlay while a hero transition is active, fading it in and out cleanly instead of
 * letting the artwork cover it mid-transition.
 */
@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Modifier.renderInHeroOverlay(
  enabled: Boolean = true,
  zIndexInOverlay: Float = 1f,
): Modifier {
  if (!enabled) return this
  val sharedScope = LocalSharedTransitionScope.current ?: return this
  val visibilityScope = LocalAnimatedVisibilityScope.current ?: return this
  val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
  return with(sharedScope) {
    with(visibilityScope) {
      this@renderInHeroOverlay
        .renderInSharedTransitionScopeOverlay(zIndexInOverlay = zIndexInOverlay)
        .animateEnterExit(
          enter = fadeIn(animationSpec = effectsSpec),
          exit = fadeOut(animationSpec = effectsSpec),
        )
    }
  }
}
