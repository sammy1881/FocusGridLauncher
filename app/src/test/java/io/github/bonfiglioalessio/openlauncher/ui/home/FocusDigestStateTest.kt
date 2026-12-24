package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import io.github.bonfiglioalessio.openlauncher.data.db.OpenLauncherDatabase
import io.github.bonfiglioalessio.openlauncher.data.model.DigestNotificationEntity
import io.github.bonfiglioalessio.openlauncher.data.repository.DigestNotificationRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.EntitlementRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import io.github.bonfiglioalessio.openlauncher.util.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class FocusDigestStateTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `free shows latest five and pro shows all entries`() = runTest(UnconfinedTestDispatcher()) {
        val context = RuntimeEnvironment.getApplication()
        val database = Room.inMemoryDatabaseBuilder(context, OpenLauncherDatabase::class.java)
            .allowMainThreadQueries().build()
        val digestRepository = DigestNotificationRepository(database, database.digestNotificationDao())
        val file = tempFolder.newFile("digest_state_${System.nanoTime()}.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope, produceFile = { file })
        val entitlement = EntitlementRepository(PrefsRepository(dataStore))
        val viewModel = FocusDigestViewModel(digestRepository, entitlement, context)

        val now = System.currentTimeMillis()
        for (i in 1..7) {
            digestRepository.record(
                DigestNotificationEntity(
                    notificationKey = "k$i",
                    packageName = "pkg",
                    appLabel = null,
                    title = "t$i",
                    text = null,
                    postedAt = now + i,
                    profileId = 1,
                ),
                isPro = false,
            )
        }

        assertEquals(5, viewModel.state.first { it.entries.size == 5 }.entries.size)

        entitlement.setDevProUnlock(true)
        assertEquals(7, viewModel.state.first { it.entries.size == 7 }.entries.size)
        database.close()
    }
}
