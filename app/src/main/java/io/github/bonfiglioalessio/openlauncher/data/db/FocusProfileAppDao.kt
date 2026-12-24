package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import io.github.bonfiglioalessio.openlauncher.data.model.FocusProfileAppEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FocusProfileAppDao {
    @Query("SELECT * FROM focus_profile_apps WHERE profileId = :profileId ORDER BY appKey ASC")
    fun observeByProfile(profileId: Int): Flow<List<FocusProfileAppEntity>>

    @Query("SELECT * FROM focus_profile_apps WHERE profileId = :profileId ORDER BY appKey ASC")
    suspend fun getByProfile(profileId: Int): List<FocusProfileAppEntity>

    @Query("SELECT * FROM focus_profile_apps WHERE profileId = :profileId AND appKey = :appKey LIMIT 1")
    suspend fun getByProfileAndKey(profileId: Int, appKey: String): FocusProfileAppEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: FocusProfileAppEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<FocusProfileAppEntity>)

    @Query("DELETE FROM focus_profile_apps WHERE profileId = :profileId")
    suspend fun deleteByProfile(profileId: Int)

    @Query("DELETE FROM focus_profile_apps WHERE profileId = :profileId AND appKey = :appKey")
    suspend fun deleteByProfileAndKey(profileId: Int, appKey: String)
}