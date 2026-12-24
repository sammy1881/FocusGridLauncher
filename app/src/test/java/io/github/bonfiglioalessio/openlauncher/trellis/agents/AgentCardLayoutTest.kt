package io.github.bonfiglioalessio.openlauncher.trellis.agents

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentCardLayoutTest {
    private fun resolved(
        agentId: String,
        name: String = "Agent $agentId",
        status: AgentStatus = AgentStatus.WORKING,
        progress: Float? = null,
        updatedAt: Long = 1_000L,
        actions: Set<AgentAction> = setOf(AgentAction.OPEN, AgentAction.REPLY),
        stale: Boolean = false,
    ) = ResolvedAgent(
        snapshot = AgentSnapshot(
            sourceId = "src",
            agentId = agentId,
            conversationId = "conv-$agentId",
            displayName = name,
            status = status,
            progress = progress,
            updatedAt = updatedAt,
            revision = 1L,
            updateSummary = "update $agentId",
            actions = actions,
        ),
        sourceName = "Source",
        availability = if (stale) AgentAvailability.Disconnected else AgentAvailability.Available,
        stale = stale,
        actions = if (stale) emptySet() else actions,
        displayProgress = if (stale) null else progress,
    )

    @Test
    fun `active pinned agents appear first and idle agents collapse unless pinned or expanded`() {
        val agents = listOf(
            resolved("active", status = AgentStatus.WORKING, updatedAt = 5_000L),
            resolved("idle", status = AgentStatus.COMPLETE, updatedAt = 4_000L),
            resolved("pinnedIdle", status = AgentStatus.COMPLETE, updatedAt = 3_000L),
            resolved("pinnedActive", status = AgentStatus.WORKING, updatedAt = 2_000L),
        )
        val key = { id: String -> "src|$id|conv-$id" }
        val cards = AgentCardLayout.arrange(
            agents = agents,
            pinnedAgentKeys = setOf(key("pinnedIdle"), key("pinnedActive")),
            hiddenAgentKeys = emptySet(),
        )
        assertEquals(listOf("pinnedActive", "active", "pinnedIdle"), cards.map { it.agentId })
        val collapsed = AgentCardLayout.arrange(agents, emptySet(), emptySet()).map { it.agentId }
        assertFalse("idle" in collapsed)
        val expanded = AgentCardLayout.arrange(agents, emptySet(), emptySet(), setOf(key("idle"))).map { it.agentId }
        assertTrue("idle" in expanded)
    }

    @Test
    fun `hidden agents never appear and long names stay complete for accessibility`() {
        val longName = "A very long agent name ".repeat(8).trim()
        val agents = listOf(resolved("long", name = longName, progress = 0.42f))
        val key = "src|long|conv-long"
        val hidden = AgentCardLayout.arrange(agents, emptySet(), setOf(key))
        assertTrue(hidden.isEmpty())
        val card = AgentCardLayout.arrange(agents, setOf(key), emptySet()).single()
        assertEquals(longName, card.displayName)
        val label = AgentCardLayout.accessibilityLabel(card)
        assertTrue(label.contains(longName))
        assertTrue(label.contains("42%"))
        assertTrue(label.contains("pinned"))
        assertTrue(AgentCardLayout.canReply(card))
        assertTrue(AgentCardLayout.canOpen(card))
        assertEquals("42%", AgentCardLayout.progressLabel(card.progress))
    }

    @Test
    fun `stale cards have no reply or open action and multiple cards remain stable`() {
        val agents = (1..4).map { resolved("a$it", updatedAt = it * 1_000L) } +
            resolved("stale", stale = true, actions = emptySet())
        val cards = AgentCardLayout.arrange(agents, emptySet(), emptySet())
        assertEquals(5, cards.size)
        assertEquals("a4", cards.first().agentId)
        val stale = cards.first { it.stale }
        assertFalse(AgentCardLayout.canReply(stale))
        assertFalse(AgentCardLayout.canOpen(stale))
        assertEquals("Stale", AgentCardLayout.statusLabel(stale.status, stale = true))
    }
}
