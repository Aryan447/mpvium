package app.aryan447.mpvium.utils.media

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import app.aryan447.mpvium.R
import app.aryan447.mpvium.preferences.FoldersPreferences
import org.koin.java.KoinJavaComponent.inject
import java.net.URI
import java.net.URLDecoder

/**
 * Helpers for links saved to the media library through Network → Add to Library.
 */
object StreamLinkOps {
  private val foldersPreferences: FoldersPreferences by inject(FoldersPreferences::class.java)

  // Query parameters that commonly carry a human-readable name for the file.
  private val TITLE_QUERY_KEYS = listOf("title", "name", "filename", "file", "fn", "dn")

  // Path segments that describe the stream format or server layout rather than its content.
  private val GENERIC_SEGMENTS = setOf(
    "master", "index", "playlist", "manifest", "stream", "streams", "video", "videos",
    "media", "chunklist", "prog_index", "mono", "hls", "dash", "play", "playback",
    "embed", "watch", "download", "dl", "file", "files", "live", "vod", "output",
    "default", "main", "source", "original", "high", "low", "mid", "hd", "sd",
  )

  private val MEDIA_EXTENSIONS = setOf(
    "m3u8", "m3u", "mpd", "ism", "mp4", "m4v", "mkv", "webm", "avi", "mov", "ts",
    "flv", "wmv", "mpg", "mpeg", "3gp", "ogv", "mp3", "m4a", "aac", "flac", "opus", "ogg", "wav",
  )

  private val RESOLUTION_ONLY = Regex("""^(\d{3,4}p|\d{3,4}x\d{3,4}|[248]k)$""", RegexOption.IGNORE_CASE)

  // Pure numbers, UUIDs/hex digests, and long unbroken tokens are IDs, not titles.
  private val ID_LIKE = Regex("""^\d+$|^[0-9a-f-]{16,}$|^[A-Za-z0-9]{20,}$""", RegexOption.IGNORE_CASE)

  private val SEPARATORS = Regex("""[._+]+""")
  private val WHITESPACE = Regex("""\s+""")

  /** True when [path] is a link saved to the library rather than a file on storage. */
  fun isSavedLink(path: String): Boolean {
    val url = path.trim()
    if (url.isBlank()) return false
    return foldersPreferences.libraryStreamLinks.get().any { it.substringBefore('\n') == url }
  }

  /** Removes the saved links matching [paths] and returns how many were removed. */
  fun removeSavedLinks(paths: List<String>): Int {
    var removed = 0
    paths.forEach { path ->
      if (isSavedLink(path)) {
        foldersPreferences.removeLibraryStreamLink(path)
        removed++
      }
    }
    return removed
  }

  /**
   * Finds a readable title for [url] without asking the user: the filename the server
   * reports first, then the URL's query and path. Returns null when nothing meaningful
   * is found.
   */
  suspend fun resolveTitle(url: String): String? {
    val uri = Uri.parse(url)
    val scheme = uri.scheme?.lowercase()
    if (scheme == "http" || scheme == "https") {
      // The lookup falls back to the host name when the server reports no filename;
      // a host is not a title, so skip it.
      HttpUtils.extractFilenameFromUrl(url)
        ?.takeUnless { it.equals(uri.host, ignoreCase = true) || it == "Network Stream" }
        ?.let(::cleanTitle)
        ?.let { return it }
    }
    return titleFromUrl(url)
  }

  /** Derives a readable title from the URL alone, or null when it only holds generic names. */
  fun titleFromUrl(url: String): String? {
    val uri = runCatching { URI(url.trim().replace(" ", "%20")) }.getOrNull() ?: return null

    uri.rawQuery?.split('&')?.forEach { pair ->
      if (pair.substringBefore('=').lowercase() in TITLE_QUERY_KEYS) {
        cleanTitle(decode(pair.substringAfter('=', "")))?.let { return it }
      }
    }

    val segments = uri.rawPath.orEmpty().split('/').filter { it.isNotBlank() }
    for (segment in segments.asReversed()) {
      cleanTitle(decode(segment))?.let { return it }
    }
    return null
  }

  /**
   * Turns a filename like `The.Movie.2024.1080p.mkv` into `The Movie 2024 1080p`, or
   * returns null when it is a generic or ID-like name.
   */
  fun cleanTitle(raw: String): String? {
    var name = raw.trim().substringBefore('?').substringBefore('#').substringAfterLast('/')
    if (name.substringAfterLast('.', "").lowercase() in MEDIA_EXTENSIONS) {
      name = name.substringBeforeLast('.')
    }
    // Too short to be a title, or a signed-URL token such as `exp=…~acl=…`.
    if (name.length < 3 || name.any { it == '=' || it == '~' }) return null
    if (name.lowercase() in GENERIC_SEGMENTS || RESOLUTION_ONLY.matches(name) || ID_LIKE.matches(name)) {
      return null
    }

    val readable = name.replace(SEPARATORS, " ").replace(WHITESPACE, " ").trim()
    return readable.takeIf { it.any(Char::isLetter) }
  }

  private fun decode(value: String): String =
    runCatching { URLDecoder.decode(value, "UTF-8") }.getOrDefault(value)

  /** Copies [url] to the clipboard and confirms with a toast. */
  fun copyLink(context: Context, url: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.copy_link), url))
    Toast.makeText(context, R.string.link_copied, Toast.LENGTH_SHORT).show()
  }
}
