package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import io.github.bonfiglioalessio.openlauncher.data.model.FocusProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FocusProfileDao {
    @Query("SELECT * FROM focus_profiles ORDER BY orderIndex ASC, id ASC")
    fun observeAll(): Flow<List<FocusProfileEntity>>

    @Query("SELECT * FROM focus_profiles ORDER BY orderIndex ASC, id ASC")
    suspend fun getAllOnce(): List<FocusProfileEntity>

    @Query("SELECT * FROM focus_profiles WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): FocusProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: FocusProfileEntity): Long

    @Query("DELETE FROM focus_profiles WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("SELECT COUNT(*) FROM focus_profiles")
    suspend fun count(): Int

    @Query("SELECT MAX(orderIndex) FROM focus_profiles")
    suspend fun maxOrderIndex(): Int?

    @Query("SELECT COUNT(*) FROM focus_profiles WHERE isBuiltIn = 1")
    suspend fun countBuiltIn(): Int
}