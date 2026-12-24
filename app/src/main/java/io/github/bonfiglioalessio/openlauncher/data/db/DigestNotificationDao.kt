package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import io.github.bonfiglioalessio.openlauncher.data.model.DigestNotificationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DigestNotificationDao {
    @Query("SELECT * FROM digest_notifications ORDER BY postedAt DESC, id DESC")
    fun observeAll(): Flow<List<DigestNotificationEntity>>

    @Query("SELECT * FROM digest_notifications ORDER BY postedAt DESC, id DESC LIMIT :limit")
    fun observeLatest(limit: Int): Flow<List<DigestNotificationEntity>>

    @Query("SELECT COUNT(*) FROM digest_notifications WHERE postedAt >= :startMillis AND postedAt < :endMillis")
    fun observeCount(startMillis: Long, endMillis: Long): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(notification: DigestNotificationEntity): Long

    @Query("SELECT COUNT(*) FROM digest_notifications WHERE notificationKey = :key")
    suspend fun countByKey(key: String): Int

    @Query("SELECT notificationKey FROM digest_notifications")
    suspend fun allKeys(): List<String>

    @Query("DELETE FROM digest_notifications WHERE notificationKey = :key")
    suspend fun deleteByNotificationKey(key: String)

    @Query("DELETE FROM digest_notifications WHERE profileId = :profileId")
    suspend fun deleteByProfile(profileId: Int)

    @Query("DELETE FROM digest_notifications")
    suspend fun clear()

    @Query("DELETE FROM digest_notifications WHERE id IN (SELECT id FROM digest_notifications ORDER BY postedAt DESC, id DESC LIMIT -1 OFFSET :keepCount)")
    suspend fun pruneToLimit(keepCount: Int)
}
