package io.github.bonfiglioalessio.openlauncher.trellis.agents

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentNotificationAdapterTest {
    private fun payload(
        ongoing: Boolean = false,
        progress: Int? = null,
        max: Int? = null,
        indeterminate: Boolean = false,
        reply: Boolean = false,
        text: String? = "Indexing notes",
    ) = AgentNotificationPayload(
        packageName = "com.example.agent",
        appLabel = "Example Agent",
        notificationKey = "0|com.example.agent|1|null|0",
        title = "Research task",
        text = text,
        summaryText = null,
        progress = progress,
        progressMax = max,
        progressIndeterminate = indeterminate,
        hasReplyAction = reply,
        replyLabel = if (reply) "Reply" else null,
        postTime = 123L,
        isOngoing = ongoing,
    )

    @Test
    fun `ordinary notification is not inferred as an agent update`() {
        val ordinary = payload()
        assertNull(AgentNotificationAdapter.toSnapshot(ordinary))
        assertTrue(AgentNotificationAdapter.isAgentNotification(payload(ongoing = true)))
    }

    @Test
    fun `progress fields become determinate or indeterminate working state`() {
        val determinate = AgentNotificationAdapter.toSnapshot(payload(ongoing = true, progress = 40, max = 100))!!
        assertEquals(AgentStatus.WORKING, determinate.status)
        assertEquals(0.4f, determinate.progress!!, 0.001f)
        assertEquals(setOf(AgentAction.OPEN), determinate.actions)

        val indeterminate = AgentNotificationAdapter.toSnapshot(payload(ongoing = true, indeterminate = true))!!
        assertEquals(AgentStatus.WORKING, indeterminate.status)
        assertNull(indeterminate.progress)

        val done = AgentNotificationAdapter.toSnapshot(payload(ongoing = true, progress = 100, max = 100))!!
        assertEquals(AgentStatus.COMPLETE, done.status)
    }

    @Test
    fun `reply action enables reply and leaves open available`() {
        val reply = AgentNotificationAdapter.toSnapshot(payload(ongoing = true, reply = true))!!
        assertTrue(AgentAction.REPLY in reply.actions)
        assertTrue(AgentAction.OPEN in reply.actions)
        assertEquals(AgentNotificationAdapter.sourceIdFor("com.example.agent"), reply.sourceId)
        assertEquals("Research task", reply.displayName)
    }

    @Test
    fun `missing text falls back to title or app label`() {
        val fromTitle = AgentNotificationAdapter.toSnapshot(payload(ongoing = true, text = null))!!
        assertEquals("Research task", fromTitle.updateSummary)
        val fromLabel = AgentNotificationAdapter.toSnapshot(
            payload(ongoing = true, text = null).copy(title = null)
        )!!
        assertNotNull(fromLabel.updateSummary)
        assertEquals("Example Agent", fromLabel.updateSummary)
    }
}
