package app.aryan447.mpvium.domain.thumbnail

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import app.aryan447.mpvium.domain.media.model.Video
import app.aryan447.mpvium.utils.media.MediaInfoOps
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

class ThumbnailRepository(
  private val context: Context,
) {
  private val appearancePreferences by lazy {
    org.koin.java.KoinJavaComponent.get<app.aryan447.mpvium.preferences.AppearancePreferences>(
      app.aryan447.mpvium.preferences.AppearancePreferences::class.java
    )
  }
  private val diskCacheDimension = 1024
  // Quality 90 is visually identical to 100 at thumbnail sizes while producing
  // files ~3-5x smaller: less storage, faster reads, cheaper writes (battery).
  private val diskJpegQuality = 90
  // Bound for the on-disk thumbnail cache; oldest files evict first.
  private val maxDiskCacheBytes = 200L * 1024L * 1024L
  // Running estimate of the disk cache size so a write doesn't have to list
  // and stat every cached file. -1 = not measured yet. Guarded by the lock.
  private val diskCacheLock = Any()
  private var diskCacheBytes = -1L
  private val memoryCache: LruCache<String, Bitmap>
  private val diskDir: File = File(context.filesDir, "thumbnails").apply { mkdirs() }
  private val ongoingOperations = ConcurrentHashMap<String, Deferred<Bitmap?>>()
  private val pathToMemoryKeys = ConcurrentHashMap<String, MutableSet<String>>()

  private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val maxconcurrentfolders = 3

  private data class FolderState(
    val signature: String,
    @Volatile var nextIndex: Int = 0,
  )

  private val folderStates = ConcurrentHashMap<String, FolderState>()
  private val folderJobs = ConcurrentHashMap<String, Job>()

  private val _thumbnailReadyKeys =
    MutableSharedFlow<String>(
      extraBufferCapacity = 256,
    )
  val thumbnailReadyKeys: SharedFlow<String> = _thumbnailReadyKeys.asSharedFlow()

  init {
    val maxMemoryKb = (Runtime.getRuntime().maxMemory() / 1024L).toInt()
    val cacheSizeKb = maxMemoryKb / 6
    memoryCache =
      object : LruCache<String, Bitmap>(cacheSizeKb) {
        override fun sizeOf(
          key: String,
          value: Bitmap,
        ): Int = value.byteCount / 1024
      }
  }

  suspend fun getThumbnail(
    video: Video,
    widthPx: Int,
    heightPx: Int,
  ): Bitmap? =
    withContext(Dispatchers.IO) {
      val key = thumbnailKey(video, widthPx, heightPx)

      if (isNetworkUrl(video.path) && !appearancePreferences.showNetworkThumbnails.get()) {
        return@withContext null
      }

      if (video.path.isNotBlank()) {
        pathToMemoryKeys.getOrPut(video.path) { java.util.Collections.synchronizedSet(mutableSetOf()) }.add(key)
      }

      memoryCache.get(key)?.let { return@withContext it }

      ongoingOperations[key]?.let {
        return@withContext it.await()
      }

      val deferred =
        async {
          try {
            loadFromDisk(video, widthPx, heightPx)?.let { thumbnail ->
              memoryCache.put(key, thumbnail)
              _thumbnailReadyKeys.tryEmit(key)
              return@async thumbnail
            }

            if (isNetworkUrl(video.path) && !appearancePreferences.showNetworkThumbnails.get()) {
              return@async null
            }

            // Thumbnails come from MediaStore, which is the only thumbnail
            // source the library exposes now that FastThumbnails is gone.
            val generated = generateWithMediaStore(video, diskCacheDimension)

            if (generated == null) {
              return@async null
            }

            // Disk keeps the full 1024 px frame; memory keeps a copy sized
            // for the requested card, the same size a disk hit decodes to.
            val thumbnail = downscaleForMemory(generated, widthPx, heightPx)
            memoryCache.put(key, thumbnail)
            _thumbnailReadyKeys.tryEmit(key)
            writeToDisk(video, generated)

            thumbnail
          } finally {
            ongoingOperations.remove(key)
          }
        }

      ongoingOperations[key] = deferred
      return@withContext deferred.await()
    }

  suspend fun getCachedThumbnail(
    video: Video,
    widthPx: Int,
    heightPx: Int,
  ): Bitmap? =
    withContext(Dispatchers.IO) {
      if (isNetworkUrl(video.path) && !appearancePreferences.showNetworkThumbnails.get()) {
        return@withContext null
      }

      val key = thumbnailKey(video, widthPx, heightPx)
      synchronized(memoryCache) { memoryCache.get(key) }?.let { return@withContext it }
      loadFromDisk(video, widthPx, heightPx)?.let { thumbnail ->
        synchronized(memoryCache) { memoryCache.put(key, thumbnail) }
        return@withContext thumbnail
      }
      null
    }

  fun getThumbnailFromMemory(
    video: Video,
    widthPx: Int,
    heightPx: Int,
  ): Bitmap? {
    if (isNetworkUrl(video.path) && !appearancePreferences.showNetworkThumbnails.get()) {
      return null
    }

    val key = thumbnailKey(video, widthPx, heightPx)
    return synchronized(memoryCache) { memoryCache.get(key) }
  }

  fun clearThumbnailCache() {
    folderJobs.values.forEach { it.cancel() }
    folderJobs.clear()
    folderStates.clear()
    ongoingOperations.clear()

    synchronized(memoryCache) {
      memoryCache.evictAll()
    }

    runCatching {
      if (diskDir.exists()) {
        diskDir.listFiles()?.forEach { it.delete() }
      }
    }
    synchronized(diskCacheLock) { diskCacheBytes = -1L }
  }

  fun startFolderThumbnailGeneration(
    folderId: String,
    videos: List<Video>,
    widthPx: Int,
    heightPx: Int,
  ) {
    val filteredVideos = if (appearancePreferences.showNetworkThumbnails.get()) {
      videos
    } else {
      videos.filterNot { isNetworkUrl(it.path) }
    }

    if (filteredVideos.isEmpty()) return

    folderJobs.entries.removeAll { !it.value.isActive }

    if (folderJobs.size >= maxconcurrentfolders && !folderJobs.containsKey(folderId)) {
      folderJobs.entries.firstOrNull()?.let { (oldestId, job) ->
        job.cancel()
        folderJobs.remove(oldestId)
        folderStates.remove(oldestId)
      }
    }

    val signature = folderSignature(filteredVideos, widthPx, heightPx)
    val state =
      folderStates.compute(folderId) { _, existing ->
        if (existing == null || existing.signature != signature) {
          FolderState(signature = signature, nextIndex = 0)
        } else {
          existing
        }
      }!!

    folderJobs.remove(folderId)?.cancel()
    folderJobs[folderId] =
      repositoryScope.launch {
        var i = state.nextIndex
        while (i < filteredVideos.size) {
          val video = filteredVideos[i]
          getThumbnail(video, widthPx, heightPx)
          i++
          state.nextIndex = i
        }
      }
  }

  fun thumbnailKey(
    video: Video,
    width: Int,
    height: Int,
  ): String {
    val base = videoBaseKey(video)
    return "$base|$width|$height"
  }

  private fun videoBaseKey(video: Video): String {
    if (isNetworkUrl(video.path)) {
      val base = video.path.ifBlank { video.uri.toString() }
      return "$base|network"
    }

    return "${video.size}|${video.dateModified}|${video.duration}"
  }

  private fun keyToFileName(key: String): String {
    val md = MessageDigest.getInstance("MD5")
    val digest = md.digest(key.toByteArray())
    val hex = digest.joinToString("") { b -> "%02x".format(b) }
    return "$hex.jpg"
  }

  private fun diskKey(video: Video): String {
    val baseKey = videoBaseKey(video)
    return if (isNetworkUrl(video.path)) {
      "$baseKey|disk|d$diskCacheDimension|pos3"
    } else {
      "$baseKey|disk|d$diskCacheDimension"
    }
  }

  private fun resumeSnapshotFile(path: String): File =
    File(diskDir, keyToFileName("resume_snap|$path"))

  suspend fun updateResumeSnapshot(
    path: String,
    positionSeconds: Int,
  ) = withContext(Dispatchers.IO) {
    if (path.isBlank() || isNetworkUrl(path)) return@withContext
    val snapFile = resumeSnapshotFile(path)
    if (positionSeconds <= 0) {
      if (snapFile.exists()) {
        snapFile.delete()
        evictMemoryKeysForPath(path)
      }
      return@withContext
    }

    val retriever = android.media.MediaMetadataRetriever()
    val bitmap = try {
      if (path.startsWith("content://")) {
        retriever.setDataSource(context, android.net.Uri.parse(path))
      } else {
        retriever.setDataSource(path)
      }
      retriever.getFrameAtTime(
        positionSeconds * 1_000_000L,
        android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
      )
    } catch (_: Throwable) {
      null
    } finally {
      runCatching { retriever.release() }
    } ?: return@withContext

    val scaled = if (bitmap.width > diskCacheDimension && bitmap.width > 0 && bitmap.height > 0) {
      val ratio = diskCacheDimension.toFloat() / bitmap.width.toFloat()
      val h = (bitmap.height * ratio).toInt().coerceAtLeast(1)
      Bitmap.createScaledBitmap(bitmap, diskCacheDimension, h, true).also {
        if (it !== bitmap) bitmap.recycle()
      }
    } else {
      bitmap
    }

    runCatching {
      val previousBytes = snapFile.length()
      FileOutputStream(snapFile).use { out ->
        scaled.compress(Bitmap.CompressFormat.JPEG, diskJpegQuality, out)
        out.flush()
      }
      onDiskCacheWrite(snapFile, previousBytes)
    }
    evictMemoryKeysForPath(path)
  }

  private fun evictMemoryKeysForPath(path: String) {
    val keys = pathToMemoryKeys[path]?.toList() ?: return
    synchronized(memoryCache) {
      keys.forEach { memoryCache.remove(it) }
    }
    keys.forEach { _thumbnailReadyKeys.tryEmit(it) }
  }

  private fun loadFromDisk(video: Video, widthPx: Int, heightPx: Int): Bitmap? {
    if (video.path.isNotBlank()) {
      val snapFile = resumeSnapshotFile(video.path)
      if (snapFile.exists()) {
        runCatching {
          decodeSampled(snapFile, widthPx, heightPx)?.also {
            snapFile.setLastModified(System.currentTimeMillis())
            return it
          }
        }
      }
    }
    val diskFile = File(diskDir, keyToFileName(diskKey(video)))
    if (!diskFile.exists()) return null
    return runCatching {
      decodeSampled(diskFile, widthPx, heightPx)?.also {
        diskFile.setLastModified(System.currentTimeMillis())
      }
    }.getOrNull()
  }

  /**
   * Decodes [file] at the largest power-of-two reduction that still covers
   * [reqWidth] x [reqHeight]. Disk thumbnails are 1024 px wide, while a
   * library card asks for ~480 px: decoding at full size held 4x the pixels
   * in the memory cache for no visible gain.
   */
  private fun decodeSampled(file: File, reqWidth: Int, reqHeight: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val options = BitmapFactory.Options().apply {
      inPreferredConfig = Bitmap.Config.ARGB_8888
      inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, reqWidth, reqHeight)
    }
    return BitmapFactory.decodeFile(file.absolutePath, options)
  }

  private fun downscaleForMemory(bitmap: Bitmap, reqWidth: Int, reqHeight: Int): Bitmap {
    val sample = sampleSizeFor(bitmap.width, bitmap.height, reqWidth, reqHeight)
    if (sample <= 1) return bitmap
    return Bitmap.createScaledBitmap(bitmap, bitmap.width / sample, bitmap.height / sample, true)
  }

  private fun sampleSizeFor(width: Int, height: Int, reqWidth: Int, reqHeight: Int): Int {
    if (reqWidth <= 0 || reqHeight <= 0) return 1
    var sample = 1
    while (width / (sample * 2) >= reqWidth && height / (sample * 2) >= reqHeight) {
      sample *= 2
    }
    return sample
  }

  private fun writeToDisk(video: Video, bitmap: Bitmap) {
    val diskFile = File(diskDir, keyToFileName(diskKey(video)))
    runCatching {
      val previousBytes = diskFile.length()
      FileOutputStream(diskFile).use { out ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, diskJpegQuality, out)
        out.flush()
      }
      onDiskCacheWrite(diskFile, previousBytes)
    }
  }

  /**
   * Updates the running size after [file] was (re)written and trims only
   * when the estimate crosses the cap. Previously every write listed and
   * stat'ed the whole directory, so generating thumbnails for a folder of
   * N videos cost O(N²) filesystem calls.
   */
  private fun onDiskCacheWrite(file: File, previousBytes: Long) {
    synchronized(diskCacheLock) {
      if (diskCacheBytes < 0) {
        diskCacheBytes = diskDir.listFiles()?.sumOf { it.length() } ?: 0L
      } else {
        diskCacheBytes += file.length() - previousBytes
      }
      if (diskCacheBytes > maxDiskCacheBytes) trimDiskCacheLocked()
    }
  }

  private fun trimDiskCacheLocked() {
    val files = diskDir.listFiles() ?: return
    // Re-measure: deletions elsewhere (resume snapshots) only ever make the
    // estimate high, never low, so this is the only place it needs fixing.
    var totalBytes = files.sumOf { it.length() }
    if (totalBytes > maxDiskCacheBytes) {
      for (file in files.sortedBy { it.lastModified() }) {
        if (totalBytes <= maxDiskCacheBytes) break
        val size = file.length()
        if (file.delete()) totalBytes -= size
      }
    }
    diskCacheBytes = totalBytes
  }

  private suspend fun rotateIfNeeded(
    video: Video,
    bitmap: Bitmap
  ): Bitmap {
    val rotation = MediaInfoOps.getRotation(context, video.uri, video.displayName)
    if (rotation == 0) return bitmap
    val matrix = android.graphics.Matrix()
    matrix.postRotate(rotation.toFloat())
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
  }

  private suspend fun generateWithMediaStore(
    video: Video,
    dimension: Int,
  ): Bitmap? {
    // MediaStore only works for local files, not network URLs
    if (isNetworkUrl(video.path)) {
      android.util.Log.w("ThumbnailRepository", "Cannot use MediaStore for network URL: ${video.path}")
      return null
    }

    return withContext(Dispatchers.IO) {
      // Try MediaStore first
      val mediaStoreThumbnail = runCatching {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
          // Use modern API for Android Q+
          // Build proper MediaStore content URI
          val contentUri = android.content.ContentUris.withAppendedId(
            android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            video.id
          )
          android.util.Log.d("ThumbnailRepository", "Generating MediaStore thumbnail for ${video.displayName} using loadThumbnail")
          val thumbnail = context.contentResolver.loadThumbnail(
            contentUri,
            android.util.Size(dimension, dimension),
            null
          )
          android.util.Log.d("ThumbnailRepository", "MediaStore thumbnail generated successfully for ${video.displayName}")
          rotateIfNeeded(video, thumbnail)
        } else {
          // Use legacy API for older versions
          android.util.Log.d("ThumbnailRepository", "Generating MediaStore thumbnail for ${video.displayName} using getThumbnail")
          @Suppress("DEPRECATION")
          val thumbnail = android.provider.MediaStore.Video.Thumbnails.getThumbnail(
            context.contentResolver,
            video.id,
            android.provider.MediaStore.Video.Thumbnails.MINI_KIND,
            null
          )
          if (thumbnail != null) {
            // Scale to desired dimension
            val scaled = Bitmap.createScaledBitmap(
              thumbnail,
              dimension,
              (dimension * thumbnail.height) / thumbnail.width,
              true
            )
            if (scaled != thumbnail) {
              thumbnail.recycle()
            }
            android.util.Log.d("ThumbnailRepository", "MediaStore thumbnail generated successfully for ${video.displayName}")
            rotateIfNeeded(video, scaled)
          } else {
            android.util.Log.w("ThumbnailRepository", "MediaStore returned null thumbnail for ${video.displayName}")
            null
          }
        }
      }.onFailure { e ->
        android.util.Log.w("ThumbnailRepository", "MediaStore thumbnail failed for ${video.displayName}, will try ThumbnailUtils: ${e.message}")
      }.getOrNull()

      // If MediaStore failed, try ThumbnailUtils as last resort
      if (mediaStoreThumbnail != null) {
        return@withContext mediaStoreThumbnail
      }

      // Fallback to ThumbnailUtils (extracts directly from file)
      runCatching {
        android.util.Log.d("ThumbnailRepository", "Generating thumbnail using ThumbnailUtils for ${video.displayName}")
        val file = java.io.File(video.path)
        if (!file.exists()) {
          android.util.Log.e("ThumbnailRepository", "File does not exist: ${video.path}")
          return@runCatching null
        }

        val thumbnail = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
          android.media.ThumbnailUtils.createVideoThumbnail(
            file,
            android.util.Size(dimension, dimension),
            null
          )
        } else {
          @Suppress("DEPRECATION")
          android.media.ThumbnailUtils.createVideoThumbnail(
            video.path,
            android.provider.MediaStore.Video.Thumbnails.MINI_KIND
          )?.let { thumb ->
            // Scale to desired dimension
            Bitmap.createScaledBitmap(
              thumb,
              dimension,
              (dimension * thumb.height) / thumb.width,
              true
            ).also {
              if (it != thumb) thumb.recycle()
            }
          }
        }

        if (thumbnail != null) {
          android.util.Log.d("ThumbnailRepository", "ThumbnailUtils thumbnail generated successfully for ${video.displayName}")
          rotateIfNeeded(video, thumbnail)
        } else {
          android.util.Log.e("ThumbnailRepository", "ThumbnailUtils returned null for ${video.displayName}")
          null
        }
      }.onFailure { e ->
        android.util.Log.e("ThumbnailRepository", "ThumbnailUtils thumbnail generation failed for ${video.displayName}", e)
      }.getOrNull()
    }
  }

  private fun isNetworkUrl(path: String): Boolean {
    return path.startsWith("http://", ignoreCase = true) ||
      path.startsWith("https://", ignoreCase = true) ||
      path.startsWith("rtmp://", ignoreCase = true) ||
      path.startsWith("rtsp://", ignoreCase = true) ||
      path.startsWith("ftp://", ignoreCase = true) ||
      path.startsWith("sftp://", ignoreCase = true)
  }

  private fun folderSignature(
    videos: List<Video>,
    widthPx: Int,
    heightPx: Int,
  ): String {
    val md = MessageDigest.getInstance("MD5")
    md.update("$widthPx|$heightPx|".toByteArray())
    for (v in videos) {
      md.update(v.path.toByteArray())
      md.update("|".toByteArray())
      md.update(v.size.toString().toByteArray())
      md.update("|".toByteArray())
      md.update(v.dateModified.toString().toByteArray())
      md.update(";".toByteArray())
    }
    return md.digest().joinToString("") { b -> "%02x".format(b) }
  }
}
