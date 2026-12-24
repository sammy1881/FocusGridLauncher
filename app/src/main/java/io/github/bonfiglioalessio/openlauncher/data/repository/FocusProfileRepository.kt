package io.github.bonfiglioalessio.openlauncher.data.repository

import androidx.room.withTransaction
import io.github.bonfiglioalessio.openlauncher.data.db.ContextTriggerDao
import io.github.bonfiglioalessio.openlauncher.data.db.FocusProfileAppDao
import io.github.bonfiglioalessio.openlauncher.data.db.FocusProfileDao
import io.github.bonfiglioalessio.openlauncher.data.db.OpenLauncherDatabase
import io.github.bonfiglioalessio.openlauncher.data.model.FocusProfileAppEntity
import io.github.bonfiglioalessio.openlauncher.data.model.FocusProfileEntity
import io.github.bonfiglioalessio.openlauncher.trellis.model.FocusProfilePolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Hilt singleton that wraps [FocusProfileDao] and [FocusProfileAppDao] with the higher-level
 * operations the Focus-profile UI and Home profile bar need: idempotent seeding, cascade delete,
 * active-profile resolution with Pro-downgrade fallback, and per-profile app overrides.
 */
@Singleton
class FocusProfileRepository @Inject constructor(
    private val database: OpenLauncherDatabase,
    private val focusProfileDao: FocusProfileDao,
    private val focusProfileAppDao: FocusProfileAppDao,
    private val contextTriggerDao: ContextTriggerDao,
    private val digestNotificationDao: io.github.bonfiglioalessio.openlauncher.data.db.DigestNotificationDao,
    private val prefsRepository: PrefsRepository,
) {
    /**
     * Seeds the built-in Personal and Work profiles when the table is empty. Safe to call
     * repeatedly: fresh installs skip `MIGRATION_11_12`, so this is the idempotent path.
     * Called from [ensureSeeded] on every repository use.
     */
    suspend fun seedIfEmpty() {
        if (focusProfileDao.count() > 0) return
        database.withTransaction {
            if (focusProfileDao.count() > 0) return@withTransaction
            focusProfileDao.upsert(
                FocusProfileEntity(
                    name = "Personal",
                    accentHex = "#FFB300",
                    dimAmount = 0.25f,
                    filterNotifications = false,
                    isBuiltIn = true,
                    orderIndex = 0,
                )
            )
            focusProfileDao.upsert(
                FocusProfileEntity(
                    name = "Work",
                    accentHex = "#3B82F6",
                    dimAmount = 0.30f,
                    filterNotifications = false,
                    isBuiltIn = true,
                    orderIndex = 1,
                )
            )
        }
    }

    /** All profiles ordered by [FocusProfileEntity.orderIndex], then by [FocusProfileEntity.id]. */
    fun observeProfiles(): Flow<List<FocusProfileEntity>> = focusProfileDao.observeAll()

    /** All profiles in one snapshot. */
    suspend fun getProfiles(): List<FocusProfileEntity> = focusProfileDao.getAllOnce()

    /** Single profile by id, or null. */
    suspend fun getProfile(id: Int): FocusProfileEntity? = focusProfileDao.getById(id)

    /**
     * Inserts or replaces [profile] and returns its id. A new profile gets `orderIndex = max + 1`.
     */
    suspend fun upsertProfile(profile: FocusProfileEntity): Int {
        val name = profile.name.trim()
        require(name.isNotEmpty()) { "Profile name must not be blank" }
        val accentHex = FocusProfilePolicy.sanitizeAccentHex(profile.accentHex)
            ?: throw IllegalArgumentException("Invalid accent color: ${profile.accentHex}")
        val validated = profile.copy(
            name = name,
            accentHex = accentHex,
            dimAmount = FocusProfilePolicy.clampDimAmount(profile.dimAmount),
        )
        val resolved = if (validated.id == 0) {
            val nextOrder = (focusProfileDao.maxOrderIndex() ?: -1) + 1
            validated.copy(orderIndex = nextOrder)
        } else {
            validated
        }
        val rowId = focusProfileDao.upsert(resolved)
        return if (resolved.id == 0) rowId.toInt() else resolved.id
    }

    /**
     * Deletes profile [id] in one transaction: cascades its `focus_profile_apps` rows, deletes
     * the profile, then reassigns the active profile if it was the active one. Prevents deleting
     * the final profile.
     */
    suspend fun deleteProfile(id: Int) {
        database.withTransaction {
            if (focusProfileDao.count() <= 1) return@withTransaction
            focusProfileAppDao.deleteByProfile(id)
            contextTriggerDao.deleteByProfile(id)
            digestNotificationDao.deleteByProfile(id)
            focusProfileDao.deleteById(id)
            val currentActive = prefsRepository.homePrefs.first().activeFocusProfileId
            if (currentActive == id) {
                val fallback = focusProfileDao.getAllOnce().firstOrNull()
                if (fallback != null) {
                    prefsRepository.setActiveFocusProfileId(fallback.id)
                }
            }
        }
    }

    /** Total profile count. */
    suspend fun profileCount(): Int = focusProfileDao.count()

    /** Highest orderIndex currently stored, or null when the table is empty. */
    suspend fun maxOrderIndex(): Int? = focusProfileDao.maxOrderIndex()

    // --- Per-profile app overrides ---

    fun observeProfileApps(profileId: Int): Flow<List<FocusProfileAppEntity>> =
        focusProfileAppDao.observeByProfile(profileId)

    suspend fun getProfileApps(profileId: Int): List<FocusProfileAppEntity> =
        focusProfileAppDao.getByProfile(profileId)

    suspend fun getProfileAppOverride(profileId: Int, appKey: String): FocusProfileAppEntity? =
        focusProfileAppDao.getByProfileAndKey(profileId, appKey)

    suspend fun setProfileAppOverride(
        profileId: Int,
        appKey: String,
        isPinned: Boolean?,
        isHidden: Boolean?,
        swipeUpActionUri: String?,
    ) {
        focusProfileAppDao.upsert(
            FocusProfileAppEntity(
                profileId = profileId,
                appKey = appKey,
                isPinned = isPinned,
                isHidden = isHidden,
                swipeUpActionUri = swipeUpActionUri,
            )
        )
    }

    suspend fun deleteProfileAppOverride(profileId: Int, appKey: String) {
        focusProfileAppDao.deleteByProfileAndKey(profileId, appKey)
    }

    // --- Active profile resolution ---

    /**
     * Returns the profile the user last activated. Falls back to the first profile by
     * [FocusProfileEntity.orderIndex] when the stored id is null, missing, or points at a
     * deleted profile. When [isPro] is false and the active profile is beyond the free limit,
     * falls back to the first free-allowed profile.
     */
    suspend fun resolveActiveProfile(isPro: Boolean = false): FocusProfileEntity? {
        val activeId = prefsRepository.homePrefs.first().activeFocusProfileId
        return FocusProfilePolicy.resolveActiveProfile(
            profiles = focusProfileDao.getAllOnce(),
            activeId = activeId,
            isPro = isPro,
        )
    }

    /** Writes [id] as the active profile in PrefsRepository. */
    suspend fun setActiveProfile(id: Int) {
        prefsRepository.setActiveFocusProfileId(id)
    }
}
