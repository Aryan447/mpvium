package app.aryan447.mpvium.domain.extensions.stremio

import app.aryan447.mpvium.domain.extensions.ExtensionCatalog
import app.aryan447.mpvium.domain.extensions.ExtensionCatalogExtra
import app.aryan447.mpvium.domain.extensions.ExtensionEpisode
import app.aryan447.mpvium.domain.extensions.ExtensionMediaDetail
import app.aryan447.mpvium.domain.extensions.ExtensionMediaItem
import app.aryan447.mpvium.domain.extensions.ExtensionProviderType
import app.aryan447.mpvium.domain.extensions.ExtensionResource
import app.aryan447.mpvium.domain.extensions.ExtensionStream
import app.aryan447.mpvium.domain.extensions.ExtensionSubtitle
import app.aryan447.mpvium.domain.extensions.ExtensionUrlValidator
import app.aryan447.mpvium.domain.extensions.InstalledExtension
import app.aryan447.mpvium.domain.extensions.StreamPlayability
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl

/**
 * Maps untrusted Stremio JSON DTOs into validated, provider-agnostic domain models.
 */
object StremioMapper {

  fun deriveBaseUrl(manifestUrl: HttpUrl): String {
    val segments = manifestUrl.pathSegments.toMutableList()
    if (segments.lastOrNull() == "manifest.json") {
      segments.removeAt(segments.lastIndex)
    }
    val builder = manifestUrl.newBuilder().query(null).fragment(null)
    // Rebuild path without trailing manifest.json
    val cleanSegments = segments.filter { it.isNotEmpty() }
    val base = builder.encodedPath("/" + cleanSegments.joinToString("/")).build().toString()
    return base.trimEnd('/')
  }

  fun toInstalledExtension(
    dto: StremioManifestDto,
    manifestUrl: HttpUrl,
    nowMs: Long = System.currentTimeMillis(),
    existingInstalledAt: Long? = null,
    existingEnabled: Boolean = true,
  ): Result<InstalledExtension> {
    val id = dto.id?.trim().orEmpty()
    val name = dto.name?.trim().orEmpty()
    val version = dto.version?.trim().orEmpty()
    if (id.isEmpty() || name.isEmpty() || version.isEmpty()) {
      return Result.failure(
        IllegalArgumentException("Manifest is missing required fields (id, name, or version)")
      )
    }

    val resources = mutableListOf<ExtensionResource>()
    val extraTypes = mutableSetOf<String>()
    val extraPrefixes = mutableSetOf<String>()

    for (element in dto.resources) {
      when (element) {
        is JsonPrimitive -> {
          element.contentOrNull?.let { ExtensionResource.fromWireName(it) }?.let { resources.add(it) }
        }
        is JsonObject -> {
          val resName = element["name"]?.jsonPrimitive?.contentOrNull
          resName?.let { ExtensionResource.fromWireName(it) }?.let { resources.add(it) }
          (element["types"] as? JsonArray)?.forEach { typeEl ->
            typeEl.jsonPrimitive.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }?.let { extraTypes.add(it) }
          }
          (element["idPrefixes"] as? JsonArray)?.forEach { prefixEl ->
            prefixEl.jsonPrimitive.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }?.let { extraPrefixes.add(it) }
          }
        }
        else -> Unit
      }
    }

    val catalogs = dto.catalogs.mapNotNull { cat ->
      val catId = cat.id?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
      val catType = cat.type?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
      val catName = cat.name?.trim()?.takeIf { it.isNotEmpty() } ?: catId
      val extras = cat.extra.mapNotNull { ex ->
        val exName = ex.name?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
        ExtensionCatalogExtra(
          name = exName,
          isRequired = ex.isRequired,
          options = ex.options.filter { it.isNotBlank() },
          optionsLimit = ex.optionsLimit,
        )
      }
      ExtensionCatalog(
        id = catId,
        type = catType,
        name = catName,
        extra = extras,
      )
    }

    val mergedTypes = (dto.types.map { it.trim() }.filter { it.isNotEmpty() } + extraTypes).distinct()
    val mergedPrefixes = (dto.idPrefixes.map { it.trim() }.filter { it.isNotEmpty() } + extraPrefixes).distinct()

    return Result.success(
      InstalledExtension(
        id = id,
        providerType = ExtensionProviderType.STREMIO,
        manifestUrl = manifestUrl.toString(),
        baseUrl = deriveBaseUrl(manifestUrl),
        name = name,
        version = version,
        description = dto.description?.trim().orEmpty(),
        logoUrl = dto.logo?.let { ExtensionUrlValidator.validateExternalHttpUrl(it)?.toString() },
        backgroundUrl = dto.background?.let { ExtensionUrlValidator.validateExternalHttpUrl(it)?.toString() },
        enabled = existingEnabled,
        supportedResources = resources.distinct(),
        supportedTypes = mergedTypes,
        catalogs = catalogs,
        idPrefixes = mergedPrefixes,
        installedAt = existingInstalledAt ?: nowMs,
        updatedAt = nowMs,
      )
    )
  }

  fun toMediaItem(dto: StremioMetaDto): ExtensionMediaItem? {
    val id = dto.id?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val type = dto.type?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val name = dto.name?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return ExtensionMediaItem(
      id = id,
      type = type,
      name = name,
      posterUrl = dto.poster?.let { ExtensionUrlValidator.validateExternalHttpUrl(it)?.toString() },
      backgroundUrl = dto.background?.let { ExtensionUrlValidator.validateExternalHttpUrl(it)?.toString() },
      description = dto.description?.trim()?.takeIf { it.isNotEmpty() },
      releaseInfo = dto.releaseInfo?.trim()?.takeIf { it.isNotEmpty() },
      imdbRating = dto.imdbRating?.trim()?.takeIf { it.isNotEmpty() },
      genres = dto.genres.map { it.trim() }.filter { it.isNotEmpty() },
    )
  }

  fun toMediaDetail(dto: StremioMetaDto): ExtensionMediaDetail? {
    val id = dto.id?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val type = dto.type?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val name = dto.name?.trim()?.takeIf { it.isNotEmpty() } ?: return null

    val episodes = dto.videos.mapNotNull { video ->
      val videoId = video.id?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
      val videoTitle = video.title?.trim()?.takeIf { it.isNotEmpty() }
        ?: video.name?.trim()?.takeIf { it.isNotEmpty() }
        ?: videoId
      ExtensionEpisode(
        id = videoId,
        title = videoTitle,
        season = video.season,
        episode = video.episode ?: video.number,
        overview = (video.overview ?: video.description)?.trim()?.takeIf { it.isNotEmpty() },
        thumbnailUrl = video.thumbnail?.let { ExtensionUrlValidator.validateExternalHttpUrl(it)?.toString() },
        released = video.released?.trim()?.takeIf { it.isNotEmpty() },
      )
    }

    return ExtensionMediaDetail(
      id = id,
      type = type,
      name = name,
      posterUrl = dto.poster?.let { ExtensionUrlValidator.validateExternalHttpUrl(it)?.toString() },
      backgroundUrl = dto.background?.let { ExtensionUrlValidator.validateExternalHttpUrl(it)?.toString() },
      logoUrl = dto.logo?.let { ExtensionUrlValidator.validateExternalHttpUrl(it)?.toString() },
      description = dto.description?.trim()?.takeIf { it.isNotEmpty() },
      releaseInfo = dto.releaseInfo?.trim()?.takeIf { it.isNotEmpty() },
      runtime = dto.runtime?.trim()?.takeIf { it.isNotEmpty() },
      imdbRating = dto.imdbRating?.trim()?.takeIf { it.isNotEmpty() },
      genres = dto.genres.map { it.trim() }.filter { it.isNotEmpty() },
      cast = dto.cast.map { it.trim() }.filter { it.isNotEmpty() },
      director = dto.director.map { it.trim() }.filter { it.isNotEmpty() },
      episodes = episodes,
    )
  }

  fun toExtensionStream(
    dto: StremioStreamDto,
    extensionId: String,
    extensionName: String,
  ): ExtensionStream {
    val rawUrl = dto.url?.trim()?.takeIf { it.isNotEmpty() }
    val rawInfoHash = dto.infoHash?.trim()?.takeIf { it.isNotEmpty() }
    val rawExternal = dto.externalUrl?.trim()?.takeIf { it.isNotEmpty() }
    val rawYtId = dto.ytId?.trim()?.takeIf { it.isNotEmpty() }

    val validatedHttpUrl = rawUrl?.let { ExtensionUrlValidator.validateExternalHttpUrl(it)?.toString() }

    val playability = when {
      rawInfoHash != null || (rawUrl != null && rawUrl.startsWith("magnet:", ignoreCase = true)) ->
        StreamPlayability.UNSUPPORTED_TORRENT
      validatedHttpUrl != null ->
        StreamPlayability.DIRECT_URL
      rawExternal != null || rawYtId != null ->
        StreamPlayability.UNSUPPORTED_EXTERNAL
      else ->
        StreamPlayability.INVALID
    }

    val subtitles = dto.subtitles.mapNotNull { sub ->
      val subUrl = sub.url?.let { ExtensionUrlValidator.validateExternalHttpUrl(it)?.toString() }
        ?: return@mapNotNull null
      val lang = sub.lang?.trim()?.takeIf { it.isNotEmpty() } ?: "unknown"
      ExtensionSubtitle(url = subUrl, lang = lang, id = sub.id)
    }

    val headers = dto.behaviorHints?.proxyHeaders?.request
      ?.filterKeys { it.isNotBlank() }
      ?.filterValues { it.isNotBlank() }
      .orEmpty()

    return ExtensionStream(
      extensionId = extensionId,
      extensionName = extensionName,
      name = dto.name?.trim()?.takeIf { it.isNotEmpty() } ?: extensionName,
      description = (dto.description ?: dto.title)?.trim().orEmpty(),
      url = validatedHttpUrl ?: rawUrl,
      infoHash = rawInfoHash,
      fileIdx = dto.fileIdx,
      sources = dto.sources.map { it.trim() }.filter { it.isNotEmpty() },
      externalUrl = rawExternal,
      ytId = rawYtId,
      headers = headers,
      subtitles = subtitles,
      bingeGroup = dto.behaviorHints?.bingeGroup,
      filename = dto.behaviorHints?.filename,
      playability = playability,
    )
  }
}
