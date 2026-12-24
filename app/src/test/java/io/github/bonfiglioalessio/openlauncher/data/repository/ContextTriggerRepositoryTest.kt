package io.github.bonfiglioalessio.openlauncher.data.repository

import androidx.room.Room
import io.github.bonfiglioalessio.openlauncher.data.db.OpenLauncherDatabase
import io.github.bonfiglioalessio.openlauncher.trellis.model.TriggerType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class ContextTriggerRepositoryTest {
    private var database: OpenLauncherDatabase? = null

    private fun createRepository(): ContextTriggerRepository {
        val db = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            OpenLauncherDatabase::class.java,
        ).allowMainThreadQueries().build()
        database = db
        return ContextTriggerRepository(db, db.contextTriggerDao())
    }

    @After
    fun closeDatabase() {
        database?.close()
    }

    @Test
    fun `normalizes and observes schedule triggers`() = runTest {
        val repository = createRepository()
        val id = repository.add(1, TriggerType.SCHEDULE, "9:05")
        val trigger = repository.observeAll().first().single()
        assertEquals(id, trigger.id)
        assertEquals("09:05", trigger.triggerValue)
        repository.setEnabled(id, false)
        assertFalse(repository.getAll().single().isEnabled)
        repository.delete(id)
        assertTrue(repository.getAll().isEmpty())
    }

    @Test
    fun `normalizes SSID and bluetooth keys and rejects invalid values`() = runTest {
        val repository = createRepository()
        val wifiId = repository.add(1, TriggerType.WIFI_SSID, "  Home WiFi  ")
        val bluetoothId = repository.add(1, TriggerType.BLUETOOTH, "AA:BB:CC")
        val triggers = repository.getAll()
        assertEquals("Home WiFi", triggers.first { it.id == wifiId }.triggerValue)
        assertEquals("aa:bb:cc", triggers.first { it.id == bluetoothId }.triggerValue)
        try {
            repository.add(1, TriggerType.SCHEDULE, "25:99")
            throw AssertionError("Expected invalid schedule to be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }
    }
}
