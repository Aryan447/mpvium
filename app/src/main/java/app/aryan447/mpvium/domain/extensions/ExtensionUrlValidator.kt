package app.aryan447.mpvium.domain.extensions

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress

/**
 * Validates and normalizes extension/stream URLs to prevent unsafe local-network/private-address
 * requests (SSRF) and avoids leaking sensitive config tokens in logs.
 */
object ExtensionUrlValidator {

  private val BLOCKED_HOSTNAMES = setOf(
    "localhost",
    "localhost.localdomain",
    "ip6-localhost",
    "ip6-loopback",
  )

  /**
   * Normalizes user-entered manifest URLs (including `stremio://` deep-link scheme) and validates
   * scheme + host syntactically.
   */
  fun normalizeAndValidateManifestUrl(rawInput: String): Result<HttpUrl> {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) {
      return Result.failure(IllegalArgumentException("Manifest URL cannot be empty"))
    }

    val normalized = when {
      trimmed.startsWith("stremio://", ignoreCase = true) ->
        "https://" + trimmed.substring("stremio://".length)
      trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true) -> trimmed
      else -> return Result.failure(IllegalArgumentException("URL must start with https://, http://, or stremio://"))
    }

    val parsed = normalized.toHttpUrlOrNull()
      ?: return Result.failure(IllegalArgumentException("Invalid URL format"))

    if (!isSyntacticallySafeHttpUrl(parsed)) {
      return Result.failure(IllegalArgumentException("Local or private network URLs are not allowed"))
    }

    return Result.success(parsed)
  }

  /**
   * Validates that a stream/resource URL uses http(s) and does not target a local or private host.
   */
  fun validateExternalHttpUrl(rawUrl: String): HttpUrl? {
    val parsed = rawUrl.trim().toHttpUrlOrNull() ?: return null
    return if (isSyntacticallySafeHttpUrl(parsed)) parsed else null
  }

  /**
   * Resolves DNS on [Dispatchers.IO] and ensures none of the resolved addresses belong to
   * loopback, link-local, multicast, or private ranges.
   */
  suspend fun validateNetworkSafety(url: HttpUrl): Result<HttpUrl> {
    if (!isSyntacticallySafeHttpUrl(url)) {
      return Result.failure(IllegalArgumentException("Local or private network URLs are not allowed"))
    }

    return withContext(Dispatchers.IO) {
      runCatching {
        val addresses = InetAddress.getAllByName(url.host)
        if (addresses.isEmpty()) {
          throw IllegalArgumentException("Could not resolve host")
        }
        for (addr in addresses) {
          if (isBlockedAddress(addr)) {
            throw IllegalArgumentException("Resolved to a private or local network address")
          }
        }
        url
      }
    }
  }

  fun isSyntacticallySafeHttpUrl(url: HttpUrl): Boolean {
    if (url.scheme != "http" && url.scheme != "https") return false
    val host = url.host.lowercase()
    if (host.isBlank()) return false
    if (host in BLOCKED_HOSTNAMES || host.endsWith(".localhost") || host.endsWith(".local")) {
      return false
    }
    if (url.username.isNotEmpty() || url.password.isNotEmpty()) {
      return false
    }

    // Check IP literals directly without DNS resolution.
    val unbracketed = host.removePrefix("[").removeSuffix("]")
    if (isIpLiteral(unbracketed)) {
      val addr = runCatching { InetAddress.getByName(unbracketed) }.getOrNull() ?: return false
      if (isBlockedAddress(addr)) return false
    }
    return true
  }

  internal fun isBlockedAddress(address: InetAddress): Boolean {
    if (address.isAnyLocalAddress ||
      address.isLoopbackAddress ||
      address.isLinkLocalAddress ||
      address.isSiteLocalAddress ||
      address.isMulticastAddress
    ) {
      return true
    }

    val bytes = address.address
    if (address is Inet4Address && bytes.size == 4) {
      val b0 = bytes[0].toInt() and 0xFF
      val b1 = bytes[1].toInt() and 0xFF
      // 0.0.0.0/8 ("this network"), 10.0.0.0/8, 100.64.0.0/10 (CGNAT), 127.0.0.0/8,
      // 169.254.0.0/16, 172.16.0.0/12, 192.168.0.0/16
      if (b0 == 0 || b0 == 10 || b0 == 127) return true
      if (b0 == 100 && b1 in 64..127) return true
      if (b0 == 169 && b1 == 254) return true
      if (b0 == 172 && b1 in 16..31) return true
      if (b0 == 192 && b1 == 168) return true
    }

    if (address is Inet6Address && bytes.size == 16) {
      val b0 = bytes[0].toInt() and 0xFF
      // fc00::/7 (Unique Local Address)
      if ((b0 and 0xFE) == 0xFC) return true
    }

    return false
  }

  private fun isIpLiteral(host: String): Boolean {
    if (host.contains(':')) return true // IPv6 literal
    val parts = host.split('.')
    return parts.size == 4 && parts.all { part ->
      part.toIntOrNull()?.let { it in 0..255 } == true
    }
  }

  /**
   * Produces a log-safe URL string that masks query parameters and long/config path segments
   * that may contain API keys or debrid tokens.
   */
  fun redactForLog(rawUrl: String): String {
    val parsed = rawUrl.toHttpUrlOrNull() ?: return "<invalid-url>"
    val maskedSegments = parsed.pathSegments
      .filter { it.isNotEmpty() }
      .mapIndexed { index, seg ->
        when {
          seg == "manifest.json" || seg in SAFE_PATH_MARKERS -> seg
          seg.length > 24 || seg.contains('=') || seg.contains('%') || index == 0 && seg.length > 12 -> "<redacted>"
          else -> seg
        }
      }
    val portSuffix = if ((parsed.scheme == "https" && parsed.port == 443) ||
      (parsed.scheme == "http" && parsed.port == 80)
    ) "" else ":${parsed.port}"
    val path = if (maskedSegments.isEmpty()) "" else "/" + maskedSegments.joinToString("/")
    return "${parsed.scheme}://${parsed.host}$portSuffix$path"
  }

  private val SAFE_PATH_MARKERS = setOf("catalog", "meta", "stream", "subtitles")
}
