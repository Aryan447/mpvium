package app.aryan447.mpvium.repository.wyzie

import android.util.Log
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import java.io.ByteArrayOutputStream
import java.io.IOException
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
    SubtitleCatProvider(SubtitleSiteText.guardedClient(client, "subtitlecat.com")),
    MovieSubtitlesProvider(SubtitleSiteText.guardedClient(client, "moviesubtitles.org")),
    TvSubtitlesProvider(SubtitleSiteText.guardedClient(client, "tvsubtitles.net")),
    MySubsProvider(SubtitleSiteText.guardedClient(client, "mysubs.org"), json),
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

  /** Search, show, and movie pages are a few hundred KB at most. */
  const val MAX_PAGE_BYTES = 2 * 1024 * 1024

  /** A subtitle file or archive has no business being larger than this. */
  const val MAX_FILE_BYTES = 8 * 1024 * 1024

  fun unescapeHtml(value: String): String {
    var result = value
    ENTITIES.forEach { (entity, replacement) -> result = result.replace(entity, replacement) }
    return result.trim()
  }

  /**
   * Reads a response body but refuses to buffer more than [limit] bytes, so a
   * broken or hostile server cannot exhaust the process's memory.
   */
  fun readBody(body: ResponseBody?, limit: Int = MAX_PAGE_BYTES): ByteArray {
    val stream = body?.byteStream() ?: throw IOException("Empty response body")
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(16 * 1024)
    var total = 0
    stream.use {
      while (true) {
        val read = it.read(buffer)
        if (read < 0) break
        total += read
        if (total > limit) throw IOException("Response exceeded ${limit / 1024} KB")
        out.write(buffer, 0, read)
      }
    }
    return out.toByteArray()
  }

  /**
   * True when [url] is HTTPS and belongs to one of [hosts]. Download links are
   * rebuilt from remote pages, so they must never point at loopback, a LAN
   * address, or an unrelated host.
   */
  fun isAllowedDownloadUrl(url: String, vararg hosts: String): Boolean {
    val parsed = url.toHttpUrlOrNull() ?: return false
    if (!parsed.isHttps) return false
    return hosts.any { host -> parsed.host == host || parsed.host.endsWith(".$host") }
  }

  /**
   * A client that rejects any request — including a redirect target, which
   * OkHttp follows without the caller seeing it — that is not HTTPS on one of
   * [hosts]. This keeps a redirected subtitle link from reaching a LAN or
   * unrelated host.
   */
  fun guardedClient(base: OkHttpClient, vararg hosts: String): OkHttpClient =
    base.newBuilder()
      .addNetworkInterceptor { chain ->
        val url = chain.request().url
        if (!isAllowedDownloadUrl(url.toString(), *hosts)) {
          throw IOException("Refusing a request to ${url.host}")
        }
        chain.proceed(chain.request())
      }
      .build()

  /** Rejects loopback, link-local, CGNAT, and RFC 1918 addresses. */
  private val PRIVATE_V4 = Regex("""^(?:127\.|10\.|192\.168\.|169\.254\.|0\.|100\.(?:6[4-9]|[7-9]\d|1[01]\d|12[0-7])\.|172\.(?:1[6-9]|2\d|3[01])\.)""")

  fun isPrivateHost(host: String): Boolean {
    val lower = host.lowercase().removeSurrounding("[", "]")
    if (lower == "localhost" || lower.endsWith(".localhost") || lower.endsWith(".local")) return true
    if (lower.contains(':')) {
      if (lower == "::1" || lower == "::" || lower.startsWith("fe80:") || lower.startsWith("fc") || lower.startsWith("fd")) {
        return true
      }
      if (lower.startsWith("::ffff:")) {
        val mapped = lower.removePrefix("::ffff:")
        return PRIVATE_V4.containsMatchIn(mapped)
      }
      return false
    }
    return PRIVATE_V4.containsMatchIn(lower)
  }

  /**
   * A client for provider-supplied links, which may point anywhere. It still
   * refuses loopback, LAN, and link-local targets, including redirect targets.
   */
  fun publicClient(base: OkHttpClient): OkHttpClient =
    base.newBuilder()
      .addNetworkInterceptor { chain ->
        if (isPrivateHost(chain.request().url.host)) {
          throw IOException("Refusing a request to a private address")
        }
        chain.proceed(chain.request())
      }
      .build()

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
    "da" to "da", "dk" to "da", "de" to "de", "en" to "en", "es" to "es", "fi" to "fi",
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

  /** Three-letter codes some APIs (MySubs) use instead of the app's two. */
  private val ISO3_ALIASES = mapOf(
    "fil" to "tl",
    "tgl" to "tl",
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

  /** Normalizes a site's language code, including Filipino's `fil`. */
  fun fromLanguageCode(code: String?): String? {
    val normalized = code?.trim()?.lowercase()?.substringBefore('-')?.takeIf { it.isNotEmpty() }
      ?: return null
    return ISO3_ALIASES[normalized] ?: ISO_ALIASES[normalized] ?: normalized
  }

  /** Display name for an ISO code, falling back to the site's own label. */
  fun displayName(iso: String?, fallback: String? = null): String {
    iso?.let { WyzieLanguages.ALL[it] }?.let { return it }
    fallback?.takeIf { it.isNotBlank() }?.let { return it.replaceFirstChar { c -> c.titlecase(Locale.US) } }
    return iso?.uppercase(Locale.US) ?: "Unknown"
  }
}
