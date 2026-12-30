package app.aryan447.mpvium.utils.media

import java.util.Base64

data class ParsedPipeUrl(
  val baseUrl: String,
  val headers: Map<String, String> = emptyMap(),
  val drmScheme: String? = null,
  val drmLicense: String? = null,
  val hasPipeParams: Boolean = false,
) {
  val isClearKey: Boolean
    get() = drmScheme.equals("clearkey", ignoreCase = true) && !drmLicense.isNullOrBlank()

  val drmLicenseUrl: String?
    get() = drmLicense?.takeIf {
      it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true)
    }

  /**
   * Builds a W3C ClearKey JWK Set JSON string when [drmLicense] is formatted as
   * `<KID>:<KEY>` (or comma-separated `<KID1>:<KEY1>,<KID2>:<KEY2>`).
   * Returns null if [drmLicense] is a URL or invalid.
   */
  fun buildClearKeyJwkJson(): String? {
    if (!isClearKey) return null
    val license = drmLicense?.trim() ?: return null
    if (drmLicenseUrl != null) return null

    val keyObjects = license.split(",")
      .mapNotNull { pair ->
        val colonIdx = pair.indexOf(':')
        if (colonIdx <= 0 || colonIdx >= pair.length - 1) return@mapNotNull null
        val kidRaw = pair.substring(0, colonIdx).trim()
        val keyRaw = pair.substring(colonIdx + 1).trim()
        if (kidRaw.isEmpty() || keyRaw.isEmpty()) return@mapNotNull null
        val kidB64 = escapeJsonString(toBase64Url(kidRaw))
        val keyB64 = escapeJsonString(toBase64Url(keyRaw))
        """{"kty":"oct","k":"$keyB64","kid":"$kidB64"}"""
      }

    if (keyObjects.isEmpty()) return null
    return """{"keys":[${keyObjects.joinToString(",")}],"type":"temporary"}"""
  }

  private fun escapeJsonString(value: String): String = buildString(value.length) {
    for (ch in value) {
      when (ch) {
        '"' -> append("\\\"")
        '\\' -> append("\\\\")
        '\b' -> append("\\b")
        '\u000C' -> append("\\f")
        '\n' -> append("\\n")
        '\r' -> append("\\r")
        '\t' -> append("\\t")
        else -> {
          if (ch.code < 0x20) {
            append("\\u%04x".format(ch.code))
          } else {
            append(ch)
          }
        }
      }
    }
  }

  private fun toBase64Url(value: String): String {
    val isHex = value.length % 2 == 0 && value.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
    if (!isHex) {
      return value.trimEnd('=')
    }
    val bytes = ByteArray(value.length / 2)
    for (i in bytes.indices) {
      bytes[i] = value.substring(i * 2, i * 2 + 2).toInt(16).toByte()
    }
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
  }
}

object PipeUrlParser {
  fun hasPipeParams(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    val idx = url.indexOf('|')
    return idx > 0 && idx < url.length - 1
  }

  fun parse(rawUrl: String): ParsedPipeUrl {
    val pipeIdx = rawUrl.indexOf('|')
    if (pipeIdx < 0) {
      return ParsedPipeUrl(baseUrl = rawUrl, hasPipeParams = false)
    }

    val rawBase = rawUrl.substring(0, pipeIdx)
    val baseUrl = if (rawBase.endsWith("?")) rawBase.dropLast(1) else rawBase
    val paramsPart = rawUrl.substring(pipeIdx + 1)

    if (paramsPart.isBlank()) {
      return ParsedPipeUrl(baseUrl = baseUrl, hasPipeParams = false)
    }

    val headers = linkedMapOf<String, String>()
    var drmScheme: String? = null
    var drmLicense: String? = null

    for (segment in paramsPart.split('&')) {
      if (segment.isBlank()) continue
      val eqIdx = segment.indexOf('=')
      if (eqIdx <= 0) continue
      val key = segment.substring(0, eqIdx).trim()
      val value = segment.substring(eqIdx + 1).trim()
      if (value.isEmpty()) continue

      when (key.lowercase()) {
        "drmscheme" -> drmScheme = value
        "drmlicense" -> drmLicense = value
        "cookie" -> headers["Cookie"] = value
        "referer", "referrer" -> headers["Referer"] = value
        "origin" -> headers["Origin"] = value
        "user-agent", "useragent" -> headers["User-Agent"] = value
        else -> headers[key] = value
      }
    }

    return ParsedPipeUrl(
      baseUrl = baseUrl,
      headers = headers,
      drmScheme = drmScheme,
      drmLicense = drmLicense,
      hasPipeParams = headers.isNotEmpty() || !drmScheme.isNullOrBlank() || !drmLicense.isNullOrBlank(),
    )
  }
}
