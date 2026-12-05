package app.aryan447.mpvium.domain.companion

import android.content.Context
import android.net.Uri
import android.util.Log
import fi.iki.elonen.NanoHTTPD
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * Local-network HTTP + SSE + Range-streaming server for Companion Mode.
 * Allows paired devices on the same LAN to browse library titles, stream media,
 * receive live playback state events, and send remote control commands.
 */
class CompanionServer(
  private val context: Context,
  private val json: Json,
  private val getDeviceInfo: () -> CompanionDeviceInfo,
  private val validateToken: (String?) -> Boolean,
  private val onPairRequest: (CompanionPairRequest) -> CompanionPairResponse,
  private val onGetState: () -> CompanionPlaybackState,
  private val onCommand: (CompanionCommand) -> CompanionCommandResult,
  private val onGetLibrary: () -> CompanionLibrarySnapshot,
  private val onResolveMedia: (String) -> ResolvedLocalMedia?,
  private val onResolvePoster: (String) -> File?,
) : NanoHTTPD("0.0.0.0", 0) {

  data class ResolvedLocalMedia(
    val uri: Uri,
    val path: String,
    val mimeType: String,
    val sizeBytes: Long,
  )

  companion object {
    private const val TAG = "CompanionServer"
    const val HEADER_TOKEN = "x-companion-token"
  }

  private val sseSubscribers = CopyOnWriteArrayList<LinkedBlockingQueue<String>>()

  fun broadcastState(state: CompanionPlaybackState) {
    if (sseSubscribers.isEmpty()) return
    val payload = "data: ${json.encodeToString(state)}\n\n"
    for (queue in sseSubscribers) {
      if (!queue.offer(payload)) {
        // Drop oldest if client is slow, keep latest state
        queue.poll()
        queue.offer(payload)
      }
    }
  }

  override fun stop() {
    sseSubscribers.clear()
    super.stop()
  }

  override fun serve(session: IHTTPSession): Response {
    val remoteIp = session.remoteIpAddress ?: ""
    if (remoteIp != "127.0.0.1" && remoteIp != "::1" && !CompanionNetworkUtils.isPrivateLanHost(remoteIp)) {
      return jsonResponse(Response.Status.FORBIDDEN, """{"error":"LAN access only"}""")
    }

    val uri = session.uri.trimEnd('/').ifEmpty { "/" }
    val method = session.method

    return try {
      when {
        method == Method.GET && uri == "/api/info" -> {
          jsonResponse(Response.Status.OK, json.encodeToString(getDeviceInfo()))
        }

        method == Method.POST && uri == "/api/pair" -> {
          val body = readBody(session)
          val req = json.decodeFromString<CompanionPairRequest>(body)
          val res = onPairRequest(req)
          val status = if (res.success) Response.Status.OK else Response.Status.UNAUTHORIZED
          jsonResponse(status, json.encodeToString(res))
        }

        else -> {
          val token = session.headers[HEADER_TOKEN] ?: session.parms["token"]
          if (!validateToken(token)) {
            return jsonResponse(Response.Status.UNAUTHORIZED, """{"error":"Unauthorized"}""")
          }

          when {
            method == Method.GET && uri == "/api/state" -> {
              jsonResponse(Response.Status.OK, json.encodeToString(onGetState()))
            }

            method == Method.GET && uri == "/api/events" -> {
              serveSseEvents()
            }

            method == Method.POST && uri == "/api/command" -> {
              val body = readBody(session)
              val cmd = json.decodeFromString<CompanionCommand>(body)
              val result = onCommand(cmd)
              jsonResponse(Response.Status.OK, json.encodeToString(result))
            }

            method == Method.GET && uri == "/api/library" -> {
              val snapshot = onGetLibrary()
              jsonResponse(Response.Status.OK, json.encodeToString(snapshot))
            }

            method == Method.GET && uri.startsWith("/api/stream/") -> {
              val id = uri.removePrefix("/api/stream/")
              serveMediaStream(session, id)
            }

            method == Method.GET && uri.startsWith("/api/poster/") -> {
              val id = uri.removePrefix("/api/poster/")
              servePoster(id)
            }

            else -> jsonResponse(Response.Status.NOT_FOUND, """{"error":"Not found"}""")
          }
        }
      }
    } catch (e: Exception) {
      Log.w(TAG, "Error handling $method $uri", e)
      jsonResponse(Response.Status.INTERNAL_ERROR, """{"error":"${e.message?.replace("\"", "'") ?: "Server error"}"}""")
    }
  }

  private fun serveSseEvents(): Response {
    val queue = LinkedBlockingQueue<String>(32)
    sseSubscribers.add(queue)
    // Push immediate initial snapshot
    queue.offer("data: ${json.encodeToString(onGetState())}\n\n")

    val stream = object : InputStream() {
      private var currentBytes: ByteArray = ByteArray(0)
      private var offset: Int = 0
      private var closed = false

      override fun read(): Int {
        val buf = ByteArray(1)
        val n = read(buf, 0, 1)
        return if (n == -1) -1 else buf[0].toInt() and 0xFF
      }

      override fun read(b: ByteArray, off: Int, len: Int): Int {
        if (closed) return -1
        while (offset >= currentBytes.size) {
          val next = queue.poll(15, TimeUnit.SECONDS)
          val text = next ?: ": heartbeat\n\n"
          currentBytes = text.toByteArray(Charsets.UTF_8)
          offset = 0
        }
        val toCopy = minOf(len, currentBytes.size - offset)
        System.arraycopy(currentBytes, offset, b, off, toCopy)
        offset += toCopy
        return toCopy
      }

      override fun close() {
        closed = true
        sseSubscribers.remove(queue)
      }
    }

    return newChunkedResponse(Response.Status.OK, "text/event-stream", stream).apply {
      addHeader("Cache-Control", "no-cache")
      addHeader("Connection", "keep-alive")
    }
  }

  private fun serveMediaStream(session: IHTTPSession, id: String): Response {
    val media = onResolveMedia(id)
      ?: return jsonResponse(Response.Status.NOT_FOUND, """{"error":"Media not found"}""")

    val mime = media.mimeType.ifBlank { "video/mp4" }
    val file = media.path.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() && it.canRead() }
    val totalLength = when {
      file != null -> file.length()
      media.sizeBytes > 0L -> media.sizeBytes
      else -> queryContentLength(media.uri)
    }

    val rangeHeader = session.headers["range"]
    if (rangeHeader != null && rangeHeader.startsWith("bytes=") && totalLength > 0L) {
      val rangeSpec = rangeHeader.removePrefix("bytes=").substringBefore(",")
      val parts = rangeSpec.split("-")
      val start = parts.getOrNull(0)?.toLongOrNull() ?: 0L
      val end = parts.getOrNull(1)?.toLongOrNull()?.coerceAtMost(totalLength - 1) ?: (totalLength - 1)
      if (start > end || start >= totalLength) {
        return newFixedLengthResponse(Response.Status.RANGE_NOT_SATISFIABLE, MIME_PLAINTEXT, "").apply {
          addHeader("Content-Range", "bytes */$totalLength")
        }
      }
      val contentLength = end - start + 1
      val inputStream = openRangeStream(file, media.uri, start)
        ?: return jsonResponse(Response.Status.INTERNAL_ERROR, """{"error":"Unable to open media"}""")

      val limitedStream = BoundedInputStream(inputStream, contentLength)
      return newFixedLengthResponse(Response.Status.PARTIAL_CONTENT, mime, limitedStream, contentLength).apply {
        addHeader("Accept-Ranges", "bytes")
        addHeader("Content-Range", "bytes $start-$end/$totalLength")
        addHeader("Content-Length", contentLength.toString())
      }
    }

    val inputStream = openRangeStream(file, media.uri, 0L)
      ?: return jsonResponse(Response.Status.INTERNAL_ERROR, """{"error":"Unable to open media"}""")

    return if (totalLength > 0L) {
      newFixedLengthResponse(Response.Status.OK, mime, inputStream, totalLength).apply {
        addHeader("Accept-Ranges", "bytes")
      }
    } else {
      newChunkedResponse(Response.Status.OK, mime, inputStream)
    }
  }

  private fun servePoster(id: String): Response {
    val file = onResolvePoster(id)
    if (file == null || !file.exists() || !file.canRead()) {
      return jsonResponse(Response.Status.NOT_FOUND, """{"error":"Poster not found"}""")
    }
    val mime = when (file.extension.lowercase()) {
      "png" -> "image/png"
      "webp" -> "image/webp"
      else -> "image/jpeg"
    }
    return newFixedLengthResponse(Response.Status.OK, mime, FileInputStream(file), file.length())
  }

  private fun openRangeStream(file: File?, uri: Uri, skipBytes: Long): InputStream? {
    val rawStream: InputStream? = when {
      file != null -> FileInputStream(file)
      uri != Uri.EMPTY -> context.contentResolver.openInputStream(uri)
      else -> null
    }
    if (rawStream == null) return null
    if (skipBytes > 0L) {
      var remaining = skipBytes
      while (remaining > 0L) {
        val skipped = rawStream.skip(remaining)
        if (skipped <= 0L) {
          val buf = ByteArray(minOf(remaining, 8192L).toInt())
          val read = rawStream.read(buf)
          if (read <= 0) break
          remaining -= read
        } else {
          remaining -= skipped
        }
      }
    }
    return rawStream
  }

  private fun queryContentLength(uri: Uri): Long {
    if (uri == Uri.EMPTY) return -1L
    return try {
      context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
    } catch (_: Exception) {
      -1L
    }
  }

  private fun readBody(session: IHTTPSession): String {
    val files = HashMap<String, String>()
    session.parseBody(files)
    return files["postData"] ?: ""
  }

  private fun jsonResponse(status: Response.Status, body: String): Response {
    val bytes = body.toByteArray(Charsets.UTF_8)
    return newFixedLengthResponse(status, "application/json; charset=utf-8", ByteArrayInputStream(bytes), bytes.size.toLong())
  }

  private class BoundedInputStream(
    private val delegate: InputStream,
    private var remaining: Long,
  ) : InputStream() {
    override fun read(): Int {
      if (remaining <= 0L) return -1
      val b = delegate.read()
      if (b != -1) remaining--
      return b
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
      if (remaining <= 0L) return -1
      val maxRead = minOf(len.toLong(), remaining).toInt()
      val n = delegate.read(b, off, maxRead)
      if (n > 0) remaining -= n
      return n
    }

    override fun close() {
      delegate.close()
    }
  }
}
