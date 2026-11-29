package app.aryan447.mpvium.platform

import android.os.Build

actual object Platform {
  actual val os: HostOs = HostOs.ANDROID
  actual val name: String = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"

  actual fun configDirPath(): String =
    System.getProperty("user.home").orEmpty()
}
