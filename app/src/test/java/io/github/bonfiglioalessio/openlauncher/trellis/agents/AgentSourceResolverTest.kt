package io.github.bonfiglioalessio.openlauncher.trellis.agents

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentSourceResolverTest {
    private fun source(
        id: String,
        availability: AgentAvailability = AgentAvailability.Available,
        connected: Boolean = true,
        snapshots: List<AgentSnapshot> = listOf(snapshot(id)),
        at: Long = 1_000L,
    ) = AgentSourceState(id, "Source $id", availability, snapshots, connected, at)

    private fun snapshot(sourceId: String, agentId: String = sourceId, revision: Long = 1L, at: Long = 1_000L) =
        AgentSnapshot(
            sourceId = sourceId,
            agentId = agentId,
            conversationId = agentId,
            displayName = "Agent",
            status = AgentStatus.WORKING,
            updatedAt = at,
            revision = revision,
        )

    @Test
    fun `unavailable and disconnected sources hide actions and progress`() {
        val unavailable = source("u", availability = AgentAvailability.Unavailable("Install companion"))
        val disconnected = source("d", connected = false)
        val resolved = AgentSourceResolver.resolve(
            sources = listOf(unavailable, disconnected),
            selectedSourceIds = setOf("u", "d"),
            nowMs = 1_500L,
        )
        assertEquals(2, resolved.size)
        assertTrue(resolved.all { it.stale && it.actions.isEmpty() && it.displayProgress == null })
        assertTrue(AgentSourceResolver.availabilityGuidance(AgentAvailability.Unavailable("Install companion"))!!.contains("Install"))
        assertTrue(AgentSourceResolver.availabilityGuidance(AgentAvailability.PermissionRequired)!!.contains("notification access"))
        assertNull(AgentSourceResolver.availabilityGuidance(AgentAvailability.Available))
    }

    @Test
    fun `reconnect restores availability and newer snapshots clear stale`() {
        val disconnected = AgentSourceResolver.disconnect(source("c"))
        assertFalse(disconnected.connected)
        val reconnected = AgentSourceResolver.reconnect(disconnected, nowMs = 2_000L)
        assertTrue(reconnected.connected)
        assertTrue(reconnected.availability.isAvailable)
        val updated = AgentSourceResolver.applySnapshot(
            reconnected,
            snapshot("c", revision = 2L, at = 2_000L),
            nowMs = 2_000L,
        )
        assertEquals(2L, updated.snapshots.single().revision)
        // Out-of-order snapshot is ignored and does not mark fresh.
        val stale = AgentSourceResolver.applySnapshot(updated, snapshot("c", revision = 1L, at = 1_500L), nowMs = 2_500L)
        assertEquals(updated, stale)
    }

    @Test
    fun `selection filters sources and ordering prefers fresh agents`() {
        val a = source("a", snapshots = listOf(snapshot("a", at = 1_000L)))
        val b = source("b", snapshots = listOf(snapshot("b", at = 2_000L), snapshot("b", agentId = "b2", at = 3_000L)))
        val resolved = AgentSourceResolver.resolve(listOf(a, b), setOf("b"), nowMs = 3_000L)
        assertEquals(listOf("b2", "b"), resolved.map { it.snapshot.agentId })
    }
}
