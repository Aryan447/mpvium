package app.aryan447.mpvium.utils.media

import android.util.Log
import android.util.LruCache
import app.aryan447.mpvium.ui.player.StreamQuality
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.StreamType
import org.schabi.newpipe.extractor.stream.VideoStream
import java.io.IOException
import java.util.concurrent.TimeUnit

internal object YouTubeStreamResolver {
  private const val TAG = "YouTubeExtractor"

  @Volatile
  private var initialized = false

  private val streamInfoCache = LruCache<String, StreamInfo>(5)

  private fun ensureInitialized() {
    if (initialized) return
    synchronized(this) {
      if (initialized) return
      val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()
      NewPipe.init(OkHttpDownloader(client))
      initialized = true
    }
  }

  suspend fun resolve(
    url: String,
    quality: StreamQuality,
    useCache: Boolean,
  ): Result<YouTubeResolvedStream> = withContext(Dispatchers.IO) {
    runCatching {
      ensureInitialized()
      val trimmedUrl = url.trim()
      val streamInfo = if (useCache) {
        streamInfoCache.get(trimmedUrl) ?: StreamInfo.getInfo(ServiceList.YouTube, trimmedUrl).also {
          streamInfoCache.put(trimmedUrl, it)
        }
      } else {
        StreamInfo.getInfo(ServiceList.YouTube, trimmedUrl).also {
          streamInfoCache.put(trimmedUrl, it)
        }
      }
      selectStreamsForQuality(streamInfo, quality)
    }.onFailure { error ->
      Log.e(TAG, "Failed to resolve YouTube URL: $url", error)
    }
  }

  fun playlistPages(url: String, maxItems: Int): Flow<YouTubePlaylistPage> = flow {
    ensureInitialized()
    val canonicalUrl = YouTubeExtractor.playlistUrl(url)
      ?: throw IllegalArgumentException("Not a YouTube playlist URL: $url")
    val extractor = ServiceList.YouTube.getPlaylistExtractor(canonicalUrl)
    extractor.fetchPage()

    val playlistTitle = runCatching { extractor.name }.getOrNull()?.takeIf { it.isNotBlank() }
    val uploader = runCatching { extractor.uploaderName }.getOrNull()?.takeIf { it.isNotBlank() }

    var page = extractor.initialPage
    var loaded = 0
    var firstPage = true
    while (true) {
      val entries = page.items
        .asSequence()
        .mapNotNull { it.toPlaylistEntry() }
        .take(maxItems - loaded)
        .toList()
      loaded += entries.size

      if (entries.isNotEmpty()) {
        emit(
          YouTubePlaylistPage(
            playlistTitle = playlistTitle,
            uploader = uploader,
            entries = entries,
            isFirstPage = firstPage,
            hasMore = page.hasNextPage() && loaded < maxItems,
          ),
        )
        firstPage = false
      }

      if (!page.hasNextPage() || loaded >= maxItems) break
      page = extractor.getPage(page.nextPage)
    }
  }.flowOn(Dispatchers.IO)

  private fun StreamInfoItem.toPlaylistEntry(): YouTubePlaylistEntry? {
    val entryUrl = url?.takeIf { it.isNotBlank() } ?: return null
    return YouTubePlaylistEntry(
      url = YouTubeExtractor.videoUrl(entryUrl) ?: entryUrl,
      title = name?.takeIf { it.isNotBlank() } ?: entryUrl,
      uploader = uploaderName?.takeIf { it.isNotBlank() },
      durationSeconds = duration.takeIf { it > 0 } ?: 0L,
      thumbnailUrl = thumbnails?.maxByOrNull { it.height }?.url,
    )
  }

  private fun selectStreamsForQuality(
    streamInfo: StreamInfo,
    quality: StreamQuality,
  ): YouTubeResolvedStream {
    val title = streamInfo.name?.takeIf { it.isNotBlank() }
    val uploader = streamInfo.uploaderName?.takeIf { it.isNotBlank() }
    val isLive = streamInfo.streamType == StreamType.LIVE_STREAM ||
      streamInfo.streamType == StreamType.AUDIO_LIVE_STREAM

    if (isLive) {
      val liveUrl = streamInfo.hlsUrl?.takeIf { it.isNotBlank() }
        ?: streamInfo.dashMpdUrl?.takeIf { it.isNotBlank() }
      if (liveUrl != null) {
        return YouTubeResolvedStream(
          videoUrl = liveUrl,
          title = title,
          uploader = uploader,
          isLive = true,
        )
      }
    }

    val videoOnlyStreams = streamInfo.videoOnlyStreams
      .filter { it.isUrl && it.content.isNotBlank() }
    val muxedStreams = streamInfo.videoStreams
      .filter { it.isUrl && it.content.isNotBlank() }
    val audioStreams = streamInfo.audioStreams
      .filter { it.isUrl && it.content.isNotBlank() }

    val availableHeights = (videoOnlyStreams + muxedStreams)
      .mapNotNull { it.height.takeIf { h -> h > 0 } }
      .distinct()
      .sortedDescending()

    val selectedVideoOnly = pickVideoStream(videoOnlyStreams, quality)
    val selectedAudio = if (quality == StreamQuality.DataSaver) {
      audioStreams.minByOrNull { it.averageBitrate }
    } else {
      audioStreams.maxByOrNull { it.averageBitrate }
    }

    if (selectedVideoOnly != null && selectedAudio != null) {
      return YouTubeResolvedStream(
        videoUrl = selectedVideoOnly.content,
        audioUrl = selectedAudio.content,
        title = title,
        uploader = uploader,
        isLive = isLive,
        selectedHeight = selectedVideoOnly.height.takeIf { it > 0 },
        availableHeights = availableHeights,
      )
    }

    val selectedMuxed = pickVideoStream(muxedStreams, quality)
    if (selectedMuxed != null) {
      return YouTubeResolvedStream(
        videoUrl = selectedMuxed.content,
        title = title,
        uploader = uploader,
        isLive = isLive,
        selectedHeight = selectedMuxed.height.takeIf { it > 0 },
        availableHeights = availableHeights,
      )
    }

    val fallbackUrl = streamInfo.hlsUrl?.takeIf { it.isNotBlank() }
      ?: streamInfo.dashMpdUrl?.takeIf { it.isNotBlank() }
      ?: selectedAudio?.content

    if (fallbackUrl != null) {
      return YouTubeResolvedStream(
        videoUrl = fallbackUrl,
        title = title,
        uploader = uploader,
        isLive = isLive,
        availableHeights = availableHeights,
      )
    }

    throw IllegalStateException("No playable streams found")
  }

  private fun pickVideoStream(
    streams: List<VideoStream>,
    quality: StreamQuality,
  ): VideoStream? {
    if (streams.isEmpty()) return null
    val maxHeight = quality.maxHeight
      ?: return streams.maxWithOrNull(compareBy<VideoStream> { it.height }.thenBy { it.bitrate })

    val withinCap = streams.filter { it.height in 1..maxHeight }
    if (withinCap.isNotEmpty()) {
      return if (quality == StreamQuality.DataSaver) {
        withinCap.maxWithOrNull(compareBy<VideoStream> { it.height }.thenBy { -it.bitrate })
      } else {
        withinCap.maxWithOrNull(compareBy<VideoStream> { it.height }.thenBy { it.bitrate })
      }
    }

    return streams.minWithOrNull(
      compareBy<VideoStream> { if (it.height > 0) it.height else Int.MAX_VALUE }
        .thenBy { it.bitrate },
    )
  }

  private class OkHttpDownloader(
    private val client: OkHttpClient,
  ) : Downloader() {
    @Throws(IOException::class, ReCaptchaException::class)
    override fun execute(request: Request): Response {
      val headersBuilder = okhttp3.Headers.Builder()
      request.headers().forEach { (key, values) ->
        values.forEach { value ->
          headersBuilder.add(key, value)
        }
      }

      val dataToSend = request.dataToSend()
      val method = request.httpMethod().uppercase()
      val body = when {
        dataToSend != null -> {
          val contentType = request.headers()["Content-Type"]?.firstOrNull()
            ?: "application/json; charset=utf-8"
          dataToSend.toRequestBody(contentType.toMediaTypeOrNull())
        }
        method == "POST" || method == "PUT" || method == "PATCH" -> {
          ByteArray(0).toRequestBody(null)
        }
        else -> null
      }

      val okRequest = okhttp3.Request.Builder()
        .url(request.url())
        .headers(headersBuilder.build())
        .method(method, body)
        .build()

      client.newCall(okRequest).execute().use { response ->
        if (response.code == 429) {
          throw ReCaptchaException("reCaptcha Challenge requested", request.url())
        }
        val responseBody = response.body.string()
        return Response(
          response.code,
          response.message,
          response.headers.toMultimap(),
          responseBody,
          response.request.url.toString(),
        )
      }
    }
  }
}
