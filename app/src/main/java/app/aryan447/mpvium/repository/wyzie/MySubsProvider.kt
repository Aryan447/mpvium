package app.aryan447.mpvium.repository.wyzie

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

@Serializable
internal data class MySubsTitlesResponse(
  val data: List<MySubsTitleData> = emptyList(),
)

@Serializable
internal data class MySubsTitleResponse(
  val data: MySubsTitleData? = null,
)

@Serializable
internal data class MySubsTitleData(
  val slug: String = "",
  val name: String = "",
  val year: Int? = null,
  val type: String = "",
)

@Serializable
internal data class MySubsSubtitlesResponse(
  val data: List<MySubsEntry> = emptyList(),
)

@Serializable
internal data class MySubsEntry(
  val id: Long = 0,
  val language: MySubsLanguage? = null,
  val episode: MySubsEpisode? = null,
  val file: MySubsFile? = null,
  val urls: MySubsUrls? = null,
  @SerialName("download_count") val downloadCount: Int? = null,
  @SerialName("is_default") val isDefault: Boolean = false,
  @SerialName("is_verified") val isVerified: Boolean = false,
)

@Serializable
internal data class MySubsLanguage(
  val code: String = "",
  val name: String = "",
)

@Serializable
internal data class MySubsEpisode(
  val season: Int = 0,
  val number: Int = 0,
  val code: String = "",
)

@Serializable
internal data class MySubsFile(
  val name: String = "",
  val format: String = "",
)

@Serializable
internal data class MySubsUrls(
  val srt: String? = null,
  val vtt: String? = null,
)

/**
 * MySubs (mysubs.org) through its public, keyless JSON API.
 *
 * Titles are looked up by IMDb id when one is known (falling back to a text
 * search), and every subtitle carries a direct `.srt` link, so results are
 * downloaded like any other plain URL instead of through a handle.
 */
internal class MySubsProvider(
  baseClient: OkHttpClient,
  private val json: Json,
) : KeylessSubtitleProvider {
  private companion object {
    const val TAG = "MySubsProvider"
    const val API_BASE = "https://mysubs.org/api/v1"
    private const val MAX_PAGES = 2
    private const val PAGE_SIZE = 50
    private val FORMATS = setOf("srt", "vtt", "ass", "ssa", "sub")
  }

  private val client = baseClient

  override val id = "mysubs"
  override val name = "MySubs"

  override fun handles(url: String): Boolean =
    SubtitleSiteText.isAllowedDownloadUrl(url, "mysubs.org")

  override suspend fun download(handle: String): Pair<ByteArray, String> = withContext(Dispatchers.IO) {
    if (!handles(handle)) throw IOException("Refusing an unexpected MySubs link")
    val request = Request.Builder()
      .url(handle)
      .header("User-Agent", SubtitleSiteText.USER_AGENT)
      .build()
    val bytes = client.newCall(request).execute().use { response ->
      if (!response.isSuccessful) throw IOException("MySubs download failed: HTTP ${response.code}")
      SubtitleSiteText.readBody(response.body, SubtitleSiteText.MAX_FILE_BYTES)
    }
    SubtitleArchive.unwrapIfZip(bytes, "srt")
  }

  override suspend fun search(
    query: String,
    imdbId: String?,
    season: Int?,
    episode: Int?,
    year: String?,
  ): List<WyzieSubtitle> = withContext(Dispatchers.IO) {
    if (query.isBlank()) return@withContext emptyList()
    val title = resolveTitle(query, imdbId, season, year) ?: return@withContext emptyList()
    val entries = fetchSubtitles(title.slug, season, episode)
    entries
      .filter { entry ->
        when {
          season != null && episode == null -> entry.episode?.season == season
          else -> true
        }
      }
      .mapNotNull { mapEntry(it, title) }
      .distinctBy { it.url }
  }

  // ---- parsing (pure, unit tested) ----

  internal fun pickTitle(
    titles: List<MySubsTitleData>,
    query: String,
    season: Int?,
    year: String?,
  ): MySubsTitleData? {
    if (titles.isEmpty()) return null
    val wanted = SubtitleSiteText.normalizedTitle(query)
    if (wanted.isBlank()) return null
    val named = titles.filter { candidate ->
      val name = SubtitleSiteText.normalizedTitle(candidate.name)
      name == wanted || name.startsWith("$wanted ") || name.contains(wanted)
    }
    if (named.isEmpty()) return null
    val wantSeries = season != null
    // Never hand a movie result to an episode search (or the reverse): the
    // shared title is not evidence that the work is the same.
    val typed = named.filter { candidate ->
      val type = candidate.type.lowercase()
      if (wantSeries) type.contains("series") || type.contains("anime") else type.contains("movie")
    }
    if (typed.isEmpty()) return null
    if (year != null) {
      typed.firstOrNull { it.year?.toString() == year }?.let { return it }
    }
    return typed.firstOrNull { SubtitleSiteText.normalizedTitle(it.name) == wanted } ?: typed.first()
  }

  internal fun mapEntry(entry: MySubsEntry, title: MySubsTitleData): WyzieSubtitle? {
    if (entry.id <= 0) return null
    // Only MySubs' own HTTPS links are downloaded; anything else could point
    // the app at a local or unrelated host.
    val url = listOfNotNull(entry.urls?.srt, entry.urls?.vtt)
      .firstOrNull { SubtitleSiteText.isAllowedDownloadUrl(it, "mysubs.org") }
      ?: return null
    val format = url.substringAfterLast('/').substringBefore('?').substringAfterLast('.', "")
      .lowercase()
      .takeIf { it in FORMATS }
      ?: entry.file?.format?.lowercase()?.takeIf { it in FORMATS }
      ?: "srt"
    val code = SubtitleSiteLanguages.fromLanguageCode(entry.language?.code)
    val episodeCode = entry.episode?.let { SubtitleSiteText.episodeCode(it.season, it.number) }
    val release = listOfNotNull(
      title.name.takeIf { it.isNotBlank() },
      title.year?.toString(),
      episodeCode,
    ).joinToString(" ")
    return WyzieSubtitle(
      id = "mysubs-${entry.id}",
      url = url,
      format = format,
      language = code,
      display = SubtitleSiteLanguages.displayName(code, entry.language?.name),
      release = release,
      media = title.name,
      source = name,
      downloadCount = entry.downloadCount?.takeIf { it > 0 },
    )
  }

  // ---- networking ----

  private fun resolveTitle(
    query: String,
    imdbId: String?,
    season: Int?,
    year: String?,
  ): MySubsTitleData? {
    // A failed IMDb lookup is a miss, not the end of the search: the text
    // search below can still find the title.
    val fromImdb = imdbId
      ?.takeIf { it.startsWith("tt", ignoreCase = true) }
      ?.let { runCatching { fetchTitle(it) }.getOrNull() }
      ?.takeIf { candidate -> matchesWantedType(candidate, season) }
    if (fromImdb != null) return fromImdb
    return pickTitle(searchTitles(query), query, season, year)
  }

  private fun matchesWantedType(title: MySubsTitleData, season: Int?): Boolean {
    val type = title.type.lowercase()
    val isSeries = type.contains("series") || type.contains("anime")
    return if (season != null) isSeries else !isSeries
  }

  private fun fetchTitle(identifier: String): MySubsTitleData? {
    val body = get("$API_BASE/titles/$identifier") ?: return null
    return runCatching { json.decodeFromString<MySubsTitleResponse>(body).data }.getOrNull()
  }

  private fun searchTitles(query: String): List<MySubsTitleData> {
    val body = get("$API_BASE/search?q=${encode(query)}") ?: return emptyList()
    return runCatching { json.decodeFromString<MySubsTitlesResponse>(body).data }.getOrDefault(emptyList())
  }

  private fun fetchSubtitles(slug: String, season: Int?, episode: Int?): List<MySubsEntry> {
    if (slug.isBlank()) return emptyList()
    val entries = mutableListOf<MySubsEntry>()
    var page = 1
    while (page <= MAX_PAGES) {
      val url = "$API_BASE/titles/$slug/subtitles".toHttpUrl().newBuilder().apply {
        if (season != null) addQueryParameter("season", season.toString())
        if (episode != null) addQueryParameter("episode", episode.toString())
        addQueryParameter("page", page.toString())
      }.build().toString()
      // A failing later page ends pagination but keeps what page one found.
      val body = runCatching { get(url) }
        .onFailure { Log.w(TAG, "Subtitles page $page failed: ${it.message}") }
        .getOrNull() ?: break
      val pageEntries = runCatching {
        json.decodeFromString<MySubsSubtitlesResponse>(body).data
      }.getOrDefault(emptyList())
      entries += pageEntries
      if (pageEntries.size < PAGE_SIZE) break
      page++
    }
    return entries
  }

  private fun get(url: String): String? {
    val request = Request.Builder()
      .url(url)
      .header("User-Agent", SubtitleSiteText.USER_AGENT)
      .header("Accept", "application/json")
      .build()
    client.newCall(request).execute().use { response ->
      if (response.code == 404) return null
      if (response.code == 429) {
        Log.w(TAG, "MySubs rate limit reached")
        return null
      }
      if (!response.isSuccessful) throw IOException("MySubs request failed: HTTP ${response.code}")
      return String(SubtitleSiteText.readBody(response.body), Charsets.UTF_8)
    }
  }

  private fun encode(value: String): String =
    java.net.URLEncoder.encode(value, "UTF-8").replace("+", "%20")
}
