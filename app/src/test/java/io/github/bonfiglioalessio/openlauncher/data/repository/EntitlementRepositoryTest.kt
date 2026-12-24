package io.github.bonfiglioalessio.openlauncher.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class EntitlementRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createPrefs(scope: CoroutineScope): PrefsRepository {
        val file = tempFolder.newFile("entitlement_prefs_${System.nanoTime()}.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        return PrefsRepository(dataStore)
    }

    @Test
    fun `defaults to Free and reacts immediately to developer unlock changes`() =
        runTest(UnconfinedTestDispatcher()) {
            val entitlement = EntitlementRepository(createPrefs(backgroundScope))

            assertFalse(entitlement.isPro.first())
            assertFalse(entitlement.isProState.value)

            entitlement.setDevProUnlock(true)
            assertTrue(entitlement.isPro.first { it })
            assertTrue(entitlement.isProState.value)

            entitlement.setDevProUnlock(false)
            assertFalse(entitlement.isPro.first { !it })
            assertFalse(entitlement.isProState.value)
        }
}
