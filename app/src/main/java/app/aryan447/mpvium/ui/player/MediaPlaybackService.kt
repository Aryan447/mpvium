package app.aryan447.mpvium.ui.player

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.support.v4.media.MediaBrowserCompat
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.media.MediaBrowserServiceCompat
import androidx.media.session.MediaButtonReceiver
import app.aryan447.mpvium.R
import `is`.xyz.mpv.MPV
import `is`.xyz.mpv.MPVNode
import app.aryan447.mpvium.preferences.PlayerPreferences
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Background playback service for mpv with MediaSession integration.
 */
class MediaPlaybackService :
  MediaBrowserServiceCompat(),
  MPV.EventObserver,
  KoinComponent {
  interface PlaybackActionListener {
    fun onSkipToNext()
    fun onSkipToPrevious()
  }

  companion object {
    private const val TAG = "MediaPlaybackService"
    private const val NOTIFICATION_ID = 1
    private const val NOTIFICATION_CHANNEL_ID = "mpvium_playback_channel"

    @Volatile
    internal var thumbnail: Bitmap? = null

    @Volatile
    var playbackActionListener: PlaybackActionListener? = null

    @Volatile
    private var isServiceRunning = false

    fun createNotificationChannel(context: Context) {
      val channel =
        NotificationChannel(
          NOTIFICATION_CHANNEL_ID,
          context.getString(R.string.notification_channel_name),
          NotificationManager.IMPORTANCE_LOW,
        ).apply {
          description = context.getString(R.string.notification_channel_description)
          setShowBadge(false)
          enableLights(false)
          enableVibration(false)
        }

      (context.getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
        .createNotificationChannel(channel)
    }
  }

  private val binder = MediaPlaybackBinder()
  private lateinit var mediaSession: MediaSessionCompat
  private val playerPreferences: PlayerPreferences by inject()

  private var mediaTitle = ""
  private var mediaArtist = ""
  private var paused = false

  inner class MediaPlaybackBinder : Binder() {
    fun getService() = this@MediaPlaybackService
  }

  override fun onCreate() {
    super.onCreate()
    Log.d(TAG, "Service created")

    isServiceRunning = true

    // Ensure notification channel exists before starting foreground service
    createNotificationChannel(this)

    setupMediaSession()

    // Only add MPV observer if MPV is initialized
    if (MpvPlayer.isReady) {
      try {
        MpvPlayer.mpv.addObserver(this)
        // Observe state/metadata properties; Android's MediaSession interpolates
        // playback position from (state, position, speed) without 1 Hz polling.
        MpvPlayer.mpv.observeProperty("pause", MPV.mpvFormat.MPV_FORMAT_FLAG)
        MpvPlayer.mpv.observeProperty("media-title", MPV.mpvFormat.MPV_FORMAT_STRING)
        MpvPlayer.mpv.observeProperty("metadata/artist", MPV.mpvFormat.MPV_FORMAT_STRING)
        MpvPlayer.mpv.observeProperty("speed", MPV.mpvFormat.MPV_FORMAT_DOUBLE)
        Log.d(TAG, "MPV observer registered")
      } catch (e: Exception) {
        Log.e(TAG, "Error registering MPV observer", e)
      }
    }
  }

  override fun onBind(intent: Intent): IBinder = binder

  @SuppressLint("ForegroundServiceType")
  override fun onStartCommand(
    intent: Intent?,
    flags: Int,
    startId: Int,
  ): Int {
    Log.d(TAG, "Service starting with startId: $startId")

    // Handle media button events
    intent?.let {
      MediaButtonReceiver.handleIntent(mediaSession, it)

      // Get media info from intent extras if available
      val title = it.getStringExtra("media_title")
      val artist = it.getStringExtra("media_artist")

      if (!title.isNullOrBlank()) {
        mediaTitle = title
        mediaArtist = artist ?: ""
        Log.d(TAG, "Media info from intent: $mediaTitle")
      }
    }

    // Fallback: Read current state from active backend if not provided via intent
    if (mediaTitle.isBlank()) {
      if (MpvPlayer.isReady) {
        mediaTitle = MpvPlayer.mpv.getPropertyString("media-title") ?: ""
        mediaArtist = MpvPlayer.mpv.getPropertyString("metadata/artist") ?: ""
      } else {
        mediaTitle = Media3PlayerHolder.current?.mediaTitle?.value ?: ""
      }
    }

    paused = if (MpvPlayer.isReady) {
      MpvPlayer.mpv.getPropertyBoolean("pause") == true
    } else {
      Media3PlayerHolder.current?.paused?.value == true
    }

    updateMediaSession()

    // Always start as foreground service with notification (like YouTube)
    try {
      val type =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
          0
        }
      ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(), type)
      Log.d(TAG, "Foreground service started successfully")
    } catch (e: SecurityException) {
      Log.w(TAG, "POST_NOTIFICATIONS permission not granted, proceeding without notification", e)
    } catch (e: Exception) {
      Log.e(TAG, "Error starting foreground service", e)
    }

    // Return START_NOT_STICKY so service doesn't restart if killed
    return START_NOT_STICKY
  }

  override fun onGetRoot(
    clientPackageName: String,
    clientUid: Int,
    rootHints: android.os.Bundle?,
  ) = BrowserRoot("root_id", null)

  override fun onLoadChildren(
    parentId: String,
    result: Result<MutableList<MediaBrowserCompat.MediaItem>>,
  ) {
    result.sendResult(mutableListOf())
  }

  fun setMediaInfo(
    title: String,
    artist: String,
    thumbnail: Bitmap? = null,
  ) {
    MediaPlaybackService.thumbnail = thumbnail
    mediaTitle = title
    mediaArtist = artist
    updateMediaSession()
  }

  private fun setupMediaSession() {
    mediaSession =
      MediaSessionCompat(this, TAG).apply {
        setCallback(
          object : MediaSessionCompat.Callback() {
            override fun onPlay() {
              Log.d(TAG, "onPlay called")
              if (MpvPlayer.isReady) {
                MpvPlayer.mpv.setPropertyBoolean("pause", false)
              } else {
                Media3PlayerHolder.current?.setPaused(false)
                paused = false
                updateMediaSession()
              }
            }

            override fun onPause() {
              Log.d(TAG, "onPause called")
              if (MpvPlayer.isReady) {
                MpvPlayer.mpv.setPropertyBoolean("pause", true)
              } else {
                Media3PlayerHolder.current?.setPaused(true)
                paused = true
                updateMediaSession()
              }
            }

            override fun onStop() {
              Log.d(TAG, "onStop called")
              stopSelf()
            }

            override fun onSkipToNext() {
              Log.d(TAG, "onSkipToNext called")
              val listener = playbackActionListener
              if (listener != null) {
                listener.onSkipToNext()
              } else if (MpvPlayer.isReady) {
                // Use precise seeking for videos shorter than 2 minutes (120 seconds) or if preference is enabled
                val duration = MpvPlayer.mpv.getPropertyInt("duration") ?: 0
                val shouldUsePreciseSeeking = playerPreferences.usePreciseSeeking.get() || duration < 120
                val seekMode = if (shouldUsePreciseSeeking) "relative+exact" else "relative+keyframes"
                MpvPlayer.mpv.command("seek", "10", seekMode)
              } else {
                Media3PlayerHolder.current?.seekBySeconds(10)
              }
            }

            override fun onSkipToPrevious() {
              Log.d(TAG, "onSkipToPrevious called")
              val listener = playbackActionListener
              if (listener != null) {
                listener.onSkipToPrevious()
              } else if (MpvPlayer.isReady) {
                // Use precise seeking for videos shorter than 2 minutes (120 seconds) or if preference is enabled
                val duration = MpvPlayer.mpv.getPropertyInt("duration") ?: 0
                val shouldUsePreciseSeeking = playerPreferences.usePreciseSeeking.get() || duration < 120
                val seekMode = if (shouldUsePreciseSeeking) "relative+exact" else "relative+keyframes"
                MpvPlayer.mpv.command("seek", "-10", seekMode)
              } else {
                Media3PlayerHolder.current?.seekBySeconds(-10)
              }
            }

            override fun onSeekTo(pos: Long) {
              Log.d(TAG, "onSeekTo called: $pos")
              if (MpvPlayer.isReady) {
                MpvPlayer.mpv.setPropertyDouble("time-pos", pos / 1000.0)
              } else {
                Media3PlayerHolder.current?.seekToSeconds(pos / 1000f)
              }
            }
          },
        )

        // Set flags to handle media buttons and transport controls
        setFlags(
          MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS or
            MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS,
        )

        isActive = true
      }
    sessionToken = mediaSession.sessionToken
  }

  private fun updateMediaSession() {
    try {
      // Ensure we have valid media title
      val title = mediaTitle.ifBlank { "Unknown Video" }

      // Update metadata
      val duration = if (MpvPlayer.isReady) {
        runCatching { MpvPlayer.mpv.getPropertyDouble("duration")?.times(1000)?.toLong() }.getOrNull() ?: 0L
      } else {
        (Media3PlayerHolder.current?.durationSeconds?.value ?: 0) * 1000L
      }

      val metadataBuilder =
        MediaMetadataCompat
          .Builder()
          .putString(MediaMetadataCompat.METADATA_KEY_TITLE, title)
          .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, mediaArtist)
          .putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_TITLE, title)
          .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, duration)

      thumbnail?.let {
        metadataBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, it)
        metadataBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_DISPLAY_ICON, it)
      }
      mediaSession.setMetadata(metadataBuilder.build())

      // Update playback state
      val position = if (MpvPlayer.isReady) {
        runCatching { MpvPlayer.mpv.getPropertyDouble("time-pos")?.times(1000)?.toLong() }.getOrNull() ?: 0L
      } else {
        ((Media3PlayerHolder.current?.precisePositionSeconds?.value ?: 0f) * 1000f).toLong()
      }

      val state = if (paused) PlaybackStateCompat.STATE_PAUSED else PlaybackStateCompat.STATE_PLAYING
      val speed = if (paused) 0f else if (MpvPlayer.isReady) {
        runCatching { MpvPlayer.mpv.getPropertyFloat("speed") }.getOrNull() ?: 1.0f
      } else {
        Media3PlayerHolder.current?.playbackSpeed?.value ?: 1.0f
      }

      mediaSession.setPlaybackState(
        PlaybackStateCompat
          .Builder()
          .setActions(
            PlaybackStateCompat.ACTION_PLAY or
              PlaybackStateCompat.ACTION_PAUSE or
              PlaybackStateCompat.ACTION_PLAY_PAUSE or
              PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
              PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
              PlaybackStateCompat.ACTION_STOP or
              PlaybackStateCompat.ACTION_SEEK_TO,
          ).setState(state, position, speed)
          .build(),
      )

      // Update notification
      updateNotification()
    } catch (e: Exception) {
      Log.e(TAG, "Error updating MediaSession", e)
    }
  }

  private fun updateNotification() {
    try {
      val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
      notificationManager.notify(NOTIFICATION_ID, buildNotification())
    } catch (e: SecurityException) {
      Log.w(TAG, "POST_NOTIFICATIONS permission not granted, skipping notification update", e)
    } catch (e: Exception) {
      Log.e(TAG, "Error updating notification", e)
    }
  }

  private fun buildNotification(): Notification {
    val openAppIntent =
      Intent(this, PlayerActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val pendingIntent =
      PendingIntent.getActivity(
        this,
        0,
        openAppIntent,
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
      )

    // Create notification actions
    val previousAction =
      NotificationCompat.Action(
        android.R.drawable.ic_media_previous,
        "Previous",
        MediaButtonReceiver.buildMediaButtonPendingIntent(
          this,
          PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS,
        ),
      )

    val playPauseAction =
      NotificationCompat.Action(
        if (paused) android.R.drawable.ic_media_play else android.R.drawable.ic_media_pause,
        if (paused) "Play" else "Pause",
        MediaButtonReceiver.buildMediaButtonPendingIntent(
          this,
          PlaybackStateCompat.ACTION_PLAY_PAUSE,
        ),
      )

    val nextAction =
      NotificationCompat.Action(
        android.R.drawable.ic_media_next,
        "Next",
        MediaButtonReceiver.buildMediaButtonPendingIntent(
          this,
          PlaybackStateCompat.ACTION_SKIP_TO_NEXT,
        ),
      )

    return NotificationCompat
      .Builder(this, NOTIFICATION_CHANNEL_ID)
      .setContentTitle(mediaTitle.ifBlank { "Unknown Video" })
      .setContentText(mediaArtist.ifBlank { getString(R.string.notification_playing) })
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setLargeIcon(thumbnail)
      .setContentIntent(pendingIntent)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .setOnlyAlertOnce(true)
      .setOngoing(!paused)
      .addAction(previousAction)
      .addAction(playPauseAction)
      .addAction(nextAction)
      .setStyle(
        androidx.media.app.NotificationCompat
          .MediaStyle()
          .setMediaSession(mediaSession.sessionToken)
          .setShowActionsInCompactView(0, 1, 2),
      ).setPriority(NotificationCompat.PRIORITY_LOW)
      .build()
  }

  // ==================== MPV Event Observers ====================

  override fun eventProperty(property: String) {}

  override fun eventProperty(
    property: String,
    value: Long,
  ) {}

  override fun eventProperty(
    property: String,
    value: Boolean,
  ) {
    if (property == "pause") {
      paused = value
      updateMediaSession()
    }
  }

  override fun eventProperty(
    property: String,
    value: String,
  ) {
    when (property) {
      "media-title" -> {
        if (value.isNotBlank()) {
          mediaTitle = value
          updateMediaSession()
        }
      }
      "metadata/artist" -> {
        mediaArtist = value
        updateMediaSession()
      }
    }
  }

  override fun eventProperty(
    property: String,
    value: Double,
  ) {
    if (property == "speed") {
      updateMediaSession()
    }
  }

  override fun eventProperty(
    property: String,
    value: MPVNode,
  ) {}

  override fun event(eventId: Int, data: MPVNode) {
    when (eventId) {
      MPV.mpvEvent.MPV_EVENT_PLAYBACK_RESTART -> updateMediaSession()
      MPV.mpvEvent.MPV_EVENT_SHUTDOWN -> {
        Log.d(TAG, "MPV shutdown event received, stopping service")
        stopSelf()
      }
    }
  }

  override fun onDestroy() {
    try {
      Log.d(TAG, "Service destroyed")

      isServiceRunning = false

      // Remove MPV observer safely
      if (MpvPlayer.isReady) {
        try {
          MpvPlayer.mpv.removeObserver(this)
        } catch (e: Exception) {
          Log.e(TAG, "Error removing MPV observer", e)
        }
      }

      // Stop foreground and remove notification explicitly
      try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
          stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
          @Suppress("DEPRECATION")
          stopForeground(true)
        }
      } catch (e: Exception) {
        Log.e(TAG, "Error stopping foreground", e)
      }

      // Cancel notification explicitly to ensure cleanup
      try {
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(NOTIFICATION_ID)
      } catch (e: Exception) {
        Log.e(TAG, "Error canceling notification", e)
      }

      // Release media session
      try {
        mediaSession.isActive = false
        mediaSession.release()
      } catch (e: Exception) {
        Log.e(TAG, "Error releasing media session", e)
      }

      // Clear thumbnail to prevent memory leak
      thumbnail = null

      Log.d(TAG, "Service cleanup completed")
      super.onDestroy()
    } catch (e: Exception) {
      Log.e(TAG, "Error in onDestroy", e)
      super.onDestroy()
    }
  }

  override fun onTaskRemoved(rootIntent: Intent?) {
    Log.d(TAG, "Task removed - saving checkpoint and cleaning up service")
    try {
      try {
        PlayerActivity.onTaskRemovedCheckpoint?.invoke()
      } catch (e: Exception) {
        Log.e(TAG, "Error saving checkpoint in onTaskRemoved", e)
      }

      // Kill playback immediately when task is removed
      try {
        if (MpvPlayer.isReady) {
          MpvPlayer.mpv.command("quit")
          Log.d(TAG, "MPV quit command sent")
        }
        Media3PlayerHolder.current?.release()
      } catch (e: Exception) {
        Log.e(TAG, "Error stopping playback in onTaskRemoved", e)
      }

      // Stop foreground and remove notification when task is removed
      try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
          stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
          @Suppress("DEPRECATION")
          stopForeground(true)
        }
      } catch (e: Exception) {
        Log.e(TAG, "Error stopping foreground in onTaskRemoved", e)
      }

      // Cancel notification explicitly
      try {
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(NOTIFICATION_ID)
      } catch (e: Exception) {
        Log.e(TAG, "Error canceling notification in onTaskRemoved", e)
      }

      // Clear thumbnail
      thumbnail = null

      // Stop the service which will trigger cleanup
      stopSelf()

      // Force kill the process to ensure everything stops
      android.os.Process.killProcess(android.os.Process.myPid())
    } catch (e: Exception) {
      Log.e(TAG, "Error in onTaskRemoved", e)
      // Force kill even if there's an error
      android.os.Process.killProcess(android.os.Process.myPid())
    }
    super.onTaskRemoved(rootIntent)
  }
}
