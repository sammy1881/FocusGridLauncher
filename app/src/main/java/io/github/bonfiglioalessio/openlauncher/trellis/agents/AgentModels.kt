package io.github.bonfiglioalessio.openlauncher.trellis.agents

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** Lifecycle status reported by an agent source. */
enum class AgentStatus(val id: String) {
    QUEUED("queued"),
    WORKING("working"),
    WAITING_FOR_REPLY("waiting_reply"),
    COMPLETE("complete"),
    IDLE("idle"),
    ERROR("error");

    companion object {
        fun fromId(id: String?): AgentStatus =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: IDLE
    }
}

enum class AgentAction(val id: String) {
    OPEN("open"),
    REPLY("reply"),
    CANCEL("cancel");

    companion object {
        fun fromIds(ids: Set<String>): Set<AgentAction> =
            entries.filterTo(LinkedHashSet()) { it.id in ids }
    }
}

/** Availability of one source. Unavailable sources show guidance instead of stale actions. */
sealed interface AgentAvailability {
    data object Available : AgentAvailability
    data object PermissionRequired : AgentAvailability
    data object Disconnected : AgentAvailability
    data class Unavailable(val reason: String) : AgentAvailability

    val isAvailable: Boolean get() = this is Available
}

/**
 * One snapshot reported by an agent source. [progress] is null when the source did not report
 * a real percentage (treated as indeterminate/unknown, never invented).
 */
data class AgentSnapshot(
    val sourceId: String,
    val agentId: String,
    val conversationId: String,
    val displayName: String,
    val status: AgentStatus,
    val progress: Float? = null,
    val updatedAt: Long,
    val revision: Long = 0L,
    val updateSummary: String = "",
    val actions: Set<AgentAction> = emptySet(),
)

/** A local or notification-backed source of agent state and actions. Handles stay in memory. */
interface AgentSource {
    val sourceId: String
    val displayName: String
    val availability: StateFlow<AgentAvailability>
    fun observeSnapshots(): Flow<List<AgentSnapshot>>
    suspend fun sendReply(agentId: String, conversationId: String, reply: String, expectedRevision: Long): AgentReplyResult
    suspend fun cancel(agentId: String, conversationId: String): Boolean = false
    fun close() {}
}

sealed interface AgentReplyResult {
    data class Acknowledged(val conversationId: String, val revision: Long) : AgentReplyResult
    data class Rejected(val message: String, val retryable: Boolean = true) : AgentReplyResult
    data object Expired : AgentReplyResult
    data object Unsupported : AgentReplyResult
}

/** Progress fields read from a notification; all optional because apps report them inconsistently. */
data class AgentNotificationPayload(
    val packageName: String,
    val appLabel: String,
    val notificationKey: String,
    val title: String?,
    val text: String?,
    val summaryText: String?,
    val progress: Int?,
    val progressMax: Int?,
    val progressIndeterminate: Boolean,
    val hasReplyAction: Boolean,
    val replyLabel: String?,
    val postTime: Long,
    val userSerialNumber: Long = 0L,
    val isOngoing: Boolean = false,
    val category: String? = null,
)

object AgentSnapshotLogic {
    /** Normalises provider progress to 0..1; missing/max<=0/indeterminate is unknown (null). */
    fun normalizeProgress(progress: Int?, max: Int?, indeterminate: Boolean): Float? {
        if (indeterminate || progress == null) return null
        val bound = max ?: return null
        if (bound <= 0) return null
        return (progress.toFloat() / bound.toFloat()).coerceIn(0f, 1f)
    }

    /** Returns the newer snapshot, rejecting duplicate or out-of-order revisions. */
    fun applyRevision(existing: AgentSnapshot?, incoming: AgentSnapshot): AgentSnapshot? {
        if (existing == null) return incoming
        if (incoming.revision <= existing.revision) return null
        if (incoming.sourceId != existing.sourceId || incoming.agentId != existing.agentId) return null
        return incoming
    }
}
