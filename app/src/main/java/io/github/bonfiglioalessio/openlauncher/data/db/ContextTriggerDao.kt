package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import io.github.bonfiglioalessio.openlauncher.data.model.ContextTriggerEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ContextTriggerDao {
    @Query("SELECT * FROM context_triggers ORDER BY id ASC")
    fun observeAll(): Flow<List<ContextTriggerEntity>>

    @Query("SELECT * FROM context_triggers WHERE profileId = :profileId ORDER BY id ASC")
    fun observeByProfile(profileId: Int): Flow<List<ContextTriggerEntity>>

    @Query("SELECT * FROM context_triggers ORDER BY id ASC")
    suspend fun getAllOnce(): List<ContextTriggerEntity>

    @Query("SELECT * FROM context_triggers WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ContextTriggerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ContextTriggerEntity): Long

    @Query("UPDATE context_triggers SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM context_triggers WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM context_triggers WHERE profileId = :profileId")
    suspend fun deleteByProfile(profileId: Int)
}
