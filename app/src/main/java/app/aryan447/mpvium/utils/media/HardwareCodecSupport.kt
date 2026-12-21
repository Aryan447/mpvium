package app.aryan447.mpvium.utils.media

import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.os.Build
import android.util.Log

/**
 * Answers "does this phone have a hardware decoder for this stream?" from
 * Android's own codec list, independent of how libmpv/FFmpeg pick a codec.
 *
 * MediaTek chips such as the Helio G99 have a working HEVC hardware decoder,
 * yet mpv's MediaCodec path can fail to engage it, leaving playback on
 * software decoding. The platform list is what Media3 uses, so a hit here
 * means Media3 can play the file in hardware.
 */
object HardwareCodecSupport {
  private const val TAG = "HardwareCodecSupport"
  private const val MIME_HEVC = "video/hevc"

  private val MAIN10_PROFILES = intArrayOf(
    MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10,
    MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10HDR10,
    MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10HDR10Plus,
  )

  /**
   * Returns the name of a hardware HEVC decoder that accepts [width] x [height]
   * (and Main 10 when [tenBit]), or null when the device has none.
   */
  fun findHardwareHevcDecoder(width: Int, height: Int, tenBit: Boolean): String? =
    runCatching {
      MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.firstOrNull { info ->
        !info.isEncoder &&
          isHardware(info) &&
          !info.name.endsWith(".secure", ignoreCase = true) &&
          info.supportedTypes.any { it.equals(MIME_HEVC, ignoreCase = true) } &&
          supports(info, width, height, tenBit)
      }?.name
    }.onFailure { Log.w(TAG, "Codec list query failed", it) }.getOrNull()

  private fun supports(info: MediaCodecInfo, width: Int, height: Int, tenBit: Boolean): Boolean {
    val caps = runCatching { info.getCapabilitiesForType(MIME_HEVC) }.getOrNull() ?: return false
    if (width > 0 && height > 0) {
      val video = caps.videoCapabilities ?: return false
      // Portrait-encoded files report swapped dimensions; accept either way.
      if (!video.isSizeSupported(width, height) && !video.isSizeSupported(height, width)) return false
    }
    if (tenBit && caps.profileLevels.none { it.profile in MAIN10_PROFILES }) return false
    return true
  }

  private fun isHardware(info: MediaCodecInfo): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      return info.isHardwareAccelerated && !info.isSoftwareOnly
    }
    val name = info.name.lowercase()
    return !name.startsWith("omx.google.") && !name.startsWith("c2.android.") && !name.contains(".sw.")
  }
}
