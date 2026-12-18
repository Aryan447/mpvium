package app.aryan447.mpvium.preferences

import app.aryan447.mpvium.preferences.preference.PreferenceStore
import app.aryan447.mpvium.preferences.preference.getEnum

/**
 * Scan mode for the media library.
 */
enum class LibraryScanMode {
  AUTO,
  MANUAL,
}

/**
 * Preferences for folder management
 */
class FoldersPreferences(
  preferenceStore: PreferenceStore,
) {
  // Set of folder paths that should be hidden from the folder list
  val blacklistedFolders = preferenceStore.getStringSet("blacklisted_folders", emptySet())

  // Set of folder paths that are allowed when whitelist-only mode is enabled.
  // Subfolders of a whitelisted folder are included automatically.
  val whitelistedFolders = preferenceStore.getStringSet("whitelisted_folders", emptySet())

  // When true (and the whitelist is non-empty), only whitelisted folders are shown.
  val whitelistOnlyEnabled = preferenceStore.getBoolean("whitelist_only_enabled", false)

  // Scan mode: AUTO (scan storage on tab open) vs MANUAL (load snapshot, rescan on pull-to-refresh)
  val libraryScanMode = preferenceStore.getEnum("library_scan_mode", LibraryScanMode.AUTO)

  // Saved stream URLs added to the media library ("<url>\n<title>")
  val libraryStreamLinks = preferenceStore.getStringSet("library_stream_links", emptySet())

  // Per-folder icon color overrides ("<bucketId>\t<normalizedPath>\n#AARRGGBB")
  val folderColorOverrides = preferenceStore.getStringSet("folder_color_overrides", emptySet())

  fun getFolderColorArgb(bucketId: String, path: String): Int? =
    FolderColorOverrides.resolveColorArgb(folderColorOverrides.get(), bucketId, path)

  fun setFolderColor(bucketId: String, path: String, argb: Int) {
    folderColorOverrides.set(
      FolderColorOverrides.withOverride(folderColorOverrides.get(), bucketId, path, argb),
    )
  }

  fun clearFolderColor(bucketId: String, path: String) {
    folderColorOverrides.set(
      FolderColorOverrides.withoutOverride(folderColorOverrides.get(), bucketId, path),
    )
  }

  fun addLibraryStreamLink(url: String, title: String? = null) {
    val trimmedUrl = url.trim()
    if (trimmedUrl.isBlank()) return
    val resolvedTitle = title?.trim()?.takeIf { it.isNotBlank() } ?: deriveStreamTitle(trimmedUrl)
    val updated = libraryStreamLinks.get()
      .filterNot { it.substringBefore('\n') == trimmedUrl }
      .toMutableSet()
    updated.add("$trimmedUrl\n$resolvedTitle")
    libraryStreamLinks.set(updated)
  }

  fun removeLibraryStreamLink(url: String) {
    val trimmedUrl = url.trim()
    val updated = libraryStreamLinks.get()
      .filterNot { it.substringBefore('\n') == trimmedUrl }
      .toSet()
    libraryStreamLinks.set(updated)
  }

  companion object {
    fun deriveStreamTitle(url: String): String {
      val clean = url.substringBefore('?').substringBefore('#').trimEnd('/')
      val segment = clean.substringAfterLast('/', "").trim()
      val decoded = runCatching { java.net.URLDecoder.decode(segment, "UTF-8") }.getOrDefault(segment)
      return decoded.takeIf { it.isNotBlank() }
        ?: runCatching { android.net.Uri.parse(url).host }.getOrNull()?.takeIf { it.isNotBlank() }
        ?: "Stream Video"
    }
  }
}
