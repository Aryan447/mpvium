package app.aryan447.mpvium.utils.announcement

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import app.aryan447.mpvium.MainActivity
import app.aryan447.mpvium.R
import app.aryan447.mpvium.utils.DeviceUtils

/**
 * Manages the dedicated notification channel and local notifications for announcements.
 */
object AnnouncementNotificationHelper {
  const val CHANNEL_ID = "mpvium_announcements"

  fun createNotificationChannel(context: Context) {
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    val channel = NotificationChannel(
      CHANNEL_ID,
      context.getString(R.string.announcement_channel_name),
      NotificationManager.IMPORTANCE_DEFAULT,
    ).apply {
      description = context.getString(R.string.announcement_channel_description)
    }
    manager.createNotificationChannel(channel)
  }

  fun hasNotificationPermission(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
    return ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.POST_NOTIFICATIONS,
    ) == PackageManager.PERMISSION_GRANTED
  }

  /**
   * Posts a local notification for [announcement] if `POST_NOTIFICATIONS` is granted
   * and the device is not Android TV. Returns true if the notification was posted.
   */
  fun postNotification(context: Context, announcement: Announcement): Boolean {
    if (DeviceUtils.isTv(context) || !hasNotificationPermission(context)) {
      return false
    }

    createNotificationChannel(context)

    val url = announcement.url?.takeIf {
      it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
    }
    val tapIntent = if (url != null) {
      Intent(Intent.ACTION_VIEW, url.toUri()).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
    } else {
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    }

    val pendingIntent = PendingIntent.getActivity(
      context,
      announcement.id.hashCode(),
      tapIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle(announcement.title)
      .setContentText(announcement.body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(announcement.body))
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)
      .build()

    return try {
      NotificationManagerCompat.from(context).notify(announcement.id.hashCode(), notification)
      true
    } catch (_: SecurityException) {
      false
    }
  }
}
