package app.aryan447.mpvium.platform

/**
 * Host operating system family for runtime platform checks.
 */
enum class HostOs {
  ANDROID,
  LINUX,
  WINDOWS,
  MACOS,
  OTHER,
}

/**
 * Platform metadata and configuration directory resolution.
 */
expect object Platform {
  val os: HostOs
  val name: String

  /**
   * Returns an absolute path to the application's config directory.
   */
  fun configDirPath(): String
}
