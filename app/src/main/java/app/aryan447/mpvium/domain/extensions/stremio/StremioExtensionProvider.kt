package app.aryan447.mpvium.domain.extensions.stremio

import android.util.Log
import app.aryan447.mpvium.domain.extensions.ExtensionCatalog
import app.aryan447.mpvium.domain.extensions.ExtensionMediaDetail
import app.aryan447.mpvium.domain.extensions.ExtensionMediaItem
import app.aryan447.mpvium.domain.extensions.ExtensionProvider
import app.aryan447.mpvium.domain.extensions.ExtensionProviderType
import app.aryan447.mpvium.domain.extensions.ExtensionStream
import app.aryan447.mpvium.domain.extensions.ExtensionUrlValidator
import app.aryan447.mpvium.domain.extensions.InstalledExtension
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Stremio Add-on protocol implementation supporting manifest discovery, catalog browsing,
 * metadata retrieval, and stream listing.
 */
class StremioExtensionProvider(
  baseClient: OkHttpClient,
  private val json: Json,
  private val networkSafetyCheck: suspend (HttpUrl) -> Result<HttpUrl> = ExtensionUrlValidator::validateNetworkSafety,
) : ExtensionProvider {

  override val providerType: ExtensionProviderType = ExtensionProviderType.STREMIO

  private val safeClient: OkHttpClient = baseClient.newBuilder()
    .addNetworkInterceptor(SsrfProtectionInterceptor())
    .build()

  override suspend fun fetchManifest(manifestUrl: String): Result<InstalledExtension> {
    val parsed = ExtensionUrlValidator.normalizeAndValidateManifestUrl(manifestUrl)
      .getOrElse { return Result.failure(it) }

    val resolvedManifestUrl = if (parsed.pathSegments.lastOrNull() == "manifest.json") {
      parsed
    } else {
      parsed.newBuilder().addPathSegment("manifest.json").build()
    }

    return executeGetJson(resolvedManifestUrl).mapCatching { body ->
      val dto = json.decodeFromString<StremioManifestDto>(body)
      StremioMapper.toInstalledExtension(dto, resolvedManifestUrl).getOrThrow()
    }
  }

  override suspend fun fetchCatalog(
    extension: InstalledExtension,
    catalog: ExtensionCatalog,
    skip: Int,
    search: String?,
    genre: String?,
  ): Result<List<ExtensionMediaItem>> {
    val extraParts = buildList {
      if (!search.isNullOrBlank()) add("search=${encodeExtraValue(search.trim())}")
      if (!genre.isNullOrBlank()) add("genre=${encodeExtraValue(genre.trim())}")
      if (skip > 0) add("skip=$skip")
    }

    val url = buildResourceUrl(
      baseUrl = extension.baseUrl,
      resource = "catalog",
      type = catalog.type,
      id = catalog.id,
      extra = extraParts.takeIf { it.isNotEmpty() }?.joinToString("&"),
    ) ?: return Result.failure(IllegalArgumentException("Invalid catalog URL"))

    return executeGetJson(url).mapCatching { body ->
      val dto = json.decodeFromString<StremioCatalogResponseDto>(body)
      dto.metas.mapNotNull { StremioMapper.toMediaItem(it) }
    }
  }

  override suspend fun fetchMeta(
    extension: InstalledExtension,
    type: String,
    mediaId: String,
  ): Result<ExtensionMediaDetail> {
    val url = buildResourceUrl(
      baseUrl = extension.baseUrl,
      resource = "meta",
      type = type,
      id = mediaId,
    ) ?: return Result.failure(IllegalArgumentException("Invalid meta URL"))

    return executeGetJson(url).mapCatching { body ->
      val dto = json.decodeFromString<StremioMetaResponseDto>(body)
      val meta = dto.meta ?: throw IllegalStateException("Add-on returned empty metadata")
      StremioMapper.toMediaDetail(meta)
        ?: throw IllegalStateException("Add-on returned malformed metadata")
    }
  }

  override suspend fun fetchStreams(
    extension: InstalledExtension,
    type: String,
    mediaId: String,
  ): Result<List<ExtensionStream>> {
    val url = buildResourceUrl(
      baseUrl = extension.baseUrl,
      resource = "stream",
      type = type,
      id = mediaId,
    ) ?: return Result.failure(IllegalArgumentException("Invalid stream URL"))

    return executeGetJson(url).mapCatching { body ->
      val dto = json.decodeFromString<StremioStreamResponseDto>(body)
      dto.streams.map { StremioMapper.toExtensionStream(it, extension.id, extension.name) }
    }
  }

  internal fun buildResourceUrl(
    baseUrl: String,
    resource: String,
    type: String,
    id: String,
    extra: String? = null,
  ): HttpUrl? {
    val parsedBase = baseUrl.trimEnd('/').toHttpUrlOrNull() ?: return null
    if (!ExtensionUrlValidator.isSyntacticallySafeHttpUrl(parsedBase)) return null

    val builder = parsedBase.newBuilder()
      .addPathSegment(resource)
      .addPathSegment(type)

    if (extra.isNullOrBlank()) {
      builder.addPathSegment("$id.json")
    } else {
      builder.addPathSegment(id)
      builder.addEncodedPathSegment("$extra.json")
    }

    return builder.build()
  }

  private fun encodeExtraValue(value: String): String =
    java.net.URLEncoder.encode(value, Charsets.UTF_8.name()).replace("+", "%20")

  private suspend fun executeGetJson(url: HttpUrl): Result<String> {
    networkSafetyCheck(url).getOrElse {
      return Result.failure(it)
    }

    val request = Request.Builder()
      .url(url)
      .header("Accept", "application/json")
      .get()
      .build()

    return runCatching {
      val responseBody = executeCancellable(safeClient.newCall(request))
      responseBody
    }.onFailure { err ->
      runCatching {
        Log.w(TAG, "Request failed for ${ExtensionUrlValidator.redactForLog(url.toString())}: ${err.javaClass.simpleName}")
      }
    }
  }

  private suspend fun executeCancellable(call: Call): String =
    suspendCancellableCoroutine { cont ->
      cont.invokeOnCancellation { call.cancel() }
      call.enqueue(
        object : Callback {
          override fun onFailure(call: Call, e: IOException) {
            if (cont.isActive) cont.resumeWithException(e)
          }

          override fun onResponse(call: Call, response: Response) {
            response.use { resp ->
              if (!resp.isSuccessful) {
                if (cont.isActive) {
                  cont.resumeWithException(IOException("HTTP ${resp.code}"))
                }
                return
              }
              val body = resp.body
              val contentLength = body.contentLength()
              if (contentLength > MAX_RESPONSE_BYTES) {
                if (cont.isActive) {
                  cont.resumeWithException(IOException("Response exceeds maximum allowed size"))
                }
                return
              }
              val text = body.string()
              if (text.length > MAX_RESPONSE_BYTES) {
                if (cont.isActive) {
                  cont.resumeWithException(IOException("Response exceeds maximum allowed size"))
                }
                return
              }
              if (cont.isActive) cont.resume(text)
            }
          }
        },
      )
    }

  private class SsrfProtectionInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
      val request = chain.request()
      if (!ExtensionUrlValidator.isSyntacticallySafeHttpUrl(request.url)) {
        throw IOException("Blocked unsafe URL")
      }
      val socketAddr = chain.connection()?.route()?.socketAddress?.address
      if (socketAddr != null && ExtensionUrlValidator.isBlockedAddress(socketAddr)) {
        throw IOException("Blocked private or local network address")
      }
      return chain.proceed(request)
    }
  }

  private companion object {
    private const val TAG = "StremioProvider"
    private const val MAX_RESPONSE_BYTES = 8 * 1024 * 1024 // 8 MB
  }
}
