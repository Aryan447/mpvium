package app.aryan447.mpvium.ui.player

import androidx.annotation.StringRes
import app.aryan447.mpvium.R
import app.aryan447.mpvium.preferences.DecoderPreferences
import app.aryan447.mpvium.preferences.preference.Preference

enum class PlayerOrientation(
  @StringRes val titleRes: Int,
) {
  Free(R.string.pref_player_orientation_free),
  Video(R.string.pref_player_orientation_video),
  Portrait(R.string.pref_player_orientation_portrait),
  ReversePortrait(R.string.pref_player_orientation_reverse_portrait),
  SensorPortrait(R.string.pref_player_orientation_sensor_portrait),
  Landscape(R.string.pref_player_orientation_landscape),
  ReverseLandscape(R.string.pref_player_orientation_reverse_landscape),
  SensorLandscape(R.string.pref_player_orientation_sensor_landscape),
}

enum class VideoAspect(
  @StringRes val titleRes: Int,
) {
  Crop(R.string.player_aspect_crop),
  Fit(R.string.player_aspect_fit),
  Stretch(R.string.player_aspect_stretch),
  DynamicCrop(R.string.player_aspect_dynamic_crop),
}

enum class SingleActionGesture(
  @StringRes val titleRes: Int,
) {
  None(R.string.pref_gesture_double_tap_none),
  Seek(R.string.pref_gesture_double_tap_seek),
  PlayPause(R.string.pref_gesture_double_tap_play),
  Custom(R.string.pref_gesture_double_tap_custom),
  ClarifyRewind(R.string.pref_gesture_clarify_rewind),
}

enum class TvClarifyKey(
  @StringRes val titleRes: Int,
) {
  Off(R.string.pref_gesture_tv_clarify_off),
  LongPressLeft(R.string.pref_gesture_tv_clarify_long_left),
  LongPressCenter(R.string.pref_gesture_tv_clarify_long_center),
  CaptionsButton(R.string.pref_gesture_tv_clarify_captions),
}

enum class ThumbArcCorner(
  @StringRes val titleRes: Int,
) {
  BottomEnd(R.string.pref_thumb_arc_corner_end),
  BottomStart(R.string.pref_thumb_arc_corner_start),
}

enum class ThumbArcAction(
  @StringRes val titleRes: Int,
) {
  Speed(R.string.pref_thumb_arc_action_speed),
  Subtitles(R.string.pref_thumb_arc_action_subtitles),
  Audio(R.string.pref_thumb_arc_action_audio),
  Aspect(R.string.pref_thumb_arc_action_aspect),
  Lock(R.string.pref_thumb_arc_action_lock),
  ClarifyRewind(R.string.pref_thumb_arc_action_clarify),
  Chapters(R.string.pref_thumb_arc_action_chapters),
  DarkRoomComfort(R.string.pref_thumb_arc_action_dark_room),
}

enum class HoldGestureMode(
  @StringRes val titleRes: Int,
) {
  SpeedBoost(R.string.pref_player_gestures_hold_action_speed),
  BrightnessVolume(R.string.pref_player_gestures_hold_action_controls),
}

enum class FullSwipeSeekMode(
  @StringRes val titleRes: Int,
  @StringRes val summaryRes: Int,
) {
  ThreeMinutes(
    R.string.pref_player_gestures_full_swipe_three_minutes,
    R.string.pref_player_gestures_full_swipe_three_minutes_summary,
  ),
  WholeVideo(
    R.string.pref_player_gestures_full_swipe_whole_video,
    R.string.pref_player_gestures_full_swipe_whole_video_summary,
  ),
}

enum class PlayerTitleMode(
  @StringRes val titleRes: Int,
) {
  SingleLine(R.string.pref_player_title_mode_single),
  TwoLine(R.string.pref_player_title_mode_two),
  EpisodeOnly(R.string.pref_player_title_mode_episode),
}

enum class SavePositionInterval(
  @StringRes val titleRes: Int,
  val seconds: Int,
) {
  FifteenSeconds(R.string.pref_player_save_position_interval_15s, 15),
  ThirtySeconds(R.string.pref_player_save_position_interval_30s, 30),
  OneMinute(R.string.pref_player_save_position_interval_1m, 60),
  FiveMinutes(R.string.pref_player_save_position_interval_5m, 300),
}

enum class HoldControlTarget {
  Brightness,
  Volume,
}

enum class CustomKeyCodes(
  val keyCode: String,
) {
  DoubleTapLeft("MBTN_LEFT_DBL"),
  DoubleTapCenter("MBTN_MID_DBL"),
  DoubleTapRight("MBTN_RIGHT_DBL"),
  MediaPrevious("PREV"),
  MediaPlay("PLAYPAUSE"),
  MediaNext("NEXT"),
}

enum class PlaybackEngine(
  @StringRes val titleRes: Int,
  @StringRes val summaryRes: Int,
) {
  Auto(
    R.string.pref_playback_engine_auto,
    R.string.pref_playback_engine_auto_summary,
  ),
  MPV(
    R.string.pref_playback_engine_mpv,
    R.string.pref_playback_engine_mpv_summary,
  ),
  Media3(
    R.string.pref_playback_engine_media3,
    R.string.pref_playback_engine_media3_summary,
  ),
}

enum class Decoder(
  val title: String,
  val value: String,
  @StringRes val descriptionRes: Int,
) {
  AutoCopy("Auto", "auto-copy", R.string.decoder_option_auto_copy_summary),
  Auto("Auto", "auto", R.string.decoder_option_auto_summary),
  SW("SW", "no", R.string.decoder_option_sw_summary),
  HW("HW", "mediacodec-copy", R.string.decoder_option_hw_summary),
  HWPlus("HW+", "mediacodec", R.string.decoder_option_hw_plus_summary),
  ;

  /**
   * Initial `hwdec` fallback chain for this decoder. HW falls back to software;
   * HW+ also tries direct surface output first. Runtime changes from the player
   * sheet use the raw [value] instead.
   */
  val defaultHwdec: String
    get() =
      when (this) {
        AutoCopy -> "auto-copy"
        Auto -> "auto"
        SW -> "no"
        HW -> "mediacodec-copy,no"
        HWPlus -> "mediacodec,mediacodec-copy,no"
      }

  companion object {
    /** Options offered by the default decoder setting. */
    val defaultOptions: List<Decoder> = listOf(Auto, SW, HW, HWPlus)

    fun getDecoderFromValue(value: String): Decoder =
      Decoder.entries.firstOrNull { it.value == value } ?: Auto
  }
}

enum class Debanding(
  @StringRes val titleRes: Int,
) {
  None(R.string.player_sheets_deband_none),
  CPU(R.string.player_sheets_deband_cpu),
  GPU(R.string.player_sheets_deband_gpu),
}

enum class MPVProfile(
  val displayName: String,
  val value: String,
) {
  Fast("Fast", "fast"),
  Default("Default", "default"),
  HighQuality("High Quality", "high-quality"),
  GpuHQ("GPU HQ", "gpu-hq"),
  LowLatency("Low Latency", "low-latency"),
  SwFast("SW Fast", "sw-fast"),
  ;

  override fun toString(): String = displayName

  companion object {
    fun fromValue(value: String): MPVProfile = entries.firstOrNull { it.value == value } ?: Fast
  }
}

enum class Sheets {
  None,
  PlaybackSpeed,
  SubtitleTracks,
  OnlineSubtitleSearch,
  AudioTracks,
  Chapters,
  Decoders,
  More,
  VideoZoom,
  AspectRatios,
  Playlist,
  FrameNavigation,
  Explain,
  StreamQuality,
}

enum class Panels {
  None,
  SubtitleSettings,
  SubtitleDelay,
  AudioDelay,
  VideoFilters,
}

sealed class PlayerUpdates {
  data object None : PlayerUpdates()

  data object MultipleSpeed : PlayerUpdates()

  data class DynamicSpeedControl(
    val speed: Float,
    val showFullOverlay: Boolean = true,
  ) : PlayerUpdates()

  data class HoldControls(
    val selected: HoldControlTarget,
  ) : PlayerUpdates()

  data object AspectRatio : PlayerUpdates()

  data object VideoZoom : PlayerUpdates()

  data class HorizontalSeek(
    val currentTime: String,
    val seekDelta: String,
    val position: Float?,
  ) : PlayerUpdates()

  data class ShowText(
    val value: String,
  ) : PlayerUpdates()

  data class SubtitlePosition(
    val position: Int,
    val isReset: Boolean = false,
  ) : PlayerUpdates()

  data class SubtitleScale(
    val scalePercent: Int,
    val isReset: Boolean = false,
  ) : PlayerUpdates()

  data class RepeatMode(
    val mode: app.aryan447.mpvium.ui.player.RepeatMode,
  ) : PlayerUpdates()

  data class Shuffle(
    val enabled: Boolean,
  ) : PlayerUpdates()

  data class FrameInfo(
    val currentFrame: Int,
    val totalFrames: Int,
  ) : PlayerUpdates()
}

/**
 * Filter presets for quick video color adjustments.
 * Each preset defines specific values for brightness, saturation, contrast, gamma, hue, and sharpness.
 * Sharpness uses MPV's 'sharpen' property which ranges from -5 (blur) to 5 (sharp).
 */
enum class FilterPreset(
  val displayName: String,
  val description: String,
  val brightness: Int,
  val saturation: Int,
  val contrast: Int,
  val gamma: Int,
  val hue: Int,
  val sharpness: Int,
) {
  NONE(
    displayName = "None",
    description = "Default settings with no adjustments",
    brightness = 0,
    saturation = 0,
    contrast = 0,
    gamma = 0,
    hue = 0,
    sharpness = 0,
  ),
  VIVID(
    displayName = "Vivid",
    description = "Enhanced colors with crisp details",
    brightness = 5,
    saturation = 25,
    contrast = 15,
    gamma = 0,
    hue = 0,
    sharpness = 0,
  ),
  WARM_TONE(
    displayName = "Warm Tone",
    description = "Warmer colors with golden tint",
    brightness = 5,
    saturation = 10,
    contrast = 5,
    gamma = 5,
    hue = 15,
    sharpness = 0,
  ),
  COOL_TONE(
    displayName = "Cool Tone",
    description = "Cooler colors with blue tint",
    brightness = 0,
    saturation = 5,
    contrast = 10,
    gamma = 0,
    hue = -15,
    sharpness = 0,
  ),
  SOFT_PASTEL(
    displayName = "Soft Pastel",
    description = "Soft, muted colors with gentle look",
    brightness = 10,
    saturation = -15,
    contrast = -10,
    gamma = 5,
    hue = 0,
    sharpness = 0,
  ),
  CINEMATIC(
    displayName = "Cinematic",
    description = "Film-like color grading with depth",
    brightness = -5,
    saturation = -10,
    contrast = 20,
    gamma = -5,
    hue = 5,
    sharpness = 0,
  ),
  DRAMATIC(
    displayName = "Dramatic",
    description = "High contrast dramatic look",
    brightness = -10,
    saturation = 15,
    contrast = 30,
    gamma = -10,
    hue = 0,
    sharpness = 0,
  ),
  NIGHT_MODE(
    displayName = "Night Mode",
    description = "Reduced brightness for dark environments",
    brightness = -20,
    saturation = -5,
    contrast = 5,
    gamma = -10,
    hue = 0,
    sharpness = 0,
  ),
  NOSTALGIC(
    displayName = "Nostalgic",
    description = "Vintage film look with soft focus",
    brightness = 5,
    saturation = -20,
    contrast = 10,
    gamma = 0,
    hue = 20,
    sharpness = 0,
  ),
  GHIBLI_STYLE(
    displayName = "Ghibli Style",
    description = "Soft, dreamy anime colors",
    brightness = 8,
    saturation = 15,
    contrast = -5,
    gamma = 5,
    hue = 5,
    sharpness = 0,
  ),
  NEON_POP(
    displayName = "Neon Pop",
    description = "Vibrant neon-like colors with edge",
    brightness = 5,
    saturation = 40,
    contrast = 20,
    gamma = 0,
    hue = 0,
    sharpness = 0,
  ),
  DEEP_BLACK(
    displayName = "Deep Black",
    description = "Enhanced blacks for OLED displays",
    brightness = -15,
    saturation = 5,
    contrast = 25,
    gamma = -15,
    hue = 0,
    sharpness = 0,
  ),
}

enum class VideoFilters(
  @StringRes val titleRes: Int,
  val preference: (DecoderPreferences) -> Preference<Int>,
  val mpvProperty: String,
  val min: Int = -100,
  val max: Int = 100,
) {
  BRIGHTNESS(
    R.string.player_sheets_filters_brightness,
    { it.brightnessFilter },
    "brightness",
  ),
  SATURATION(
    R.string.player_sheets_filters_Saturation,
    { it.saturationFilter },
    "saturation",
  ),
  CONTRAST(
    R.string.player_sheets_filters_contrast,
    { it.contrastFilter },
    "contrast",
  ),
  GAMMA(
    R.string.player_sheets_filters_gamma,
    { it.gammaFilter },
    "gamma",
  ),
  HUE(
    R.string.player_sheets_filters_hue,
    { it.hueFilter },
    "hue",
  ),
  SHARPNESS(
    titleRes = R.string.player_sheets_filters_sharpness,
    preference = { it.sharpnessFilter },
    mpvProperty = "sharpen",
    min = -5,
    max = 5,
  ),
}

enum class DebandSettings(
  @StringRes val titleRes: Int,
  val preference: (DecoderPreferences) -> Preference<Int>,
  val mpvProperty: String,
  val start: Int,
  val end: Int,
) {
  Iterations(
    R.string.player_sheets_deband_iterations,
    { it.debandIterations },
    "deband-iterations",
    0,
    16,
  ),
  Threshold(
    R.string.player_sheets_deband_threshold,
    { it.debandThreshold },
    "deband-threshold",
    0,
    200,
  ),
  Range(
    R.string.player_sheets_deband_range,
    { it.debandRange },
    "deband-range",
    1,
    64,
  ),
  Grain(
    R.string.player_sheets_deband_grain,
    { it.debandGrain },
    "deband-grain",
    0,
    200,
  ),
}

enum class StreamQuality(
  @StringRes val titleRes: Int,
  val maxHeight: Int?,
) {
  Auto(R.string.player_quality_auto, null),
  Highest(R.string.player_quality_highest, null),
  DataSaver(R.string.player_quality_data_saver, 360),
  Q2160p(R.string.player_quality_4k, 2160),
  Q1440p(R.string.player_quality_2k, 1440),
  Q1080p(R.string.player_quality_1080p, 1080),
  Q720p(R.string.player_quality_720p, 720),
  Q480p(R.string.player_quality_480p, 480),
  Q240p(R.string.player_quality_240p, 240),
  Q144p(R.string.player_quality_144p, 144),
}
