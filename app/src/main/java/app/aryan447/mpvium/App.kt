package app.aryan447.mpvium

import android.app.Application
import app.aryan447.mpvium.database.repository.VideoMetadataCacheRepository
import app.aryan447.mpvium.di.DatabaseModule
import app.aryan447.mpvium.di.FileManagerModule
import app.aryan447.mpvium.di.PreferencesModule
import app.aryan447.mpvium.preferences.AppearancePreferences
import app.aryan447.mpvium.presentation.crash.CrashActivity
import app.aryan447.mpvium.presentation.crash.GlobalExceptionHandler
import app.aryan447.mpvium.utils.announcement.AnnouncementNotificationHelper
import app.aryan447.mpvium.utils.announcement.AnnouncementWorker
import app.aryan447.mpvium.utils.media.MediaLibraryEvents
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.annotation.KoinExperimentalAPI

@OptIn(KoinExperimentalAPI::class)
class App : Application() {
  private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private val metadataCache: VideoMetadataCacheRepository by inject()
  private val appearancePreferences: AppearancePreferences by inject()

  override fun onCreate() {
    super.onCreate()

    // Initialize Koin
    startKoin {
      androidContext(this@App)
      modules(
        PreferencesModule,
        DatabaseModule,
        FileManagerModule,
        app.aryan447.mpvium.di.domainModule,
      )
    }

    Thread.setDefaultUncaughtExceptionHandler(GlobalExceptionHandler(applicationContext, CrashActivity::class.java))

    // Perform cache maintenance on app startup (non-blocking)
    applicationScope.launch {
      runCatching {
        metadataCache.performMaintenance()
      }
    }

    // Trigger media scan on app launch to detect new videos
    applicationScope.launch {
      runCatching {
        triggerMediaScanOnLaunch()
      }
    }

    // Create notification channel and schedule periodic announcement sync if enabled
    AnnouncementNotificationHelper.createNotificationChannel(this)
    if (appearancePreferences.announcementsEnabled.get()) {
      AnnouncementWorker.schedulePeriodic(this, appearancePreferences.notificationCheckInterval.get())
    }
  }

  /**
   * Trigger a media scan on app launch to ensure MediaStore is up-to-date
   * This helps detect videos added by external apps while the app was closed
   */
  private fun triggerMediaScanOnLaunch() {
    try {
      val externalStorage = android.os.Environment.getExternalStorageDirectory()

      android.media.MediaScannerConnection.scanFile(
        this,
        arrayOf(externalStorage.absolutePath),
        null, // Let MediaScanner detect all media types
      ) { path, uri ->
        android.util.Log.d("App", "Launch media scan completed for: $path")
        // Notify the app that media library may have changed
        MediaLibraryEvents.notifyChanged()
      }

      android.util.Log.d("App", "Triggered media scan on app launch")
    } catch (e: Exception) {
      android.util.Log.e("App", "Failed to trigger media scan on launch", e)
    }
  }
}
