package io.github.bonfiglioalessio.openlauncher.data.repository

import androidx.room.Room
import io.github.bonfiglioalessio.openlauncher.data.db.OpenLauncherDatabase
import io.github.bonfiglioalessio.openlauncher.data.model.DigestNotificationEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class DigestNotificationRepositoryTest {
    private var database: OpenLauncherDatabase? = null

    private fun createRepository(): DigestNotificationRepository {
        val db = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(), OpenLauncherDatabase::class.java,
        ).allowMainThreadQueries().build()
        database = db
        return DigestNotificationRepository(db, db.digestNotificationDao())
    }

    @After
    fun close() {
        database?.close()
    }

    private suspend fun DigestNotificationRepository.recordMany(count: Int, isPro: Boolean) {
        for (i in 1..count) {
            record(
                DigestNotificationEntity(
                    notificationKey = "k$i",
                    packageName = "pkg",
                    appLabel = null,
                    title = "t$i",
                    text = null,
                    postedAt = i.toLong(),
                    profileId = 1,
                ),
                isPro = isPro,
            )
        }
    }

    @Test
    fun `record prunes to free cap of fifty`() = runTest {
        val repo = createRepository()
        repo.recordMany(55, isPro = false)
        assertEquals(50, repo.observeLatest(200).first().size)
    }

    @Test
    fun `record prunes to pro cap of two hundred`() = runTest {
        val repo = createRepository()
        repo.recordMany(205, isPro = true)
        assertEquals(200, repo.observeLatest(300).first().size)
    }

    @Test
    fun `contains and storedKeys deduplicate repeated notification keys`() = runTest {
        val repo = createRepository()
        repo.record(
            DigestNotificationEntity(
                notificationKey = "same",
                packageName = "pkg",
                appLabel = null,
                title = "t",
                text = null,
                postedAt = 1L,
                profileId = 1,
            ),
            isPro = false,
        )
        repo.record(
            DigestNotificationEntity(
                notificationKey = "same",
                packageName = "pkg",
                appLabel = null,
                title = "updated",
                text = null,
                postedAt = 2L,
                profileId = 1,
            ),
            isPro = false,
        )
        assertEquals(1, repo.observeLatest().first().size)
        assertEquals("updated", repo.observeLatest().first().first().title)
        assertEquals(true, repo.contains("same"))
        assertEquals(setOf("same"), repo.storedKeys())
    }

    @Test
    fun `pruneForEntitlement enforces free cap after downgrade`() = runTest {
        val repo = createRepository()
        repo.recordMany(60, isPro = true)
        assertEquals(60, repo.observeLatest(200).first().size)
        repo.pruneForEntitlement(isPro = false)
        assertEquals(50, repo.observeLatest(200).first().size)
    }
}
