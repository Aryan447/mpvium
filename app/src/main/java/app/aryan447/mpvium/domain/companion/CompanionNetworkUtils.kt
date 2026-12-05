package app.aryan447.mpvium.domain.companion

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import app.aryan447.mpvium.utils.DeviceUtils
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface

/**
 * Network and device-type helpers for Companion Mode.
 * Enforces that Companion Mode operates strictly on the same local network.
 */
object CompanionNetworkUtils {

  fun detectDeviceType(context: Context): CompanionDeviceType {
    if (DeviceUtils.isTv(context)) return CompanionDeviceType.TV
    val smallestWidthDp = context.resources.configuration.smallestScreenWidthDp
    return if (smallestWidthDp >= 600) CompanionDeviceType.TABLET else CompanionDeviceType.PHONE
  }

  /**
   * Returns true when the device has an active Wi-Fi or Ethernet transport.
   */
  fun isOnLocalNetwork(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
      caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
  }

  /**
   * Returns the device's primary local IPv4 address on Wi-Fi or Ethernet, or null if unavailable.
   */
  fun getLocalLanIpAddress(): String? {
    return try {
      val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
      val preferred = interfaces.sortedBy { iface ->
        when {
          iface.name.startsWith("wlan") -> 0
          iface.name.startsWith("eth") -> 1
          else -> 2
        }
      }
      for (iface in preferred) {
        if (!iface.isUp || iface.isLoopback) continue
        for (addr in iface.inetAddresses.toList()) {
          if (addr is Inet4Address && !addr.isLoopbackAddress && isPrivateLanAddress(addr)) {
            return addr.hostAddress
          }
        }
      }
      null
    } catch (_: Exception) {
      null
    }
  }

  /**
   * Validates that [host] resolves to a private or link-local LAN address.
   * Rejects public internet IPs so Companion Mode only operates on the same local network.
   */
  fun isPrivateLanHost(host: String): Boolean {
    val clean = host.trim().substringBefore("%")
    if (clean.isBlank()) return false
    return try {
      val addr = InetAddress.getByName(clean)
      isPrivateLanAddress(addr)
    } catch (_: Exception) {
      false
    }
  }

  fun isPrivateLanAddress(addr: InetAddress): Boolean {
    if (addr.isAnyLocalAddress || addr.isLoopbackAddress) return false
    if (addr.isSiteLocalAddress || addr.isLinkLocalAddress) return true
    val bytes = addr.address
    if (bytes.size == 4) {
      val b0 = bytes[0].toInt() and 0xFF
      val b1 = bytes[1].toInt() and 0xFF
      // 10.0.0.0/8
      if (b0 == 10) return true
      // 172.16.0.0/12
      if (b0 == 172 && b1 in 16..31) return true
      // 192.168.0.0/16
      if (b0 == 192 && b1 == 168) return true
      // 169.254.0.0/16 (link-local)
      if (b0 == 169 && b1 == 254) return true
      // 100.64.0.0/10 (Tailscale/CGNAT local VPNs)
      if (b0 == 100 && b1 in 64..127) return true
    } else if (bytes.size == 16) {
      val b0 = bytes[0].toInt() and 0xFF
      // Unique local IPv6 fc00::/7
      if ((b0 and 0xFE) == 0xFC) return true
    }
    return false
  }
}
