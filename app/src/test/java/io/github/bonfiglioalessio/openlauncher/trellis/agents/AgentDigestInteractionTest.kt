package io.github.bonfiglioalessio.openlauncher.trellis.agents

import io.github.bonfiglioalessio.openlauncher.trellis.notification.DigestIntakePolicy
import io.github.bonfiglioalessio.openlauncher.trellis.notification.DigestNotificationDescriptor
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentDigestInteractionTest {
    @Test
    fun `selected agent notifications are excluded from digest filtering`() {
        val descriptor = DigestNotificationDescriptor(
            notificationKey = "agent-key",
            packageName = "com.example.agent",
            isOngoing = true,
        )
        val asAgent = DigestIntakePolicy.decide(
            hasAccess = true,
            profileFilteringEnabled = true,
            notification = descriptor,
            isAgentSource = true,
        )
        assertFalse(asAgent.eligible)
        // Without being selected as an agent source, an eligible post still enters the digest.
        val ordinary = DigestIntakePolicy.decide(
            hasAccess = true,
            profileFilteringEnabled = true,
            notification = descriptor.copy(isOngoing = false, category = null),
            isAgentSource = false,
        )
        assertTrue(ordinary.eligible)
    }

    @Test
    fun `scan candidates skip opted-in agent sources and digest-exempt posts`() {
        val picked = DigestIntakePolicy.scanCandidates(
            notifications = listOf(
                DigestNotificationDescriptor("a", "com.example.agent"),
                DigestNotificationDescriptor("b", "com.example.ordinary"),
                DigestNotificationDescriptor("c", "com.example.ordinary", category = "alarm"),
                DigestNotificationDescriptor("d", "com.example.ordinary", isOngoing = true),
            ),
            hasAccess = true,
            profileFilteringEnabled = true,
            existingKeys = emptySet(),
            agentPackages = setOf("com.example.agent"),
        )
        assertTrue(picked.map { it.notificationKey } == listOf("b"))
    }
}
