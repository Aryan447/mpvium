package app.aryan447.mpvium.utils.announcement

import kotlinx.serialization.Serializable

/**
 * Remote announcement or update entry fetched from the configured GitHub Gist feed.
 */
@Serializable
data class Announcement(
  val id: String,
  val title: String,
  val body: String,
  val type: String = TYPE_ANNOUNCEMENT,
  val url: String? = null,
  val minVersion: String? = null,
  val maxVersion: String? = null,
  val expiresAt: String? = null,
  val createdAt: String? = null,
) {
  val isUpdate: Boolean
    get() = type.equals(TYPE_UPDATE, ignoreCase = true)

  companion object {
    const val TYPE_ANNOUNCEMENT = "announcement"
    const val TYPE_UPDATE = "update"
  }
}
