package app.aryan447.mpvium.utils.media

/**
 * Decides which HTTP headers a stream is opened with.
 *
 * Precedence, highest first: headers sent by the launching app, `mpv.conf`,
 * then the Referer mpvium detects from the stream URL. Header names are
 * compared case-insensitively.
 */
object HttpHeaderResolver {
  const val REFERER = "Referer"
  const val USER_AGENT = "User-Agent"

  /** Parses the flat `[name, value, name, value, …]` array of the "headers" intent extra. */
  fun parseIntentHeaders(headers: Array<String>?): Map<String, String> {
    val result = sortedMapOf<String, String>(String.CASE_INSENSITIVE_ORDER)
    headers.orEmpty().asList().chunked(2).forEach { pair ->
      if (pair.size == 2 && pair[0].isNotBlank()) result[pair[0].trim()] = pair[1]
    }
    // Media3 looks the user agent up by its canonical name.
    result.remove(USER_AGENT)?.let { result[USER_AGENT] = it }
    return result
  }

  /** Headers for engines that do not read `mpv.conf`. */
  fun resolve(
    intentHeaders: Map<String, String>,
    autoReferer: String?,
  ): Map<String, String> {
    val result = LinkedHashMap(intentHeaders)
    if (autoReferer != null && intentHeaders.keys.none { it.equals(REFERER, ignoreCase = true) }) {
      result[REFERER] = autoReferer
    }
    return result
  }

  /**
   * `http-header-fields` entries for libmpv.
   *
   * The intent's User-Agent is left out because it is applied through mpv's
   * `user-agent` option, but it still replaces one configured in [configuredFields].
   *
   * @param configuredFields the `Name: value` entries from `mpv.conf`
   */
  fun resolveMpvFields(
    configuredFields: List<String>,
    intentHeaders: Map<String, String>,
    autoReferer: String?,
  ): List<String> {
    val overridden = intentHeaders.keys.map { it.lowercase() }.toSet()
    val fields = configuredFields.filterNot { fieldName(it) in overridden } +
      intentHeaders
        .filterKeys { !it.equals(USER_AGENT, ignoreCase = true) }
        .map { "${it.key}: ${it.value}" }
    val hasReferer = fields.any { fieldName(it) == REFERER.lowercase() }
    return if (autoReferer == null || hasReferer) fields else fields + "$REFERER: $autoReferer"
  }

  /** Joins [fields] into an mpv string list, where a literal comma has to be escaped. */
  fun toMpvOptionValue(fields: List<String>): String =
    fields.joinToString(",") { it.replace(",", "\\,") }

  private fun fieldName(field: String): String = field.substringBefore(':').trim().lowercase()
}
