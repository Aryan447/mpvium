package app.aryan447.mpvium.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import app.aryan447.mpvium.database.entities.SavedExtensionMediaEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedExtensionMediaDao {
  @Query("SELECT * FROM saved_extension_media ORDER BY savedAt DESC")
  fun observeAll(): Flow<List<SavedExtensionMediaEntity>>

  @Query("SELECT EXISTS(SELECT 1 FROM saved_extension_media WHERE compositeKey = :compositeKey)")
  fun observeExists(compositeKey: String): Flow<Boolean>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: SavedExtensionMediaEntity)

  @Query("DELETE FROM saved_extension_media WHERE compositeKey = :compositeKey")
  suspend fun deleteByKey(compositeKey: String)
}
