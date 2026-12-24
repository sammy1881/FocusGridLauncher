package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.room.Room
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
class DigestNotificationDaoTest {
    private val database = Room.inMemoryDatabaseBuilder(
        RuntimeEnvironment.getApplication(), OpenLauncherDatabase::class.java,
    ).allowMainThreadQueries().build()

    @After fun close() = database.close()

    @Test
    fun `notification key upsert replaces row and pruning retains newest`() = runTest {
        val dao = database.digestNotificationDao()
        dao.upsert(DigestNotificationEntity(notificationKey = "same", packageName = "a", appLabel = null, title = "old", text = null, postedAt = 1, profileId = 1))
        dao.upsert(DigestNotificationEntity(notificationKey = "same", packageName = "a", appLabel = null, title = "new", text = null, postedAt = 3, profileId = 1))
        dao.upsert(DigestNotificationEntity(notificationKey = "older", packageName = "b", appLabel = null, title = "oldest", text = null, postedAt = 2, profileId = 1))
        dao.pruneToLimit(1)
        val latest = dao.observeAll().first()
        assertEquals(1, latest.size)
        assertEquals("new", latest.single().title)
    }

    @Test
    fun `profile deletion removes profile digest rows`() = runTest {
        val dao = database.digestNotificationDao()
        dao.upsert(DigestNotificationEntity(notificationKey = "a", packageName = "a", appLabel = null, title = null, text = null, postedAt = 1, profileId = 1))
        dao.upsert(DigestNotificationEntity(notificationKey = "b", packageName = "b", appLabel = null, title = null, text = null, postedAt = 2, profileId = 2))
        dao.deleteByProfile(1)
        assertEquals(listOf("b"), dao.observeAll().first().map { it.notificationKey })
    }
}
