package app.aryan447.mpvium.preferences

import android.content.Context
import android.os.Build
import app.aryan447.mpvium.preferences.preference.PreferenceStore
import java.util.UUID

/**
 * Preferences for Companion Mode (LAN remote control & cross-device title sharing).
 */
class CompanionPreferences(
  preferenceStore: PreferenceStore,
  context: Context,
) {
  private val defaultDeviceName: String =
    Build.MODEL?.takeIf { it.isNotBlank() } ?: "mpvium Device"

  val enabled = preferenceStore.getBoolean("companion_enabled", true)

  val deviceName = preferenceStore.getString("companion_device_name", defaultDeviceName)

  val deviceId = preferenceStore.getString(
    "companion_device_id",
    UUID.randomUUID().toString().take(12),
  )

  val shareLibraryWithPeers = preferenceStore.getBoolean("companion_share_library", true)

  val allowRemoteControl = preferenceStore.getBoolean("companion_allow_remote_control", true)

  val requirePin = preferenceStore.getBoolean("companion_require_pin", true)

  /**
   * JSON-encoded map of trusted peer deviceId -> auth token.
   */
  val trustedPeersJson = preferenceStore.getString("companion_trusted_peers", "{}")

  /**
   * JSON-encoded list of saved Companion moment bookmarks.
   */
  val bookmarksJson = preferenceStore.getString("companion_bookmarks", "[]")
}
