package app.aryan447.mpvium.domain.extensions

import kotlinx.serialization.Serializable

/**
 * Supported extension provider backends.
 */
@Serializable
enum class ExtensionProviderType {
  STREMIO,
}

/**
 * Resource capabilities an extension can declare.
 */
@Serializable
enum class ExtensionResource(val wireName: String) {
  CATALOG("catalog"),
  META("meta"),
  STREAM("stream"),
  SUBTITLES("subtitles"),
  ADDON_CATALOG("addon_catalog"),
  ;

  companion object {
    fun fromWireName(name: String): ExtensionResource? =
      entries.firstOrNull { it.wireName.equals(name, ignoreCase = true) }
  }
}

/**
 * Extra filter parameter supported by an extension catalog (e.g., search, genre, skip).
 */
@Serializable
data class ExtensionCatalogExtra(
  val name: String,
  val isRequired: Boolean = false,
  val options: List<String> = emptyList(),
  val optionsLimit: Int? = null,
)

/**
 * Catalog definition advertised by an extension manifest.
 */
@Serializable
data class ExtensionCatalog(
  val id: String,
  val type: String,
  val name: String,
  val extra: List<ExtensionCatalogExtra> = emptyList(),
) {
  val supportsSearch: Boolean
    get() = extra.any { it.name.equals("search", ignoreCase = true) }

  val searchRequired: Boolean
    get() = extra.any { it.name.equals("search", ignoreCase = true) && it.isRequired }

  val genres: List<String>
    get() = extra.firstOrNull { it.name.equals("genre", ignoreCase = true) }?.options.orEmpty()

  val supportsSkip: Boolean
    get() = extra.any { it.name.equals("skip", ignoreCase = true) }
}

/**
 * Normalized, provider-agnostic representation of an installed extension.
 */
@Serializable
data class InstalledExtension(
  val id: String,
  val providerType: ExtensionProviderType = ExtensionProviderType.STREMIO,
  val manifestUrl: String,
  val baseUrl: String,
  val name: String,
  val version: String,
  val description: String = "",
  val logoUrl: String? = null,
  val backgroundUrl: String? = null,
  val enabled: Boolean = true,
  val supportedResources: List<ExtensionResource> = emptyList(),
  val supportedTypes: List<String> = emptyList(),
  val catalogs: List<ExtensionCatalog> = emptyList(),
  val idPrefixes: List<String> = emptyList(),
  val installedAt: Long = 0L,
  val updatedAt: Long = 0L,
) {
  val browsableCatalogs: List<ExtensionCatalog>
    get() = catalogs.filter { !it.searchRequired }

  val supportsCatalog: Boolean
    get() = ExtensionResource.CATALOG in supportedResources && catalogs.isNotEmpty()

  val supportsMeta: Boolean
    get() = ExtensionResource.META in supportedResources

  val supportsStream: Boolean
    get() = ExtensionResource.STREAM in supportedResources
}

/**
 * Lightweight media item returned from a catalog listing.
 */
data class ExtensionMediaItem(
  val id: String,
  val type: String,
  val name: String,
  val posterUrl: String? = null,
  val backgroundUrl: String? = null,
  val description: String? = null,
  val releaseInfo: String? = null,
  val imdbRating: String? = null,
  val genres: List<String> = emptyList(),
)

/**
 * Episode or video entry within a series/collection metadata response.
 */
data class ExtensionEpisode(
  val id: String,
  val title: String,
  val season: Int? = null,
  val episode: Int? = null,
  val overview: String? = null,
  val thumbnailUrl: String? = null,
  val released: String? = null,
)

/**
 * Full metadata for a movie, series, or channel.
 */
data class ExtensionMediaDetail(
  val id: String,
  val type: String,
  val name: String,
  val posterUrl: String? = null,
  val backgroundUrl: String? = null,
  val logoUrl: String? = null,
  val description: String? = null,
  val releaseInfo: String? = null,
  val runtime: String? = null,
  val imdbRating: String? = null,
  val genres: List<String> = emptyList(),
  val cast: List<String> = emptyList(),
  val director: List<String> = emptyList(),
  val episodes: List<ExtensionEpisode> = emptyList(),
)

/**
 * External subtitle track attached to a stream.
 */
data class ExtensionSubtitle(
  val url: String,
  val lang: String,
  val id: String? = null,
)

/**
 * Playability classification for a stream returned by an extension.
 */
enum class StreamPlayability {
  /** Direct HTTP/HTTPS media or playlist URL playable by libmpv. */
  DIRECT_URL,

  /** Torrent infoHash or magnet stream; not directly playable without an external stream resolver. */
  UNSUPPORTED_TORRENT,

  /** External browser/app URL or YouTube ID; not a direct media stream. */
  UNSUPPORTED_EXTERNAL,

  /** Missing, malformed, or unsafe URL. */
  INVALID,
}

/**
 * Stream option returned by an extension for a given title or episode.
 */
data class ExtensionStream(
  val extensionId: String,
  val extensionName: String,
  val name: String,
  val description: String,
  val url: String? = null,
  val infoHash: String? = null,
  val fileIdx: Int? = null,
  val sources: List<String> = emptyList(),
  val externalUrl: String? = null,
  val ytId: String? = null,
  val headers: Map<String, String> = emptyMap(),
  val subtitles: List<ExtensionSubtitle> = emptyList(),
  val bingeGroup: String? = null,
  val filename: String? = null,
  val playability: StreamPlayability,
)

/**
 * Result of resolving an [ExtensionStream] into concrete libmpv playback parameters.
 */
sealed interface StreamResolutionResult {
  data class Playable(
    val url: String,
    val title: String,
    val filename: String,
    val headers: Map<String, String> = emptyMap(),
    val subtitles: List<ExtensionSubtitle> = emptyList(),
  ) : StreamResolutionResult

  data class Unsupported(
    val playability: StreamPlayability,
    val reason: String,
  ) : StreamResolutionResult
}

/**
 * Extension movie or series saved by the user to appear in the main Library (Titles & Speed Binge).
 */
data class SavedExtensionMedia(
  val extensionId: String,
  val mediaType: String,
  val mediaId: String,
  val title: String,
  val posterUrl: String? = null,
  val backdropUrl: String? = null,
  val releaseYear: Int? = null,
  val rating: Float? = null,
  val savedAt: Long = System.currentTimeMillis(),
) {
  val isSeries: Boolean
    get() = mediaType.equals("series", ignoreCase = true)

  val compositeKey: String
    get() = compositeKey(extensionId, mediaType, mediaId)

  companion object {
    fun compositeKey(extensionId: String, mediaType: String, mediaId: String): String =
      "$extensionId::$mediaType::$mediaId"
  }
}
