package app.aryan447.mpvium.utils.media

import android.content.Context
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * Data class representing a parsed M3U playlist entry
 */
data class M3UPlaylistItem(
  val url: String,
  val title: String? = null,
  val duration: Int = -1, // Duration in seconds, -1 if unknown
  val tvgLogo: String? = null, // Logo URL if present in EXTINF
  val groupTitle: String? = null, // Group title for categorization
)

/**
 * Result of M3U playlist parsing
 */
sealed class M3UParseResult {
  data class Success(val playlistName: String, val items: List<M3UPlaylistItem>) : M3UParseResult()
  data class Error(val message: String, val exception: Throwable? = null) : M3UParseResult()
}

/**
 * Parser for M3U and M3U8 playlist files
 * Supports both simple M3U format and extended M3U format with EXTINF tags
 */
object M3UParser {
  private const val TAG = "M3UParser"

  private fun logDebug(message: String) {
    runCatching { Log.d(TAG, message) }
  }

  private fun logError(message: String, throwable: Throwable) {
    runCatching { Log.e(TAG, message, throwable) }
  }
  private const val TIMEOUT_MS = 15000
  private const val MAX_PLAYLIST_BYTES = 10 * 1024 * 1024

  /**
   * Parse an M3U/M3U8 playlist from a URL
   */
  suspend fun parseFromUrl(url: String): M3UParseResult = withContext(Dispatchers.IO) {
    var connection: HttpURLConnection? = null
    try {
      Log.d(TAG, "Parsing M3U playlist from URL: $url")

      val urlObj = URL(url)
      connection = (urlObj.openConnection() as HttpURLConnection).apply {
        connectTimeout = TIMEOUT_MS
        readTimeout = TIMEOUT_MS
        requestMethod = "GET"
        setRequestProperty("User-Agent", "mpvium/1.0")
      }

      val responseCode = connection.responseCode
      if (responseCode != HttpURLConnection.HTTP_OK) {
        return@withContext M3UParseResult.Error("HTTP error: $responseCode")
      }

      val content = BufferedReader(InputStreamReader(connection.inputStream, "UTF-8")).use { reader ->
        val sb = StringBuilder()
        val buffer = CharArray(8192)
        var totalChars = 0
        while (true) {
          val read = reader.read(buffer)
          if (read == -1) break
          totalChars += read
          if (totalChars > MAX_PLAYLIST_BYTES) {
            return@withContext M3UParseResult.Error("Playlist exceeds maximum supported size")
          }
          sb.append(buffer, 0, read)
        }
        sb.toString()
      }

      parseContent(content, url)
    } catch (e: Exception) {
      Log.e(TAG, "Error parsing M3U playlist", e)
      M3UParseResult.Error("Failed to parse playlist: ${e.message}", e)
    } finally {
      connection?.disconnect()
    }
  }

  /**
   * Parse an M3U/M3U8 playlist from a local file URI
   */
  suspend fun parseFromUri(context: Context, uri: Uri): M3UParseResult = withContext(Dispatchers.IO) {
    try {
      Log.d(TAG, "Parsing M3U playlist from URI: $uri")

      val content = context.contentResolver.openInputStream(uri)?.use { inputStream ->
        BufferedReader(InputStreamReader(inputStream, "UTF-8")).use { reader ->
          reader.readText()
        }
      } ?: return@withContext M3UParseResult.Error("Failed to open file")

      // Get filename for playlist name
      val filename = context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
        if (nameIndex >= 0 && cursor.moveToFirst()) {
          cursor.getString(nameIndex)
        } else null
      } ?: uri.lastPathSegment ?: "Local M3U Playlist"

      parseContent(content, filename)
    } catch (e: Exception) {
      Log.e(TAG, "Error parsing M3U playlist from URI", e)
      M3UParseResult.Error("Failed to parse playlist: ${e.message}", e)
    }
  }

  /**
   * Returns true if [content] looks like an HLS media/master manifest rather than an M3U playlist.
   */
  fun isHlsManifest(content: String): Boolean {
    val clean = content.removePrefix("\uFEFF")
    return clean.lineSequence().any { raw ->
      val line = raw.trim()
      line.startsWith("#EXT-X-TARGETDURATION") ||
        line.startsWith("#EXT-X-MEDIA-SEQUENCE") ||
        line.startsWith("#EXT-X-STREAM-INF")
    }
  }

  /**
   * Parse M3U/M3U8 content from string
   */
  fun parseContent(content: String, sourceUrl: String? = null): M3UParseResult {
    try {
      val sanitized = content.removePrefix("\uFEFF")
      val lines = sanitized.lines().map { it.trim().removePrefix("\uFEFF") }.filter { it.isNotEmpty() }

      if (lines.isEmpty()) {
        return M3UParseResult.Error("Playlist is empty")
      }

      val items = mutableListOf<M3UPlaylistItem>()
      var currentTitle: String? = null
      var currentDuration: Int = -1
      var currentTvgLogo: String? = null
      var currentGroupTitle: String? = null

      val baseUrl = sourceUrl?.let { extractBaseUrl(it) }

      for (line in lines) {
        when {
          line.startsWith("#EXTM3U") -> {
            // Playlist header, skip
            continue
          }

          line.startsWith("#EXTINF:") -> {
            // Extended info line: #EXTINF:duration [attrs],title
            val info = line.substring(8) // Remove "#EXTINF:"
            val commaIndex = findExtinfCommaIndex(info)
            val attributesPart = if (commaIndex >= 0) info.substring(0, commaIndex) else info
            val titlePart = if (commaIndex >= 0) info.substring(commaIndex + 1).trim() else null

            // Parse duration
            currentDuration = attributesPart.trim().split(Regex("\\s+")).firstOrNull()?.toIntOrNull() ?: -1

            // Parse title (second part after comma)
            currentTitle = titlePart?.takeIf { it.isNotEmpty() }

            // Parse additional attributes from the duration part (tvg-logo, group-title, etc.)
            currentTvgLogo = extractAttribute(attributesPart, "tvg-logo")
            currentGroupTitle = extractAttribute(attributesPart, "group-title")
          }

          line.startsWith("#EXT-X-") -> {
            // HLS-specific tags, skip for now
            continue
          }

          line.startsWith("#") -> {
            // Other comment lines, skip
            continue
          }

          else -> {
            // This is a media URL
            var mediaUrl = line

            // If URL is relative and we have a base URL, make it absolute
            val hasScheme = SCHEME_REGEX.containsMatchIn(mediaUrl)
            if (!hasScheme && baseUrl != null) {
              mediaUrl = resolveRelativeUrl(baseUrl, mediaUrl)
            }

            // Generate a title if none was provided
            val title = currentTitle ?: extractTitleFromUrl(mediaUrl)

            items.add(
              M3UPlaylistItem(
                url = mediaUrl,
                title = title,
                duration = currentDuration,
                tvgLogo = currentTvgLogo,
                groupTitle = currentGroupTitle
              )
            )

            // Reset current info for next entry
            currentTitle = null
            currentDuration = -1
            currentTvgLogo = null
            currentGroupTitle = null
          }
        }
      }

      if (items.isEmpty()) {
        return M3UParseResult.Error("No valid media URLs found in playlist")
      }

      // Extract playlist name from source URL/filename or use default
      val playlistName = sourceUrl?.let {
        // Check if it's a URL or a filename
        if (it.startsWith("http://") || it.startsWith("https://")) {
          extractPlaylistNameFromUrl(it)
        } else {
          // It's a filename, extract name without extension
          it.substringBeforeLast('.', it)
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
            .ifEmpty { "M3U Playlist" }
        }
      } ?: "M3U Playlist"

      logDebug("Successfully parsed M3U playlist with ${items.size} items")
      return M3UParseResult.Success(playlistName, items)

    } catch (e: Exception) {
      logError("Error parsing M3U content", e)
      return M3UParseResult.Error("Failed to parse playlist content: ${e.message}", e)
    }
  }

  private val SCHEME_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://")

  private fun findExtinfCommaIndex(info: String): Int {
    var inQuotes = false
    for (i in info.indices) {
      val ch = info[i]
      if (ch == '"') {
        inQuotes = !inQuotes
      } else if (ch == ',' && !inQuotes) {
        return i
      }
    }
    return -1
  }

  /**
   * Extract attribute value from EXTINF line
   * Example: tvg-logo="http://example.com/logo.png"
   */
  private fun extractAttribute(line: String, attributeName: String): String? {
    val pattern = """$attributeName="([^"]+)"""".toRegex()
    return pattern.find(line)?.groupValues?.getOrNull(1)
  }

  /**
   * Extract base URL from a full URL (returns null for bare filenames without directory/scheme).
   */
  private fun extractBaseUrl(url: String): String? {
    if (!url.startsWith("http://") && !url.startsWith("https://")) {
      return null
    }
    return try {
      val urlObj = URL(url)
      val path = urlObj.path
      val lastSlash = path.lastIndexOf('/')
      val basePath = if (lastSlash >= 0) path.substring(0, lastSlash + 1) else "/"
      "${urlObj.protocol}://${urlObj.host}${if (urlObj.port != -1) ":${urlObj.port}" else ""}$basePath"
    } catch (_: Exception) {
      null
    }
  }

  /**
   * Resolve a relative URL against a base URL
   */
  private fun resolveRelativeUrl(baseUrl: String, relativeUrl: String): String {
    return try {
      URL(URL(baseUrl), relativeUrl).toString()
    } catch (_: Exception) {
      // Fallback to simple concatenation
      if (relativeUrl.startsWith("/")) {
        val base = URL(baseUrl)
        "${base.protocol}://${base.host}${if (base.port != -1) ":${base.port}" else ""}$relativeUrl"
      } else {
        baseUrl + relativeUrl
      }
    }
  }

  /**
   * Extract a readable title from a URL
   */
  private fun extractTitleFromUrl(url: String): String {
    val cleanUrl = url.substringBefore('|')
    return try {
      val urlObj = URL(cleanUrl)
      val path = urlObj.path
      val filename = path.substringAfterLast('/')

      // Remove extension and decode
      val nameWithoutExt = filename.substringBeforeLast('.')
      val decoded = java.net.URLDecoder.decode(nameWithoutExt, "UTF-8")
        .replace('_', ' ')
        .replace('-', ' ')
        .trim()
      decoded.ifEmpty { urlObj.host }
    } catch (_: Exception) {
      cleanUrl.substringAfterLast('/').take(50).ifEmpty { cleanUrl.take(50) }
    }
  }

  /**
   * Extract playlist name from URL
   */
  private fun extractPlaylistNameFromUrl(url: String): String {
    return try {
      val urlObj = URL(url)
      val path = urlObj.path
      val filename = path.substringAfterLast('/')

      // Remove extension
      val nameWithoutExt = filename.substringBeforeLast('.')
      java.net.URLDecoder.decode(nameWithoutExt, "UTF-8")
        .replace('_', ' ')
        .replace('-', ' ')
        .replaceFirstChar { it.uppercase() }
    } catch (_: Exception) {
      "M3U Playlist"
    }
  }

}
