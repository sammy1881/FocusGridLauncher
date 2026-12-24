package io.github.bonfiglioalessio.openlauncher.trellis.agents

data class AgentCardModel(
    val key: String,
    val sourceId: String,
    val sourceName: String,
    val agentId: String,
    val conversationId: String,
    val displayName: String,
    val status: AgentStatus,
    val progress: Float?,
    val updateSummary: String,
    val updatedAt: Long,
    val revision: Long,
    val availableActions: Set<AgentAction>,
    val pinned: Boolean,
    val stale: Boolean,
    val expanded: Boolean = false,
    val destinationLabel: String = sourceName,
)

object AgentCardLayout {
    private val activeStatuses = setOf(AgentStatus.QUEUED, AgentStatus.WORKING, AgentStatus.WAITING_FOR_REPLY)

    /**
     * Orders cards: active pinned first, then other active agents, then idle/complete collapsed
     * unless pinned or explicitly expanded. Hidden agents never appear.
     */
    fun arrange(
        agents: List<ResolvedAgent>,
        pinnedAgentKeys: Set<String>,
        hiddenAgentKeys: Set<String>,
        expandedKeys: Set<String> = emptySet(),
        includeCompleted: Boolean = false,
    ): List<AgentCardModel> {
        val cards = agents
            .filter { cardKey(it.snapshot) !in hiddenAgentKeys }
            .map { resolved ->
                val snapshot = resolved.snapshot
                val key = cardKey(snapshot)
                AgentCardModel(
                    key = key,
                    sourceId = snapshot.sourceId,
                    sourceName = resolved.sourceName,
                    agentId = snapshot.agentId,
                    conversationId = snapshot.conversationId,
                    displayName = snapshot.displayName.trim().ifEmpty { resolved.sourceName },
                    status = snapshot.status,
                    progress = resolved.displayProgress,
                    updateSummary = snapshot.updateSummary.trim(),
                    updatedAt = snapshot.updatedAt,
                    revision = snapshot.revision,
                    availableActions = resolved.actions,
                    pinned = key in pinnedAgentKeys,
                    stale = resolved.stale,
                    expanded = key in expandedKeys,
                    destinationLabel = resolved.sourceName,
                )
            }
            .filter { card ->
                card.status in activeStatuses || card.pinned || card.expanded || card.status == AgentStatus.ERROR ||
                    (includeCompleted && card.status == AgentStatus.COMPLETE)
            }
        return cards.sortedWith(
            compareBy<AgentCardModel>(
                { card ->
                    when {
                        card.stale -> 4
                        card.status in activeStatuses && card.pinned -> 0
                        card.status in activeStatuses -> 1
                        card.pinned -> 2
                        card.expanded -> 3
                        else -> 5
                    }
                },
                { priority(it.status) },
                { -it.updatedAt },
                { it.key },
            )
        )
    }

    fun cardKey(snapshot: AgentSnapshot): String = "${snapshot.sourceId}|${snapshot.agentId}|${snapshot.conversationId}"

    fun progressLabel(progress: Float?): String? =
        progress?.let { "${(it.coerceIn(0f, 1f) * 100).toInt()}%" }

    fun statusLabel(status: AgentStatus, stale: Boolean): String = when {
        stale -> "Stale"
        status == AgentStatus.QUEUED -> "Queued"
        status == AgentStatus.WORKING -> "Working"
        status == AgentStatus.WAITING_FOR_REPLY -> "Waiting for reply"
        status == AgentStatus.COMPLETE -> "Complete"
        status == AgentStatus.ERROR -> "Needs attention"
        else -> "Idle"
    }

    /** Full name is kept for accessibility; long names are ellipsized visually by the UI. */
    fun accessibilityLabel(card: AgentCardModel): String = buildString {
        append(card.displayName)
        append(", ")
        append(statusLabel(card.status, card.stale))
        val pct = progressLabel(card.progress)
        if (pct != null) append(", $pct")
        if (card.pinned) append(", pinned")
        if (card.updateSummary.isNotBlank()) append(". ${card.updateSummary}")
    }

    fun canReply(card: AgentCardModel): Boolean =
        !card.stale && AgentAction.REPLY in card.availableActions && card.status != AgentStatus.COMPLETE

    fun canOpen(card: AgentCardModel): Boolean = AgentAction.OPEN in card.availableActions

    private fun priority(status: AgentStatus): Int = when (status) {
        AgentStatus.WORKING -> 0
        AgentStatus.QUEUED -> 1
        AgentStatus.WAITING_FOR_REPLY -> 2
        AgentStatus.ERROR -> 3
        AgentStatus.IDLE -> 4
        AgentStatus.COMPLETE -> 5
    }
}
