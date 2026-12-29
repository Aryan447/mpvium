package app.aryan447.mpvium.domain.player

object ControlsHideDelay {
  const val DEFAULT = -1
  const val NEVER = 0

  object Constraints {
    const val MIN = 0
    const val MAX = 30000
    val RANGE = MIN..MAX
    val RANGE_F = MIN.toFloat()..MAX.toFloat()
  }

  object Defaults {
    const val LOCKED = 2000
    const val MODERN = 2500
    const val CLASSIC = 4000
    const val TV = 5000 // Longer delay for remote accessibility
  }
}
