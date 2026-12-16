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
 * Periodically fetches remote announcements and posts local notifications when permitted.
 */
class AnnouncementWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params), KoinComponent {

  private val repository: AnnouncementRepository by inject()
  private val appearancePreferences: AppearancePreferences by inject()

  override suspend fun doWork(): Result {
    if (!appearancePreferences.announcementsEnabled.get()) {
      return Result.success()
    }

    val seenIds = appearancePreferences.seenAnnouncementIds.get()
    val announcements = repository.fetchAnnouncements()
    val eligible = repository.filterEligible(announcements, seenIds)
    if (eligible.isEmpty()) {
      return Result.success()
    }

    val newlyPosted = mutableSetOf<String>()
    for (item in eligible) {
      if (AnnouncementNotificationHelper.postNotification(applicationContext, item)) {
        newlyPosted.add(item.id)
      }
    }

    if (newlyPosted.isNotEmpty()) {
      appearancePreferences.seenAnnouncementIds.set(seenIds + newlyPosted)
    }

    return Result.success()
  }

  companion object {
    const val WORK_NAME = "mpvium_announcements_sync"

    fun schedulePeriodic(context: Context) {
      val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

      val request = PeriodicWorkRequestBuilder<AnnouncementWorker>(12, TimeUnit.HOURS)
        .setConstraints(constraints)
        .build()

      WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        WORK_NAME,
        ExistingPeriodicWorkPolicy.KEEP,
        request,
      )
    }

    fun cancel(context: Context) {
      WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }
  }
}
