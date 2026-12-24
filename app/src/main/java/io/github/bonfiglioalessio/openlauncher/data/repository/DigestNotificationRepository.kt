package io.github.bonfiglioalessio.openlauncher.data.repository

import androidx.room.withTransaction
import io.github.bonfiglioalessio.openlauncher.data.db.DigestNotificationDao
import io.github.bonfiglioalessio.openlauncher.data.db.OpenLauncherDatabase
import io.github.bonfiglioalessio.openlauncher.data.model.DigestNotificationEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DigestNotificationRepository @Inject constructor(
    private val database: OpenLauncherDatabase,
    private val dao: DigestNotificationDao,
) {
    fun observeLatest(limit: Int = 200): Flow<List<DigestNotificationEntity>> = dao.observeLatest(limit)

    fun observeTodayCount(startMillis: Long, endMillis: Long): Flow<Int> =
        dao.observeCount(startMillis, endMillis)

    suspend fun record(notification: DigestNotificationEntity, isPro: Boolean) {
        database.withTransaction {
            dao.upsert(notification)
            dao.pruneToLimit(if (isPro) PRO_LIMIT else FREE_LIMIT)
        }
    }

    suspend fun contains(notificationKey: String): Boolean = dao.countByKey(notificationKey) > 0

    suspend fun storedKeys(): Set<String> = dao.allKeys().toSet()

    suspend fun pruneForEntitlement(isPro: Boolean) {
        database.withTransaction { dao.pruneToLimit(if (isPro) PRO_LIMIT else FREE_LIMIT) }
    }

    suspend fun deleteForProfile(profileId: Int) = dao.deleteByProfile(profileId)

    suspend fun clear() = dao.clear()

    companion object {
        const val FREE_LIMIT = 50
        const val PRO_LIMIT = 200
    }
}
