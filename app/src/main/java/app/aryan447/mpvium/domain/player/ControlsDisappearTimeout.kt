package app.aryan447.mpvium.domain.player

object ControlsDisappearTimeout {
  const val DEFAULT = -1
  const val NEVER = 0

  object Constraints {
    const val MIN = 500
    const val MAX = Int.MAX_VALUE
  }

  object Defaults {
    const val LOCKED = 2000
    const val MODERN = 2500
    const val CLASSIC = 4000
    const val TV = 5000
  }
}
