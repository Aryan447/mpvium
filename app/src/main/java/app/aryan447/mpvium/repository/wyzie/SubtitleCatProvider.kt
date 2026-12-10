package app.aryan447.mpvium.repository.wyzie

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

/**
 * SubtitleCat (subtitlecat.com), scraped without an account.
 *
 * A search lists releases; each release page then offers one direct `.srt`
 * per translated language, so results are built from the newest matching
 * release pages. Handles look like `subtitlecat:///subs/1414/Inception.srt`
 * and resolve to that file.
 */
internal class SubtitleCatProvider(
  baseClient: OkHttpClient,
) : KeylessSubtitleProvider {
  private companion object {
    const val TAG = "SubtitleCatProvider"
    const val BASE = "https://www.subtitlecat.com"
    const val HANDLE_PREFIX = "subtitlecat://"
    const val MAX_RELEASE_PAGES = 3
    const val MAX_RESULTS = 90

    val SEARCH_ROW = Regex("""<a href="(subs/[^"]+\.html)">([^<]*)</a>""")
    val DOWNLOAD_LINK = Regex("""href="([^"]+\.(?:srt|vtt|ass))"""")
    val FLAG = Regex("""/assets/flags/[^"]*"\s+alt="([^"]*)"""")
    val LANGUAGE_NAME = Regex("""<span>([^<]*)</span>""")
  }

  private val client = baseClient

  override val id = "subtitlecat"
  override val name = "SubtitleCat"

  override fun handles(url: String): Boolean = url.startsWith(HANDLE_PREFIX)

  override suspend fun search(
    query: String,
    imdbId: String?,
    season: Int?,
    episode: Int?,
    year: String?,
  ): List<WyzieSubtitle> = withContext(Dispatchers.IO) {
    if (query.isBlank()) return@withContext emptyList()
    val episodeCode = SubtitleSiteText.episodeCode(season, episode)
    val scopedQuery = if (episodeCode != null) "$query $episodeCode" else query

    var releases = parseSearchResults(fetch("$BASE/index.php?search=${encode(scopedQuery)}"))
    if (releases.isEmpty() && scopedQuery != query) {
      // The site ignored the episode code. A title-only search can surface
      // other episodes, so only releases that name this episode are kept.
      releases = parseSearchResults(fetch("$BASE/index.php?search=${encode(query)}"))
    }
    if (episodeCode != null) {
      // Even the scoped query can include neighbouring episodes.
      releases = releases.filter { matchesEpisode(it, season, episode) }
    }
    if (releases.isEmpty()) return@withContext emptyList()

    val pages = releases.take(MAX_RELEASE_PAGES)
    val parsed = coroutineScope {
      pages.map { release ->
        async {
          runCatching { fetchRelease(release) }
            .onFailure { Log.w(TAG, "Release page failed: ${it.message}") }
            .getOrDefault(emptyList())
        }
      }.awaitAll().flatten()
    }
    parsed.distinctBy { it.url }.take(MAX_RESULTS)
  }

  override suspend fun download(handle: String): Pair<ByteArray, String> = withContext(Dispatchers.IO) {
    val path = handle.removePrefix(HANDLE_PREFIX).ifBlank {
      throw IOException("Invalid SubtitleCat link")
    }
    val url = if (path.startsWith("/")) "$BASE$path" else "$BASE/$path"
    if (!path.startsWith("/subs/") || !SubtitleSiteText.isAllowedDownloadUrl(url, "subtitlecat.com")) {
      throw IOException("Refusing an unexpected SubtitleCat download link")
    }
    val bytes = fetchBytes(url)
    if (looksLikeHtml(bytes)) {
      throw IOException("SubtitleCat returned a web page instead of a subtitle file")
    }
    SubtitleArchive.unwrapIfZip(bytes, extensionOf(path))
  }

  private fun fetchRelease(release: SubtitleCatRelease): List<WyzieSubtitle> {
    val html = fetch("$BASE/${release.path}")
    return parseReleasePage(html, release.title)
  }

  // ---- parsing (pure, unit tested) ----

  internal data class SubtitleCatRelease(val path: String, val title: String)

  internal fun parseSearchResults(html: String): List<SubtitleCatRelease> =
    SEARCH_ROW.findAll(html)
      .map { match ->
        SubtitleCatRelease(
          path = match.groupValues[1],
          title = SubtitleSiteText.unescapeHtml(match.groupValues[2]),
        )
      }
      .filter { it.title.isNotBlank() }
      .distinctBy { it.path.substringAfter("subs/").substringBefore('/') }
      .toList()

  internal fun parseReleasePage(html: String, title: String): List<WyzieSubtitle> =
    html.split("class=\"sub-single\"")
      .drop(1)
      .mapNotNull { block -> parseLanguageBlock(block, title) }

  private fun parseLanguageBlock(block: String, title: String): WyzieSubtitle? {
    val href = DOWNLOAD_LINK.find(block)?.groupValues?.get(1) ?: return null
    val path = if (href.startsWith("/")) href else "/$href"
    val flag = FLAG.find(block)?.groupValues?.get(1)
    val languageName = LANGUAGE_NAME.find(block)?.groupValues?.get(1)
    val iso2 = SubtitleSiteLanguages.fromFlag(flag) ?: SubtitleSiteLanguages.fromName(languageName)
    return WyzieSubtitle(
      id = "subtitlecat-${path.hashCode()}",
      url = "$HANDLE_PREFIX$path",
      format = extensionOf(path),
      language = iso2,
      display = SubtitleSiteLanguages.displayName(iso2, languageName),
      release = title,
      media = title,
      source = name,
    )
  }

  private fun extensionOf(path: String): String =
    path.substringAfterLast(".", "").lowercase().takeIf { it in setOf("srt", "vtt", "ass", "ssa", "sub") }
      ?: "srt"

  /** True when the release names the requested episode as `S05E01` or `5x01`. */
  internal fun matchesEpisode(release: SubtitleCatRelease, season: Int?, episode: Int?): Boolean {
    if (season == null || episode == null) return true
    val haystack = (release.title + " " + SubtitleSiteText.decodePathSegment(release.path)).lowercase()
    val seasonEpisode = Regex("""s0*$season[\s._-]*e0*$episode(?![0-9])""")
    // `5x01` is as common as `5x1`, so both sides allow zero padding.
    val cross = Regex("""\b0*$season\s*x\s*0*$episode(?![0-9])""")
    return seasonEpisode.containsMatchIn(haystack) || cross.containsMatchIn(haystack)
  }

  private fun fetch(url: String): String {
    val request = Request.Builder()
      .url(url)
      .header("User-Agent", SubtitleSiteText.USER_AGENT)
      .build()
    client.newCall(request).execute().use { response ->
      if (!response.isSuccessful) throw IOException("SubtitleCat request failed: HTTP ${response.code}")
      return String(SubtitleSiteText.readBody(response.body), Charsets.UTF_8)
    }
  }

  private fun fetchBytes(url: String): ByteArray {
    val request = Request.Builder()
      .url(url)
      .header("User-Agent", SubtitleSiteText.USER_AGENT)
      .header("Referer", BASE)
      .build()
    client.newCall(request).execute().use { response ->
      if (!response.isSuccessful) throw IOException("SubtitleCat download failed: HTTP ${response.code}")
      return SubtitleSiteText.readBody(response.body, SubtitleSiteText.MAX_FILE_BYTES)
    }
  }

  private fun looksLikeHtml(bytes: ByteArray): Boolean {
    val head = String(bytes, 0, minOf(256, bytes.size), Charsets.ISO_8859_1)
      .trimStart()
      .lowercase()
    return head.startsWith("<!doctype html") || head.startsWith("<html")
  }

  private fun encode(value: String): String =
    java.net.URLEncoder.encode(value, "UTF-8").replace("+", "%20")
}
