package app.aryan447.mpvium.platform

import java.io.File
import java.util.Locale

actual object Platform {
  actual val os: HostOs by lazy {
    val raw = System.getProperty("os.name").orEmpty().lowercase(Locale.ROOT)
    when {
      "linux" in raw -> HostOs.LINUX
      "win" in raw -> HostOs.WINDOWS
      "mac" in raw || "darwin" in raw -> HostOs.MACOS
      else -> HostOs.OTHER
    }
  }

  actual val name: String by lazy {
    "${System.getProperty("os.name").orEmpty()} (${System.getProperty("os.arch").orEmpty()})"
  }

  actual fun configDirPath(): String {
    val base = when (os) {
      HostOs.WINDOWS -> System.getenv("APPDATA")?.takeIf { it.isNotBlank() }
        ?: File(System.getProperty("user.home"), "AppData/Roaming").absolutePath
      HostOs.MACOS -> File(System.getProperty("user.home"), "Library/Application Support").absolutePath
      else -> System.getenv("XDG_CONFIG_HOME")?.takeIf { it.isNotBlank() }
        ?: File(System.getProperty("user.home"), ".config").absolutePath
    }
    val dir = File(base, "mpvium")
    if (!dir.exists()) {
      dir.mkdirs()
    }
    return dir.absolutePath
  }
}
