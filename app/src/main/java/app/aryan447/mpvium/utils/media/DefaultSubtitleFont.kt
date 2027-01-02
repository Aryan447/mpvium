package app.aryan447.mpvium.utils.media

import android.content.Context
import android.util.Log
import java.io.File
import java.io.IOException

/**
 * Makes the bundled subtitle font the default instead of the phone's system font.
 *
 * mpv-android-lib resolves "sans-serif" to the Roboto in /system/fonts, which some
 * manufacturers replace with a font that libass draws without spaces between words.
 * System fonts stay available as a fallback for glyphs the bundled font lacks, and
 * by name for subtitles that ask for them.
 */
object DefaultSubtitleFont {
  private const val TAG = "DefaultSubtitleFont"
  private const val ASSET_DIR = "subtitle-fonts"

  // A renamed Roboto Medium, so it never clashes with the phone's own "Roboto".
  private const val FAMILY = "mpvium Subtitles"
  private const val ROOT_TAG = "<fontconfig>"

  // Separate from "fonts", which holds the user's own fonts and can be cleared in settings.
  private const val FONT_DIR = "default-fonts"

  /** Call after `Utils.copyAssets`, which rewrites fonts.conf on every launch. */
  fun install(context: Context) {
    try {
      val fontDir = File(context.filesDir, FONT_DIR)
      copyFonts(context, fontDir)
      val config = File(context.filesDir, "fonts.conf")
      config.writeText(preferBundledFont(config.readText(), fontDir.path))
    } catch (e: IOException) {
      Log.e(TAG, "Bundled subtitle font unavailable, using system fonts", e)
    }
  }

  private fun copyFonts(
    context: Context,
    fontDir: File,
  ) {
    fontDir.mkdirs()
    val names = context.assets.list(ASSET_DIR).orEmpty().filter { it.endsWith(".ttf") }
    for (name in names) {
      val target = File(fontDir, name)
      context.assets.open("$ASSET_DIR/$name").use { input ->
        // available() is the full size for asset streams, as in Utils.copyAssets
        if (target.length() != input.available().toLong()) {
          target.outputStream().use { input.copyTo(it) }
        }
      }
    }
  }

  /** Puts the bundled font ahead of the library's own system font rules. */
  internal fun preferBundledFont(
    config: String,
    fontDir: String,
  ): String {
    val rules =
      """
      <dir>$fontDir</dir>
      <alias><family>sans-serif</family><prefer><family>$FAMILY</family></prefer></alias>
      """.trimIndent()
    return config.replaceFirst(ROOT_TAG, "$ROOT_TAG\n$rules")
  }
}
