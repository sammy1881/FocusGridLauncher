package io.github.bonfiglioalessio.openlauncher.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import org.robolectric.RuntimeEnvironment
import io.github.bonfiglioalessio.openlauncher.data.model.AgentPrefs
import io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentNotificationPayload
import io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentAction
import io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentCardLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AgentRepositoryTest {
    private lateinit var prefs: PrefsRepository
    private lateinit var repo: AgentRepository
    private lateinit var storeFile: File

    @Before fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        storeFile = File.createTempFile("agent-prefs", ".preferences_pb")
        val ds = PreferenceDataStoreFactory.create { storeFile }
        prefs = PrefsRepository(ds)
        repo = AgentRepository(RuntimeEnvironment.getApplication(), prefs)
    }

    @After fun tearDown() { Dispatchers.resetMain(); storeFile.delete() }

    @Test fun `ingestSnapshotForTest publishes resolved card with revision`() = runTest {
        repo.start()
        repo.applyPrefsForTest(AgentPrefs(notificationSources = setOf("com.example.agent")))
        repo.ingestSnapshotForTest(
            AgentNotificationPayload(
                packageName = "com.example.agent",
                appLabel = "Example Agent",
                notificationKey = "key-1",
                title = "Example Agent",
                text = "Working",
                summaryText = "Working",
                progress = 1, progressMax = 4, progressIndeterminate = false,
                hasReplyAction = true, replyLabel = "Reply",
                postTime = 100L, isOngoing = true,
            )
        )
        val resolved = repo.resolved.value
        assertEquals(1, resolved.size)
        assertEquals(1L, resolved.first().snapshot.revision)
        assertEquals(AgentCardLayout.cardKey(resolved.first().snapshot), AgentCardLayout.cardKey(resolved.first().snapshot))
        assertTrue(AgentAction.REPLY in resolved.first().actions)
    }
}
