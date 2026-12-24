package io.github.bonfiglioalessio.openlauncher.trellis.agents

/** Snapshot of one source as held in memory by the repository. */
data class AgentSourceState(
    val sourceId: String,
    val displayName: String,
    val availability: AgentAvailability = AgentAvailability.Available,
    val snapshots: List<AgentSnapshot> = emptyList(),
    val connected: Boolean = true,
    val lastUpdateAt: Long = 0L,
)

data class ResolvedAgent(
    val snapshot: AgentSnapshot,
    val sourceName: String,
    val availability: AgentAvailability,
    val stale: Boolean,
    val actions: Set<AgentAction>,
    val displayProgress: Float?,
)

data class AgentLayoutConfig(
    val showAgentsOnHome: Boolean = true,
    val selectedSourceIds: Set<String> = emptySet(),
)

object AgentSourceResolver {
    const val DEFAULT_STALE_AFTER_MS = 5 * 60 * 1000L

    fun resolve(
        sources: List<AgentSourceState>,
        selectedSourceIds: Set<String>,
        nowMs: Long,
        staleAfterMs: Long = DEFAULT_STALE_AFTER_MS,
    ): List<ResolvedAgent> {
        val result = ArrayList<ResolvedAgent>()
        for (source in sources) {
            if (selectedSourceIds.isNotEmpty() && source.sourceId !in selectedSourceIds) continue
            val availability = if (!source.connected) AgentAvailability.Disconnected else source.availability
            val sourceStale = !availability.isAvailable
            for (snapshot in source.snapshots) {
                val timedOut = source.lastUpdateAt > 0L && nowMs - source.lastUpdateAt > staleAfterMs
                val stale = sourceStale || timedOut
                val actions = if (stale) emptySet() else snapshot.actions
                val progress = when {
                    stale -> null
                    snapshot.status == AgentStatus.COMPLETE || snapshot.status == AgentStatus.ERROR -> null
                    else -> snapshot.progress
                }
                result.add(
                    ResolvedAgent(
                        snapshot = snapshot,
                        sourceName = source.displayName,
                        availability = availability,
                        stale = stale,
                        actions = actions,
                        displayProgress = progress,
                    )
                )
            }
        }
        return result.sortedWith(compareBy({ it.stale }, { it.snapshot.updatedAt * -1L }))
    }

    /** Marks the source connected/available again; old snapshots remain until refreshed. */
    fun reconnect(source: AgentSourceState, nowMs: Long, availability: AgentAvailability = AgentAvailability.Available): AgentSourceState =
        source.copy(
            connected = true,
            availability = availability,
            lastUpdateAt = if (source.snapshots.isEmpty()) 0L else maxOf(nowMs, source.lastUpdateAt),
        )

    fun disconnect(source: AgentSourceState, availability: AgentAvailability = AgentAvailability.Disconnected): AgentSourceState =
        source.copy(connected = false, availability = availability)

    fun applySnapshot(
        source: AgentSourceState,
        incoming: AgentSnapshot,
        nowMs: Long,
    ): AgentSourceState {
        val existing = source.snapshots.firstOrNull {
            it.agentId == incoming.agentId && it.sourceId == incoming.sourceId
        }
        val accepted = AgentSnapshotLogic.applyRevision(existing, incoming) ?: return source
        val updated = source.snapshots.toMutableList()
        val index = updated.indexOfFirst { it.agentId == incoming.agentId && it.sourceId == incoming.sourceId }
        if (index >= 0) updated[index] = accepted else updated.add(accepted)
        return source.copy(
            snapshots = updated,
            connected = true,
            availability = AgentAvailability.Available,
            lastUpdateAt = nowMs,
        )
    }

    fun availabilityGuidance(availability: AgentAvailability): String? = when (availability) {
        AgentAvailability.Available -> null
        AgentAvailability.PermissionRequired -> "Allow notification access in Android settings to read agent notifications."
        AgentAvailability.Disconnected -> "The agent source is disconnected. Reconnecting when it returns."
        is AgentAvailability.Unavailable -> availability.reason
    }
}
