package app.aryan447.mpvium.domain.extensions.torrent

import android.content.Context
import android.util.Log
import fi.iki.elonen.NanoHTTPD
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.libtorrent4j.Priority
import org.libtorrent4j.SessionManager
import org.libtorrent4j.TorrentFlags
import org.libtorrent4j.TorrentHandle
import org.libtorrent4j.TorrentInfo
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.RandomAccessFile
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Manages an on-demand libtorrent4j session and a local HTTP range proxy (`127.0.0.1`)
 * so libmpv can stream and seek inside torrent files without downloading the entire torrent first.
 */
class TorrentStreamEngine(
  context: Context,
) {
  private val cacheRoot = File(context.cacheDir, "torrent_streams")
  private val sessionLock = Any()
  private val sessionManager = SessionManager()
  private var proxy: TorrentHttpProxy? = null

  @Volatile
  private var activeSession: ActiveTorrentSession? = null

  data class PreparedStream(
    val streamUrl: String,
    val filename: String,
    val fileSize: Long,
  )

  private class ActiveTorrentSession(
    val sessionId: String,
    val infoHashHex: String,
    val torrentInfo: TorrentInfo,
    val handle: TorrentHandle,
    val fileIndex: Int,
    val file: File,
    val fileSize: Long,
    val closed: AtomicBoolean = AtomicBoolean(false),
  )

  suspend fun prepareStream(
    infoHash: String?,
    magnetUrl: String?,
    fileIdx: Int?,
    sources: List<String>,
  ): Result<PreparedStream> = withContext(Dispatchers.IO) {
    runCatching {
      val magnet = buildMagnetUri(infoHash, magnetUrl, sources)
      ensureStarted()

      // Clear previous torrent session so cache stays bounded
      stopActiveSession()
      cacheRoot.mkdirs()

      val metadataBytes = sessionManager.fetchMagnet(magnet, METADATA_TIMEOUT_SECONDS, cacheRoot)
        ?: throw IOException("Timed out waiting for torrent metadata (no peers available)")

      val torrentInfo = TorrentInfo.bdecode(metadataBytes)
      val files = torrentInfo.files()
      val numFiles = files.numFiles()
      if (numFiles <= 0) {
        throw IOException("Torrent contains no files")
      }

      val targetIndex = selectTargetFileIndex(torrentInfo, fileIdx)
      val targetRelPath = files.filePath(targetIndex)
      val targetSize = files.fileSize(targetIndex)
      val targetFileName = File(targetRelPath).name.ifBlank { "stream.mkv" }

      val sessionId = UUID.randomUUID().toString()
      val sessionDir = File(cacheRoot, sessionId).apply { mkdirs() }

      val priorities = Array(numFiles) { idx ->
        if (idx == targetIndex) Priority.TOP_PRIORITY else Priority.IGNORE
      }

      sessionManager.download(
        torrentInfo,
        sessionDir,
        null,
        priorities,
        null,
        TorrentFlags.SEQUENTIAL_DOWNLOAD,
      )

      val handle = sessionManager.find(torrentInfo.infoHash())
        ?: throw IOException("Failed to acquire torrent handle")
      handle.setSequentialDownload(true)

      // Pre-prioritize first and last pieces so container headers (MKV/MP4 moov) arrive quickly
      val firstPiece = torrentInfo.mapFile(targetIndex, 0L, 1).piece()
      val lastOffset = (targetSize - 1L).coerceAtLeast(0L)
      val lastPiece = torrentInfo.mapFile(targetIndex, lastOffset, 1).piece()
      handle.piecePriority(firstPiece, Priority.TOP_PRIORITY)
      handle.setPieceDeadline(firstPiece, 0)
      if (lastPiece != firstPiece) {
        handle.piecePriority(lastPiece, Priority.TOP_PRIORITY)
        handle.setPieceDeadline(lastPiece, 50)
      }

      val targetFile = File(sessionDir, targetRelPath)
      val session = ActiveTorrentSession(
        sessionId = sessionId,
        infoHashHex = torrentInfo.infoHash().toHex(),
        torrentInfo = torrentInfo,
        handle = handle,
        fileIndex = targetIndex,
        file = targetFile,
        fileSize = targetSize,
      )
      activeSession = session

      val localProxy = proxy ?: throw IOException("Local torrent proxy failed to start")
      val encodedName = URLEncoder.encode(targetFileName, Charsets.UTF_8.name()).replace("+", "%20")
      val streamUrl = "http://127.0.0.1:${localProxy.listeningPort}/stream/$sessionId/$encodedName"

      PreparedStream(
        streamUrl = streamUrl,
        filename = targetFileName,
        fileSize = targetSize,
      )
    }
  }

  fun stopActiveSession() {
    synchronized(sessionLock) {
      val current = activeSession ?: return
      current.closed.set(true)
      activeSession = null
      runCatching {
        if (sessionManager.isRunning) {
          sessionManager.remove(current.handle)
        }
      }
      runCatching {
        File(cacheRoot, current.sessionId).deleteRecursively()
      }
    }
  }

  private fun ensureStarted() {
    synchronized(sessionLock) {
      if (!sessionManager.isRunning) {
        sessionManager.start()
      }
      if (proxy == null) {
        proxy = TorrentHttpProxy().also { it.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false) }
      }
    }
  }

  private fun selectTargetFileIndex(torrentInfo: TorrentInfo, requestedIdx: Int?): Int {
    val files = torrentInfo.files()
    val count = files.numFiles()
    if (requestedIdx != null && requestedIdx in 0 until count) {
      return requestedIdx
    }
    var bestIdx = 0
    var bestVideoSize = -1L
    var largestAnyIdx = 0
    var largestAnySize = -1L

    for (i in 0 until count) {
      val size = files.fileSize(i)
      val path = files.filePath(i).lowercase()
      if (size > largestAnySize) {
        largestAnySize = size
        largestAnyIdx = i
      }
      if (VIDEO_EXTENSIONS.any { path.endsWith(it) } && size > bestVideoSize) {
        bestVideoSize = size
        bestIdx = i
      }
    }
    return if (bestVideoSize > 0) bestIdx else largestAnyIdx
  }

  internal fun buildMagnetUri(
    infoHash: String?,
    magnetUrl: String?,
    sources: List<String>,
  ): String {
    if (!magnetUrl.isNullOrBlank() && magnetUrl.startsWith("magnet:", ignoreCase = true)) {
      return magnetUrl
    }
    val cleanHash = infoHash?.trim()?.takeIf { it.isNotEmpty() }
      ?: throw IllegalArgumentException("Torrent stream has neither infoHash nor magnet URI")

    val trackers = (
      sources.mapNotNull { src ->
        val trimmed = src.removePrefix("tracker:").trim()
        trimmed.takeIf { it.startsWith("http://") || it.startsWith("https://") || it.startsWith("udp://") }
      } + DEFAULT_TRACKERS
      ).distinct()

    val trackerParams = trackers.joinToString("") { tr ->
      "&tr=" + URLEncoder.encode(tr, Charsets.UTF_8.name())
    }
    return "magnet:?xt=urn:btih:$cleanHash$trackerParams"
  }

  private inner class TorrentHttpProxy : NanoHTTPD("127.0.0.1", 0) {
    override fun serve(session: IHTTPSession): Response {
      val current = activeSession ?: return newFixedLengthResponse(
        Response.Status.NOT_FOUND,
        MIME_PLAINTEXT,
        "No active torrent stream",
      )

      val uri = session.uri
      if (!uri.startsWith("/stream/${current.sessionId}/")) {
        return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Stream expired")
      }

      val totalSize = current.fileSize
      val mime = guessMimeType(current.file.name)

      if (session.method == Method.HEAD) {
        return newFixedLengthResponse(Response.Status.OK, mime, "").apply {
          addHeader("Accept-Ranges", "bytes")
          addHeader("Content-Length", totalSize.toString())
        }
      }

      val rangeHeader = session.headers["range"]
      val (start, end) = parseRange(rangeHeader, totalSize)
        ?: return newFixedLengthResponse(
          Response.Status.RANGE_NOT_SATISFIABLE,
          MIME_PLAINTEXT,
          "Invalid range",
        ).apply {
          addHeader("Content-Range", "bytes */$totalSize")
        }

      val contentLength = (end - start + 1).coerceAtLeast(0L)
      val stream = TorrentPieceInputStream(current, start, end)

      val status = if (rangeHeader != null) Response.Status.PARTIAL_CONTENT else Response.Status.OK
      return newFixedLengthResponse(status, mime, stream, contentLength).apply {
        addHeader("Accept-Ranges", "bytes")
        addHeader("Content-Length", contentLength.toString())
        if (rangeHeader != null) {
          addHeader("Content-Range", "bytes $start-$end/$totalSize")
        }
      }
    }

    private fun parseRange(header: String?, totalSize: Long): Pair<Long, Long>? {
      if (totalSize <= 0L) return 0L to 0L
      if (header.isNullOrBlank() || !header.startsWith("bytes=")) {
        return 0L to (totalSize - 1L)
      }
      val spec = header.removePrefix("bytes=").substringBefore(",").trim()
      val parts = spec.split("-", limit = 2)
      if (parts.size != 2) return null
      val start = parts[0].toLongOrNull()
      val end = parts[1].toLongOrNull()

      return when {
        start != null && end != null -> {
          if (start > end || start >= totalSize) null
          else start to end.coerceAtMost(totalSize - 1L)
        }
        start != null -> {
          if (start >= totalSize) null
          else start to (totalSize - 1L)
        }
        end != null -> {
          val suffixStart = (totalSize - end).coerceAtLeast(0L)
          suffixStart to (totalSize - 1L)
        }
        else -> null
      }
    }

    private fun guessMimeType(name: String): String {
      val lower = name.lowercase()
      return when {
        lower.endsWith(".mp4") || lower.endsWith(".m4v") -> "video/mp4"
        lower.endsWith(".webm") -> "video/webm"
        lower.endsWith(".mkv") -> "video/x-matroska"
        lower.endsWith(".ts") || lower.endsWith(".m2ts") -> "video/mp2t"
        else -> "application/octet-stream"
      }
    }
  }

  private class TorrentPieceInputStream(
    private val session: ActiveTorrentSession,
    startOffset: Long,
    private val endOffset: Long,
  ) : InputStream() {

    private var currentOffset = startOffset
    private var raf: RandomAccessFile? = null

    override fun read(): Int {
      val buf = ByteArray(1)
      val n = read(buf, 0, 1)
      return if (n == -1) -1 else buf[0].toInt() and 0xFF
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
      if (len == 0) return 0
      if (currentOffset > endOffset || session.closed.get()) return -1

      val remaining = (endOffset - currentOffset + 1L).coerceAtMost(len.toLong()).toInt()
      waitForOffsetReady(currentOffset)

      val fileHandle = ensureFileOpen()
      fileHandle.seek(currentOffset)
      val bytesRead = fileHandle.read(b, off, remaining)
      if (bytesRead > 0) {
        currentOffset += bytesRead
      }
      return bytesRead
    }

    private fun waitForOffsetReady(offset: Long) {
      val info = session.torrentInfo
      val handle = session.handle
      val piece = info.mapFile(session.fileIndex, offset, 1).piece()
      val totalPieces = info.numPieces()

      // Prioritize current piece + small read-ahead window
      for (ahead in 0..3) {
        val p = piece + ahead
        if (p < totalPieces && !handle.havePiece(p)) {
          handle.piecePriority(p, Priority.TOP_PRIORITY)
          handle.setPieceDeadline(p, ahead * 150)
        }
      }

      val deadlineMs = System.currentTimeMillis() + PIECE_WAIT_TIMEOUT_MS
      while (!session.closed.get() && (!handle.havePiece(piece) || !session.file.exists())) {
        if (System.currentTimeMillis() > deadlineMs) {
          throw IOException("Timed out waiting for torrent piece $piece")
        }
        try {
          Thread.sleep(50)
        } catch (_: InterruptedException) {
          Thread.currentThread().interrupt()
          throw IOException("Interrupted waiting for torrent piece")
        }
      }
      if (session.closed.get()) {
        throw IOException("Torrent stream closed")
      }
    }

    private fun ensureFileOpen(): RandomAccessFile {
      raf?.let { return it }
      val opened = RandomAccessFile(session.file, "r")
      raf = opened
      return opened
    }

    override fun close() {
      runCatching { raf?.close() }
      raf = null
    }
  }

  private companion object {
    private const val TAG = "TorrentStreamEngine"
    private const val METADATA_TIMEOUT_SECONDS = 35
    private const val PIECE_WAIT_TIMEOUT_MS = 45_000L
    private val VIDEO_EXTENSIONS = listOf(".mkv", ".mp4", ".avi", ".mov", ".webm", ".m4v", ".ts", ".m2ts")
    private val DEFAULT_TRACKERS = listOf(
      "udp://tracker.opentrackr.org:1337/announce",
      "udp://open.stealth.si:80/announce",
      "udp://tracker.torrent.eu.org:451/announce",
      "udp://exodus.desync.com:6969/announce",
    )
  }
}
