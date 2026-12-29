package app.aryan447.mpvium.utils.media

import app.aryan447.mpvium.ui.player.StreamQuality
import kotlinx.coroutines.flow.Flow
import java.net.URI
import java.net.URLDecoder

data class YouTubeResolvedStream(
  val videoUrl: String,
  val audioUrl: String? = null,
  val title: String? = null,
  val uploader: String? = null,
  val isLive: Boolean = false,
  val selectedHeight: Int? = null,
  val availableHeights: List<Int> = emptyList(),
)

data class YouTubePlaylistEntry(
  val url: String,
  val title: String,
  val uploader: String? = null,
  val durationSeconds: Long = 0L,
  val thumbnailUrl: String? = null,
)

data class YouTubePlaylistPage(
  val playlistTitle: String?,
  val uploader: String?,
  val entries: List<YouTubePlaylistEntry>,
  val isFirstPage: Boolean,
  val hasMore: Boolean,
)

/**
 * Parses YouTube watch/shorts/live/youtu.be/playlist URLs and delegates stream
 * resolution to the flavor-specific [YouTubeStreamResolver].
 */
object YouTubeExtractor {
  /**
   * Upper bound for entries pulled from a playlist. Playlists larger than this
   * keep the first [DEFAULT_PLAYLIST_LIMIT] videos so opening a huge channel
   * uploads list does not block for minutes.
   */
  private const val DEFAULT_PLAYLIST_LIMIT = 500

  private val YOUTUBE_HOSTS = setOf(
    "youtube.com",
    "youtu.be",
    "youtube-nocookie.com",
  )

  /**
   * Returns true if [url] points to a YouTube domain that should be resolved
   * before passing to libmpv.
   */
  fun isYouTubeUrl(url: String?): Boolean = parseYouTubeUri(url) != null

  /**
   * Returns the canonical playlist URL for a YouTube link that carries a
   * `list` parameter, or null when [url] is not a YouTube playlist link.
   */
  fun playlistUrl(url: String?): String? =
    playlistId(url)?.let { "https://www.youtube.com/playlist?list=$it" }

  /**
   * Returns the canonical watch URL for a YouTube link that carries a video
   * ID, or null when [url] does not point at a single video.
   */
  fun videoUrl(url: String?): String? =
    videoId(url)?.let { "https://www.youtube.com/watch?v=$it" }

  /**
   * Returns true when [url] is a YouTube playlist link without a single video
   * to start from (for example `youtube.com/playlist?list=...`).
   */
  fun isPlaylistOnlyUrl(url: String?): Boolean =
    playlistId(url) != null && videoId(url) == null

  /**
   * Returns true when both URLs point at the same YouTube video, regardless of
   * the URL shape (watch, short link, shorts, extra query parameters).
   */
  fun isSameVideo(first: String?, second: String?): Boolean {
    val firstId = videoId(first) ?: return false
    return firstId == videoId(second)
  }

  private fun parseYouTubeUri(url: String?): URI? {
    if (url.isNullOrBlank()) return null
    val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return null
    val scheme = uri.scheme?.lowercase() ?: return null
    if (scheme != "http" && scheme != "https") return null
    val host = uri.host?.lowercase()?.removeSuffix(".") ?: return null
    if (YOUTUBE_HOSTS.none { domain -> host == domain || host.endsWith(".$domain") }) return null
    return uri
  }

  private fun videoId(url: String?): String? {
    val uri = parseYouTubeUri(url) ?: return null
    val host = uri.host?.lowercase()?.removeSuffix(".") ?: return null
    if (host == "youtu.be" || host.endsWith(".youtu.be")) {
      return uri.path?.trim('/')?.substringBefore('/')?.takeIf { it.isNotBlank() }
    }

    val segments = uri.path?.trim('/')?.split('/')?.filter { it.isNotBlank() } ?: emptyList()
    return when (segments.firstOrNull()) {
      null, "watch" -> queryParam(uri, "v")
      "shorts", "live", "embed", "v" -> segments.getOrNull(1)
      else -> null
    }?.takeIf { it.isNotBlank() }
  }

  private fun playlistId(url: String?): String? {
    val uri = parseYouTubeUri(url) ?: return null
    return queryParam(uri, "list")
  }

  private fun queryParam(uri: URI, name: String): String? {
    val query = uri.rawQuery ?: return null
    return query.split('&').firstNotNullOfOrNull { part ->
      val separator = part.indexOf('=')
      val key = if (separator >= 0) part.substring(0, separator) else part
      if (key != name) {
        null
      } else {
        val rawValue = if (separator >= 0) part.substring(separator + 1) else ""
        runCatching { URLDecoder.decode(rawValue, "UTF-8") }
          .getOrDefault(rawValue)
          .takeIf { it.isNotBlank() }
      }
    }
  }

  /**
   * Extracts playable video/audio stream URLs and metadata for a YouTube URL.
   * Must be called off the main thread; runs on [Dispatchers.IO].
   */
  suspend fun resolve(
    url: String,
    quality: StreamQuality = StreamQuality.Auto,
    useCache: Boolean = false,
  ): Result<YouTubeResolvedStream> = YouTubeStreamResolver.resolve(url, quality, useCache)

  /**
   * Streams a YouTube playlist page by page so the player can start the first
   * video before the whole playlist has been fetched. Emits on
   * [Dispatchers.IO] via [flowOn]; collect from the main thread.
   *
   * @param url any YouTube link carrying a playlist ID
   * @param maxItems upper bound on entries to load
   */
  fun playlistPages(url: String, maxItems: Int = DEFAULT_PLAYLIST_LIMIT): Flow<YouTubePlaylistPage> =
    YouTubeStreamResolver.playlistPages(url, maxItems)
}
