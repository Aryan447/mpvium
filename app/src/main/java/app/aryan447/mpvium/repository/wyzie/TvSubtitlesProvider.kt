package app.aryan447.mpvium.repository.wyzie

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

/**
 * Tvsubtitles.net, scraped without an account.
 *
 * A search returns shows, a show page lists episodes with the languages each
 * one has, and a subtitle downloads through a short JavaScript redirect page
 * that has to be resolved before the ZIP can be fetched. Handles look like
 * `tvsubtitles://223782?season=5&episode=1`.
 */
internal class TvSubtitlesProvider(
  baseClient: OkHttpClient,
) : KeylessSubtitleProvider {
  private companion object {
    const val TAG = "TvSubtitlesProvider"
    const val BASE = "https://www.tvsubtitles.net"
    const val HANDLE_PREFIX = "tvsubtitles://"
    const val MAX_RESULTS = 120

    val SHOW_LINK = Regex("""<a href="/tvshow-(\d+)\.html">([^<]*)</a>""")
    val SEASON_ROW = Regex(
      """<td>(\d+)x(\d+)</td>\s*<td[^>]*><a href="episode-\d+\.html"><b>([^<]*)</b></a></td>.*?<nobr>(.*?)</nobr>""",
      RegexOption.DOT_MATCHES_ALL,
    )
    val SUBTITLE_LINK = Regex(
      """href="subtitle-(\d+)\.html"[^>]*>\s*<img src="images/flags/([a-z]+)\.gif"""",
    )
    val JS_FRAGMENT = Regex("""var\s+s(\d+)\s*=\s*'([^']*)'""")
    val JS_TARGET = Regex("""document\.location\s*=\s*'([^']+)'""")
    val TITLE_YEARS = Regex("""\s*\((\d{4})(?:-\d{2,4})?\)\s*$""")
    val CHARSET = Regex("""(?i)charset=([\w-]+)""")
  }

  private val client = baseClient

  override val id = "tvsubtitles"
  override val name = "Tvsubtitles"

  override fun handles(url: String): Boolean = url.startsWith(HANDLE_PREFIX)

  override suspend fun search(
    query: String,
    imdbId: String?,
    season: Int?,
    episode: Int?,
    year: String?,
  ): List<WyzieSubtitle> = withContext(Dispatchers.IO) {
    if (query.isBlank()) return@withContext emptyList()
    // Without a season this is a movie search, and this site only has episodes.
    if (season == null) return@withContext emptyList()
    val show = pickShow(parseSearchResults(postSearch(query)), query, year)
      ?: return@withContext emptyList()
    val seasonPage = fetchText("$BASE/tvshow-${show.id}-$season.html")
    parseSeasonPage(seasonPage, show.name, season, episode)
  }

  override suspend fun download(handle: String): Pair<ByteArray, String> = withContext(Dispatchers.IO) {
    val body = handle.removePrefix(HANDLE_PREFIX)
    val subtitleId = body.substringBefore("?").toIntOrNull()
      ?: throw IOException("Invalid Tvsubtitles link")
    val season = intParam(body, "season")
    val episode = intParam(body, "episode")
    val downloadPage = "$BASE/download-$subtitleId.html"
    val referer = "$BASE/subtitle-$subtitleId.html"
    val (payload, _) = requestBytes(downloadPage, referer, SubtitleSiteText.MAX_FILE_BYTES)
    if (SubtitleArchive.isZip(payload)) {
      return@withContext SubtitleArchive.unwrapIfZip(payload, "srt", season, episode)
    }
    // The download page hides the archive path behind a tiny script that
    // concatenates string pieces, so the pieces are reassembled here.
    val target = parseDownloadTarget(String(payload, Charsets.ISO_8859_1))
      ?: throw IOException("Tvsubtitles did not expose a download link")
    if (!SubtitleSiteText.isAllowedDownloadUrl(target, "tvsubtitles.net")) {
      throw IOException("Refusing an unexpected Tvsubtitles download link")
    }
    val (archive, _) = requestBytes(target, downloadPage, SubtitleSiteText.MAX_FILE_BYTES)
    if (looksLikeHtml(archive)) {
      throw IOException("Tvsubtitles returned a web page instead of a subtitle archive")
    }
    SubtitleArchive.unwrapIfZip(archive, "srt", season, episode)
  }

  // ---- parsing (pure, unit tested) ----

  internal data class TvShow(val id: String, val name: String, val startYear: Int? = null)

  internal fun parseSearchResults(html: String): List<TvShow> =
    SHOW_LINK.findAll(html)
      .map { match ->
        val raw = SubtitleSiteText.unescapeHtml(match.groupValues[2])
        val startYear = TITLE_YEARS.find(raw)?.groupValues?.get(1)?.toIntOrNull()
        TvShow(match.groupValues[1], raw.replace(TITLE_YEARS, "").trim(), startYear)
      }
      .filter { it.name.isNotBlank() }
      .distinctBy { it.id }
      .toList()

  internal fun pickShow(shows: List<TvShow>, query: String, year: String? = null): TvShow? {
    if (shows.isEmpty()) return null
    val wanted = SubtitleSiteText.normalizedTitle(query)
    if (wanted.isBlank()) return null
    val exact = shows.filter { SubtitleSiteText.normalizedTitle(it.name) == wanted }
    // A remake shares the title, so the year picks the right one when known.
    year?.toIntOrNull()?.let { wantedYear ->
      exact.firstOrNull { it.startYear == wantedYear }?.let { return it }
    }
    return exact.firstOrNull()
      ?: shows.firstOrNull { SubtitleSiteText.normalizedTitle(it.name).startsWith(wanted) }
      ?: shows.firstOrNull { SubtitleSiteText.normalizedTitle(it.name).contains(wanted) }
  }

  internal fun parseSeasonPage(
    html: String,
    showName: String,
    season: Int?,
    episode: Int?,
  ): List<WyzieSubtitle> {
    val results = mutableListOf<WyzieSubtitle>()
    for (row in SEASON_ROW.findAll(html)) {
      val rowSeason = row.groupValues[1].toIntOrNull() ?: continue
      val rowEpisode = row.groupValues[2].toIntOrNull() ?: continue
      if (season != null && rowSeason != season) continue
      if (episode != null && rowEpisode != episode) continue
      val episodeTitle = SubtitleSiteText.unescapeHtml(row.groupValues[3])
      val code = SubtitleSiteText.episodeCode(rowSeason, rowEpisode) ?: continue
      for (link in SUBTITLE_LINK.findAll(row.groupValues[4])) {
        val subtitleId = link.groupValues[1]
        if (subtitleId.any { !it.isDigit() }) continue
        val iso2 = SubtitleSiteLanguages.fromFlag(link.groupValues[2])
        results += WyzieSubtitle(
          id = "tvsubtitles-$subtitleId",
          url = "$HANDLE_PREFIX$subtitleId?season=$rowSeason&episode=$rowEpisode",
          language = iso2,
          display = SubtitleSiteLanguages.displayName(iso2),
          release = "$showName $code",
          fileName = listOf(showName, code, episodeTitle)
            .filter { it.isNotBlank() }
            .joinToString(" "),
          media = showName,
          source = name,
        )
      }
    }
    return results.distinctBy { it.url }.take(MAX_RESULTS)
  }

  /**
   * Rebuilds the archive path from a download page such as
   * `var s1='fil'; var s2='es/B'; ...; document.location = s1+s2+s3+s4;`.
   */
  internal fun parseDownloadTarget(html: String): String? {
    val fragments = JS_FRAGMENT.findAll(html)
      .mapNotNull { match ->
        val order = match.groupValues[1].toIntOrNull()
        if (order == null) null else order to match.groupValues[2]
      }
      .sortedBy { it.first }
      .joinToString("") { it.second }
    val relative = fragments.ifBlank {
      JS_TARGET.find(html)?.groupValues?.get(1)?.takeIf { it.isNotBlank() } ?: return null
    }
    if (relative.startsWith("http://") || relative.startsWith("https://")) return relative
    return BASE.toHttpUrl().resolve(relative)?.toString()
  }

  private fun looksLikeHtml(bytes: ByteArray): Boolean {
    val head = String(bytes, 0, minOf(256, bytes.size), Charsets.ISO_8859_1).trimStart().lowercase()
    return head.startsWith("<!doctype html") || head.startsWith("<html")
  }

  private fun intParam(handle: String, name: String): Int? =
    handle.substringAfter("?", "")
      .split("&")
      .firstOrNull { it.startsWith("$name=") }
      ?.substringAfter("=")
      ?.toIntOrNull()

  private fun postSearch(query: String): String {
    val body = "qs=${encode(query)}".toRequestBody("application/x-www-form-urlencoded".toMediaType())
    val request = Request.Builder()
      .url("$BASE/search2.php")
      .header("User-Agent", SubtitleSiteText.USER_AGENT)
      .header("Referer", "$BASE/")
      .post(body)
      .build()
    client.newCall(request).execute().use { response ->
      if (!response.isSuccessful) throw IOException("Tvsubtitles search failed: HTTP ${response.code}")
      return decode(SubtitleSiteText.readBody(response.body), response.header("Content-Type"))
    }
  }

  private fun fetchText(url: String): String {
    val (bytes, contentType) = requestBytes(url, "$BASE/")
    return decode(bytes, contentType)
  }

  private fun requestBytes(
    url: String,
    referer: String?,
    limit: Int = SubtitleSiteText.MAX_PAGE_BYTES,
  ): Pair<ByteArray, String?> {
    val builder = Request.Builder()
      .url(url)
      .header("User-Agent", SubtitleSiteText.USER_AGENT)
    referer?.let { builder.header("Referer", it) }
    client.newCall(builder.build()).execute().use { response ->
      val bytes = SubtitleSiteText.readBody(response.body, limit)
      if (!response.isSuccessful) {
        Log.w(TAG, "Tvsubtitles answered HTTP ${response.code} for $url")
        throw IOException("Tvsubtitles request failed: HTTP ${response.code}")
      }
      return bytes to response.header("Content-Type")
    }
  }

  private fun decode(bytes: ByteArray, contentType: String?): String {
    val charset = contentType?.let { CHARSET.find(it)?.groupValues?.get(1) }
      ?.let { name -> runCatching { charset(name) }.getOrNull() }
      ?: Charsets.UTF_8
    return String(bytes, charset)
  }

  private fun encode(value: String): String =
    java.net.URLEncoder.encode(value, "UTF-8")
}
