package app.aryan447.mpvium.domain.extensions

import app.aryan447.mpvium.database.dao.ExtensionDao
import app.aryan447.mpvium.database.dao.SavedExtensionMediaDao
import app.aryan447.mpvium.database.entities.ExtensionEntity
import app.aryan447.mpvium.database.entities.SavedExtensionMediaEntity
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class ExtensionCapabilitiesPayload(
  val supportedResources: List<ExtensionResource> = emptyList(),
  val supportedTypes: List<String> = emptyList(),
  val catalogs: List<ExtensionCatalog> = emptyList(),
  val idPrefixes: List<String> = emptyList(),
)

/**
 * Coordinates extension installation, persistence, refresh, catalog/metadata queries,
 * and stream resolution across registered [ExtensionProvider] implementations.
 */
class ExtensionRepository(
  private val dao: ExtensionDao,
  private val providers: List<ExtensionProvider>,
  private val streamResolver: StreamResolver,
  private val json: Json,
  private val savedMediaDao: SavedExtensionMediaDao? = null,
) {
  private val providerByType: Map<ExtensionProviderType, ExtensionProvider> =
    providers.associateBy { it.providerType }

  fun observeExtensions(): Flow<List<InstalledExtension>> =
    dao.observeAll().map { list -> list.mapNotNull(::toDomain) }

  fun observeEnabledExtensions(): Flow<List<InstalledExtension>> =
    dao.observeEnabled().map { list -> list.mapNotNull(::toDomain) }

  suspend fun getExtension(id: String): InstalledExtension? {
    if (id == BuiltinCatalogSource.EXTENSION_ID) return BuiltinCatalogSource.extension
    return dao.getById(id)?.let(::toDomain)
  }

  suspend fun previewManifest(
    manifestUrl: String,
    providerType: ExtensionProviderType = ExtensionProviderType.STREMIO,
  ): Result<InstalledExtension> {
    val provider = providerByType[providerType]
      ?: return Result.failure(IllegalStateException("Unsupported provider: $providerType"))
    return provider.fetchManifest(manifestUrl)
  }

  suspend fun installFromUrl(
    manifestUrl: String,
    providerType: ExtensionProviderType = ExtensionProviderType.STREMIO,
  ): Result<InstalledExtension> {
    val provider = providerByType[providerType]
      ?: return Result.failure(IllegalStateException("Unsupported provider: $providerType"))
    val fetched = provider.fetchManifest(manifestUrl).getOrElse { return Result.failure(it) }
    val existing = dao.getById(fetched.id)
    val merged = fetched.copy(
      installedAt = existing?.installedAt ?: fetched.installedAt,
      enabled = existing?.enabled ?: true,
    )
    dao.upsert(toEntity(merged))
    return Result.success(merged)
  }

  suspend fun saveExtension(extension: InstalledExtension) {
    val existing = dao.getById(extension.id)
    val merged = extension.copy(
      installedAt = existing?.installedAt ?: extension.installedAt,
      enabled = existing?.enabled ?: extension.enabled,
    )
    dao.upsert(toEntity(merged))
  }

  suspend fun refreshExtension(id: String): Result<InstalledExtension> {
    val existing = dao.getById(id)?.let(::toDomain)
      ?: return Result.failure(IllegalArgumentException("Extension not found"))
    val provider = providerByType[existing.providerType]
      ?: return Result.failure(IllegalStateException("Unsupported provider: ${existing.providerType}"))
    val refreshed = provider.fetchManifest(existing.manifestUrl).getOrElse { return Result.failure(it) }
    val merged = refreshed.copy(
      installedAt = existing.installedAt,
      enabled = existing.enabled,
    )
    dao.upsert(toEntity(merged))
    return Result.success(merged)
  }

  suspend fun setEnabled(id: String, enabled: Boolean) {
    dao.setEnabled(id = id, enabled = enabled, updatedAt = System.currentTimeMillis())
  }

  suspend fun removeExtension(id: String) {
    dao.deleteById(id)
  }

  suspend fun fetchCatalog(
    extension: InstalledExtension,
    catalog: ExtensionCatalog,
    skip: Int = 0,
    search: String? = null,
    genre: String? = null,
  ): Result<List<ExtensionMediaItem>> {
    val provider = providerByType[extension.providerType]
      ?: return Result.failure(IllegalStateException("Unsupported provider: ${extension.providerType}"))
    return provider.fetchCatalog(extension, catalog, skip, search, genre)
  }

  suspend fun fetchMeta(
    extension: InstalledExtension,
    type: String,
    mediaId: String,
  ): Result<ExtensionMediaDetail> {
    val provider = providerByType[extension.providerType]
      ?: return Result.failure(IllegalStateException("Unsupported provider: ${extension.providerType}"))
    return provider.fetchMeta(extension, type, mediaId)
  }

  suspend fun fetchStreams(
    extension: InstalledExtension,
    type: String,
    mediaId: String,
  ): Result<List<ExtensionStream>> {
    val provider = providerByType[extension.providerType]
      ?: return Result.failure(IllegalStateException("Unsupported provider: ${extension.providerType}"))
    return provider.fetchStreams(extension, type, mediaId)
  }

  /**
   * Queries all enabled extensions that support [ExtensionResource.STREAM] for [type]/[mediaId]
   * in parallel, returning aggregated streams and per-extension errors without failing the whole batch.
   */
  suspend fun fetchStreamsAcrossEnabled(
    type: String,
    mediaId: String,
    preferredExtensionId: String? = null,
  ): Pair<List<ExtensionStream>, List<String>> = coroutineScope {
    val enabled = dao.getAll()
      .mapNotNull(::toDomain)
      .filter { ext ->
        ext.enabled &&
          ext.supportsStream &&
          (ext.supportedTypes.isEmpty() || ext.supportedTypes.any { it.equals(type, ignoreCase = true) }) &&
          (ext.idPrefixes.isEmpty() || ext.idPrefixes.any { prefix -> mediaId.startsWith(prefix) })
      }
      .sortedByDescending { it.id == preferredExtensionId }

    val results = enabled.map { ext ->
      async {
        ext to fetchStreams(ext, type, mediaId)
      }
    }.awaitAll()

    val streams = mutableListOf<ExtensionStream>()
    val errors = mutableListOf<String>()
    for ((ext, result) in results) {
      result.onSuccess { streams.addAll(it) }
      result.onFailure { err -> errors.add("${ext.name}: ${err.message ?: "Failed to load streams"}") }
    }
    streams to errors
  }

  suspend fun resolveStream(
    stream: ExtensionStream,
    fallbackTitle: String,
  ): StreamResolutionResult = streamResolver.resolve(stream, fallbackTitle)

  fun observeSavedLibrary(): Flow<List<SavedExtensionMedia>> =
    savedMediaDao?.observeAll()?.map { list ->
      list.map { entity ->
        SavedExtensionMedia(
          extensionId = entity.extensionId,
          mediaType = entity.mediaType,
          mediaId = entity.mediaId,
          title = entity.title,
          posterUrl = entity.posterUrl,
          backdropUrl = entity.backdropUrl,
          releaseYear = entity.releaseYear,
          rating = entity.rating,
          savedAt = entity.savedAt,
        )
      }
    } ?: kotlinx.coroutines.flow.flowOf(emptyList())

  fun observeIsSavedInLibrary(
    extensionId: String,
    mediaType: String,
    mediaId: String,
  ): Flow<Boolean> =
    savedMediaDao?.observeExists(SavedExtensionMedia.compositeKey(extensionId, mediaType, mediaId))
      ?: kotlinx.coroutines.flow.flowOf(false)

  suspend fun saveToLibrary(item: SavedExtensionMedia) {
    savedMediaDao?.upsert(
      SavedExtensionMediaEntity(
        compositeKey = item.compositeKey,
        extensionId = item.extensionId,
        mediaType = item.mediaType,
        mediaId = item.mediaId,
        title = item.title,
        posterUrl = item.posterUrl,
        backdropUrl = item.backdropUrl,
        releaseYear = item.releaseYear,
        rating = item.rating,
        savedAt = item.savedAt,
      )
    )
  }

  suspend fun removeFromLibrary(
    extensionId: String,
    mediaType: String,
    mediaId: String,
  ) {
    savedMediaDao?.deleteByKey(SavedExtensionMedia.compositeKey(extensionId, mediaType, mediaId))
  }

  private fun toEntity(ext: InstalledExtension): ExtensionEntity {
    val payload = ExtensionCapabilitiesPayload(
      supportedResources = ext.supportedResources,
      supportedTypes = ext.supportedTypes,
      catalogs = ext.catalogs,
      idPrefixes = ext.idPrefixes,
    )
    return ExtensionEntity(
      id = ext.id,
      providerType = ext.providerType.name,
      manifestUrl = ext.manifestUrl,
      baseUrl = ext.baseUrl,
      name = ext.name,
      version = ext.version,
      description = ext.description,
      logoUrl = ext.logoUrl,
      backgroundUrl = ext.backgroundUrl,
      enabled = ext.enabled,
      capabilitiesJson = json.encodeToString(payload),
      installedAt = ext.installedAt,
      updatedAt = ext.updatedAt,
    )
  }

  private fun toDomain(entity: ExtensionEntity): InstalledExtension? {
    val providerType = runCatching { ExtensionProviderType.valueOf(entity.providerType) }
      .getOrNull() ?: return null
    val payload = runCatching {
      json.decodeFromString<ExtensionCapabilitiesPayload>(entity.capabilitiesJson)
    }.getOrElse { ExtensionCapabilitiesPayload() }

    return InstalledExtension(
      id = entity.id,
      providerType = providerType,
      manifestUrl = entity.manifestUrl,
      baseUrl = entity.baseUrl,
      name = entity.name,
      version = entity.version,
      description = entity.description,
      logoUrl = entity.logoUrl,
      backgroundUrl = entity.backgroundUrl,
      enabled = entity.enabled,
      supportedResources = payload.supportedResources,
      supportedTypes = payload.supportedTypes,
      catalogs = payload.catalogs,
      idPrefixes = payload.idPrefixes,
      installedAt = entity.installedAt,
      updatedAt = entity.updatedAt,
    )
  }
}
