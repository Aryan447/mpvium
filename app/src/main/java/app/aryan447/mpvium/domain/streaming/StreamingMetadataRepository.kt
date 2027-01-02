package app.aryan447.mpvium.domain.streaming

import android.content.Context
import android.util.Log
import app.aryan447.mpvium.domain.streaming.model.LocalEpisode
import app.aryan447.mpvium.domain.streaming.model.LocalMovie
import app.aryan447.mpvium.domain.streaming.model.LocalSeries
import app.aryan447.mpvium.repository.wyzie.WyzieMediaMatcher
import app.aryan447.mpvium.repository.wyzie.WyzieSearchRepository
import app.aryan447.mpvium.repository.wyzie.WyzieTmdbResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import okhttp3.OkHttpClient
import java.io.File
import java.net.URLEncoder
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.concurrent.ConcurrentHashMap

data class ContentRatingInfo(
  val rating: String,
  val descriptors: List<String> = emptyList(),
)

@Serializable
data class CachedMediaMetadata(
  val tmdbId: Int? = null,
  val title: String,
  val posterUrl: String? = null,
  val backdropUrl: String? = null,
  val detailPosterUrl: String? = null,
  val logoUrl: String? = null,
  val rating: Float? = null,
  val contentRating: String? = null,
  val contentRatingDescriptors: List<String> = emptyList(),
  val overview: String? = null,
  val genres: List<String> = emptyList(),
  val year: String? = null,
  val manuallySelected: Boolean = false, // true when the user explicitly chose this TMDb match
  val episodeStills: Map<String, String> = emptyMap(), // "S1E2" -> stillUrl
  val episodeTitles: Map<String, String> = emptyMap(), // "S1E2" -> title
  val episodeOverviews: Map<String, String> = emptyMap(), // "S1E2" -> overview
  val episodeRatings: Map<String, Float> = emptyMap(), // "S1E2" -> rating
  val customTitle: String? = null,
  val customYear: String? = null,
  val customPosterPath: String? = null,
) {
  val hasCustomOverrides: Boolean
    get() = !customTitle.isNullOrBlank() || !customYear.isNullOrBlank() || !customPosterPath.isNullOrBlank()
}

/**
 * Fetches and caches TMDb metadata, posters, ratings, backdrops and episode info for series and movies.
 */
class StreamingMetadataRepository(
  private val context: Context,
  private val client: OkHttpClient,
  private val json: Json,
  private val wyzieRepository: WyzieSearchRepository,
  private val artworkStore: StreamingArtworkStore,
) {
  companion object {
    private const val TAG = "StreamingMetadataRepo"
    const val TMDB_IMAGE_BASE_W500 = "https://image.tmdb.org/t/p/w500"
    const val TMDB_IMAGE_BASE_W780 = "https://image.tmdb.org/t/p/w780"
    const val TMDB_IMAGE_BASE_W1280 = "https://image.tmdb.org/t/p/w1280"
    const val TMDB_IMAGE_BASE_ORIGINAL = "https://image.tmdb.org/t/p/original"

    private val tmdbImagePattern = Regex("""^https?://image\.tmdb\.org/t/p/[^/]+/(.+)$""", RegexOption.IGNORE_CASE)
    private val metahubImagePattern = Regex("""^https?://images\.metahub\.space/(poster|background)/[^/]+/(.+)$""", RegexOption.IGNORE_CASE)

    fun formatImageUrl(pathOrUrl: String, baseUrl: String, isTablet: Boolean = false): String {
      val trimmed = pathOrUrl.trim()
      if (trimmed.isBlank()) return trimmed

      // Upgrade TMDb URLs (e.g. w185 posters or w500 backdrops from Wyzie search) to target resolution
      val tmdbMatch = tmdbImagePattern.matchEntire(trimmed)
      if (tmdbMatch != null) {
        val imagePath = tmdbMatch.groupValues[1].removePrefix("/")
        return "$baseUrl/$imagePath"
      }

      // Upgrade Cinemeta / Metahub URLs (small/medium to large)
      val metahubMatch = metahubImagePattern.matchEntire(trimmed)
      if (metahubMatch != null) {
        val type = metahubMatch.groupValues[1]
        val rest = metahubMatch.groupValues[2].removePrefix("/")
        val size = if (type.equals("poster", ignoreCase = true)) {
          "large"
        } else {
          if (isTablet) "large" else "medium"
        }
        return "https://images.metahub.space/$type/$size/$rest"
      }

      if (trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true) ||
        trimmed.startsWith("file://", ignoreCase = true) ||
        trimmed.startsWith("content://", ignoreCase = true) ||
        trimmed.startsWith("/data") ||
        trimmed.startsWith("/storage") ||
        trimmed.startsWith("/sdcard") ||
        trimmed.startsWith("/mnt")
      ) {
        return trimmed
      }

      val cleanPath = if (trimmed.startsWith("/")) trimmed else "/$trimmed"
      return "$baseUrl$cleanPath"
    }
    // v3 re-resolves automatic matches with the stricter title/year matcher.
    // v2 entries could permanently pin a wrong poster because cache entries
    // have no TTL, so only user-picked matches are migrated.
    private const val CACHE_FILE_NAME = "streaming_metadata_cache_v3.json"
    private const val PREVIOUS_CACHE_FILE_NAME = "streaming_metadata_cache_v2.json"
    private const val LEGACY_CACHE_FILE_NAME = "streaming_metadata_cache_v1.json"

    // Cache keys are indefinite: entries live until the underlying media is
    // deleted (pruned on rescan or evicted explicitly on delete). No TTL.
    private const val SERIES_KEY_PREFIX = "series_"
    private const val MOVIE_KEY_PREFIX = "movie_"

    // Keep Unicode letters and digits: stripping everything outside a-z0-9
    // collapses all Japanese/Chinese/Korean/Arabic titles to the same cache
    // key, making every show share one poster (and every movie, one match).
    fun normalizeKey(title: String): String =
      title.lowercase(java.util.Locale.ROOT)
        .replace(Regex("""[^\p{L}\p{N}]"""), "")
        .trim()

    fun seriesKeyFor(seriesId: String): String = "$SERIES_KEY_PREFIX$seriesId"

    /**
     * Movie keys include the release year so same-name films (Dune 1984 and
     * Dune 2021, The Thing 1982 and The Thing 2011) do not share a poster.
     */
    fun movieKeyFor(movieTitle: String, year: String? = null): String {
      val base = "$MOVIE_KEY_PREFIX${normalizeKey(movieTitle)}"
      val normalizedYear = year?.filter { it.isDigit() }?.take(4)?.takeIf { it.length == 4 }
      return if (normalizedYear != null) "$base@$normalizedYear" else base
    }
  }

  // Posters: w780 (780x1170) is crisp across both modern phones (where 2-column cards
  // are ~540px wide and detail heroes span full width) and tablets (3-6 columns), while
  // keeping download payload light (~270KB).
  //
  // Backdrops: on tablets (1920-2960px wide landscape displays), TMDb original backdrops
  // provide crystal clear native resolution without blur. On phones, w1280 is sharp and light (~170KB).
  // Episode stills stay w500: they render at ~110dp everywhere.
  internal val isTablet: Boolean
    get() = context.resources.configuration.smallestScreenWidthDp >= 600
  internal val posterBase: String
    get() = TMDB_IMAGE_BASE_W780
  internal val backdropBase: String
    get() = if (isTablet) TMDB_IMAGE_BASE_ORIGINAL else TMDB_IMAGE_BASE_W1280

  private val cacheFile = File(context.filesDir, CACHE_FILE_NAME)
  private val memoryCache = ConcurrentHashMap<String, CachedMediaMetadata>()
  private val attemptedRatingBackfills = ConcurrentHashMap.newKeySet<String>()
  private val cacheMutex = Mutex()
  private val persistMutex = Mutex()
  private var isCacheLoaded = false

  private suspend fun ensureCacheLoaded() {
    if (isCacheLoaded) return
    cacheMutex.withLock {
      if (isCacheLoaded) return@withLock
      withContext(Dispatchers.IO) {
        try {
          // v1 cached phone-sized URLs; v2 auto-matches may be wrong. Drop
          // both, but carry forward matches the user picked by hand so their
          // manual corrections survive the matcher upgrade.
          if (!cacheFile.exists()) {
            migrateManualMatches()
          }
          runCatching { File(context.filesDir, LEGACY_CACHE_FILE_NAME).takeIf { it.exists() }?.delete() }
          runCatching { File(context.filesDir, PREVIOUS_CACHE_FILE_NAME).takeIf { it.exists() }?.delete() }
          if (cacheFile.exists()) {
            val text = cacheFile.readText()
            if (text.isNotBlank()) {
              val map = try {
                json.decodeFromString<Map<String, CachedMediaMetadata>>(text)
              } catch (e: Exception) {
                // A half-written file from an older build (or a killed
                // process) would otherwise force every launch to re-fetch
                // every cover. A transient read error is not handled here:
                // only a file that cannot be decoded is thrown away.
                Log.w(TAG, "Metadata cache is corrupt; discarding it", e)
                runCatching { cacheFile.delete() }
                emptyMap()
              }
              var upgradedAny = false
              val targetPosterBase = posterBase
              val targetBackdropBase = backdropBase
              val sanitized = map.mapValues { (_, metadata) ->
                val upgradedPoster = metadata.posterUrl?.let { formatImageUrl(it, targetPosterBase) }
                val upgradedBackdrop = metadata.backdropUrl?.let { formatImageUrl(it, targetBackdropBase) }
                if (upgradedPoster != metadata.posterUrl || upgradedBackdrop != metadata.backdropUrl) {
                  upgradedAny = true
                  metadata.copy(posterUrl = upgradedPoster, backdropUrl = upgradedBackdrop)
                } else {
                  metadata
                }
              }
              memoryCache.putAll(sanitized)
              if (upgradedAny) {
                runCatching { writeCacheAtomically(json.encodeToString(sanitized)) }
              }
              Log.d(TAG, "Loaded ${memoryCache.size} metadata entries from disk cache (upgraded=$upgradedAny)")
            }
          }
        } catch (e: Exception) {
          Log.w(TAG, "Failed to read metadata cache file", e)
        }
        isCacheLoaded = true
      }
    }
  }

  /** Carries user-picked matches and custom overrides from the previous cache generation. */
  private fun migrateManualMatches() {
    val previous = File(context.filesDir, PREVIOUS_CACHE_FILE_NAME)
    if (!previous.exists()) return
    try {
      val text = previous.readText()
      if (text.isBlank()) return
      val old = json.decodeFromString<Map<String, CachedMediaMetadata>>(text)
      val manualOrCustom = old.filterValues { it.manuallySelected || it.hasCustomOverrides }
      if (manualOrCustom.isNotEmpty()) {
        writeCacheAtomically(json.encodeToString(manualOrCustom))
        Log.d(TAG, "Migrated ${manualOrCustom.size} manually matched/overridden metadata entries")
      }
    } catch (e: Exception) {
      Log.w(TAG, "Failed to migrate previous metadata cache", e)
    }
  }

  /**
   * Writes the whole cache file atomically.
   *
   * A partially written cache is worse than no cache at all: it loses every
   * poster URL. Writing to a sibling temp file and renaming keeps the previous
   * good file intact if the process dies mid-write.
   */
  private fun writeCacheAtomically(text: String) {
    val tempFile = File(context.filesDir, "$CACHE_FILE_NAME.tmp")
    try {
      tempFile.writeText(text)
      try {
        Files.move(
          tempFile.toPath(),
          cacheFile.toPath(),
          StandardCopyOption.REPLACE_EXISTING,
          StandardCopyOption.ATOMIC_MOVE,
        )
      } catch (_: Exception) {
        Files.move(
          tempFile.toPath(),
          cacheFile.toPath(),
          StandardCopyOption.REPLACE_EXISTING,
        )
      }
    } catch (e: Exception) {
      runCatching { tempFile.delete() }
      throw e
    }
  }

  private suspend fun persistCache() = withContext(Dispatchers.IO) {
    // Serialize the snapshot and the write together. Taking the snapshot
    // outside the lock lets an older snapshot overwrite a newer one when two
    // enrichers finish close together.
    persistMutex.withLock {
      val snapshot: Map<String, CachedMediaMetadata> = cacheMutex.withLock {
        memoryCache.toMap()
      }
      try {
        writeCacheAtomically(json.encodeToString(snapshot))
      } catch (e: Exception) {
        Log.w(TAG, "Failed to persist metadata cache file", e)
      }
    }
  }

  /** Removes the durable artwork that belongs to a cleared/pruned entry. */
  private fun deleteArtwork(metadata: CachedMediaMetadata) {
    artworkStore.delete(artworkUrls(metadata))
  }

  /**
   * Drops files for artwork that a forced refresh/manual match replaced.
   * Keeps anything still referenced so an unchanged cover never blinks out.
   */
  private fun deleteReplacedArtwork(
    previous: CachedMediaMetadata?,
    current: CachedMediaMetadata,
  ) {
    if (previous == null) return
    val currentUrls = artworkUrls(current).toSet()
    val replaced = artworkUrls(previous).filterNot { it in currentUrls }
    artworkStore.delete(replaced)
  }

  private fun artworkUrls(metadata: CachedMediaMetadata): List<String> = buildList {
    metadata.posterUrl?.let(::add)
    metadata.backdropUrl?.let(::add)
    metadata.detailPosterUrl?.let(::add)
    metadata.logoUrl?.let(::add)
    metadata.customPosterPath?.let(::add)
    addAll(metadata.episodeStills.values)
  }

  private suspend fun cacheArtworkToDisk(vararg urls: String?) = coroutineScope {
    urls.filterNotNull().distinct().forEach { url ->
      if (url.isNotBlank()) {
        launch { artworkStore.cacheToDisk(url) }
      }
    }
  }

  private val logoFetchLocks = ConcurrentHashMap<String, Mutex>()
  private val detailPosterFetchLocks = ConcurrentHashMap<String, Mutex>()

  private fun findCachedEntry(
    title: String,
    year: String?,
    isTv: Boolean,
    tmdbId: Int?,
    seriesId: String? = null,
  ): Map.Entry<String, CachedMediaMetadata>? {
    if (isTv && !seriesId.isNullOrBlank()) {
      val key = seriesKeyFor(seriesId)
      memoryCache[key]?.let { return java.util.AbstractMap.SimpleImmutableEntry(key, it) }
    }
    val primaryKey = if (isTv) "series_${normalizeKey(title)}" else movieKeyFor(title, year)
    memoryCache[primaryKey]?.let { return java.util.AbstractMap.SimpleImmutableEntry(primaryKey, it) }

    if (!isTv) {
      val fallbackMovieKey = "movie_${normalizeKey(title)}"
      memoryCache[fallbackMovieKey]?.let {
        return java.util.AbstractMap.SimpleImmutableEntry(fallbackMovieKey, it)
      }
    }

    val prefix = if (isTv) SERIES_KEY_PREFIX else MOVIE_KEY_PREFIX
    if (tmdbId != null) {
      memoryCache.entries.firstOrNull { (k, v) -> k.startsWith(prefix) && v.tmdbId == tmdbId }
        ?.let { return it }
    }

    val normalizedTitle = normalizeKey(title)
    if (normalizedTitle.isNotBlank()) {
      memoryCache.entries.firstOrNull { (k, v) ->
        k.startsWith(prefix) && normalizeKey(v.title) == normalizedTitle
      }?.let { return it }
    }

    return null
  }

  fun getCachedTitleLogo(
    title: String,
    year: String? = null,
    isTv: Boolean,
    tmdbId: Int? = null,
    seriesId: String? = null,
  ): String? = findCachedEntry(title, year, isTv, tmdbId, seriesId)
    ?.value
    ?.logoUrl
    ?.takeIf { it.isNotBlank() }

  fun getCachedDetailPoster(
    title: String,
    year: String? = null,
    isTv: Boolean,
    tmdbId: Int? = null,
    seriesId: String? = null,
  ): String? = findCachedEntry(title, year, isTv, tmdbId, seriesId)
    ?.value
    ?.detailPosterUrl
    ?.takeIf { it.isNotBlank() }

  suspend fun enrichSeries(
    series: LocalSeries,
    forceRefresh: Boolean = false,
    preferred: WyzieTmdbResult? = null,
  ) =
    withContext(Dispatchers.IO) {
      ensureCacheLoaded()
      val cacheKey = seriesKeyFor(series.id)
      val cached = memoryCache[cacheKey]

      // Cached entries are reused indefinitely (no TTL, no re-scrape on app
      // open). Only forceRefresh, a manual match pick, or deletion evicts.

      if (cached != null && preferred == null && !forceRefresh) {
        val needsRatingBackfill = cached.tmdbId != null &&
          (cached.rating == null || cached.contentRating == null || (series.seasons.isNotEmpty() && cached.episodeRatings.isEmpty())) &&
          attemptedRatingBackfills.add(cacheKey)
        val resolved = if (needsRatingBackfill) backfillSeriesRatings(series, cacheKey, cached) else cached
        return@withContext applyMetadataToSeries(series, resolved)
      }

      // Fetch from TMDb / Wyzie
      try {
        var match = preferred
        var manualOverride = match != null
        if (match == null && cached?.manuallySelected == true && cached.tmdbId != null) {
          // Keep a previously chosen match across forced refreshes instead of re-picking
          match = WyzieTmdbResult(id = cached.tmdbId, mediaType = "tv", title = cached.title)
          manualOverride = true
        }
        if (match == null) {
          val searchResults = wyzieRepository.searchMedia(series.title).getOrNull() ?: emptyList()
          match = WyzieMediaMatcher.pickBest(searchResults, "tv", series.title, series.year)
        }
        if (match == null) {
          return@withContext cached?.let { applyMetadataToSeries(series, it) } ?: series
        }

        var poster = match.poster?.let { formatImageUrl(it, posterBase) }
        var backdrop = match.backdrop?.let { formatImageUrl(it, backdropBase) }
        var overview = match.overview
        var year = match.releaseYear ?: series.year
        val tmdbDetails = wyzieRepository.getTmdbDetails(match.id, isTv = true)
        var rating: Float? = tmdbDetails.rating ?: match.voteAverage?.takeIf { it > 0f }
        val contentRating: String? = tmdbDetails.contentRating
        val contentRatingDescriptors: List<String> = tmdbDetails.contentRatingDescriptors

        // Try getting full TV show details
        val showDetails = runCatching { wyzieRepository.getTvShowDetails(match.id).getOrNull() }.getOrNull()

        val episodeStills = mutableMapOf<String, String>()
        val episodeTitles = mutableMapOf<String, String>()
        val episodeOverviews = mutableMapOf<String, String>()
        val episodeRatings = mutableMapOf<String, Float>()

        // Fetch season episodes for all present seasons
        series.seasons.keys.forEach { seasonNum ->
          runCatching {
            val episodes = wyzieRepository.getSeasonEpisodes(match.id, seasonNum, match.imdbId).getOrNull() ?: emptyList()
            episodes.forEach { ep ->
              val epKeyStandard = "S${seasonNum}E${ep.episode_number}"
              val epKeyPadded = "S${seasonNum.toString().padStart(2, '0')}E${ep.episode_number.toString().padStart(2, '0')}"
              ep.name?.takeIf { it.isNotBlank() }?.let {
                episodeTitles[epKeyStandard] = it
                episodeTitles[epKeyPadded] = it
              }
              ep.still_path?.takeIf { it.isNotBlank() }?.let {
                val formatted = formatImageUrl(it, TMDB_IMAGE_BASE_W500)
                episodeStills[epKeyStandard] = formatted
                episodeStills[epKeyPadded] = formatted
              }
              ep.overview?.takeIf { it.isNotBlank() }?.let {
                episodeOverviews[epKeyStandard] = it
                episodeOverviews[epKeyPadded] = it
              }
              ep.vote_average?.takeIf { it > 0f }?.let {
                episodeRatings[epKeyStandard] = it
                episodeRatings[epKeyPadded] = it
              }
            }
          }
        }

        val sameMatch = cached?.tmdbId != null && cached.tmdbId == match.id
        val preservedDetailPoster = if (sameMatch) cached?.detailPosterUrl else null
        val preservedLogo = if (sameMatch) cached?.logoUrl else null
        val resolvedLogo = preservedLogo ?: runCatching {
          wyzieRepository.getTitleLogo(
            title = match.title.ifBlank { series.originalTitle ?: series.title },
            year = year,
            isTv = true,
            tmdbId = match.id,
          )
        }.getOrNull()

        val cachedMetadata = CachedMediaMetadata(
          tmdbId = match.id,
          title = match.title.ifBlank { series.originalTitle ?: series.title },
          posterUrl = poster,
          backdropUrl = backdrop,
          detailPosterUrl = preservedDetailPoster,
          logoUrl = resolvedLogo,
          rating = rating,
          contentRating = contentRating,
          contentRatingDescriptors = contentRatingDescriptors,
          overview = overview,
          year = year,
          manuallySelected = manualOverride,
          episodeStills = episodeStills,
          episodeTitles = episodeTitles,
          episodeOverviews = episodeOverviews,
          episodeRatings = episodeRatings,
          customTitle = cached?.customTitle,
          customYear = cached?.customYear,
          customPosterPath = cached?.customPosterPath,
        )

        // A manually chosen match may only carry an id, so preserve artwork already in cache
        val mergedMetadata = if (manualOverride) {
          cachedMetadata.copy(
            posterUrl = poster ?: cached?.posterUrl,
            backdropUrl = backdrop ?: cached?.backdropUrl,
            detailPosterUrl = preservedDetailPoster ?: cached?.detailPosterUrl,
            logoUrl = resolvedLogo ?: cached?.logoUrl,
            overview = overview ?: cached?.overview,
            rating = rating ?: cached?.rating,
            contentRating = contentRating ?: cached?.contentRating,
            contentRatingDescriptors = contentRatingDescriptors.ifEmpty { cached?.contentRatingDescriptors.orEmpty() },
          )
        } else {
          cachedMetadata
        }

        memoryCache[cacheKey] = mergedMetadata
        deleteReplacedArtwork(cached, mergedMetadata)
        persistCache()
        cacheArtworkToDisk(mergedMetadata.posterUrl, mergedMetadata.backdropUrl, mergedMetadata.logoUrl)
        return@withContext applyMetadataToSeries(series, mergedMetadata)
      } catch (e: Exception) {
        Log.w(TAG, "Error fetching metadata for series: ${series.title}", e)
      }

      // A failed forced refresh must not blank a cover that is already cached.
      cached?.let { applyMetadataToSeries(series, it) } ?: series
    }

  /**
   * Returns search candidates (series first, then movies) so the user can manually fix a match.
   */
  suspend fun searchSeriesMatches(title: String): List<WyzieTmdbResult> = withContext(Dispatchers.IO) {
    val results = wyzieRepository.searchMedia(title).getOrNull() ?: emptyList()
    results.sortedBy { it.mediaType != "tv" }
  }

  /**
   * Forgets the cached metadata (including any manual match) for a series so the next
   * enrichment runs automatic detection again. Called when every episode of the
   * show has been deleted.
   */
  suspend fun clearSeriesMetadata(seriesId: String) {
    ensureCacheLoaded()
    val removedEntries = mutableListOf<CachedMediaMetadata>()
    val primaryKey = seriesKeyFor(seriesId)
    val primary = memoryCache.remove(primaryKey)
    if (primary != null) {
      removedEntries.add(primary)
      val primaryNormalizedTitle = normalizeKey(primary.title)
      val iterator = memoryCache.entries.iterator()
      while (iterator.hasNext()) {
        val (key, value) = iterator.next()
        if (!key.startsWith(SERIES_KEY_PREFIX)) continue
        val matchesTmdb = primary.tmdbId != null && value.tmdbId == primary.tmdbId
        val matchesTitle = primaryNormalizedTitle.isNotBlank() &&
          normalizeKey(value.title) == primaryNormalizedTitle
        if (matchesTmdb || matchesTitle) {
          removedEntries.add(value)
          iterator.remove()
        }
      }
    }
    if (removedEntries.isNotEmpty()) {
      withContext(Dispatchers.IO) { removedEntries.forEach(::deleteArtwork) }
      persistCache()
    }
  }

  /**
   * Drops cached entries for shows/movies that no longer exist on device.
   * Per-series entries survive partial episode deletes: only shows with zero
   * remaining episodes (absent from [presentSeriesIds]) are evicted.
   * Pass null for a media type to leave it untouched (e.g. series-only rescan).
   */
  suspend fun pruneStaleMetadata(
    presentSeriesIds: Set<String>? = null,
    presentMovieKeys: Set<String>? = null,
  ) {
    ensureCacheLoaded()
    var changed = false
    val removedEntries = mutableListOf<CachedMediaMetadata>()
    if (presentSeriesIds != null) {
      val keep = presentSeriesIds.mapTo(HashSet()) { seriesKeyFor(it) }
      val iterator = memoryCache.keys.iterator()
      while (iterator.hasNext()) {
        val key = iterator.next()
        if (key.startsWith(SERIES_KEY_PREFIX) && !keep.contains(key)) {
          memoryCache[key]?.let(removedEntries::add)
          iterator.remove()
          changed = true
        }
      }
    }
    if (presentMovieKeys != null) {
      // Keep both the year-qualified key and the title-only fallback used by
      // migrated manual matches.
      val keep = HashSet<String>()
      presentMovieKeys.forEach {
        keep.add(it)
        keep.add(it.substringBefore('@'))
      }
      val iterator = memoryCache.keys.iterator()
      while (iterator.hasNext()) {
        val key = iterator.next()
        if (key.startsWith(MOVIE_KEY_PREFIX) && !keep.contains(key)) {
          memoryCache[key]?.let(removedEntries::add)
          iterator.remove()
          changed = true
        }
      }
    }
    if (changed) {
      withContext(Dispatchers.IO) { removedEntries.forEach(::deleteArtwork) }
      Log.d(TAG, "Pruned stale metadata entries")
      persistCache()
    }
  }

  /**
   * Returns the already-resolved (and possibly manually chosen) TMDb id for a title,
   * so other features like intro skip can reuse the correct match instead of re-guessing.
   */
  suspend fun getCachedTmdbId(title: String, year: String? = null): Int? = withContext(Dispatchers.IO) {
    ensureCacheLoaded()
    val normalized = normalizeKey(title)
    memoryCache["series_$normalized"]?.tmdbId
      ?: memoryCache[movieKeyFor(title, year)]?.tmdbId
      ?: memoryCache["movie_$normalized"]?.tmdbId
      ?: memoryCache.values.firstNotNullOfOrNull { cached ->
        if (cached.customTitle != null && normalizeKey(cached.customTitle) == normalized) cached.tmdbId else null
      }
  }

  /**
   * Local-cache-only episode title lookup for the player header.
   *
   * Reads the on-disk metadata cache populated by [enrichSeries] (kept until
   * all episodes of the show are deleted). Never hits the network, so a
   * missing entry simply returns null and the caller falls back to the
   * filename-parsed title.
   */
  suspend fun findCachedEpisodeTitle(showTitle: String, season: Int, episode: Int): String? =
    withContext(Dispatchers.IO) {
      ensureCacheLoaded()
      if (showTitle.isBlank()) return@withContext null
      val normalized = normalizeKey(showTitle)
      val standardKey = "S${season}E${episode}"
      val paddedKey = "S${season.toString().padStart(2, '0')}E${episode.toString().padStart(2, '0')}"

      // Direct hit: cache key is "series_" + normalized series id.
      memoryCache[seriesKeyFor(normalized)]?.let { cached ->
        cached.episodeTitles[standardKey]?.takeIf { it.isNotBlank() }?.let { return@withContext it }
        cached.episodeTitles[paddedKey]?.takeIf { it.isNotBlank() }?.let { return@withContext it }
      }

      // Fallback: cached TMDb display title or custom title may differ slightly from the
      // filename-parsed show name (e.g. manual match pick or custom override), so scan values.
      memoryCache.values.firstNotNullOfOrNull { cached ->
        val matchesTitle = normalizeKey(cached.title) == normalized ||
          (cached.customTitle != null && normalizeKey(cached.customTitle) == normalized)
        if (!matchesTitle) return@firstNotNullOfOrNull null
        cached.episodeTitles[standardKey]?.takeIf { it.isNotBlank() }
          ?: cached.episodeTitles[paddedKey]?.takeIf { it.isNotBlank() }
      }
    }

  /**
   * Fetches the episode title from TMDB (via cache first, then [wyzieRepository.getSeasonEpisodes])
   * and caches the season's episode titles for subsequent episodes.
   */
  suspend fun fetchEpisodeTitle(showTitle: String, season: Int, episode: Int): String? =
    withContext(Dispatchers.IO) {
      findCachedEpisodeTitle(showTitle, season, episode)?.let { return@withContext it }
      if (showTitle.isBlank()) return@withContext null
      ensureCacheLoaded()

      val normalized = normalizeKey(showTitle)
      val directKey = seriesKeyFor(normalized)
      val cachedEntry = memoryCache.entries.firstOrNull { (key, cached) ->
        key == directKey ||
          normalizeKey(cached.title) == normalized ||
          (cached.customTitle != null && normalizeKey(cached.customTitle) == normalized)
      }

      val resolvedTmdbId = cachedEntry?.value?.tmdbId ?: runCatching {
        wyzieRepository.searchMedia(showTitle).getOrNull()
          ?.firstOrNull { it.mediaType == "tv" }
          ?.id
      }.getOrNull() ?: return@withContext null

      val episodes = runCatching {
        wyzieRepository.getSeasonEpisodes(
          id = resolvedTmdbId,
          season = season,
        ).getOrNull()
      }.getOrNull() ?: return@withContext null

      val fetchedTitles = mutableMapOf<String, String>()
      var matchedName: String? = null
      episodes.forEach { ep ->
        val name = ep.name?.takeIf { it.isNotBlank() } ?: return@forEach
        val stdKey = "S${season}E${ep.episode_number}"
        val padKey = "S${season.toString().padStart(2, '0')}E${ep.episode_number.toString().padStart(2, '0')}"
        fetchedTitles[stdKey] = name
        fetchedTitles[padKey] = name
        if (ep.episode_number == episode) {
          matchedName = name
        }
      }

      if (cachedEntry != null && fetchedTitles.isNotEmpty()) {
        val mergedTitles = cachedEntry.value.episodeTitles + fetchedTitles
        memoryCache[cachedEntry.key] = cachedEntry.value.copy(episodeTitles = mergedTitles)
        persistCache()
      }
      matchedName
    }

  /**
   * Returns search candidates (movies first, then series) so the user can manually fix a match for movies.
   */
  suspend fun searchMovieMatches(title: String): List<WyzieTmdbResult> = withContext(Dispatchers.IO) {
    val results = wyzieRepository.searchMedia(title).getOrNull() ?: emptyList()
    results.sortedBy { it.mediaType != "movie" }
  }

  /**
   * Forgets the cached metadata (including any manual match) for a movie so the next
   * enrichment runs automatic detection again. Called when the movie file is deleted.
   */
  suspend fun clearMovieMetadata(movieTitle: String, originalTitle: String? = null) {
    ensureCacheLoaded()
    val baseKeys = buildSet {
      add(movieKeyFor(movieTitle))
      originalTitle?.takeIf { it.isNotBlank() }?.let { add(movieKeyFor(it)) }
    }
    val normalizedTitles = buildSet {
      normalizeKey(movieTitle).takeIf { it.isNotBlank() }?.let(::add)
      originalTitle?.let(::normalizeKey)?.takeIf { it.isNotBlank() }?.let(::add)
    }
    var changed = false
    val removedEntries = mutableListOf<CachedMediaMetadata>()
    val iterator = memoryCache.entries.iterator()
    while (iterator.hasNext()) {
      val (key, value) = iterator.next()
      if (!key.startsWith(MOVIE_KEY_PREFIX)) continue
      val matchesKey = baseKeys.any { base -> key == base || key.startsWith("$base@") }
      val matchesTitle = normalizedTitles.isNotEmpty() && normalizeKey(value.title) in normalizedTitles
      if (matchesKey || matchesTitle) {
        removedEntries.add(value)
        iterator.remove()
        changed = true
      }
    }
    if (changed) {
      withContext(Dispatchers.IO) { removedEntries.forEach(::deleteArtwork) }
      persistCache()
    }
  }

  suspend fun enrichMovie(
    movie: LocalMovie,
    forceRefresh: Boolean = false,
    preferred: WyzieTmdbResult? = null,
  ): LocalMovie =
    withContext(Dispatchers.IO) {
      ensureCacheLoaded()
      val rawMovieTitle = movie.originalTitle ?: movie.title
      val rawMovieYear = movie.originalYear ?: movie.year
      val cacheKey = movieKeyFor(rawMovieTitle, rawMovieYear)
      val legacyKey = movieKeyFor(rawMovieTitle)
      var cached = memoryCache[cacheKey]

      // v2 stored one title-only entry per movie. If that entry was a manual
      // pick or custom override, move it to the year-qualified key so it keeps
      // winning without leaking to a same-name film from another year.
      if (cached == null && legacyKey != cacheKey) {
        val legacy = memoryCache.remove(legacyKey)
        if (legacy?.manuallySelected == true || legacy?.hasCustomOverrides == true) {
          memoryCache[cacheKey] = legacy
          persistCache()
          cached = legacy
        }
      }

      // Cached entries are reused indefinitely (no TTL, no re-scrape on app
      // open). Only forceRefresh, a manual match pick, or deletion evicts.

      if (cached != null && preferred == null && !forceRefresh) {
        val needsRatingBackfill = cached.tmdbId != null &&
          (cached.rating == null || cached.contentRating == null) &&
          attemptedRatingBackfills.add(cacheKey)
        val resolved = if (needsRatingBackfill) backfillMovieRating(cacheKey, cached) else cached
        return@withContext applyMetadataToMovie(movie, resolved)
      }

      try {
        var match = preferred
        var manualOverride = match != null
        if (match == null && cached?.manuallySelected == true && cached.tmdbId != null) {
          match = WyzieTmdbResult(id = cached.tmdbId, mediaType = "movie", title = cached.title)
          manualOverride = true
        }
        if (match == null) {
          val searchResults = wyzieRepository.searchMedia(rawMovieTitle).getOrNull() ?: emptyList()
          match = WyzieMediaMatcher.pickBest(searchResults, "movie", rawMovieTitle, rawMovieYear)
        }

        if (match != null) {
          val poster = match.poster?.let { formatImageUrl(it, posterBase) }
          val backdrop = match.backdrop?.let { formatImageUrl(it, backdropBase) }
          val overview = match.overview
          val year = match.releaseYear ?: rawMovieYear
          val tmdbDetails = wyzieRepository.getTmdbDetails(match.id, isTv = false)
          val rating = tmdbDetails.rating ?: match.voteAverage?.takeIf { it > 0f }
          val contentRating = tmdbDetails.contentRating
          val contentRatingDescriptors = tmdbDetails.contentRatingDescriptors

          val sameMatch = cached?.tmdbId != null && cached.tmdbId == match.id
          val preservedDetailPoster = if (sameMatch) cached?.detailPosterUrl else null
          val preservedLogo = if (sameMatch) cached?.logoUrl else null
          val resolvedLogo = preservedLogo ?: runCatching {
            wyzieRepository.getTitleLogo(
              title = match.title.ifBlank { rawMovieTitle },
              year = year,
              isTv = false,
              tmdbId = match.id,
            )
          }.getOrNull()

          val cachedMetadata = CachedMediaMetadata(
            tmdbId = match.id,
            title = match.title.ifBlank { rawMovieTitle },
            posterUrl = poster,
            backdropUrl = backdrop,
            detailPosterUrl = preservedDetailPoster,
            logoUrl = resolvedLogo,
            rating = rating,
            contentRating = contentRating,
            contentRatingDescriptors = contentRatingDescriptors,
            overview = overview,
            year = year,
            manuallySelected = manualOverride,
            customTitle = cached?.customTitle,
            customYear = cached?.customYear,
            customPosterPath = cached?.customPosterPath,
          )

          val mergedMetadata = if (manualOverride) {
            cachedMetadata.copy(
              posterUrl = poster ?: cached?.posterUrl,
              backdropUrl = backdrop ?: cached?.backdropUrl,
              detailPosterUrl = preservedDetailPoster ?: cached?.detailPosterUrl,
              logoUrl = resolvedLogo ?: cached?.logoUrl,
              overview = overview ?: cached?.overview,
              rating = rating ?: cached?.rating,
              contentRating = contentRating ?: cached?.contentRating,
              contentRatingDescriptors = contentRatingDescriptors.ifEmpty { cached?.contentRatingDescriptors.orEmpty() },
            )
          } else {
            cachedMetadata
          }

          memoryCache[cacheKey] = mergedMetadata
          if (legacyKey != cacheKey) {
            memoryCache.remove(legacyKey)
          }
          deleteReplacedArtwork(cached, mergedMetadata)
          persistCache()
          cacheArtworkToDisk(mergedMetadata.posterUrl, mergedMetadata.backdropUrl, mergedMetadata.logoUrl)

          return@withContext applyMetadataToMovie(movie, mergedMetadata)
        }
      } catch (e: Exception) {
        Log.w(TAG, "Error fetching metadata for movie: ${movie.title}", e)
      }

      // A failed forced refresh must not blank a cover that is already cached.
      cached?.let { applyMetadataToMovie(movie, it) } ?: movie
    }

  /**
   * Applies an already-resolved cached entry without touching the network.
   *
   * Grids call this before [enrichMovie] so a movie that was enriched on a
   * previous run renders its stored cover immediately instead of briefly
   * falling back to a video thumbnail (and looking like it was re-fetched).
   */
  suspend fun applyCachedMovie(movie: LocalMovie): LocalMovie = withContext(Dispatchers.IO) {
    ensureCacheLoaded()
    val rawMovieTitle = movie.originalTitle ?: movie.title
    val rawMovieYear = movie.originalYear ?: movie.year
    val cacheKey = movieKeyFor(rawMovieTitle, rawMovieYear)
    val cached = memoryCache[cacheKey]
      ?: memoryCache[movieKeyFor(rawMovieTitle)]?.takeIf { it.manuallySelected || it.hasCustomOverrides }
      ?: return@withContext movie
    applyMetadataToMovie(movie, cached)
  }

  suspend fun applyCachedSeries(series: LocalSeries): LocalSeries = withContext(Dispatchers.IO) {
    ensureCacheLoaded()
    val cached = memoryCache[seriesKeyFor(series.id)] ?: return@withContext series
    applyMetadataToSeries(series, cached)
  }

  suspend fun getCachedMovieMetadata(movie: LocalMovie): CachedMediaMetadata? = withContext(Dispatchers.IO) {
    ensureCacheLoaded()
    val rawMovieTitle = movie.originalTitle ?: movie.title
    val rawMovieYear = movie.originalYear ?: movie.year
    memoryCache[movieKeyFor(rawMovieTitle, rawMovieYear)]
      ?: memoryCache[movieKeyFor(rawMovieTitle)]
  }

  suspend fun getCachedSeriesMetadata(seriesId: String): CachedMediaMetadata? = withContext(Dispatchers.IO) {
    ensureCacheLoaded()
    memoryCache[seriesKeyFor(seriesId)]
  }

  suspend fun updateMovieOverrides(
    movie: LocalMovie,
    customTitle: String?,
    customYear: String?,
    customPosterPath: String?,
  ): LocalMovie = withContext(Dispatchers.IO) {
    ensureCacheLoaded()
    val rawMovieTitle = movie.originalTitle ?: movie.title
    val rawMovieYear = movie.originalYear ?: movie.year
    val cacheKey = movieKeyFor(rawMovieTitle, rawMovieYear)
    val legacyKey = movieKeyFor(rawMovieTitle)
    val cached = memoryCache[cacheKey] ?: memoryCache[legacyKey]

    val cleanCustomTitle = customTitle?.trim()?.takeIf { it.isNotBlank() }
    val cleanCustomYear = customYear?.trim()?.takeIf { it.isNotBlank() }
    val cleanCustomPosterPath = customPosterPath?.trim()?.takeIf { it.isNotBlank() }

    val updated = cached?.copy(
      customTitle = cleanCustomTitle,
      customYear = cleanCustomYear,
      customPosterPath = cleanCustomPosterPath,
    ) ?: CachedMediaMetadata(
      title = rawMovieTitle,
      year = rawMovieYear,
      customTitle = cleanCustomTitle,
      customYear = cleanCustomYear,
      customPosterPath = cleanCustomPosterPath,
    )

    deleteReplacedArtwork(cached, updated)

    if (!updated.hasCustomOverrides && updated.tmdbId == null && updated.posterUrl == null) {
      memoryCache.remove(cacheKey)
      if (legacyKey != cacheKey) memoryCache.remove(legacyKey)
    } else {
      memoryCache[cacheKey] = updated
      if (legacyKey != cacheKey) memoryCache.remove(legacyKey)
    }

    persistCache()
    applyMetadataToMovie(movie, updated)
  }

  suspend fun resetMovieOverrides(movie: LocalMovie): LocalMovie =
    updateMovieOverrides(movie, customTitle = null, customYear = null, customPosterPath = null)

  suspend fun updateSeriesOverrides(
    series: LocalSeries,
    customTitle: String?,
    customYear: String?,
    customPosterPath: String?,
  ): LocalSeries = withContext(Dispatchers.IO) {
    ensureCacheLoaded()
    val cacheKey = seriesKeyFor(series.id)
    val cached = memoryCache[cacheKey]

    val cleanCustomTitle = customTitle?.trim()?.takeIf { it.isNotBlank() }
    val cleanCustomYear = customYear?.trim()?.takeIf { it.isNotBlank() }
    val cleanCustomPosterPath = customPosterPath?.trim()?.takeIf { it.isNotBlank() }

    val updated = cached?.copy(
      customTitle = cleanCustomTitle,
      customYear = cleanCustomYear,
      customPosterPath = cleanCustomPosterPath,
    ) ?: CachedMediaMetadata(
      title = series.originalTitle ?: series.title,
      year = series.originalYear ?: series.year,
      customTitle = cleanCustomTitle,
      customYear = cleanCustomYear,
      customPosterPath = cleanCustomPosterPath,
    )

    deleteReplacedArtwork(cached, updated)

    if (!updated.hasCustomOverrides && updated.tmdbId == null && updated.posterUrl == null) {
      memoryCache.remove(cacheKey)
    } else {
      memoryCache[cacheKey] = updated
    }

    persistCache()
    applyMetadataToSeries(series, updated)
  }

  suspend fun resetSeriesOverrides(series: LocalSeries): LocalSeries =
    updateSeriesOverrides(series, customTitle = null, customYear = null, customPosterPath = null)

  private fun applyMetadataToMovie(movie: LocalMovie, metadata: CachedMediaMetadata): LocalMovie {
    val origTitle = movie.originalTitle ?: movie.title
    val origYear = movie.originalYear ?: movie.year

    val resolvedTitle = metadata.customTitle?.trim()?.takeIf { it.isNotBlank() }
      ?: metadata.title.trim().takeIf { it.isNotBlank() }
      ?: origTitle

    val resolvedYear = metadata.customYear?.trim()?.takeIf { it.isNotBlank() }
      ?: metadata.year?.trim()?.takeIf { it.isNotBlank() }
      ?: origYear

    val resolvedPoster = metadata.customPosterPath?.trim()?.takeIf { it.isNotBlank() }
      ?: metadata.posterUrl?.trim()?.takeIf { it.isNotBlank() }
      ?: movie.posterUrl

    return movie.copy(
      title = resolvedTitle,
      year = resolvedYear,
      posterUrl = resolvedPoster,
      backdropUrl = metadata.backdropUrl ?: movie.backdropUrl,
      detailPosterUrl = metadata.detailPosterUrl ?: movie.detailPosterUrl,
      logoUrl = metadata.logoUrl ?: movie.logoUrl,
      rating = metadata.rating ?: movie.rating,
      contentRating = metadata.contentRating ?: movie.contentRating,
      contentRatingDescriptors = metadata.contentRatingDescriptors.ifEmpty { movie.contentRatingDescriptors },
      overview = metadata.overview ?: movie.overview,
      genres = if (metadata.genres.isNotEmpty()) metadata.genres else movie.genres,
      tmdbId = metadata.tmdbId ?: movie.tmdbId,
      originalTitle = origTitle,
      originalYear = origYear,
    )
  }

  private fun applyMetadataToSeries(series: LocalSeries, metadata: CachedMediaMetadata): LocalSeries {
    val origTitle = series.originalTitle ?: series.title
    val origYear = series.originalYear ?: series.year

    val resolvedTitle = metadata.customTitle?.trim()?.takeIf { it.isNotBlank() }
      ?: metadata.title.trim().takeIf { it.isNotBlank() }
      ?: origTitle

    val resolvedYear = metadata.customYear?.trim()?.takeIf { it.isNotBlank() }
      ?: metadata.year?.trim()?.takeIf { it.isNotBlank() }
      ?: origYear

    val resolvedPoster = metadata.customPosterPath?.trim()?.takeIf { it.isNotBlank() }
      ?: metadata.posterUrl?.trim()?.takeIf { it.isNotBlank() }
      ?: series.posterUrl

    val enrichedSeasons = series.seasons.mapValues { (seasonNum, episodes) ->
      episodes.map { ep ->
        val epKey = "S${seasonNum}E${ep.episodeNumber}"
        val epKeyPadded = "S${seasonNum.toString().padStart(2, '0')}E${ep.episodeNumber.toString().padStart(2, '0')}"
        ep.copy(
          episodeTitle = metadata.episodeTitles[epKey] ?: metadata.episodeTitles[epKeyPadded] ?: ep.episodeTitle,
          stillUrl = metadata.episodeStills[epKey] ?: metadata.episodeStills[epKeyPadded] ?: ep.stillUrl,
          overview = metadata.episodeOverviews[epKey] ?: metadata.episodeOverviews[epKeyPadded] ?: ep.overview,
          rating = metadata.episodeRatings[epKey] ?: metadata.episodeRatings[epKeyPadded] ?: ep.rating,
        )
      }
    }

    val allEnrichedEpisodes = enrichedSeasons.values.flatten()
    val lastWatched = allEnrichedEpisodes.find { it.video.id == series.lastWatchedEpisode?.video?.id }
    val nextToWatch = allEnrichedEpisodes.find { it.video.id == series.nextEpisodeToWatch?.video?.id }

    return series.copy(
      title = resolvedTitle,
      year = resolvedYear,
      posterUrl = resolvedPoster,
      backdropUrl = metadata.backdropUrl ?: series.backdropUrl,
      detailPosterUrl = metadata.detailPosterUrl ?: series.detailPosterUrl,
      logoUrl = metadata.logoUrl ?: series.logoUrl,
      rating = metadata.rating ?: series.rating,
      contentRating = metadata.contentRating ?: series.contentRating,
      contentRatingDescriptors = metadata.contentRatingDescriptors.ifEmpty { series.contentRatingDescriptors },
      overview = metadata.overview ?: series.overview,
      genres = if (metadata.genres.isNotEmpty()) metadata.genres else series.genres,
      tmdbId = metadata.tmdbId ?: series.tmdbId,
      seasons = enrichedSeasons,
      lastWatchedEpisode = lastWatched ?: series.lastWatchedEpisode,
      nextEpisodeToWatch = nextToWatch ?: series.nextEpisodeToWatch,
      originalTitle = origTitle,
      originalYear = origYear,
    )
  }

  private suspend fun backfillSeriesRatings(
    series: LocalSeries,
    cacheKey: String,
    cached: CachedMediaMetadata,
  ): CachedMediaMetadata {
    val tmdbId = cached.tmdbId ?: return cached
    val details = if (cached.rating == null || cached.contentRating == null) {
      wyzieRepository.getTmdbDetails(tmdbId, isTv = true)
    } else {
      null
    }
    val newRating = cached.rating ?: details?.rating
    val newContentRating = cached.contentRating ?: details?.contentRating
    val newDescriptors = cached.contentRatingDescriptors.ifEmpty { details?.contentRatingDescriptors.orEmpty() }
    val newEpisodeRatings = if (series.seasons.isNotEmpty() && cached.episodeRatings.isEmpty()) {
      val fetched = mutableMapOf<String, Float>()
      series.seasons.keys.forEach { seasonNum ->
        runCatching {
          val episodes = wyzieRepository.getSeasonEpisodes(tmdbId, seasonNum).getOrNull() ?: emptyList()
          episodes.forEach { ep ->
            ep.vote_average?.takeIf { it > 0f }?.let { score ->
              fetched["S${seasonNum}E${ep.episode_number}"] = score
              fetched["S${seasonNum.toString().padStart(2, '0')}E${ep.episode_number.toString().padStart(2, '0')}"] = score
            }
          }
        }
      }
      fetched
    } else {
      cached.episodeRatings
    }

    if (
      newRating == cached.rating &&
      newContentRating == cached.contentRating &&
      newDescriptors == cached.contentRatingDescriptors &&
      newEpisodeRatings == cached.episodeRatings
    ) {
      return cached
    }

    val updated = cached.copy(
      rating = newRating,
      contentRating = newContentRating,
      contentRatingDescriptors = newDescriptors,
      episodeRatings = newEpisodeRatings,
    )
    memoryCache[cacheKey] = updated
    persistCache()
    return updated
  }

  private suspend fun backfillMovieRating(
    cacheKey: String,
    cached: CachedMediaMetadata,
  ): CachedMediaMetadata {
    val tmdbId = cached.tmdbId ?: return cached
    val details = wyzieRepository.getTmdbDetails(tmdbId, isTv = false)
    val newRating = cached.rating ?: details.rating
    val newContentRating = cached.contentRating ?: details.contentRating
    val newDescriptors = cached.contentRatingDescriptors.ifEmpty { details.contentRatingDescriptors }
    if (
      newRating == cached.rating &&
      newContentRating == cached.contentRating &&
      newDescriptors == cached.contentRatingDescriptors
    ) return cached
    val updated = cached.copy(
      rating = newRating,
      contentRating = newContentRating,
      contentRatingDescriptors = newDescriptors,
    )
    memoryCache[cacheKey] = updated
    persistCache()
    return updated
  }

  /**
   * Local-cache-only content rating + descriptors lookup for the player start-of-playback badge.
   */
  suspend fun findCachedContentRatingInfo(
    title: String,
    year: String? = null,
    isTv: Boolean,
  ): ContentRatingInfo? = withContext(Dispatchers.IO) {
    ensureCacheLoaded()
    if (title.isBlank()) return@withContext null
    val normalized = normalizeKey(title)
    val direct = if (isTv) {
      memoryCache[seriesKeyFor(normalized)]
    } else {
      memoryCache[movieKeyFor(title, year)] ?: memoryCache[movieKeyFor(title)]
    }
    direct?.contentRating?.takeIf { it.isNotBlank() }?.let {
      return@withContext ContentRatingInfo(rating = it, descriptors = direct.contentRatingDescriptors)
    }

    memoryCache.entries.firstNotNullOfOrNull { (key, cached) ->
      val typeMatches = if (isTv) key.startsWith(SERIES_KEY_PREFIX) else key.startsWith(MOVIE_KEY_PREFIX)
      if (!typeMatches) return@firstNotNullOfOrNull null
      val matchesTitle = normalizeKey(cached.title) == normalized ||
        (cached.customTitle != null && normalizeKey(cached.customTitle) == normalized)
      if (!matchesTitle) return@firstNotNullOfOrNull null
      cached.contentRating?.takeIf { it.isNotBlank() }?.let {
        ContentRatingInfo(rating = it, descriptors = cached.contentRatingDescriptors)
      }
    }
  }

  /**
   * Fetches the maturity/content rating + optional descriptors for a movie or series.
   */
  suspend fun fetchContentRatingInfo(
    title: String,
    year: String? = null,
    isTv: Boolean,
  ): ContentRatingInfo? = withContext(Dispatchers.IO) {
    findCachedContentRatingInfo(title, year, isTv)?.let { return@withContext it }
    if (title.isBlank()) return@withContext null
    ensureCacheLoaded()

    val normalized = normalizeKey(title)
    val cachedEntry = if (isTv) {
      memoryCache.entries.firstOrNull { (key, cached) ->
        key == seriesKeyFor(normalized) ||
          (key.startsWith(SERIES_KEY_PREFIX) && (normalizeKey(cached.title) == normalized ||
            (cached.customTitle != null && normalizeKey(cached.customTitle) == normalized)))
      }
    } else {
      val exactKey = movieKeyFor(title, year)
      val baseKey = movieKeyFor(title)
      memoryCache.entries.firstOrNull { (key, cached) ->
        key == exactKey || key == baseKey ||
          (key.startsWith(MOVIE_KEY_PREFIX) && (normalizeKey(cached.title) == normalized ||
            (cached.customTitle != null && normalizeKey(cached.customTitle) == normalized)))
      }
    }

    val tmdbId = cachedEntry?.value?.tmdbId ?: run {
      val expectedType = if (isTv) "tv" else "movie"
      val results = wyzieRepository.searchMedia(title).getOrNull() ?: return@withContext null
      WyzieMediaMatcher.pickBest(results, expectedType, title, year)?.id
    } ?: return@withContext null

    val details = wyzieRepository.getTmdbDetails(tmdbId, isTv = isTv)
    val rating = details.contentRating?.takeIf { it.isNotBlank() } ?: return@withContext null
    if (cachedEntry != null) {
      memoryCache[cachedEntry.key] = cachedEntry.value.copy(
        rating = cachedEntry.value.rating ?: details.rating,
        contentRating = rating,
        contentRatingDescriptors = cachedEntry.value.contentRatingDescriptors.ifEmpty { details.contentRatingDescriptors },
      )
      persistCache()
    }
    ContentRatingInfo(rating = rating, descriptors = details.contentRatingDescriptors)
  }

  suspend fun findCachedContentRating(
    title: String,
    year: String? = null,
    isTv: Boolean,
  ): String? = findCachedContentRatingInfo(title, year, isTv)?.rating

  suspend fun fetchContentRating(
    title: String,
    year: String? = null,
    isTv: Boolean,
  ): String? = fetchContentRatingInfo(title, year, isTv)?.rating

  /**
   * Fetches and caches an alternate portrait poster for phone/portrait detail heroes
   * so the detail screen displays a different poster than the Titles/Speed Binge grid.
   */
  suspend fun fetchAlternateDetailPoster(
    title: String,
    year: String? = null,
    isTv: Boolean,
    tmdbId: Int?,
    currentPosterUrl: String?,
    seriesId: String? = null,
  ): String? {
    ensureCacheLoaded()
    val existing = findCachedEntry(title, year, isTv, tmdbId, seriesId)
    existing?.value?.detailPosterUrl?.takeIf { it.isNotBlank() }?.let { cachedUrl ->
      artworkStore.cacheToDisk(cachedUrl)
      return cachedUrl
    }

    val targetKey = existing?.key
      ?: if (isTv && !seriesId.isNullOrBlank()) seriesKeyFor(seriesId)
      else if (isTv) "series_${normalizeKey(title)}"
      else movieKeyFor(title, year)

    val lock = detailPosterFetchLocks.computeIfAbsent(targetKey) { Mutex() }
    return lock.withLock {
      val rechecked = findCachedEntry(title, year, isTv, tmdbId, seriesId)
      rechecked?.value?.detailPosterUrl?.takeIf { it.isNotBlank() }?.let { cachedUrl ->
        artworkStore.cacheToDisk(cachedUrl)
        return@withLock cachedUrl
      }

      val fetched = wyzieRepository.getAlternatePortraitPoster(
        tmdbId = tmdbId ?: rechecked?.value?.tmdbId,
        title = title,
        isTv = isTv,
        currentPosterUrl = currentPosterUrl ?: rechecked?.value?.posterUrl,
      ) ?: return@withLock null

      val formatted = formatImageUrl(fetched, posterBase)
      val writeKey = rechecked?.key ?: targetKey
      val updated = rechecked?.value?.copy(detailPosterUrl = formatted)
        ?: CachedMediaMetadata(
          tmdbId = tmdbId,
          title = title,
          year = year,
          detailPosterUrl = formatted,
        )
      memoryCache[writeKey] = updated
      persistCache()
      artworkStore.cacheToDisk(formatted)
      formatted
    }
  }

  /**
   * Fetches and caches the official transparent title logo (clearlogo) URL for a movie or series,
   * persisting both the URL in metadata cache and the image bytes in app storage.
   */
  suspend fun fetchTitleLogo(
    title: String,
    year: String? = null,
    isTv: Boolean,
    tmdbId: Int?,
    seriesId: String? = null,
  ): String? {
    ensureCacheLoaded()
    val existing = findCachedEntry(title, year, isTv, tmdbId, seriesId)
    existing?.value?.logoUrl?.takeIf { it.isNotBlank() }?.let { cachedLogo ->
      artworkStore.cacheToDisk(cachedLogo)
      return cachedLogo
    }

    val targetKey = existing?.key
      ?: if (isTv && !seriesId.isNullOrBlank()) seriesKeyFor(seriesId)
      else if (isTv) "series_${normalizeKey(title)}"
      else movieKeyFor(title, year)

    val lock = logoFetchLocks.computeIfAbsent(targetKey) { Mutex() }
    return lock.withLock {
      val rechecked = findCachedEntry(title, year, isTv, tmdbId, seriesId)
      rechecked?.value?.logoUrl?.takeIf { it.isNotBlank() }?.let { cachedLogo ->
        artworkStore.cacheToDisk(cachedLogo)
        return@withLock cachedLogo
      }

      val logo = wyzieRepository.getTitleLogo(
        title = title,
        year = year,
        isTv = isTv,
        tmdbId = tmdbId ?: rechecked?.value?.tmdbId,
      ) ?: return@withLock null

      val writeKey = rechecked?.key ?: targetKey
      val updated = rechecked?.value?.copy(logoUrl = logo)
        ?: CachedMediaMetadata(
          tmdbId = tmdbId,
          title = title,
          year = year,
          logoUrl = logo,
        )
      memoryCache[writeKey] = updated
      persistCache()
      artworkStore.cacheToDisk(logo)
      logo
    }
  }

  internal fun formatImageUrl(pathOrUrl: String, baseUrl: String): String =
    Companion.formatImageUrl(pathOrUrl, baseUrl, isTablet)
}
