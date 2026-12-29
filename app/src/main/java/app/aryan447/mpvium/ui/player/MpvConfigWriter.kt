package app.aryan447.mpvium.ui.player

import app.aryan447.mpvium.preferences.MpvConfigOwnershipPolicy
import `is`.xyz.mpv.MPV

/**
 * Writes player options through the mpv.conf ownership policy.
 *
 * A selected ownership group means the user's mpv.conf is the source of truth,
 * so mpvium must not overwrite those options when a file starts. Everything
 * outside the ownership groups (track selection, pause, position, volume,
 * lifecycle infrastructure) passes through unchanged, and so do adjustments
 * the user makes in the player afterwards.
 */
object MpvConfigWriter {
  fun setOptionString(name: String, value: String) {
    if (!MpvPlayer.isReady || MpvConfigOwnershipPolicy.isOwnedByMpvConf(name)) return
    MpvPlayer.mpv.setOptionString(name, value)
  }

  fun setPropertyString(name: String, value: String) {
    if (!MpvPlayer.isReady || MpvConfigOwnershipPolicy.isOwnedByMpvConf(name)) return
    MpvPlayer.mpv.setPropertyString(name, value)
  }

  fun setPropertyInt(name: String, value: Int) {
    if (!MpvPlayer.isReady || MpvConfigOwnershipPolicy.isOwnedByMpvConf(name)) return
    MpvPlayer.mpv.setPropertyInt(name, value)
  }

  fun setPropertyFloat(name: String, value: Float) {
    if (!MpvPlayer.isReady || MpvConfigOwnershipPolicy.isOwnedByMpvConf(name)) return
    MpvPlayer.mpv.setPropertyFloat(name, value)
  }

  fun setPropertyDouble(name: String, value: Double) {
    if (!MpvPlayer.isReady || MpvConfigOwnershipPolicy.isOwnedByMpvConf(name)) return
    MpvPlayer.mpv.setPropertyDouble(name, value)
  }

  fun setPropertyBoolean(name: String, value: Boolean) {
    if (!MpvPlayer.isReady || MpvConfigOwnershipPolicy.isOwnedByMpvConf(name)) return
    MpvPlayer.mpv.setPropertyBoolean(name, value)
  }

  fun setPropertyLong(name: String, value: Long) {
    if (!MpvPlayer.isReady || MpvConfigOwnershipPolicy.isOwnedByMpvConf(name)) return
    MpvPlayer.mpv.setPropertyLong(name, value)
  }

  fun command(vararg args: String) {
    if (!MpvPlayer.isReady || MpvConfigOwnershipPolicy.shouldSuppress(args)) return
    MpvPlayer.mpv.command(*args)
  }
}
