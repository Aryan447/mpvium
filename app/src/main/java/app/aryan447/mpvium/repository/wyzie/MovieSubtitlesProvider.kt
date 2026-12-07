package app.aryan447.mpvium.repository.wyzie

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.Locale

/**
 * Moviesubtitles.org, scraped without an account.
 *
 * A search returns movie pages, a movie page lists one entry per subtitle
 * with its language flag, and each entry downloads as a ZIP. Handles look
 * like `moviesubtitles://108914` and resolve to `/download-108914.html`.
 */
internal class MovieSubtitlesProvider(
  baseClient: OkHttpClient,
) : KeylessSubtitleProvider {
  private companion object {
    const val TAG = "MovieSubtitlesProvider"
    const val BASE = "https://www.moviesubtitles.org"
    const val HANDLE_PREFIX = "moviesubtitles://"

    val MOVIE_LINK = Regex("""<a href="/movie-(\d+)\.html">([^<]*)</a>""")
    val SUBTITLE_BLOCK = Regex("""<a href="/subtitle-(\d+)\.html"[^>]*>(.*?)</a>""", RegexOption.DOT_MATCHES_ALL)
    val FLAG = Regex("""images/flags/([a-z]+)\.gif""")
    val RIP = Regex("""title="Rip"><nobr>([^<]*)</nobr>""")
    val RELEASE = Regex("""title="release"[^>]*>([^<]*)<""")
    val DOWNLOADS = Regex("""title="downloaded">\s*(\d+)""")
    val HEADER = Regex("""<b>([^<]*)</b>""")
    val YEAR = Regex("""\((\d{4})\)""")
  }

  private val client = baseClient

  override val id = "moviesubtitles"
  override val name = "Moviesubtitles.org"

  override fun handles(url: String): Boolean = url.startsWith(HANDLE_PREFIX)

  override suspend fun search(
    query: String,
    imdbId: String?,
    season: Int?,
    episode: Int?,
    year: String?,
  ): List<WyzieSubtitle> = withContext(Dispatchers.IO) {
    if (query.isBlank()) return@withContext emptyList()
    // This site only has movies; an episode request belongs to the TV sources.
    if (season != null) return@withContext emptyList()
    val searchHtml = fetch("$BASE/search.php?q=${encode(query)}")
    val movie = pickMovie(parseSearchResults(searchHtml), query, year)
      ?: return@withContext emptyList()
    val page = fetch("$BASE/movie-${movie.id}.html")
    val title = movie.title.substringBefore("(").trim().ifBlank { query }
    val movieYear = YEAR.find(movie.title)?.groupValues?.get(1)
    parseMoviePage(page, title, movieYear)
  }

  override suspend fun download(handle: String): Pair<ByteArray, String> = withContext(Dispatchers.IO) {
    val subtitleId = handle.removePrefix(HANDLE_PREFIX).substringBefore("?").toIntOrNull()
      ?: throw IOException("Invalid Moviesubtitles link")
    val (bytes, contentType) = fetchBytes("$BASE/download-$subtitleId.html", SubtitleSiteText.MAX_FILE_BYTES)
    if (contentType?.startsWith("text/html") == true && looksLikeHtml(bytes)) {
      throw IOException("Moviesubtitles.org did not return a subtitle archive")
    }
    SubtitleArchive.unwrapIfZip(bytes, "srt")
  }

  // ---- parsing (pure, unit tested) ----

  internal data class MovieCandidate(val id: String, val title: String)

  internal fun parseSearchResults(html: String): List<MovieCandidate> =
    MOVIE_LINK.findAll(html)
      .map { MovieCandidate(it.groupValues[1], SubtitleSiteText.unescapeHtml(it.groupValues[2])) }
      .distinctBy { it.id }
      .toList()

  internal fun pickMovie(
    candidates: List<MovieCandidate>,
    query: String,
    year: String?,
  ): MovieCandidate? {
    if (candidates.isEmpty()) return null
    val wanted = SubtitleSiteText.normalizedTitle(query)
    if (wanted.isBlank()) return null
    val matches = candidates.filter { candidate ->
      val name = SubtitleSiteText.normalizedTitle(candidate.title)
      name == wanted || name.startsWith("$wanted ") || name.contains(wanted)
    }
    if (matches.isEmpty()) return null
    if (year != null) {
      matches.firstOrNull { it.title.contains("($year)") }?.let { return it }
    }
    return matches.firstOrNull { SubtitleSiteText.normalizedTitle(it.title) == wanted }
      ?: matches.first()
  }

  internal fun parseMoviePage(html: String, movieTitle: String, movieYear: String?): List<WyzieSubtitle> =
    SUBTITLE_BLOCK.findAll(html).mapNotNull { match ->
      val subtitleId = match.groupValues[1]
      val block = match.groupValues[2]
      val flag = FLAG.find(block)?.groupValues?.get(1)
      val header = HEADER.find(block)?.groupValues?.get(1)?.let(SubtitleSiteText::unescapeHtml)
      val languageName = languageFromHeader(header)
      val iso2 = SubtitleSiteLanguages.fromFlag(flag) ?: SubtitleSiteLanguages.fromName(languageName)
      if (iso2 == null && languageName == null) return@mapNotNull null
      val rip = RIP.find(block)?.groupValues?.get(1)?.trim().orEmpty()
      val releaseGroup = RELEASE.find(block)?.groupValues?.get(1)?.trim().orEmpty()
      val downloads = DOWNLOADS.find(block)?.groupValues?.get(1)?.toIntOrNull()
      WyzieSubtitle(
        id = "moviesubtitles-$subtitleId",
        url = "$HANDLE_PREFIX$subtitleId",
        language = iso2,
        display = SubtitleSiteLanguages.displayName(iso2, languageName),
        release = releaseName(movieTitle, movieYear, rip, releaseGroup),
        media = movieTitle,
        source = name,
        origin = releaseGroup.takeIf { it.isNotBlank() && it != "-" },
        format = "srt",
        downloadCount = downloads?.takeIf { it > 0 },
      )
    }.distinctBy { it.url }.toList()

  /** `Inception.2010.720p.BlueRay.NeZu`, which the release parser understands. */
  internal fun releaseName(
    movieTitle: String,
    movieYear: String?,
    rip: String?,
    releaseGroup: String?,
  ): String = listOfNotNull(
    movieTitle.trim().takeIf { it.isNotEmpty() },
    movieYear?.takeIf { it.isNotBlank() },
    rip?.trim()?.takeIf { it.isNotEmpty() },
    releaseGroup?.trim()?.takeIf { it.isNotEmpty() && it != "-" },
  ).joinToString(".").replace(Regex("""\s+"""), ".")

  /** The movie page names the language in English: "Inception 2010 greek subtitles". */
  internal fun languageFromHeader(header: String?): String? {
    val value = header?.lowercase(Locale.US) ?: return null
    val match = Regex("""\b([a-z][a-z ()]+?)\s+subtitles""").find(value) ?: return null
    return match.groupValues[1].trim()
  }

  private fun looksLikeHtml(bytes: ByteArray): Boolean {
    val head = String(bytes, 0, minOf(256, bytes.size), Charsets.ISO_8859_1).trimStart().lowercase()
    return head.startsWith("<!doctype html") || head.startsWith("<html")
  }

  private fun fetch(url: String): String {
    val (bytes, _) = fetchBytes(url, SubtitleSiteText.MAX_PAGE_BYTES)
    return String(bytes, Charsets.UTF_8)
  }

  private fun fetchBytes(url: String, limit: Int): Pair<ByteArray, String?> {
    val request = Request.Builder()
      .url(url)
      .header("User-Agent", SubtitleSiteText.USER_AGENT)
      .build()
    client.newCall(request).execute().use { response ->
      val body = SubtitleSiteText.readBody(response.body, limit)
      // The search endpoint sometimes answers 500 while still rendering results.
      if (!response.isSuccessful && body.isEmpty()) {
        throw IOException("Moviesubtitles request failed: HTTP ${response.code}")
      }
      if (!response.isSuccessful && !String(body, Charsets.ISO_8859_1).contains("<html", true)) {
        Log.w(TAG, "Moviesubtitles answered HTTP ${response.code} for $url")
        throw IOException("Moviesubtitles request failed: HTTP ${response.code}")
      }
      return body to response.header("Content-Type")
    }
  }

  private fun encode(value: String): String =
    java.net.URLEncoder.encode(value, "UTF-8").replace("+", "%20")
}
