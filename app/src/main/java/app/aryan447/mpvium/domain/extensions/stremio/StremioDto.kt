package app.aryan447.mpvium.domain.extensions.stremio

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class StremioManifestDto(
  val id: String? = null,
  val version: String? = null,
  val name: String? = null,
  val description: String? = null,
  val logo: String? = null,
  val background: String? = null,
  val types: List<String> = emptyList(),
  val resources: List<JsonElement> = emptyList(),
  val catalogs: List<StremioCatalogDto> = emptyList(),
  val idPrefixes: List<String> = emptyList(),
)

@Serializable
data class StremioCatalogDto(
  val type: String? = null,
  val id: String? = null,
  val name: String? = null,
  val extra: List<StremioCatalogExtraDto> = emptyList(),
)

@Serializable
data class StremioCatalogExtraDto(
  val name: String? = null,
  val isRequired: Boolean = false,
  val options: List<String> = emptyList(),
  val optionsLimit: Int? = null,
)

@Serializable
data class StremioCatalogResponseDto(
  val metas: List<StremioMetaDto> = emptyList(),
)

@Serializable
data class StremioMetaResponseDto(
  val meta: StremioMetaDto? = null,
)

@Serializable
data class StremioMetaDto(
  val id: String? = null,
  val type: String? = null,
  val name: String? = null,
  val poster: String? = null,
  val background: String? = null,
  val logo: String? = null,
  val description: String? = null,
  val releaseInfo: String? = null,
  val runtime: String? = null,
  val imdbRating: String? = null,
  val genres: List<String> = emptyList(),
  val cast: List<String> = emptyList(),
  val director: List<String> = emptyList(),
  val videos: List<StremioVideoDto> = emptyList(),
)

@Serializable
data class StremioVideoDto(
  val id: String? = null,
  val title: String? = null,
  val name: String? = null,
  val season: Int? = null,
  val episode: Int? = null,
  val number: Int? = null,
  val overview: String? = null,
  val description: String? = null,
  val thumbnail: String? = null,
  val released: String? = null,
)

@Serializable
data class StremioStreamResponseDto(
  val streams: List<StremioStreamDto> = emptyList(),
)

@Serializable
data class StremioStreamDto(
  val name: String? = null,
  val title: String? = null,
  val description: String? = null,
  val url: String? = null,
  val infoHash: String? = null,
  val fileIdx: Int? = null,
  val sources: List<String> = emptyList(),
  val externalUrl: String? = null,
  val ytId: String? = null,
  val subtitles: List<StremioSubtitleDto> = emptyList(),
  val behaviorHints: StremioBehaviorHintsDto? = null,
)

@Serializable
data class StremioSubtitleDto(
  val id: String? = null,
  val url: String? = null,
  val lang: String? = null,
)

@Serializable
data class StremioBehaviorHintsDto(
  val bingeGroup: String? = null,
  val filename: String? = null,
  val notWebReady: Boolean? = null,
  val proxyHeaders: StremioProxyHeadersDto? = null,
)

@Serializable
data class StremioProxyHeadersDto(
  val request: Map<String, String> = emptyMap(),
)
