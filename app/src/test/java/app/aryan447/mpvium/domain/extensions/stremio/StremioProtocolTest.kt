package app.aryan447.mpvium.domain.extensions.stremio

import app.aryan447.mpvium.domain.extensions.DirectUrlStreamResolver
import app.aryan447.mpvium.domain.extensions.ExtensionCatalog
import app.aryan447.mpvium.domain.extensions.ExtensionResource
import app.aryan447.mpvium.domain.extensions.StreamPlayability
import app.aryan447.mpvium.domain.extensions.StreamResolutionResult
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException

class StremioProtocolTest {

  private val json = Json {
    isLenient = true
    ignoreUnknownKeys = true
  }

  private fun providerWithResponder(
    responder: (okhttp3.Request) -> Response,
  ): StremioExtensionProvider {
    val client = OkHttpClient.Builder()
      .addInterceptor(
        Interceptor { chain -> responder(chain.request()) }
      )
      .build()
    return StremioExtensionProvider(
      baseClient = client,
      json = json,
      networkSafetyCheck = { url -> Result.success(url) },
    )
  }

  private fun jsonResponse(request: okhttp3.Request, body: String, code: Int = 200): Response =
    Response.Builder()
      .request(request)
      .protocol(Protocol.HTTP_1_1)
      .code(code)
      .message(if (code == 200) "OK" else "Error")
      .body(body.toResponseBody("application/json".toMediaType()))
      .build()

  @Test
  fun fetchManifest_parsesResourcesCatalogsAndConfigBaseUrl() = runBlocking {
    val manifestJson = """
      {
        "id": "org.example.movies",
        "version": "1.2.3",
        "name": "Example Movies",
        "description": "Public domain films",
        "types": ["movie", "series"],
        "resources": [
          "catalog",
          {"name": "meta", "types": ["movie"], "idPrefixes": ["tt"]},
          "stream"
        ],
        "catalogs": [
          {
            "type": "movie",
            "id": "top",
            "name": "Top Movies",
            "extra": [
              {"name": "genre", "options": ["Action", "Sci-Fi"]},
              {"name": "search", "isRequired": false},
              {"name": "skip"}
            ]
          }
        ]
      }
    """.trimIndent()

    val provider = providerWithResponder { req ->
      assertEquals("https://addon.example.com/userConfig/manifest.json", req.url.toString())
      jsonResponse(req, manifestJson)
    }

    val result = provider.fetchManifest("https://addon.example.com/userConfig/manifest.json")
    assertTrue(result.isSuccess)
    val ext = result.getOrThrow()
    assertEquals("org.example.movies", ext.id)
    assertEquals("1.2.3", ext.version)
    assertEquals("Example Movies", ext.name)
    assertEquals("https://addon.example.com/userConfig", ext.baseUrl)
    assertTrue(ExtensionResource.CATALOG in ext.supportedResources)
    assertTrue(ExtensionResource.META in ext.supportedResources)
    assertTrue(ExtensionResource.STREAM in ext.supportedResources)
    assertEquals(listOf("tt"), ext.idPrefixes)
    assertEquals(1, ext.catalogs.size)
    assertEquals(listOf("Action", "Sci-Fi"), ext.catalogs.first().genres)
    assertTrue(ext.catalogs.first().supportsSearch)
    assertTrue(ext.catalogs.first().supportsSkip)
  }

  @Test
  fun fetchManifest_rejectsMissingRequiredFieldsAndMalformedJson() = runBlocking {
    val missingIdProvider = providerWithResponder { req ->
      jsonResponse(req, """{"name":"No ID","version":"1.0.0"}""")
    }
    assertTrue(missingIdProvider.fetchManifest("https://addon.example.com/manifest.json").isFailure)

    val malformedProvider = providerWithResponder { req ->
      jsonResponse(req, """{not valid json""")
    }
    assertTrue(malformedProvider.fetchManifest("https://addon.example.com/manifest.json").isFailure)
  }

  @Test
  fun fetchCatalog_buildsExtraUrlAndSkipsMalformedMetas() = runBlocking {
    var requestedUrl = ""
    val provider = providerWithResponder { req ->
      requestedUrl = req.url.toString()
      jsonResponse(
        req,
        """
        {
          "metas": [
            {"id": "tt001", "type": "movie", "name": "Valid Film", "releaseInfo": "2024"},
            {"id": "", "type": "movie", "name": "Missing ID"},
            {"id": "tt002", "type": "movie"}
          ]
        }
        """.trimIndent(),
      )
    }

    val manifest = provider.fetchManifest("https://addon.example.com/manifest.json")
    // Re-test with catalog responder
    val catalogProvider = providerWithResponder { req ->
      requestedUrl = req.url.toString()
      jsonResponse(
        req,
        """
        {
          "metas": [
            {"id": "tt001", "type": "movie", "name": "Valid Film", "releaseInfo": "2024"},
            {"id": "", "type": "movie", "name": "Missing ID"}
          ]
        }
        """.trimIndent(),
      )
    }
    val ext = StremioMapper.toInstalledExtension(
      StremioManifestDto(id = "org.test", version = "1.0.0", name = "Test"),
      okhttp3.HttpUrl.Builder().scheme("https").host("addon.example.com").addPathSegment("manifest.json").build(),
    ).getOrThrow()

    val res = catalogProvider.fetchCatalog(
      extension = ext,
      catalog = ExtensionCatalog(id = "top", type = "movie", name = "Top"),
      skip = 20,
      search = "big buck",
      genre = "Animation",
    )

    assertTrue(res.isSuccess)
    assertEquals(1, res.getOrThrow().size)
    assertEquals("Valid Film", res.getOrThrow().first().name)
    assertTrue(requestedUrl.contains("/catalog/movie/top/"))
    assertTrue(requestedUrl.contains("search=big%20buck"))
    assertTrue(requestedUrl.contains("genre=Animation"))
    assertTrue(requestedUrl.contains("skip=20"))
  }

  @Test
  fun fetchMeta_parsesSeriesEpisodes() = runBlocking {
    val provider = providerWithResponder { req ->
      assertEquals("https://addon.example.com/meta/series/tt999.json", req.url.toString())
      jsonResponse(
        req,
        """
        {
          "meta": {
            "id": "tt999",
            "type": "series",
            "name": "Example Show",
            "videos": [
              {"id": "tt999:1:1", "title": "Pilot", "season": 1, "episode": 1},
              {"id": "tt999:1:2", "name": "Second", "season": 1, "number": 2}
            ]
          }
        }
        """.trimIndent(),
      )
    }
    val ext = StremioMapper.toInstalledExtension(
      StremioManifestDto(id = "org.test", version = "1.0.0", name = "Test"),
      okhttp3.HttpUrl.Builder().scheme("https").host("addon.example.com").addPathSegment("manifest.json").build(),
    ).getOrThrow()

    val meta = provider.fetchMeta(ext, "series", "tt999").getOrThrow()
    assertEquals("Example Show", meta.name)
    assertEquals(2, meta.episodes.size)
    assertEquals(1, meta.episodes[0].episode)
    assertEquals("Second", meta.episodes[1].title)
    assertEquals(2, meta.episodes[1].episode)
  }

  @Test
  fun fetchStreamsAndResolve_classifiesDirectTorrentExternalAndInvalidStreams() = runBlocking {
    val provider = providerWithResponder { req ->
      jsonResponse(
        req,
        """
        {
          "streams": [
            {
              "name": "Direct HD",
              "description": "1080p MP4",
              "url": "https://cdn.example.com/movie.mp4",
              "subtitles": [{"url": "https://subs.example.com/en.vtt", "lang": "eng"}],
              "behaviorHints": {
                "filename": "movie.mp4",
                "proxyHeaders": {"request": {"Referer": "https://cdn.example.com"}}
              }
            },
            {
              "name": "Torrent Source",
              "title": "4K Bluray",
              "infoHash": "0123456789abcdef0123456789abcdef01234567",
              "fileIdx": 2,
              "sources": ["tracker:udp://tracker.opentrackr.org:1337/announce"]
            },
            {
              "name": "External Page",
              "externalUrl": "https://example.com/watch"
            },
            {
              "name": "Private URL",
              "url": "http://192.168.1.50/secret.mp4"
            }
          ]
        }
        """.trimIndent(),
      )
    }
    val ext = StremioMapper.toInstalledExtension(
      StremioManifestDto(id = "org.test", version = "1.0.0", name = "Test"),
      okhttp3.HttpUrl.Builder().scheme("https").host("addon.example.com").addPathSegment("manifest.json").build(),
    ).getOrThrow()

    val streams = provider.fetchStreams(ext, "movie", "tt001").getOrThrow()
    assertEquals(4, streams.size)
    assertEquals(StreamPlayability.DIRECT_URL, streams[0].playability)
    assertEquals(StreamPlayability.UNSUPPORTED_TORRENT, streams[1].playability)
    assertEquals(2, streams[1].fileIdx)
    assertEquals(1, streams[1].sources.size)
    assertEquals(StreamPlayability.UNSUPPORTED_EXTERNAL, streams[2].playability)
    assertEquals(StreamPlayability.INVALID, streams[3].playability)

    val resolver = DirectUrlStreamResolver()
    val playable = resolver.resolve(streams[0], "Fallback")
    assertTrue(playable is StreamResolutionResult.Playable)
    playable as StreamResolutionResult.Playable
    assertEquals("https://cdn.example.com/movie.mp4", playable.url)
    assertEquals("https://cdn.example.com", playable.headers["Referer"])
    assertEquals(1, playable.subtitles.size)

    val torrentResolved = resolver.resolve(streams[1], "Fallback")
    assertTrue(torrentResolved is StreamResolutionResult.Unsupported)
    assertEquals(
      StreamPlayability.UNSUPPORTED_TORRENT,
      (torrentResolved as StreamResolutionResult.Unsupported).playability,
    )
  }

  @Test
  fun networkFailuresAndTimeouts_returnFailureResult() = runBlocking {
    val timeoutProvider = providerWithResponder {
      throw SocketTimeoutException("timeout")
    }
    val timeoutResult = timeoutProvider.fetchManifest("https://addon.example.com/manifest.json")
    assertTrue(timeoutResult.isFailure)

    val httpErrorProvider = providerWithResponder { req ->
      jsonResponse(req, "Not found", code = 404)
    }
    val httpErrorResult = httpErrorProvider.fetchManifest("https://addon.example.com/manifest.json")
    assertTrue(httpErrorResult.isFailure)
  }
}
