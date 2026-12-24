package io.github.bonfiglioalessio.openlauncher.data.repository

import androidx.room.withTransaction
import io.github.bonfiglioalessio.openlauncher.data.db.ContextTriggerDao
import io.github.bonfiglioalessio.openlauncher.data.db.OpenLauncherDatabase
import io.github.bonfiglioalessio.openlauncher.data.model.ContextTriggerEntity
import io.github.bonfiglioalessio.openlauncher.trellis.model.ContextTrigger
import io.github.bonfiglioalessio.openlauncher.trellis.model.TriggerType
import io.github.bonfiglioalessio.openlauncher.trellis.trigger.ContextTriggerEvaluator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ContextTriggerRepository @Inject constructor(
    private val database: OpenLauncherDatabase,
    private val dao: ContextTriggerDao,
) {
    fun observeAll(): Flow<List<ContextTrigger>> = dao.observeAll().map { rows -> rows.mapNotNull { it.toModel() } }

    fun observeByProfile(profileId: Int): Flow<List<ContextTrigger>> =
        dao.observeByProfile(profileId).map { rows -> rows.mapNotNull { it.toModel() } }

    suspend fun getAll(): List<ContextTrigger> = dao.getAllOnce().mapNotNull { it.toModel() }

    suspend fun add(profileId: Int, type: TriggerType, value: String): Long {
        val normalized = normalize(type, value)
            ?: throw IllegalArgumentException("Invalid value for $type trigger")
        return dao.upsert(
            ContextTriggerEntity(
                profileId = profileId,
                triggerType = type.name,
                triggerValue = normalized,
                isEnabled = true,
            )
        )
    }

    suspend fun setEnabled(id: Long, enabled: Boolean) = dao.setEnabled(id, enabled)

    suspend fun delete(id: Long) = dao.deleteById(id)

    suspend fun deleteForProfile(profileId: Int) {
        database.withTransaction { dao.deleteByProfile(profileId) }
    }

    private fun normalize(type: TriggerType, raw: String): String? {
        val value = raw.trim()
        if (value.isEmpty()) return null
        return when (type) {
            TriggerType.SCHEDULE -> ContextTriggerEvaluator.parseSchedule(value)?.toString()
            TriggerType.WIFI_SSID -> ContextTriggerEvaluator.normalizeSsid(value)
            TriggerType.BLUETOOTH -> ContextTriggerEvaluator.normalizeBluetoothKey(value)
        }
    }

    private fun ContextTriggerEntity.toModel(): ContextTrigger? {
        val type = runCatching { TriggerType.valueOf(triggerType) }.getOrNull() ?: return null
        return ContextTrigger(
            id = id,
            profileId = profileId.toLong(),
            triggerType = type,
            triggerValue = triggerValue,
            isEnabled = isEnabled,
        )
    }
}
