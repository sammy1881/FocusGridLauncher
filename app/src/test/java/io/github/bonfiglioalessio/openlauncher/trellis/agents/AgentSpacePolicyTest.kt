package io.github.bonfiglioalessio.openlauncher.trellis.agents

import org.junit.Assert.*
import org.junit.Test

class AgentSpacePolicyTest {
    private fun card(
        key: String, status: AgentStatus, updatedAt: Long = 1_000L,
        stale: Boolean = false, pinned: Boolean = false,
        actions: Set<AgentAction> = setOf(AgentAction.OPEN),
        sourceId: String = "notification:com.example", sourceName: String = "Example",
        name: String = key, summary: String = "working on it",
    ) = AgentCardModel(
        key = key, sourceId = sourceId, sourceName = sourceName, agentId = key,
        conversationId = "conv-$key", displayName = name, status = status,
        progress = null, updateSummary = summary, updatedAt = updatedAt,
        revision = 1L, availableActions = actions, pinned = pinned, stale = stale,
    )

    @Test fun `summary counts needs-reply active complete stale and sources`() {
        val cards = listOf(
            card("a", AgentStatus.WAITING_FOR_REPLY, actions = setOf(AgentAction.OPEN, AgentAction.REPLY)),
            card("b", AgentStatus.WORKING, actions = setOf(AgentAction.OPEN, AgentAction.CANCEL)),
            card("c", AgentStatus.COMPLETE),
            card("d", AgentStatus.WORKING, stale = true),
        )
        val s = AgentSpacePolicy.summary(cards)
        assertEquals(4, s.total); assertEquals(1, s.needsReply); assertEquals(1, s.active)
        assertEquals(1, s.complete); assertEquals(1, s.stale); assertEquals(1, s.sourceCount)
    }

    @Test fun `filter needs-reply requires reply action and not stale`() {
        val cards = listOf(
            card("a", AgentStatus.WAITING_FOR_REPLY, actions = setOf(AgentAction.REPLY)),
            card("b", AgentStatus.WAITING_FOR_REPLY, actions = setOf(AgentAction.OPEN)),
            card("c", AgentStatus.WAITING_FOR_REPLY, stale = true, actions = setOf(AgentAction.REPLY)),
        )
        assertEquals(listOf("a"), AgentSpacePolicy.filter(cards, AgentSpaceFilter.NEEDS_REPLY).map { it.key })
    }

    @Test fun `query matches name source and summary case-insensitively`() {
        val cards = listOf(card("a", AgentStatus.WORKING, name = "Research", summary = "Indexing notes"))
        assertEquals(1, AgentSpacePolicy.filter(cards, AgentSpaceFilter.ALL, "INDEX").size)
        assertEquals(0, AgentSpacePolicy.filter(cards, AgentSpaceFilter.ALL, "zzz").size)
    }

    @Test fun `sort puts needs-reply first then active then pinned then recent`() {
        val cards = listOf(
            card("old", AgentStatus.WORKING, updatedAt = 9_000L),
            card("reply", AgentStatus.WAITING_FOR_REPLY, updatedAt = 1L, actions = setOf(AgentAction.REPLY)),
            card("done", AgentStatus.COMPLETE, updatedAt = 5_000L),
        )
        assertEquals(listOf("reply", "old", "done"), AgentSpacePolicy.sort(cards).map { it.key })
    }

    @Test fun `groupBySource preserves order and cancellable requires cancel action`() {
        val cards = listOf(
            card("a", AgentStatus.WORKING, actions = setOf(AgentAction.CANCEL)),
            card("b", AgentStatus.WORKING, actions = setOf(AgentAction.OPEN)),
            card("c", AgentStatus.QUEUED, sourceId = "companion:notes", sourceName = "Notes Assistant", actions = setOf(AgentAction.CANCEL)),
        )
        assertEquals(listOf("Example", "Notes Assistant"), AgentSpacePolicy.groupBySource(cards).keys.toList())
        assertEquals(listOf("a", "c"), AgentSpacePolicy.cancellable(cards).map { it.key })
    }
}
