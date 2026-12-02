package app.aryan447.mpvium.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_extension_media")
data class SavedExtensionMediaEntity(
  @PrimaryKey
  val compositeKey: String,
  val extensionId: String,
  val mediaType: String,
  val mediaId: String,
  val title: String,
  val posterUrl: String?,
  val backdropUrl: String?,
  val releaseYear: Int?,
  val rating: Float?,
  val savedAt: Long,
)
