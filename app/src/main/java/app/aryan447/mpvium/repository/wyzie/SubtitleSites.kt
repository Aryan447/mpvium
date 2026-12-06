package app.aryan447.mpvium.repository.wyzie

import android.util.Log
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * A subtitle website that is read directly over HTTP instead of through an
 * API, so it needs no key and no account.
 *
 * [search] returns results whose `url` is a `scheme://` handle rather than a
 * real address; [download] resolves that handle when the user picks a result.
 * Sources that hand out plain file links (MySubs) never produce a handle and
 * leave [download] unused.
 */
internal interface KeylessSubtitleProvider {
  /** Identifier used by the source filter, e.g. `subtitlecat`. */
  val id: String

  /** Human readable name shown as the result's source. */
  val name: String

  fun handles(url: String): Boolean

  suspend fun search(
    query: String,
    imdbId: String?,
    season: Int?,
    episode: Int?,
    year: String?,
  ): List<WyzieSubtitle>

  suspend fun download(handle: String): Pair<ByteArray, String>
}

/** The keyless website sources that can be toggled in Settings. */
object SubtitleSiteSources {
  const val ALL_KEY = "all"

  val ALL = mapOf(
    ALL_KEY to "All",
    "subtitlecat" to "SubtitleCat",
    "moviesubtitles" to "Moviesubtitles.org",
    "tvsubtitles" to "Tvsubtitles",
    "mysubs" to "MySubs",
  )
}

/**
 * Fans a subtitle search out over the keyless website scrapers.
 *
 * Every enabled site is queried concurrently and a failing site never sinks
 * the others: a blocked, moved, or restyled page simply contributes no
 * results. Calls share a client with a short call timeout so one slow site
 * cannot hold the whole search hostage.
 */
class SubtitleSites(
  baseClient: OkHttpClient,
  json: Json,
) {
  private companion object {
    const val TAG = "SubtitleSites"
    const val CALL_TIMEOUT_SECONDS = 8L
  }

  private val client = baseClient.newBuilder()
    .callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
    .build()

  private val providers: List<KeylessSubtitleProvider> = listOf(
    SubtitleCatProvider(client),
    MovieSubtitlesProvider(client),
    TvSubtitlesProvider(client),
    MySubsProvider(client, json),
  )

  fun handles(url: String): Boolean = providers.any { it.handles(url) }

  suspend fun searchAll(
    query: String,
    imdbId: String?,
    season: Int?,
    episode: Int?,
    year: String?,
    enabled: Set<String>,
  ): List<WyzieSubtitle> = coroutineScope {
    val active = providers.filter { provider ->
      enabled.isEmpty() || enabled.contains(SubtitleSiteSources.ALL_KEY) || enabled.contains(provider.id)
    }
    if (active.isEmpty()) return@coroutineScope emptyList()
    active
      .map { provider ->
        async {
          runCatching { provider.search(query, imdbId, season, episode, year) }
            .onFailure { Log.w(TAG, "${provider.name} search failed: ${it.message}") }
            .getOrDefault(emptyList())
        }
      }
      .awaitAll()
      .flatten()
      .distinctBy { it.url }
  }

  suspend fun download(handle: String): Pair<ByteArray, String> {
    val provider = providers.firstOrNull { it.handles(handle) }
      ?: throw java.io.IOException("No subtitle source handles this link")
    return provider.download(handle)
  }
}

/** Small helpers shared by the website scrapers. */
internal object SubtitleSiteText {
  /** Sent by every scraper; some sites answer differently to a bare client. */
  const val USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

  private val ENTITIES = mapOf(
    "&amp;" to "&",
    "&quot;" to "\"",
    "&#039;" to "'",
    "&#39;" to "'",
    "&apos;" to "'",
    "&lt;" to "<",
    "&gt;" to ">",
    "&nbsp;" to " ",
  )

  fun unescapeHtml(value: String): String {
    var result = value
    ENTITIES.forEach { (entity, replacement) -> result = result.replace(entity, replacement) }
    return result.trim()
  }

  /** Decodes a percent-encoded path segment without touching literal `+`. */
  fun decodePathSegment(value: String): String = runCatching {
    java.net.URLDecoder.decode(value.replace("+", "%2B"), "UTF-8")
  }.getOrDefault(value)

  /** `S02E05`, used to build a readable release name for episode results. */
  fun episodeCode(season: Int?, episode: Int?): String? {
    if (season == null || episode == null) return null
    return String.format(Locale.US, "S%02dE%02d", season, episode)
  }

  /** Removes technical noise so two titles can be compared. */
  fun normalizedTitle(value: String): String =
    value.lowercase()
      .replace(Regex("""\([^)]*\)"""), " ")
      .replace(Regex("""[^a-z0-9]+"""), " ")
      .trim()
}

/**
 * Turns the two-letter (and mostly ISO) language codes used by the subtitle
 * websites into the app's ISO 639-1 codes, and back into display names.
 */
internal object SubtitleSiteLanguages {
  /**
   * Moviesubtitles.org and Tvsubtitles.net use country flags for languages.
   * This is the complete list the two sites publish.
   */
  private val FLAG_TO_ISO = mapOf(
    "ar" to "ar", "bg" to "bg", "br" to "pt", "cn" to "zh", "cz" to "cs",
    "da" to "da", "de" to "de", "en" to "en", "es" to "es", "fi" to "fi",
    "fr" to "fr", "gr" to "el", "hu" to "hu", "it" to "it", "jp" to "ja",
    "ko" to "ko", "nl" to "nl", "pl" to "pl", "pt" to "pt", "ro" to "ro",
    "ru" to "ru", "sv" to "sv", "tr" to "tr", "ua" to "uk",
    // Seen occasionally on the same sites and on SubtitleCat.
    "si" to "sl", "hr" to "hr", "sr" to "sr", "mk" to "mk", "he" to "he",
    "il" to "he", "th" to "th", "vi" to "vi", "id" to "id", "ms" to "ms",
    "hi" to "hi", "no" to "no", "et" to "et", "lv" to "lv", "lt" to "lt",
  )

  /** Non-ISO codes SubtitleCat still uses for a handful of languages. */
  private val ISO_ALIASES = mapOf(
    "iw" to "he",
    "in" to "id",
    "jw" to "jv",
    "mo" to "ro",
    "sh" to "hr",
  )

  private val NAME_TO_ISO: Map<String, String> by lazy {
    val map = mutableMapOf<String, String>()
    WyzieLanguages.ALL.forEach { (code, name) -> map[name.lowercase()] = code }
    map["chinese (simplified)"] = "zh"
    map["chinese (traditional)"] = "zh"
    map["filipino"] = "tl"
    map["farsi"] = "fa"
    map["brazilian portuguese"] = "pt"
    map["castilian"] = "es"
    map
  }

  /** Maps a site's flag code to an ISO 639-1 code, or `null` when unknown. */
  fun fromFlag(flag: String?): String? {
    val normalized = flag?.trim()?.lowercase()?.substringBefore('-')?.takeIf { it.isNotEmpty() }
      ?: return null
    FLAG_TO_ISO[normalized]?.let { return it }
    ISO_ALIASES[normalized]?.let { return it }
    return normalized.takeIf { it.length in 2..3 }
  }

  /** Maps an English language name to an ISO 639-1 code, or `null`. */
  fun fromName(name: String?): String? {
    val normalized = name?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
    return NAME_TO_ISO[normalized] ?: NAME_TO_ISO[normalized.substringBefore(" (")]
  }

  /** Display name for an ISO code, falling back to the site's own label. */
  fun displayName(iso: String?, fallback: String? = null): String {
    iso?.let { WyzieLanguages.ALL[it] }?.let { return it }
    fallback?.takeIf { it.isNotBlank() }?.let { return it.replaceFirstChar { c -> c.titlecase(Locale.US) } }
    return iso?.uppercase(Locale.US) ?: "Unknown"
  }
}
