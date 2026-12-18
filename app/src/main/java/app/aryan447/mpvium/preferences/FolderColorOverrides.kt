package app.aryan447.mpvium.preferences

import java.util.Locale

/**
 * Pure-Kotlin helper for keying, storing, resolving, and resetting per-folder
 * icon color overrides.
 *
 * Entries are persisted in [FoldersPreferences.folderColorOverrides] as
 * `"<bucketId>\t<normalizedPath>\n#AARRGGBB"`.
 */
object FolderColorOverrides {

  private data class ParsedEntry(
    val bucketId: String,
    val path: String,
    val argb: Int,
  )

  fun normalizePath(path: String): String {
    val trimmed = path.trim()
    if (trimmed.isEmpty()) return ""
    val collapsed = trimmed.replace(Regex("/+"), "/")
    return if (collapsed == "/") "/" else collapsed.trimEnd('/')
  }

  fun normalizeBucketId(bucketId: String): String {
    val trimmed = bucketId.trim()
    if (trimmed.isEmpty()) return ""
    return if (trimmed.contains('/')) normalizePath(trimmed) else trimmed
  }

  fun folderKey(bucketId: String, path: String): String {
    val normPath = normalizePath(path)
    if (normPath.isEmpty()) return ""
    val normBucket = normalizeBucketId(bucketId).replace("\t", "").replace("\n", "")
    val safePath = normPath.replace("\t", "").replace("\n", "")
    return "$normBucket\t$safePath"
  }

  fun parseColorHex(hex: String): Int? {
    val clean = hex.trim().removePrefix("#")
    return when (clean.length) {
      6 -> clean.toLongOrNull(16)?.let { (0xFF000000L or it).toInt() }
      8 -> clean.toLongOrNull(16)?.toInt()
      else -> null
    }
  }

  fun formatColorHex(argb: Int): String =
    String.format(Locale.US, "#%08X", argb)

  fun resolveColorArgb(
    entries: Set<String>,
    bucketId: String,
    path: String,
  ): Int? {
    val normPath = normalizePath(path)
    if (normPath.isEmpty()) return null
    val normBucket = normalizeBucketId(bucketId)

    val parsed = entries.mapNotNull(::parseEntry)
    parsed.firstOrNull { it.bucketId == normBucket && it.path == normPath }?.let {
      return it.argb
    }

    // Fallback when one caller only has the filesystem path as bucketId
    // (e.g. FileSystemBrowserScreen / search results vs MediaStore bucketId).
    val isPathOnlyBucket = normBucket == normPath || normBucket.isEmpty()
    return parsed.firstOrNull { entry ->
      entry.path == normPath && (isPathOnlyBucket || entry.bucketId == entry.path || entry.bucketId.isEmpty())
    }?.argb
  }

  fun withOverride(
    entries: Set<String>,
    bucketId: String,
    path: String,
    argb: Int,
  ): Set<String> {
    val key = folderKey(bucketId, path)
    if (key.isEmpty()) return entries
    val cleaned = withoutOverride(entries, bucketId, path).toMutableSet()
    cleaned.add("$key\n${formatColorHex(argb)}")
    return cleaned
  }

  fun withoutOverride(
    entries: Set<String>,
    bucketId: String,
    path: String,
  ): Set<String> {
    val normPath = normalizePath(path)
    if (normPath.isEmpty()) return entries
    val normBucket = normalizeBucketId(bucketId)
    val isPathOnlyBucket = normBucket == normPath || normBucket.isEmpty()

    return entries.filterNot { raw ->
      val entry = parseEntry(raw) ?: return@filterNot false
      val exactMatch = entry.bucketId == normBucket && entry.path == normPath
      val pathFallbackMatch = entry.path == normPath &&
        (isPathOnlyBucket || entry.bucketId == entry.path || entry.bucketId.isEmpty())
      exactMatch || pathFallbackMatch
    }.toSet()
  }

  private fun parseEntry(raw: String): ParsedEntry? {
    val sepIndex = raw.lastIndexOf('\n')
    if (sepIndex <= 0) return null
    val keyPart = raw.substring(0, sepIndex)
    val colorPart = raw.substring(sepIndex + 1)
    val tabIndex = keyPart.indexOf('\t')
    if (tabIndex < 0) return null
    val entryBucket = keyPart.substring(0, tabIndex)
    val entryPath = keyPart.substring(tabIndex + 1)
    if (entryPath.isEmpty()) return null
    val argb = parseColorHex(colorPart) ?: return null
    return ParsedEntry(bucketId = entryBucket, path = entryPath, argb = argb)
  }
}
