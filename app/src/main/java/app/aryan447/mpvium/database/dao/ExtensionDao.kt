package app.aryan447.mpvium.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import app.aryan447.mpvium.database.entities.ExtensionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExtensionDao {
  @Query("SELECT * FROM extensions ORDER BY installedAt DESC")
  fun observeAll(): Flow<List<ExtensionEntity>>

  @Query("SELECT * FROM extensions WHERE enabled = 1 ORDER BY installedAt DESC")
  fun observeEnabled(): Flow<List<ExtensionEntity>>

  @Query("SELECT * FROM extensions ORDER BY installedAt DESC")
  suspend fun getAll(): List<ExtensionEntity>

  @Query("SELECT * FROM extensions WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): ExtensionEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: ExtensionEntity)

  @Query("UPDATE extensions SET enabled = :enabled, updatedAt = :updatedAt WHERE id = :id")
  suspend fun setEnabled(id: String, enabled: Boolean, updatedAt: Long)

  @Query("DELETE FROM extensions WHERE id = :id")
  suspend fun deleteById(id: String)
}
