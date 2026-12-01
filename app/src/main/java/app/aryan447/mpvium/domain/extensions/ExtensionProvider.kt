package app.aryan447.mpvium.domain.extensions

/**
 * Abstraction for third-party extension protocols (e.g. Stremio add-ons).
 */
interface ExtensionProvider {
  val providerType: ExtensionProviderType

  /** Fetch and parse an extension manifest from [manifestUrl]. */
  suspend fun fetchManifest(manifestUrl: String): Result<InstalledExtension>

  /** Fetch catalog items for [catalog] with optional [search], [genre], and [skip] pagination. */
  suspend fun fetchCatalog(
    extension: InstalledExtension,
    catalog: ExtensionCatalog,
    skip: Int = 0,
    search: String? = null,
    genre: String? = null,
  ): Result<List<ExtensionMediaItem>>

  /** Fetch detailed metadata for [type] and [mediaId]. */
  suspend fun fetchMeta(
    extension: InstalledExtension,
    type: String,
    mediaId: String,
  ): Result<ExtensionMediaDetail>

  /** Fetch available streams for [type] and [mediaId]. */
  suspend fun fetchStreams(
    extension: InstalledExtension,
    type: String,
    mediaId: String,
  ): Result<List<ExtensionStream>>
}

/**
 * Pluggable resolver that turns an [ExtensionStream] into playable parameters or an explicit
 * unsupported result. Additional providers (e.g. debrid resolvers) can implement this later
 * without changing UI or libmpv integration.
 */
interface StreamResolver {
  fun canResolve(stream: ExtensionStream): Boolean

  suspend fun resolve(
    stream: ExtensionStream,
    fallbackTitle: String,
  ): StreamResolutionResult
}
