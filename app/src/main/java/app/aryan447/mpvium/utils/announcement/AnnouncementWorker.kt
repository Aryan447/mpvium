package app.aryan447.mpvium.utils.announcement

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.aryan447.mpvium.preferences.AppearancePreferences
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.concurrent.TimeUnit

/**
 * Periodically fetches remote announcements and subscribed TV episode releases,
 * stores them in the persistent inbox, and posts local notifications when permitted.
 */
class AnnouncementWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params), KoinComponent {

  private val repository: AnnouncementRepository by inject()
  private val episodeReleaseChecker: EpisodeReleaseChecker by inject()
  private val appearancePreferences: AppearancePreferences by inject()

  override suspend fun doWork(): Result {
    val interval = appearancePreferences.notificationCheckInterval.get()
    if (interval == NotificationCheckInterval.Never || !appearancePreferences.announcementsEnabled.get()) {
      return Result.success()
    }

    val seenIds = appearancePreferences.seenAnnouncementIds.get()
    val eligibleAnnouncements = repository.filterEligible(
      announcements = repository.fetchAnnouncements(),
      seenIds = seenIds,
    )

    val episodeAlerts = runCatching { episodeReleaseChecker.checkForNewEpisodes() }.getOrDefault(emptyList())

    val inboxItems = eligibleAnnouncements.map {
      NotificationItem(
        id = it.id,
        title = it.title,
        body = it.body,
        type = it.type,
        url = it.url,
      )
    } + episodeAlerts.map { it.notificationItem }

    if (inboxItems.isNotEmpty()) {
      appearancePreferences.addNotificationsToInbox(inboxItems)
    }

    val allToNotify = eligibleAnnouncements + episodeAlerts.map { it.announcement }
    if (allToNotify.isEmpty()) {
      return Result.success()
    }

    val postedAnnouncementIds = mutableSetOf<String>()
    for (item in allToNotify) {
      if (AnnouncementNotificationHelper.postNotification(applicationContext, item) &&
        item.type != NotificationItem.TYPE_EPISODE
      ) {
        postedAnnouncementIds.add(item.id)
      }
    }

    if (postedAnnouncementIds.isNotEmpty()) {
      appearancePreferences.seenAnnouncementIds.set(seenIds + postedAnnouncementIds)
    }

    return Result.success()
  }

  companion object {
    const val WORK_NAME = "mpvium_announcements_sync"

    fun schedulePeriodic(
      context: Context,
      interval: NotificationCheckInterval = NotificationCheckInterval.Every12Hours,
    ) {
      if (interval == NotificationCheckInterval.Never) {
        cancel(context)
        return
      }

      val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

      val request = PeriodicWorkRequestBuilder<AnnouncementWorker>(interval.minutes, TimeUnit.MINUTES)
        .setConstraints(constraints)
        .build()

      WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        WORK_NAME,
        ExistingPeriodicWorkPolicy.UPDATE,
        request,
      )
    }

    fun cancel(context: Context) {
      WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }
  }
}
