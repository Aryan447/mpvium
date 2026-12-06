package app.aryan447.mpvium.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "extensions")
data class ExtensionEntity(
  @PrimaryKey
  val id: String,
  val providerType: String,
  val manifestUrl: String,
  val baseUrl: String,
  val name: String,
  val version: String,
  val description: String,
  val logoUrl: String?,
  val backgroundUrl: String?,
  val enabled: Boolean,
  val capabilitiesJson: String,
  val installedAt: Long,
  val updatedAt: Long,
)
