package io.github.bonfiglioalessio.openlauncher.trellis.agents

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentSnapshotTest {
    @Test
    fun `missing and indeterminate progress is unknown never invented`() {
        assertNull(AgentSnapshotLogic.normalizeProgress(null, null, false))
        assertNull(AgentSnapshotLogic.normalizeProgress(10, null, false))
        assertNull(AgentSnapshotLogic.normalizeProgress(10, 100, true))
        assertNull(AgentSnapshotLogic.normalizeProgress(10, 0, false))
        assertEquals(0.4f, AgentSnapshotLogic.normalizeProgress(40, 100, false)!!, 0.001f)
        assertEquals(1f, AgentSnapshotLogic.normalizeProgress(150, 100, false)!!, 0.001f)
    }

    @Test
    fun `monotonic revisions reject stale and duplicate updates`() {
        val first = snapshot(revision = 2, status = AgentStatus.WORKING)
        val stale = snapshot(revision = 1, status = AgentStatus.QUEUED)
        val duplicate = snapshot(revision = 2, status = AgentStatus.WORKING)
        val newer = snapshot(revision = 3, status = AgentStatus.COMPLETE)
        assertEquals(first, AgentSnapshotLogic.applyRevision(null, first))
        assertNull(AgentSnapshotLogic.applyRevision(first, stale))
        assertNull(AgentSnapshotLogic.applyRevision(first, duplicate))
        assertEquals(newer, AgentSnapshotLogic.applyRevision(first, newer))
    }

    @Test
    fun `old snapshot is marked stale when timed out`() {
        val state = AgentSourceState(
            sourceId = "s",
            displayName = "Source",
            snapshots = listOf(snapshot(revision = 1, status = AgentStatus.WORKING, updatedAt = 1_000L)),
            lastUpdateAt = 1_000L,
        )
        val resolved = AgentSourceResolver.resolve(
            sources = listOf(state),
            selectedSourceIds = setOf("s"),
            nowMs = 1_000L + AgentSourceResolver.DEFAULT_STALE_AFTER_MS + 1,
        ).single()
        assertTrue(resolved.stale)
        assertNull(resolved.displayProgress)
        assertTrue(resolved.actions.isEmpty())
    }

    @Test
    fun `completed snapshot removes working progress`() {
        val state = AgentSourceState(
            sourceId = "s",
            displayName = "Source",
            snapshots = listOf(snapshot(revision = 2, status = AgentStatus.COMPLETE, progress = 1f, updatedAt = 500L)),
            lastUpdateAt = 500L,
        )
        val resolved = AgentSourceResolver.resolve(listOf(state), setOf("s"), nowMs = 600L).single()
        assertNull(resolved.displayProgress)
        assertEquals(AgentStatus.COMPLETE, resolved.snapshot.status)
        assertNotNull(resolved.sourceName)
    }

    private fun snapshot(
        revision: Long,
        status: AgentStatus,
        progress: Float? = null,
        updatedAt: Long = 100L,
    ) = AgentSnapshot(
        sourceId = "s",
        agentId = "a",
        conversationId = "c",
        displayName = "Agent",
        status = status,
        progress = progress,
        updatedAt = updatedAt,
        revision = revision,
        updateSummary = "update",
    )
}
