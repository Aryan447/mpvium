
package app.aryan447.mpvium.preferences

import app.aryan447.mpvium.domain.player.ControlsHideDelay
import app.aryan447.mpvium.preferences.preference.PreferenceStore
import app.aryan447.mpvium.preferences.preference.getEnum
import app.aryan447.mpvium.ui.player.FullSwipeSeekMode
import app.aryan447.mpvium.ui.player.HoldGestureMode
import app.aryan447.mpvium.ui.player.PlayerOrientation
import app.aryan447.mpvium.ui.player.PlayerTitleMode
import app.aryan447.mpvium.ui.player.RepeatMode
import app.aryan447.mpvium.ui.player.SavePositionInterval
import app.aryan447.mpvium.ui.player.StreamQuality
import app.aryan447.mpvium.ui.player.VideoAspect

class PlayerPreferences(
  preferenceStore: PreferenceStore,
) {
  val orientation = preferenceStore.getEnum("player_orientation", PlayerOrientation.Video)
  val invertDuration = preferenceStore.getBoolean("invert_duration")
  val showEndTime = preferenceStore.getBoolean("show_end_time", false)
  val holdForMultipleSpeed = preferenceStore.getFloat("hold_for_multiple_speed", 2f)
  val holdGestureMode = preferenceStore.getEnum("hold_gesture_mode", HoldGestureMode.SpeedBoost)
  val showDynamicSpeedOverlay = preferenceStore.getBoolean("show_dynamic_speed_overlay", true)
  val holdSpeedWhenLocked = preferenceStore.getBoolean("hold_speed_when_locked", true)
  val showDoubleTapOvals = preferenceStore.getBoolean("show_double_tap_ovals", true)
  val showSeekTimeWhileSeeking = preferenceStore.getBoolean("show_seek_time_while_seeking", true)
  val usePreciseSeeking = preferenceStore.getBoolean("use_precise_seeking", false)
  val accidentalSeekUndo = preferenceStore.getBoolean("accidental_seek_undo", true)

  val brightnessGesture = preferenceStore.getBoolean("gestures_brightness", true)
  val volumeGesture = preferenceStore.getBoolean("volume_brightness", true)
  val usePreciseVolume = preferenceStore.getBoolean("use_precise_volume", true)
  val pinchToZoomGesture = preferenceStore.getBoolean("pinch_to_zoom_gesture", true)
  val pinchToResizeSubtitles = preferenceStore.getBoolean("pinch_to_resize_subtitles_gesture", true)
  val horizontalSwipeToSeek = preferenceStore.getBoolean("horizontal_swipe_to_seek", true)
  val trackpadGestures = preferenceStore.getBoolean("trackpad_gestures", false)
  val horizontalSwipeSecondsPerCm = preferenceStore.getFloat("horizontal_swipe_seconds_per_cm", 7f)
  val fullSwipeSeekMode = preferenceStore.getEnum("full_swipe_seek_mode", FullSwipeSeekMode.ThreeMinutes)
  val verticalSwipeSensitivity = preferenceStore.getFloat("vertical_swipe_sensitivity", 1f)

  val customAspectRatios = preferenceStore.getStringSet("custom_aspect_ratios", emptySet())

  val defaultSpeed = preferenceStore.getFloat("default_speed", 1f)
  val speedPresets =
    preferenceStore.getStringSet(
      "default_speed_presets",
      setOf("0.25", "0.5", "0.75", "1.0", "1.25", "1.5", "1.75", "2.0", "2.5", "3.0", "3.5", "4.0"),
    )
  val displayVolumeAsPercentage = preferenceStore.getBoolean("display_volume_as_percentage", true)
  val swapVolumeAndBrightness = preferenceStore.getBoolean("display_volume_on_right")
  val showLoadingCircle = preferenceStore.getBoolean("show_loading_circle", true)
  val showVignette = preferenceStore.getBoolean("show_vignette", true)
  val savePositionOnQuit = preferenceStore.getBoolean("save_position", true)
  val savePositionInterval = preferenceStore.getEnum("save_position_interval", SavePositionInterval.ThirtySeconds)
  val timeAwareResumeRewind = preferenceStore.getBoolean("time_aware_resume_rewind", true)

  val closeAfterReachingEndOfVideo = preferenceStore.getBoolean("close_after_eof", true)

  val rememberBrightness = preferenceStore.getBoolean("remember_brightness")
  val defaultBrightness = preferenceStore.getFloat("default_brightness", -1f)

  val allowGesturesInPanels = preferenceStore.getBoolean("allow_gestures_in_panels")
  val showSystemStatusBar = preferenceStore.getBoolean("show_system_status_bar")
  val showSystemNavigationBar = preferenceStore.getBoolean("show_system_navigation_bar")
  val reduceMotion = preferenceStore.getBoolean("reduce_motion", true)
  val darkRoomComfort = preferenceStore.getBoolean("dark_room_comfort", false)
  val playerTimeToDisappear = preferenceStore.getInt("player_time_to_disappear", ControlsHideDelay.DEFAULT)

  val defaultVideoZoom = preferenceStore.getFloat("default_video_zoom", 0f)
  val panAndZoomEnabled = preferenceStore.getBoolean("pan_and_zoom_enabled", false)

  val includeSubtitlesInSnapshot = preferenceStore.getBoolean("include_subtitles_in_snapshot", false)

  val playlistMode = preferenceStore.getBoolean("playlist_mode", true)
  val playlistViewMode = preferenceStore.getBoolean("playlist_view_mode_list", true) // true = list, false = grid

  val useWavySeekbar = preferenceStore.getBoolean("use_wavy_seekbar", true)

  val skipIntroEnabled = preferenceStore.getBoolean("skip_intro_enabled", true)
  val nextEpisodeEnabled = preferenceStore.getBoolean("next_episode_enabled", true)
  val customSkipDuration = preferenceStore.getInt("custom_skip_duration", 90)
  val skipIntroDuration = preferenceStore.getInt("skip_intro_duration", 90)
  val skipRecapDuration = preferenceStore.getInt("skip_recap_duration", 90)
  val autoSkipIntroCountdown = preferenceStore.getBoolean("auto_skip_intro_countdown", false)

  val repeatMode = preferenceStore.getEnum("repeat_mode", RepeatMode.OFF)
  val shuffleEnabled = preferenceStore.getBoolean("shuffle_enabled", false)

  // New: autoplay next video when current file ends
  val autoplayNextVideo = preferenceStore.getBoolean("autoplay_next_video", true)

  // Master toggle for clean titles on shows and movies. When off, the raw filename is shown.
  val showEpisodeHeader = preferenceStore.getBoolean("show_episode_header", true)

  // Clean title style, shown when the master toggle is on. Two lines is the default.
  val titleMode = preferenceStore.getEnum("player_title_mode", PlayerTitleMode.TwoLine)

  // Replace show/movie title text in player controls with its official title logo when available.
  val showPlayerTitleLogo = preferenceStore.getBoolean("show_player_title_logo", true)

  // Briefly display a content rating badge when playback starts.
  val showContentRatingOnStart = preferenceStore.getBoolean("show_content_rating_on_start", true)

  val autoPiPOnNavigation = preferenceStore.getBoolean("auto_pip_on_navigation", false)

  val keepScreenOnWhenPaused = preferenceStore.getBoolean("keep_screen_on_when_paused", false)

  // Persist aspect ratio setting (default to Fit)
  val defaultVideoAspect = preferenceStore.getEnum("default_video_aspect", VideoAspect.Fit)
  val defaultCustomAspectRatio = preferenceStore.getObject(
    key = "default_custom_aspect_ratio",
    defaultValue = -1.0,
    serializer = { it.toString() },
    deserializer = { it.toDoubleOrNull() ?: -1.0 }
  )

  val defaultStreamQuality = preferenceStore.getEnum("default_stream_quality", StreamQuality.Auto)

}
