package app.aryan447.mpvium.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.staticCompositionLocalOf
import app.aryan447.mpvium.preferences.BatterySaverLevel

/** The active battery saver level, provided by [MpviumTheme]. */
val LocalBatterySaver = staticCompositionLocalOf { BatterySaverLevel.Off }

/** Motion scheme for maximum savings: every themed animation lands in one frame. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal object InstantMotionScheme : MotionScheme {
  override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = snap()

  override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = snap()

  override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = snap()

  override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = snap()

  override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = snap()

  override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = snap()
}
