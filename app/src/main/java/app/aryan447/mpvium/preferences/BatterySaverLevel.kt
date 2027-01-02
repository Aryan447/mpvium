package app.aryan447.mpvium.preferences

import androidx.annotation.StringRes
import app.aryan447.mpvium.R

/**
 * How much visual polish the app trades for battery, ordered from none to most.
 *
 * Each level includes everything the previous one turns off. Levels only
 * override effects while they are active; the underlying preferences are never
 * rewritten, so moving back restores exactly what the user had.
 */
enum class BatterySaverLevel(
  @param:StringRes val titleRes: Int,
  @param:StringRes val summaryRes: Int,
) {
  Off(R.string.pref_battery_saver_off, R.string.pref_battery_saver_off_summary),
  Light(R.string.pref_battery_saver_light, R.string.pref_battery_saver_light_summary),
  Balanced(R.string.pref_battery_saver_balanced, R.string.pref_battery_saver_balanced_summary),
  Maximum(R.string.pref_battery_saver_maximum, R.string.pref_battery_saver_maximum_summary),
  ;

  /** Motion that keeps redrawing on its own: waves, pulses, previews, auto-advance. */
  val allowsLoopingMotion: Boolean get() = this < Light

  /** Glow, glass, and animated player chrome. */
  val allowsDecoration: Boolean get() = this < Balanced

  /** Screen transitions and the launch animation. */
  val allowsTransitions: Boolean get() = this < Maximum

  /** GPU-heavy picture processing: Anime4K, debanding, high-quality profiles. */
  val allowsVideoEnhancement: Boolean get() = this < Maximum

  /** The seekbar or slider style to draw for the user's chosen [style]. */
  fun effectiveSeekbarStyle(style: SeekbarStyle): SeekbarStyle =
    if (!allowsDecoration && (style == SeekbarStyle.Wavy || style == SeekbarStyle.Glow)) {
      SeekbarStyle.Standard
    } else {
      style
    }
}
