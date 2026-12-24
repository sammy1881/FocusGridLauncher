package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import io.github.bonfiglioalessio.openlauncher.data.db.OpenLauncherDatabase
import io.github.bonfiglioalessio.openlauncher.data.model.DigestNotificationEntity
import io.github.bonfiglioalessio.openlauncher.data.repository.DigestNotificationRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.EntitlementRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.FocusProfileRepository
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
        val prefs = PrefsRepository(dataStore)
        val entitlement = EntitlementRepository(prefs)
        val profiles = FocusProfileRepository(
            database = database,
            focusProfileDao = database.focusProfileDao(),
            focusProfileAppDao = database.focusProfileAppDao(),
            contextTriggerDao = database.contextTriggerDao(),
            digestNotificationDao = database.digestNotificationDao(),
            prefsRepository = prefs,
        )
        val viewModel = FocusDigestViewModel(digestRepository, entitlement, profiles, prefs, context)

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

    @Test
    fun `setup state identifies access, filtering, waiting and entries`() = runTest(UnconfinedTestDispatcher()) {
        val context = RuntimeEnvironment.getApplication()
        val database = Room.inMemoryDatabaseBuilder(context, OpenLauncherDatabase::class.java)
            .allowMainThreadQueries().build()
        val digestRepository = DigestNotificationRepository(database, database.digestNotificationDao())
        val file = tempFolder.newFile("digest_setup_${System.nanoTime()}.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope, produceFile = { file })
        val prefs = PrefsRepository(dataStore)
        val entitlement = EntitlementRepository(prefs)
        val profiles = FocusProfileRepository(
            database = database,
            focusProfileDao = database.focusProfileDao(),
            focusProfileAppDao = database.focusProfileAppDao(),
            contextTriggerDao = database.contextTriggerDao(),
            digestNotificationDao = database.digestNotificationDao(),
            prefsRepository = prefs,
        )
        val viewModel = FocusDigestViewModel(digestRepository, entitlement, profiles, prefs, context)
        profiles.seedIfEmpty()
        // Without notification access the first blocking state is access.
        val noAccess = viewModel.state.first { it.activeProfileName != null }
        assertEquals(
            io.github.bonfiglioalessio.openlauncher.trellis.notification.DigestSetupState.ACCESS_MISSING,
            noAccess.setupState,
        )
        val component = io.github.bonfiglioalessio.openlauncher.service.MediaNotificationListener.componentName(context)
        android.provider.Settings.Secure.putString(
            context.contentResolver,
            "enabled_notification_listeners",
            component.flattenToString(),
        )
        viewModel.refreshAccess()
        val filteringOff = viewModel.state.first { it.hasNotificationAccess && it.activeProfileName != null }
        assertEquals(
            io.github.bonfiglioalessio.openlauncher.trellis.notification.DigestSetupState.FILTERING_OFF,
            filteringOff.setupState,
        )
        // Enabling filtering on the active profile is reflected in state.
        val active = profiles.resolveActiveProfile(isPro = false)!!
        profiles.upsertProfile(active.copy(filterNotifications = true))
        val waiting = viewModel.state.first { it.filteringEnabled && it.activeProfileName != null }
        assertEquals(
            io.github.bonfiglioalessio.openlauncher.trellis.notification.DigestSetupState.WAITING_FOR_ELIGIBLE,
            waiting.setupState,
        )
        digestRepository.record(
            DigestNotificationEntity(
                notificationKey = "k",
                packageName = "pkg",
                appLabel = null,
                title = "t",
                text = null,
                postedAt = System.currentTimeMillis(),
                profileId = active.id,
            ),
            isPro = false,
        )
        val withEntries = viewModel.state.first { it.entries.isNotEmpty() }
        assertEquals(
            io.github.bonfiglioalessio.openlauncher.trellis.notification.DigestSetupState.HAS_ENTRIES,
            withEntries.setupState,
        )
        database.close()
    }
}
