package app.aryan447.mpvium.utils.announcement

import android.util.Log
import app.aryan447.mpvium.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.time.Instant

/**
 * Fetches and filters pull-based announcements from the configured GitHub Gist raw URL.
 */
class AnnouncementRepository(
  private val client: OkHttpClient,
) {
  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
  }

  /**
   * Fetches announcements from [feedUrl]. Returns an empty list if the URL is unconfigured,
   * unreachable, or returns invalid JSON.
   */
  suspend fun fetchAnnouncements(
    feedUrl: String = BuildConfig.ANNOUNCEMENTS_GIST_URL,
  ): List<Announcement> = withContext(Dispatchers.IO) {
    if (feedUrl.isBlank() || feedUrl.contains("<GIST_ID>")) {
      return@withContext emptyList()
    }

    runCatching {
      val request = Request.Builder()
        .url(feedUrl)
        .header("Accept", "application/json")
        .build()

      client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
          Log.w(TAG, "Announcements fetch failed with HTTP ${response.code}")
          return@use emptyList()
        }
        val body = response.body.string()
        if (body.isBlank()) return@use emptyList()
        json.decodeFromString<List<Announcement>>(body)
      }
    }.onFailure { error ->
      Log.w(TAG, "Failed to fetch announcements", error)
    }.getOrDefault(emptyList())
  }

  /**
   * Filters [announcements] to those eligible for display on this build and app version.
   */
  fun filterEligible(
    announcements: List<Announcement>,
    seenIds: Set<String>,
    currentVersion: String = BuildConfig.VERSION_NAME.substringBefore("-"),
    now: Instant = Instant.now(),
    updateFeatureEnabled: Boolean = BuildConfig.ENABLE_UPDATE_FEATURE,
  ): List<Announcement> {
    return announcements.filter { item ->
      if (item.id.isBlank() || item.id in seenIds) return@filter false
      if (item.isUpdate && !updateFeatureEnabled) return@filter false

      val expiry = item.expiresAt?.takeIf { it.isNotBlank() }?.let { raw ->
        runCatching { Instant.parse(raw) }.getOrNull()
      }
      if (expiry != null && now.isAfter(expiry)) return@filter false

      val minVer = item.minVersion?.takeIf { it.isNotBlank() }
      if (minVer != null && compareVersions(currentVersion, minVer) < 0) return@filter false

      val maxVer = item.maxVersion?.takeIf { it.isNotBlank() }
      if (maxVer != null && compareVersions(currentVersion, maxVer) > 0) return@filter false

      true
    }
  }

  companion object {
    private const val TAG = "AnnouncementRepository"

    /**
     * Compares two dotted version strings numerically (e.g. "1.6.2" vs "1.6.10").
     */
    fun compareVersions(a: String, b: String): Int {
      val aParts = a.substringBefore("-").removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
      val bParts = b.substringBefore("-").removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
      val count = maxOf(aParts.size, bParts.size)
      for (i in 0 until count) {
        val av = aParts.getOrElse(i) { 0 }
        val bv = bParts.getOrElse(i) { 0 }
        if (av != bv) return av.compareTo(bv)
      }
      return 0
    }
  }
}
