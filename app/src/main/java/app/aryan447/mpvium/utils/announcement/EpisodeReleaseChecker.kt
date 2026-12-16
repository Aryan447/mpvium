package app.aryan447.mpvium.utils.announcement

import app.aryan447.mpvium.preferences.AppearancePreferences
import app.aryan447.mpvium.repository.wyzie.WyzieEpisode
import app.aryan447.mpvium.repository.wyzie.WyzieSearchRepository
import java.time.LocalDate

/**
 * Checks subscribed TV shows on TMDB/Cinemeta for newly aired episodes.
 */
class EpisodeReleaseChecker(
  private val wyzieSearchRepository: WyzieSearchRepository,
  private val appearancePreferences: AppearancePreferences,
) {

  data class EpisodeReleaseAlert(
    val announcement: Announcement,
    val notificationItem: NotificationItem,
  )

  /**
   * Checks every subscribed series and returns newly aired episode alerts,
   * advancing each subscription's progress so the same episode is not notified twice.
   */
  suspend fun checkForNewEpisodes(today: LocalDate = LocalDate.now()): List<EpisodeReleaseAlert> {
    val subscriptions = appearancePreferences.episodeSubscriptions.get()
    if (subscriptions.isEmpty()) return emptyList()

    val alerts = mutableListOf<EpisodeReleaseAlert>()
    for (sub in subscriptions) {
      val tmdbId = sub.tmdbId ?: wyzieSearchRepository.resolveTmdbIdForSeries(sub.title) ?: continue
      val currentSeasonEps = wyzieSearchRepository
        .getSeasonEpisodes(tmdbId, sub.lastNotifiedSeason, sub.imdbId)
        .getOrDefault(emptyList())
      val nextSeasonEps = wyzieSearchRepository
        .getSeasonEpisodes(tmdbId, sub.lastNotifiedSeason + 1, sub.imdbId)
        .getOrDefault(emptyList())

      val newlyAired = filterNewlyAired(
        episodes = currentSeasonEps + nextSeasonEps,
        lastSeason = sub.lastNotifiedSeason,
        lastEpisode = sub.lastNotifiedEpisode,
        today = today,
      )
      if (newlyAired.isEmpty()) continue

      val latest = newlyAired.last()
      appearancePreferences.updateEpisodeSubscriptionProgress(
        seriesId = sub.seriesId,
        season = latest.season_number,
        episode = latest.episode_number,
      )

      for (ep in newlyAired) {
        val code = "S%02dE%02d".format(ep.season_number, ep.episode_number)
        val id = "episode:${sub.seriesId}:$code"
        val title = "${sub.title} · $code"
        val body = ep.name?.takeIf { it.isNotBlank() }?.let {
          "\"$it\" is now out."
        } ?: "New episode is now out."

        alerts.add(
          EpisodeReleaseAlert(
            announcement = Announcement(
              id = id,
              title = title,
              body = body,
              type = NotificationItem.TYPE_EPISODE,
            ),
            notificationItem = NotificationItem(
              id = id,
              title = title,
              body = body,
              type = NotificationItem.TYPE_EPISODE,
              seriesId = sub.seriesId,
            ),
          ),
        )
      }
    }
    return alerts
  }

  /**
   * Finds the earliest upcoming episode after ([lastSeason], [lastEpisode]) airing today or later.
   */
  suspend fun findNextUpcomingEpisode(
    title: String,
    tmdbId: Int?,
    lastSeason: Int,
    lastEpisode: Int,
    today: LocalDate = LocalDate.now(),
  ): WyzieEpisode? {
    val resolvedId = tmdbId ?: wyzieSearchRepository.resolveTmdbIdForSeries(title) ?: return null
    val currentSeasonEps = wyzieSearchRepository
      .getSeasonEpisodes(resolvedId, lastSeason)
      .getOrDefault(emptyList())
    val nextSeasonEps = wyzieSearchRepository
      .getSeasonEpisodes(resolvedId, lastSeason + 1)
      .getOrDefault(emptyList())

    return selectNextUpcomingEpisode(
      episodes = currentSeasonEps + nextSeasonEps,
      lastSeason = lastSeason,
      lastEpisode = lastEpisode,
      today = today,
    )
  }

  companion object {
    fun selectNextUpcomingEpisode(
      episodes: List<WyzieEpisode>,
      lastSeason: Int,
      lastEpisode: Int,
      today: LocalDate = LocalDate.now(),
    ): WyzieEpisode? {
      return episodes
        .filter { ep ->
          val isNewer = ep.season_number > lastSeason ||
            (ep.season_number == lastSeason && ep.episode_number > lastEpisode)
          if (!isNewer) return@filter false

          val airDate = ep.air_date?.take(10)?.let { raw ->
            runCatching { LocalDate.parse(raw) }.getOrNull()
          } ?: return@filter false

          !airDate.isBefore(today)
        }
        .sortedWith(compareBy<WyzieEpisode> { it.season_number }.thenBy { it.episode_number })
        .firstOrNull()
    }
    fun filterNewlyAired(
      episodes: List<WyzieEpisode>,
      lastSeason: Int,
      lastEpisode: Int,
      today: LocalDate = LocalDate.now(),
    ): List<WyzieEpisode> {
      return episodes
        .filter { ep ->
          val isNewer = ep.season_number > lastSeason ||
            (ep.season_number == lastSeason && ep.episode_number > lastEpisode)
          if (!isNewer) return@filter false

          val airDate = ep.air_date?.take(10)?.let { raw ->
            runCatching { LocalDate.parse(raw) }.getOrNull()
          } ?: return@filter false

          !airDate.isAfter(today)
        }
        .sortedWith(compareBy<WyzieEpisode> { it.season_number }.thenBy { it.episode_number })
    }
  }
}
