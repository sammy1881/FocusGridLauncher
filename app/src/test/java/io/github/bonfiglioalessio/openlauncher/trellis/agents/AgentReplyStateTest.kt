package io.github.bonfiglioalessio.openlauncher.trellis.agents

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentReplyStateTest {
    private val target = AgentReplyTarget(
        agentId = "notes",
        conversationId = "conv",
        expectedRevision = 3L,
        destinationLabel = "Notes Assistant",
        supportsReply = true,
    )

    @Test
    fun `reply is explicit and pending until acknowledged`() {
        var state = AgentReplyReducer.reduce(AgentReplyState.Idle, AgentReplyEvent.BeginReply(target))
        state = AgentReplyReducer.reduce(state, AgentReplyEvent.EditDraft("Summarize shorter"))
        assertEquals("Summarize shorter", (state as AgentReplyState.Editing).draft)
        state = AgentReplyReducer.reduce(state, AgentReplyEvent.Send)
        assertTrue(state is AgentReplyState.Pending)
        assertEquals("Summarize shorter", (state as AgentReplyState.Pending).draft)
        state = AgentReplyReducer.reduce(state, AgentReplyEvent.Acknowledge(4L))
        assertTrue(state is AgentReplyState.Acknowledged)
        assertEquals(4L, (state as AgentReplyState.Acknowledged).revision)
    }

    @Test
    fun `blank drafts and unsupported targets are not sent`() {
        val unsupported = target.copy(supportsReply = false)
        assertEquals(AgentReplyState.Idle, AgentReplyReducer.reduce(AgentReplyState.Idle, AgentReplyEvent.BeginReply(unsupported)))
        var state = AgentReplyReducer.reduce(AgentReplyState.Idle, AgentReplyEvent.BeginReply(target))
        state = AgentReplyReducer.reduce(state, AgentReplyEvent.Send)
        assertTrue(state is AgentReplyState.Editing)
    }

    @Test
    fun `rejection and expiry preserve draft and allow retry`() {
        var state = AgentReplyReducer.reduce(AgentReplyState.Idle, AgentReplyEvent.BeginReply(target))
        state = AgentReplyReducer.reduce(state, AgentReplyEvent.EditDraft("Keep my draft"))
        state = AgentReplyReducer.reduce(state, AgentReplyEvent.Send)
        state = AgentReplyReducer.reduce(state, AgentReplyEvent.Reject("Companion closed", retryable = true))
        assertTrue(state is AgentReplyState.Rejected)
        assertEquals("Keep my draft", (state as AgentReplyState.Rejected).draft)
        state = AgentReplyReducer.reduce(state, AgentReplyEvent.Retry)
        assertTrue(state is AgentReplyState.Pending)
        assertEquals("Keep my draft", (state as AgentReplyState.Pending).draft)

        state = AgentReplyReducer.reduce(state, AgentReplyEvent.Expire)
        assertTrue(state is AgentReplyState.Expired)
        assertEquals("Keep my draft", (state as AgentReplyState.Expired).draft)
        state = AgentReplyReducer.reduce(state, AgentReplyEvent.Retry)
        assertTrue(state is AgentReplyState.Pending)
        state = AgentReplyReducer.reduce(state, AgentReplyEvent.Reject("fatal", retryable = false))
        state = AgentReplyReducer.reduce(state, AgentReplyEvent.Retry)
        assertTrue(state is AgentReplyState.Rejected)
    }

    @Test
    fun `editing while pending updates draft for retry`() {
        var state = AgentReplyReducer.reduce(AgentReplyState.Idle, AgentReplyEvent.BeginReply(target))
        state = AgentReplyReducer.reduce(state, AgentReplyEvent.EditDraft("first"))
        state = AgentReplyReducer.reduce(state, AgentReplyEvent.Send)
        state = AgentReplyReducer.reduce(state, AgentReplyEvent.EditDraft("edited while waiting"))
        state = AgentReplyReducer.reduce(state, AgentReplyEvent.Reject("timeout"))
        assertEquals("edited while waiting", (state as AgentReplyState.Rejected).draft)
        assertTrue(state.retryable)
    }
}
