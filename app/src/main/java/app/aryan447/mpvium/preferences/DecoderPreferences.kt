package app.aryan447.mpvium.preferences

import app.aryan447.mpvium.preferences.preference.PreferenceStore
import app.aryan447.mpvium.preferences.preference.getEnum
import app.aryan447.mpvium.ui.player.Debanding
import app.aryan447.mpvium.ui.player.Decoder
import app.aryan447.mpvium.ui.player.PlaybackEngine

class DecoderPreferences(
  preferenceStore: PreferenceStore,
) {
  val profile = preferenceStore.getString("mpv_profile", "fast")
  val playbackEngine = preferenceStore.getEnum("playback_engine", PlaybackEngine.Auto)
  val defaultDecoder = preferenceStore.getEnum("default_decoder", Decoder.HWPlus)

  /**
   * Returns the effective default decoder for the current device.
   * On Android TV, defaults to [Decoder.HW] (`mediacodec-copy`) when unset to avoid
   * zero-copy MediaCodec surface padding green-line artifacts on TV SoCs.
   */
  fun effectiveDefaultDecoder(isTv: Boolean): Decoder =
    if (isTv && !defaultDecoder.isSet()) Decoder.HW else defaultDecoder.get()
  val gpuNext = preferenceStore.getBoolean("gpu_next")
  val useVulkan = preferenceStore.getBoolean("use_vulkan", false)
  val useYUV420P = preferenceStore.getBoolean("use_yuv420p", false)

  val debanding = preferenceStore.getEnum("debanding", Debanding.None)
  val debandIterations = preferenceStore.getInt("deband_iterations", 1)
  val debandThreshold = preferenceStore.getInt("deband_threshold", 48)
  val debandRange = preferenceStore.getInt("deband_range", 16)
  val debandGrain = preferenceStore.getInt("deband_grain", 32)

  val brightnessFilter = preferenceStore.getInt("filter_brightness")
  val saturationFilter = preferenceStore.getInt("filter_saturation")
  val gammaFilter = preferenceStore.getInt("filter_gamma")
  val contrastFilter = preferenceStore.getInt("filter_contrast")
  val hueFilter = preferenceStore.getInt("filter_hue")
  val sharpnessFilter = preferenceStore.getInt("filter_sharpness")

  // Anime4K Preferences
  val enableAnime4K = preferenceStore.getBoolean("enable_anime4k", false)
  val anime4kMode = preferenceStore.getString("anime4k_mode", "OFF")
  val anime4kQuality = preferenceStore.getString("anime4k_quality", "FAST")
  // Shader Peek: suggest Upscale chip for low-res videos. Off by default.
  val shaderPeekSuggest = preferenceStore.getBoolean("shader_peek_suggest", false)

  init {
    // Preserve the old "Try hardware decoding" choice for existing installs.
    if (!defaultDecoder.isSet()) {
      val legacyTryHWDecoding = preferenceStore.getBoolean("try_hw_dec", true)
      if (legacyTryHWDecoding.isSet() && !legacyTryHWDecoding.get()) {
        defaultDecoder.set(Decoder.SW)
      }
    }
  }
}
