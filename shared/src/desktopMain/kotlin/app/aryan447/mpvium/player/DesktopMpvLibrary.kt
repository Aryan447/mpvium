package app.aryan447.mpvium.player

import app.aryan447.mpvium.platform.HostOs
import app.aryan447.mpvium.platform.Platform
import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.StringArray
import com.sun.jna.Structure

/**
 * JNA binding for the native C `libmpv` client API on Linux and Windows.
 */
@Suppress("FunctionName")
interface DesktopMpvLibrary : Library {
  fun mpv_create(): Pointer?

  fun mpv_initialize(ctx: Pointer): Int

  fun mpv_terminate_destroy(ctx: Pointer)

  fun mpv_set_option_string(ctx: Pointer, name: String, data: String): Int

  fun mpv_set_property_string(ctx: Pointer, name: String, data: String): Int

  fun mpv_get_property_string(ctx: Pointer, name: String): Pointer?

  fun mpv_free(data: Pointer)

  fun mpv_command(ctx: Pointer, args: StringArray): Int

  fun mpv_observe_property(ctx: Pointer, replyUserdata: Long, name: String, format: Int): Int

  fun mpv_wait_event(ctx: Pointer, timeout: Double): MpvEvent?

  fun mpv_error_string(error: Int): String

  @Structure.FieldOrder("event_id", "error", "reply_userdata", "data")
  class MpvEvent : Structure() {
    @JvmField var event_id: Int = 0
    @JvmField var error: Int = 0
    @JvmField var reply_userdata: Long = 0L
    @JvmField var data: Pointer? = null
  }

  companion object {
    const val MPV_EVENT_NONE = 0
    const val MPV_EVENT_SHUTDOWN = 1
    const val MPV_EVENT_FILE_LOADED = 8
    const val MPV_EVENT_END_FILE = 7
    const val MPV_EVENT_PROPERTY_CHANGE = 22

    const val MPV_FORMAT_NONE = 0
    const val MPV_FORMAT_STRING = 1
    const val MPV_FORMAT_FLAG = 3
    const val MPV_FORMAT_DOUBLE = 5

    /**
     * Ensures `LC_NUMERIC` is `"C"` on POSIX systems as required by `libmpv`.
     */
    fun ensureCLocale() {
      val lcNumeric = when (Platform.os) {
        HostOs.LINUX -> 1
        HostOs.MACOS -> 4
        else -> return
      }
      runCatching {
        Native.load("c", PosixLibC::class.java).setlocale(lcNumeric, "C")
      }
    }

    /**
     * Attempts to load `libmpv` from bundled or system library paths.
     */
    fun loadOrNull(): Result<DesktopMpvLibrary> = runCatching {
      val candidates = when (Platform.os) {
        HostOs.WINDOWS -> listOf("libmpv-2", "mpv-2", "mpv-1", "mpv")
        HostOs.LINUX -> buildLinuxLibraryCandidates()
        HostOs.MACOS -> listOf("mpv", "libmpv.2.dylib", "libmpv.dylib")
        else -> listOf("mpv")
      }
      var lastError: Throwable? = null
      for (name in candidates) {
        try {
          return@runCatching Native.load(name, DesktopMpvLibrary::class.java)
        } catch (t: Throwable) {
          lastError = t
        }
      }
      throw lastError ?: UnsatisfiedLinkError("Unable to locate libmpv")
    }

    private fun buildLinuxLibraryCandidates(): List<String> {
      val names = listOf("mpv", "libmpv.so.2", "libmpv.so.1", "libmpv.so")
      val explicitDirs = listOf(
        "/usr/lib",
        "/usr/lib64",
        "/usr/local/lib",
        "/usr/lib/x86_64-linux-gnu",
        "/usr/lib/aarch64-linux-gnu",
      )
      val explicitPaths = explicitDirs.flatMap { dir ->
        listOf("libmpv.so.2", "libmpv.so.1", "libmpv.so")
          .map { file -> java.io.File(dir, file) }
          .filter { it.exists() }
          .map { it.absolutePath }
      }
      return names + explicitPaths
    }
  }

  private interface PosixLibC : Library {
    fun setlocale(category: Int, locale: String): String?
  }
}
