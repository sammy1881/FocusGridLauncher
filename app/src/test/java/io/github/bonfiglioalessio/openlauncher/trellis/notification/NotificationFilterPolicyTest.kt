package io.github.bonfiglioalessio.openlauncher.trellis.notification

import io.github.bonfiglioalessio.openlauncher.trellis.pro.ProFeatures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationFilterPolicyTest {
    @Test
    fun `filters ordinary notifications only when profile opted in`() {
        assertTrue(NotificationFilterPolicy.shouldFilter(true, false, false, false, false, null))
        assertFalse(NotificationFilterPolicy.shouldFilter(false, false, false, false, false, null))
        assertFalse(NotificationFilterPolicy.shouldFilter(true, true, false, false, false, null))
        assertFalse(NotificationFilterPolicy.shouldFilter(true, false, false, false, false, null, hasAccess = false))
    }

    @Test
    fun `never filters protected notification flags or exempt categories`() {
        assertFalse(NotificationFilterPolicy.shouldFilter(true, false, true, false, false, null))
        assertFalse(NotificationFilterPolicy.shouldFilter(true, false, false, true, false, null))
        assertFalse(NotificationFilterPolicy.shouldFilter(true, false, false, false, true, null))
        listOf("call", "alarm", "event", "reminder", "transport", "service", "progress", "navigation", "stopwatch")
            .forEach { assertFalse(NotificationFilterPolicy.shouldFilter(true, false, false, false, false, it)) }
    }

    @Test
    fun `agent notification sources are never filtered into the digest`() {
        assertFalse(
            NotificationFilterPolicy.shouldFilter(
                profileFilteringEnabled = true,
                isOwnNotification = false,
                isOngoing = false,
                isForegroundService = false,
                isGroupSummary = false,
                category = null,
                isAgentSource = true,
            )
        )
    }

    @Test
    fun `intake decision reports why a notification is skipped`() {
        val ordinary = DigestNotificationDescriptor("key", "pkg")
        assertEquals(
            DigestSkipReason.ACCESS_MISSING,
            DigestIntakePolicy.decide(false, true, ordinary).reason,
        )
        assertEquals(
            DigestSkipReason.FILTERING_OFF,
            DigestIntakePolicy.decide(true, false, ordinary).reason,
        )
        assertEquals(
            DigestSkipReason.EXEMPT_CATEGORY,
            DigestIntakePolicy.decide(true, true, ordinary.copy(category = "alarm")).reason,
        )
        assertEquals(
            DigestSkipReason.AGENT_SOURCE,
            DigestIntakePolicy.decide(true, true, ordinary, isAgentSource = true).reason,
        )
        assertEquals(DigestSkipReason.NONE, DigestIntakePolicy.decide(true, true, ordinary).reason)
    }

    @Test
    fun `cancel happens only after successful storage`() {
        val eligible = DigestIntakePolicy.decide(true, true, DigestNotificationDescriptor("k", "p"))
        assertTrue(eligible.eligible)
        assertFalse(DigestIntakePolicy.shouldCancelAfterStore(eligible, insertSucceeded = false))
        assertTrue(DigestIntakePolicy.shouldCancelAfterStore(eligible, insertSucceeded = true))
        val blocked = DigestIntakePolicy.decide(true, true, DigestNotificationDescriptor("k", "p", isOngoing = true))
        assertFalse(DigestIntakePolicy.shouldCancelAfterStore(blocked, insertSucceeded = true))
    }

    @Test
    fun `scan selects only new eligible keys and preserves exempt and ongoing`() {
        val list = listOf(
            DigestNotificationDescriptor("new", "pkg"),
            DigestNotificationDescriptor("existing", "pkg"),
            DigestNotificationDescriptor("ongoing", "pkg", isOngoing = true),
            DigestNotificationDescriptor("call", "pkg", category = "call"),
            DigestNotificationDescriptor("agent", "agent.pkg"),
            DigestNotificationDescriptor("new", "pkg"),
        )
        val picked = DigestIntakePolicy.scanCandidates(
            notifications = list,
            hasAccess = true,
            profileFilteringEnabled = true,
            existingKeys = setOf("existing"),
            agentPackages = setOf("agent.pkg"),
        )
        assertEquals(listOf("new"), picked.map { it.notificationKey })
        assertTrue(
            DigestIntakePolicy.scanCandidates(list, hasAccess = false, profileFilteringEnabled = true, emptySet())
                .isEmpty()
        )
    }

    @Test
    fun `digest setup state picks the current blocking requirement`() {
        assertEquals(
            DigestSetupState.ACCESS_MISSING,
            DigestSetupPolicy.state(DigestSetupInput(hasNotificationAccess = false, profileFilteringEnabled = false, entryCount = 0)),
        )
        assertEquals(
            DigestSetupState.FILTERING_OFF,
            DigestSetupPolicy.state(DigestSetupInput(hasNotificationAccess = true, profileFilteringEnabled = false, entryCount = 1)),
        )
        assertEquals(
            DigestSetupState.WAITING_FOR_ELIGIBLE,
            DigestSetupPolicy.state(DigestSetupInput(hasNotificationAccess = true, profileFilteringEnabled = true, entryCount = 0)),
        )
        assertEquals(
            DigestSetupState.HAS_ENTRIES,
            DigestSetupPolicy.state(DigestSetupInput(hasNotificationAccess = true, profileFilteringEnabled = true, entryCount = 1)),
        )
        assertEquals((1..5).toList(), ProFeatures.visibleDigestItems(isPro = false, (1..8).toList()))
    }
}
