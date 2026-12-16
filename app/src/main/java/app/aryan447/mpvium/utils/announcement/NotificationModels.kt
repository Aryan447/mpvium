package app.aryan447.mpvium.utils.announcement

import androidx.annotation.StringRes
import app.aryan447.mpvium.R
import kotlinx.serialization.Serializable

/**
 * How often background workers check for new announcements and subscribed episode releases.
 */
enum class NotificationCheckInterval(
  val hours: Long,
  @param:StringRes val titleRes: Int,
) {
  Every6Hours(6L, R.string.pref_notifications_interval_6h),
  Every12Hours(12L, R.string.pref_notifications_interval_12h),
  Every24Hours(24L, R.string.pref_notifications_interval_24h),
  Never(0L, R.string.pref_notifications_interval_never),
}

/**
 * Persistent notification entry shown in the Home -> Notifications inbox until deleted.
 */
@Serializable
data class NotificationItem(
  val id: String,
  val title: String,
  val body: String,
  val type: String = Announcement.TYPE_ANNOUNCEMENT,
  val url: String? = null,
  val seriesId: String? = null,
  val receivedAtMillis: Long = System.currentTimeMillis(),
  val isRead: Boolean = false,
) {
  companion object {
    const val TYPE_EPISODE = "episode"
  }
}

/**
 * Per-series subscription for newly aired TMDB episodes.
 */
@Serializable
data class EpisodeSubscription(
  val seriesId: String,
  val title: String,
  val tmdbId: Int? = null,
  val imdbId: String? = null,
  val lastNotifiedSeason: Int = 1,
  val lastNotifiedEpisode: Int = 0,
  val subscribedAtMillis: Long = System.currentTimeMillis(),
)
