package io.github.bonfiglioalessio.openlauncher.trellis.agents

/** Destination shown to the user before an explicit send. */
data class AgentReplyTarget(
    val agentId: String,
    val conversationId: String,
    val expectedRevision: Long,
    val destinationLabel: String,
    val supportsReply: Boolean,
)

sealed interface AgentReplyState {
    data object Idle : AgentReplyState
    data class Editing(
        val target: AgentReplyTarget,
        val draft: String = "",
    ) : AgentReplyState
    data class Pending(
        val target: AgentReplyTarget,
        val draft: String,
    ) : AgentReplyState
    data class Acknowledged(
        val target: AgentReplyTarget,
        val revision: Long,
    ) : AgentReplyState
    data class Rejected(
        val target: AgentReplyTarget,
        val draft: String,
        val message: String,
        val retryable: Boolean = true,
    ) : AgentReplyState
    data class Expired(
        val target: AgentReplyTarget,
        val draft: String,
    ) : AgentReplyState
}

sealed interface AgentReplyEvent {
    data class BeginReply(val target: AgentReplyTarget) : AgentReplyEvent
    data class EditDraft(val text: String) : AgentReplyEvent
    data object Send : AgentReplyEvent
    data class Acknowledge(val revision: Long) : AgentReplyEvent
    data class Reject(val message: String, val retryable: Boolean = true) : AgentReplyEvent
    data object Expire : AgentReplyEvent
    data object Retry : AgentReplyEvent
    data object Dismiss : AgentReplyEvent
}

/** Explicit-send reply state machine. Never sends automatically; keeps drafts on failure. */
object AgentReplyReducer {
    fun reduce(state: AgentReplyState, event: AgentReplyEvent): AgentReplyState = when (event) {
        is AgentReplyEvent.BeginReply -> {
            val existingDraft = (state as? AgentReplyState.Editing)?.draft.orEmpty()
            if (!event.target.supportsReply) AgentReplyState.Idle
            else AgentReplyState.Editing(event.target, existingDraft)
        }
        is AgentReplyEvent.EditDraft -> when (state) {
            is AgentReplyState.Editing -> state.copy(draft = event.text)
            is AgentReplyState.Pending -> state.copy(draft = event.text)
            else -> state
        }
        AgentReplyEvent.Send -> when (state) {
            is AgentReplyState.Editing ->
                if (state.draft.isBlank()) state else AgentReplyState.Pending(state.target, state.draft)
            is AgentReplyState.Pending -> state.copy(draft = state.draft, target = state.target)
            is AgentReplyState.Rejected ->
                if (state.draft.isBlank()) state else AgentReplyState.Pending(state.target, state.draft)
            is AgentReplyState.Expired ->
                if (state.draft.isBlank()) state else AgentReplyState.Pending(state.target, state.draft)
            is AgentReplyState.Acknowledged -> state
            AgentReplyState.Idle -> state
        }
        is AgentReplyEvent.Acknowledge -> when (state) {
            is AgentReplyState.Pending -> AgentReplyState.Acknowledged(state.target, event.revision)
            else -> state
        }
        is AgentReplyEvent.Reject -> when (state) {
            is AgentReplyState.Pending -> AgentReplyState.Rejected(
                target = state.target,
                draft = state.draft,
                message = event.message,
                retryable = event.retryable,
            )
            else -> state
        }
        AgentReplyEvent.Expire -> when (state) {
            is AgentReplyState.Pending -> AgentReplyState.Expired(state.target, state.draft)
            is AgentReplyState.Editing -> AgentReplyState.Expired(state.target, state.draft)
            is AgentReplyState.Rejected -> AgentReplyState.Expired(state.target, state.draft)
            else -> state
        }
        AgentReplyEvent.Retry -> when (state) {
            is AgentReplyState.Rejected ->
                if (state.retryable && state.draft.isNotBlank()) AgentReplyState.Pending(state.target, state.draft)
                else state
            is AgentReplyState.Expired ->
                if (state.target.supportsReply && state.draft.isNotBlank()) AgentReplyState.Pending(state.target, state.draft)
                else state
            else -> state
        }
        AgentReplyEvent.Dismiss -> AgentReplyState.Idle
    }
}
