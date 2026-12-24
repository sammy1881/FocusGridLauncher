package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.room.Room
import io.github.bonfiglioalessio.openlauncher.data.model.FocusProfileAppEntity
import io.github.bonfiglioalessio.openlauncher.data.model.FocusProfileEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class ProfileDaoTest {

    private lateinit var db: OpenLauncherDatabase
    private lateinit var profileDao: FocusProfileDao
    private lateinit var appDao: FocusProfileAppDao

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            OpenLauncherDatabase::class.java,
        ).allowMainThreadQueries().build()
        profileDao = db.focusProfileDao()
        appDao = db.focusProfileAppDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `profile CRUD and ordering`() = runTest {
        val id1 = profileDao.upsert(
            FocusProfileEntity(name = "Personal", accentHex = "#FFB300", dimAmount = 0.25f, isBuiltIn = true, orderIndex = 0)
        ).toInt()
        val id2 = profileDao.upsert(
            FocusProfileEntity(name = "Work", accentHex = "#3B82F6", dimAmount = 0.30f, isBuiltIn = true, orderIndex = 1)
        ).toInt()

        assertEquals(2, profileDao.count())
        assertEquals(1, profileDao.maxOrderIndex())
        assertEquals(2, profileDao.countBuiltIn())

        val all = profileDao.getAllOnce()
        assertEquals(listOf("Personal", "Work"), all.map { it.name })

        val personal = profileDao.getById(id1)
        assertNotNull(personal)
        assertEquals("#FFB300", personal!!.accentHex)
        assertEquals(0.25f, personal.dimAmount, 0.001f)

        // Update
        profileDao.upsert(personal.copy(name = "Personal Updated", dimAmount = 0.5f))
        val updated = profileDao.getById(id1)
        assertEquals("Personal Updated", updated!!.name)
        assertEquals(0.5f, updated.dimAmount, 0.001f)

        // Delete
        profileDao.deleteById(id1)
        assertEquals(1, profileDao.count())
        assertNull(profileDao.getById(id1))
    }

    @Test
    fun `profile apps CRUD isolates per profile`() = runTest {
        val profileId = profileDao.upsert(
            FocusProfileEntity(name = "Personal", orderIndex = 0)
        ).toInt()
        val otherProfileId = profileDao.upsert(
            FocusProfileEntity(name = "Work", orderIndex = 1)
        ).toInt()

        appDao.upsert(FocusProfileAppEntity(profileId = profileId, appKey = "com.a|0", isPinned = true))
        appDao.upsert(FocusProfileAppEntity(profileId = profileId, appKey = "com.b|0", isHidden = true))
        appDao.upsert(FocusProfileAppEntity(profileId = otherProfileId, appKey = "com.a|0", isPinned = false))

        assertEquals(2, appDao.getByProfile(profileId).size)
        assertEquals(1, appDao.getByProfile(otherProfileId).size)

        val override = appDao.getByProfileAndKey(profileId, "com.a|0")
        assertNotNull(override)
        assertEquals(true, override!!.isPinned)

        // Delete one
        appDao.deleteByProfileAndKey(profileId, "com.a|0")
        assertEquals(1, appDao.getByProfile(profileId).size)
        assertNull(appDao.getByProfileAndKey(profileId, "com.a|0"))

        // Delete all for profile
        appDao.deleteByProfile(profileId)
        assertEquals(0, appDao.getByProfile(profileId).size)
        // Other profile untouched
        assertEquals(1, appDao.getByProfile(otherProfileId).size)
    }

    @Test
    fun `observeAll emits profiles in order`() = runTest {
        profileDao.upsert(FocusProfileEntity(name = "A", orderIndex = 0))
        profileDao.upsert(FocusProfileEntity(name = "B", orderIndex = 1))
        profileDao.upsert(FocusProfileEntity(name = "C", orderIndex = 2))

        val observed = profileDao.observeAll().first()
        assertEquals(listOf("A", "B", "C"), observed.map { it.name })
    }

    @Test
    fun `observeByProfile emits only that profile's overrides`() = runTest {
        val p1 = profileDao.upsert(FocusProfileEntity(name = "P1", orderIndex = 0)).toInt()
        val p2 = profileDao.upsert(FocusProfileEntity(name = "P2", orderIndex = 1)).toInt()

        appDao.upsert(FocusProfileAppEntity(profileId = p1, appKey = "com.x|0"))
        appDao.upsert(FocusProfileAppEntity(profileId = p1, appKey = "com.y|0"))
        appDao.upsert(FocusProfileAppEntity(profileId = p2, appKey = "com.x|0"))

        val p1Apps = appDao.observeByProfile(p1).first()
        assertEquals(2, p1Apps.size)
        assertEquals(listOf("com.x|0", "com.y|0"), p1Apps.map { it.appKey })

        val p2Apps = appDao.observeByProfile(p2).first()
        assertEquals(1, p2Apps.size)
    }
}