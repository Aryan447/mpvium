package app.aryan447.mpvium.ui.player

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Fast, bounded-time probe to detect whether a media URI contains a Dolby Vision video track.
 * Used when [PlaybackEngine.Auto] is selected so Dolby Vision files route to Media3 while all
 * other media stays on libmpv.
 */
object DolbyVisionDetector {
  private const val TAG = "DolbyVisionDetector"
  private const val PROBE_TIMEOUT_MS = 900L

  suspend fun isDolbyVision(
    context: Context,
    uri: Uri,
    headers: Map<String, String>? = null,
  ): Boolean = withTimeoutOrNull(PROBE_TIMEOUT_MS) {
    withContext(Dispatchers.IO) {
      val extractor = MediaExtractor()
      try {
        val scheme = uri.scheme?.lowercase()
        when (scheme) {
          "http", "https" -> extractor.setDataSource(uri.toString(), headers)
          "content", "file", null -> extractor.setDataSource(context, uri, headers)
          else -> return@withContext false
        }

        val trackCount = extractor.trackCount
        for (i in 0 until trackCount) {
          val format = extractor.getTrackFormat(i)
          val mime = format.getString(MediaFormat.KEY_MIME)?.lowercase().orEmpty()
          if (mime == MediaFormat.MIMETYPE_VIDEO_DOLBY_VISION) {
            return@withContext true
          }
          if (mime.startsWith("video/") && format.containsKey("codecs-string")) {
            val codecs = format.getString("codecs-string")?.lowercase().orEmpty()
            if (codecs.contains("dvhe") || codecs.contains("dvh1") || codecs.contains("dvav") || codecs.contains("dva1")) {
              return@withContext true
            }
          }
        }
        false
      } catch (e: Exception) {
        Log.d(TAG, "Dolby Vision probe skipped for $uri: ${e.message}")
        false
      } finally {
        runCatching { extractor.release() }
      }
    }
  } ?: false
}
