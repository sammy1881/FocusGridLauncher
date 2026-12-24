package io.github.bonfiglioalessio.openlauncher.trellis.agents

/** One filter for the unified Agent Space: every source, one view. */
enum class AgentSpaceFilter {
    ALL,
    NEEDS_REPLY,
    ACTIVE,
    COMPLETE,
    STALE,
}

data class AgentSpaceSummary(
    val total: Int,
    val needsReply: Int,
    val active: Int,
    val complete: Int,
    val stale: Int,
    val sourceCount: Int,
)

/** Pure Agent Space policy: summary, filtering, search, grouping and ordering. */
object AgentSpacePolicy {
    private val activeStatuses = setOf(AgentStatus.QUEUED, AgentStatus.WORKING)

    fun isNeedsReply(card: AgentCardModel): Boolean =
        !card.stale && card.status == AgentStatus.WAITING_FOR_REPLY &&
            AgentAction.REPLY in card.availableActions

    fun isActive(card: AgentCardModel): Boolean =
        !card.stale && card.status in activeStatuses

    fun summary(cards: List<AgentCardModel>): AgentSpaceSummary = AgentSpaceSummary(
        total = cards.size,
        needsReply = cards.count(::isNeedsReply),
        active = cards.count(::isActive),
        complete = cards.count { !it.stale && it.status == AgentStatus.COMPLETE },
        stale = cards.count { it.stale },
        sourceCount = cards.map { it.sourceId }.toSet().size,
    )

    fun filter(cards: List<AgentCardModel>, filter: AgentSpaceFilter, query: String = ""): List<AgentCardModel> {
        val q = query.trim().lowercase()
        return cards.filter { card ->
            val matchesFilter = when (filter) {
                AgentSpaceFilter.ALL -> true
                AgentSpaceFilter.NEEDS_REPLY -> isNeedsReply(card)
                AgentSpaceFilter.ACTIVE -> isActive(card)
                AgentSpaceFilter.COMPLETE -> !card.stale && card.status == AgentStatus.COMPLETE
                AgentSpaceFilter.STALE -> card.stale
            }
            val matchesQuery = q.isEmpty() ||
                card.displayName.lowercase().contains(q) ||
                card.sourceName.lowercase().contains(q) ||
                card.updateSummary.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    /** Needs-reply first, then active, then pinned, then most recent. */
    fun sort(cards: List<AgentCardModel>): List<AgentCardModel> = cards.sortedWith(
        compareBy<AgentCardModel>(
            { if (isNeedsReply(it)) 0 else if (isActive(it)) 1 else if (it.stale) 4 else 2 },
            { if (it.pinned) 0 else 1 },
            { -it.updatedAt },
            { it.key },
        )
    )

    /** Groups by source name, preserving the sorted order of first appearance. */
    fun groupBySource(cards: List<AgentCardModel>): LinkedHashMap<String, List<AgentCardModel>> =
        LinkedHashMap<String, List<AgentCardModel>>().apply { cards.forEach { put(it.sourceName, (get(it.sourceName) ?: emptyList()) + it) } }

    fun cancellable(cards: List<AgentCardModel>): List<AgentCardModel> = cards.filter {
        !it.stale && AgentAction.CANCEL in it.availableActions &&
            it.status in setOf(AgentStatus.QUEUED, AgentStatus.WORKING, AgentStatus.WAITING_FOR_REPLY)
    }
}
