package io.github.bonfiglioalessio.openlauncher.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import io.github.bonfiglioalessio.openlauncher.data.db.OpenLauncherDatabase
import io.github.bonfiglioalessio.openlauncher.data.model.ContextTriggerEntity
import io.github.bonfiglioalessio.openlauncher.data.model.DigestNotificationEntity
import io.github.bonfiglioalessio.openlauncher.data.model.FocusProfileEntity
import io.github.bonfiglioalessio.openlauncher.trellis.model.TriggerType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class FocusProfileRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createDeps(scope: CoroutineScope): Triple<FocusProfileRepository, OpenLauncherDatabase, PrefsRepository> {
        val db = Room.inMemoryDatabaseBuilder(
            org.robolectric.RuntimeEnvironment.getApplication(),
            OpenLauncherDatabase::class.java,
        ).allowMainThreadQueries().build()
        val file = tempFolder.newFile("focus_prefs_${System.nanoTime()}.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
        val prefs = PrefsRepository(dataStore)
        val repo = FocusProfileRepository(
            db, db.focusProfileDao(), db.focusProfileAppDao(), db.contextTriggerDao(), db.digestNotificationDao(), prefs,
        )
        return Triple(repo, db, prefs)
    }

    @Test
    fun `seedIfEmpty inserts Personal and Work exactly once`() =
        runTest(UnconfinedTestDispatcher()) {
            val (repo, db, _) = createDeps(backgroundScope)
            try {
                repo.seedIfEmpty()
                val profiles = repo.getProfiles()
                assertEquals(2, profiles.size)
                assertEquals("Personal", profiles[0].name)
                assertEquals("#FFB300", profiles[0].accentHex)
                assertEquals(0.25f, profiles[0].dimAmount, 0.001f)
                assertEquals(true, profiles[0].isBuiltIn)
                assertEquals(0, profiles[0].orderIndex)
                assertEquals("Work", profiles[1].name)
                assertEquals("#3B82F6", profiles[1].accentHex)
                assertEquals(0.30f, profiles[1].dimAmount, 0.001f)

                // Idempotent: second call does nothing.
                repo.seedIfEmpty()
                assertEquals(2, repo.profileCount())
            } finally {
                db.close()
            }
        }

    @Test
    fun `seedIfEmpty does not overwrite existing profiles`() =
        runTest(UnconfinedTestDispatcher()) {
            val (repo, db, _) = createDeps(backgroundScope)
            try {
                repo.upsertProfile(FocusProfileEntity(name = "Custom", orderIndex = 0))
                repo.seedIfEmpty()
                // Only the custom profile exists; seeding is skipped.
                assertEquals(1, repo.profileCount())
                assertEquals("Custom", repo.getProfiles().first().name)
            } finally {
                db.close()
            }
        }

    @Test
    fun `upsertProfile assigns orderIndex for new profiles`() =
        runTest(UnconfinedTestDispatcher()) {
            val (repo, db, _) = createDeps(backgroundScope)
            try {
                repo.seedIfEmpty()
                val id = repo.upsertProfile(FocusProfileEntity(name = "Gaming", orderIndex = 0))
                val gaming = repo.getProfile(id)
                assertNotNull(gaming)
                assertEquals(2, gaming!!.orderIndex) // max(0,1) + 1 = 2
                assertEquals(3, repo.profileCount())
            } finally {
                db.close()
            }
        }

    @Test
    fun `deleteProfile cascades overrides and reassigns active`() =
        runTest(UnconfinedTestDispatcher()) {
            val (repo, db, prefs) = createDeps(backgroundScope)
            try {
                repo.seedIfEmpty()
                val profiles = repo.getProfiles()
                val personalId = profiles[0].id
                val workId = profiles[1].id

                repo.setActiveProfile(workId)
                repo.setProfileAppOverride(workId, "com.app|0", isPinned = true, isHidden = null, swipeUpActionUri = null)
                db.contextTriggerDao().upsert(
                    ContextTriggerEntity(
                        profileId = workId,
                        triggerType = TriggerType.WIFI_SSID.name,
                        triggerValue = "OfficeWiFi",
                        isEnabled = true,
                    )
                )
                db.contextTriggerDao().upsert(
                    ContextTriggerEntity(
                        profileId = personalId,
                        triggerType = TriggerType.SCHEDULE.name,
                        triggerValue = "09:00",
                        isEnabled = true,
                    )
                )
                db.digestNotificationDao().upsert(
                    DigestNotificationEntity(
                        notificationKey = "work-entry",
                        packageName = "com.work",
                        appLabel = null,
                        title = "Work",
                        text = null,
                        postedAt = 1L,
                        profileId = workId,
                    )
                )
                db.digestNotificationDao().upsert(
                    DigestNotificationEntity(
                        notificationKey = "personal-entry",
                        packageName = "com.personal",
                        appLabel = null,
                        title = "Personal",
                        text = null,
                        postedAt = 2L,
                        profileId = personalId,
                    )
                )

                assertEquals(1, repo.getProfileApps(workId).size)
                assertEquals(workId, prefs.homePrefs.first().activeFocusProfileId)
                assertEquals(2, db.contextTriggerDao().getAllOnce().size)
                assertEquals(2, db.digestNotificationDao().observeAll().first().size)

                repo.deleteProfile(workId)

                assertEquals(1, repo.profileCount())
                assertEquals(0, repo.getProfileApps(workId).size) // cascade overrides
                assertEquals(1, db.contextTriggerDao().getAllOnce().size) // cascade triggers
                assertEquals(
                    personalId,
                    db.contextTriggerDao().getAllOnce().single().profileId,
                )
                assertEquals(
                    listOf("personal-entry"),
                    db.digestNotificationDao().observeAll().first().map { it.notificationKey },
                ) // cascade digest entries
                // Active reassigned to remaining profile.
                assertEquals(personalId, prefs.homePrefs.first().activeFocusProfileId)
            } finally {
                db.close()
            }
        }

    @Test
    fun `deleteProfile refuses to delete the last profile`() =
        runTest(UnconfinedTestDispatcher()) {
            val (repo, db, _) = createDeps(backgroundScope)
            try {
                repo.seedIfEmpty()
                repo.deleteProfile(repo.getProfiles()[0].id) // delete first
                repo.deleteProfile(repo.getProfiles()[0].id) // delete last — should be no-op
                assertEquals(1, repo.profileCount())
            } finally {
                db.close()
            }
        }

    @Test
    fun `resolveActiveProfile falls back to first when id is null or missing`() =
        runTest(UnconfinedTestDispatcher()) {
            val (repo, db, prefs) = createDeps(backgroundScope)
            try {
                repo.seedIfEmpty()
                val first = repo.getProfiles().first()

                // Null active id -> first profile.
                val resolved = repo.resolveActiveProfile()
                assertNotNull(resolved)
                assertEquals(first.id, resolved!!.id)

                // Stale id -> first profile.
                prefs.setActiveFocusProfileId(999)
                val stale = repo.resolveActiveProfile()
                assertNotNull(stale)
                assertEquals(first.id, stale!!.id)
            } finally {
                db.close()
            }
        }

    @Test
    fun `resolveActiveProfile downgrades Pro-only active profile when not Pro`() =
        runTest(UnconfinedTestDispatcher()) {
            val (repo, db, prefs) = createDeps(backgroundScope)
            try {
                repo.seedIfEmpty()
                // Add a third (Pro-only) profile.
                val proId = repo.upsertProfile(FocusProfileEntity(name = "Gaming", orderIndex = 0))
                repo.setActiveProfile(proId)

                // Not Pro: Gaming is at position 3, beyond MAX_FREE_PROFILES (2).
                val downgraded = repo.resolveActiveProfile(isPro = false)
                assertNotNull(downgraded)
                assertEquals(repo.getProfiles().first().id, downgraded!!.id)

                // Pro: Gaming is allowed.
                val pro = repo.resolveActiveProfile(isPro = true)
                assertNotNull(pro)
                assertEquals(proId, pro!!.id)
            } finally {
                db.close()
            }
        }

    @Test
    fun `setActiveProfile and observeProfiles work end to end`() =
        runTest(UnconfinedTestDispatcher()) {
            val (repo, db, prefs) = createDeps(backgroundScope)
            try {
                repo.seedIfEmpty()
                val profiles = repo.getProfiles()
                val workId = profiles[1].id

                repo.setActiveProfile(workId)
                assertEquals(workId, prefs.homePrefs.first().activeFocusProfileId)

                val observed = repo.observeProfiles().first()
                assertEquals(2, observed.size)

                val active = repo.resolveActiveProfile()
                assertEquals(workId, active!!.id)
            } finally {
                db.close()
            }
        }
}
