package io.github.bonfiglioalessio.openlauncher.ui.agents

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentAction
import io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentCardLayout
import io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentCardModel
import io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentReplyEvent
import io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentReplyReducer
import io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentReplyResult
import io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentReplyState
import io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentReplyTarget
import kotlinx.coroutines.launch

@Composable
fun AgentCardsSection(
    cards: List<AgentCardModel>,
    onPin: (AgentCardModel, Boolean) -> Unit,
    onHide: (AgentCardModel, Boolean) -> Unit,
    onToggleExpanded: (AgentCardModel) -> Unit,
    onOpen: (AgentCardModel) -> Boolean,
    onCancel: (AgentCardModel) -> Boolean,
    onSendReply: suspend (AgentCardModel, Long, String) -> AgentReplyResult,
    modifier: Modifier = Modifier,
) {
    if (cards.isEmpty()) return
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.agent_section_title),
            style = MaterialTheme.typography.titleMedium,
        )
        cards.forEach { card ->
            AgentCard(
                card = card,
                onPin = onPin,
                onHide = onHide,
                onToggleExpanded = onToggleExpanded,
                onOpen = onOpen,
                onCancel = onCancel,
                onSendReply = onSendReply,
            )
        }
    }
}

@Composable
private fun AgentCard(
    card: AgentCardModel,
    onPin: (AgentCardModel, Boolean) -> Unit,
    onHide: (AgentCardModel, Boolean) -> Unit,
    onToggleExpanded: (AgentCardModel) -> Unit,
    onOpen: (AgentCardModel) -> Boolean,
    onCancel: (AgentCardModel) -> Boolean,
    onSendReply: suspend (AgentCardModel, Long, String) -> AgentReplyResult,
) {
    val scope = rememberCoroutineScope()
    var replyState by remember(card.key, card.revision) { mutableStateOf<AgentReplyState>(AgentReplyState.Idle) }
    val pct = AgentCardLayout.progressLabel(card.progress)
    val status = AgentCardLayout.statusLabel(card.status, card.stale)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = AgentCardLayout.accessibilityLabel(card) },
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = card.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (card.stale) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
            }
            if (pct != null) {
                LinearProgressIndicator(progress = { card.progress ?: 0f }, modifier = Modifier.fillMaxWidth())
                Text(text = pct, style = MaterialTheme.typography.labelSmall)
            } else if (!card.stale && card.status.name in setOf("WORKING", "QUEUED", "WAITING_FOR_REPLY")) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(text = stringResource(R.string.agent_progress_unknown), style = MaterialTheme.typography.labelSmall)
            }
            if (card.expanded || card.updateSummary.isNotBlank()) {
                Text(
                    text = card.updateSummary.ifBlank { card.destinationLabel },
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = if (card.expanded) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { onToggleExpanded(card) }) {
                    Text(if (card.expanded) stringResource(R.string.agent_collapse) else stringResource(R.string.agent_expand))
                }
                TextButton(onClick = { onPin(card, !card.pinned) }) {
                    Text(if (card.pinned) stringResource(R.string.agent_unpin) else stringResource(R.string.agent_pin))
                }
                TextButton(onClick = { onHide(card, true) }) { Text(stringResource(R.string.agent_hide)) }
                if (AgentCardLayout.canOpen(card)) {
                    TextButton(onClick = { onOpen(card) }) { Text(stringResource(R.string.agent_open)) }
                }
                if (AgentAction.CANCEL in card.availableActions && !card.stale) {
                    TextButton(onClick = { onCancel(card) }) { Text(stringResource(R.string.agent_cancel)) }
                }
            }
            if (AgentCardLayout.canReply(card)) {
                val target = AgentReplyTarget(card.agentId, card.conversationId, card.revision, card.destinationLabel, supportsReply = true)
                when (val state = replyState) {
                    AgentReplyState.Idle -> {
                        TextButton(onClick = {
                            replyState = AgentReplyReducer.reduce(state, AgentReplyEvent.BeginReply(target))
                        }) { Text(stringResource(R.string.agent_reply)) }
                    }
                    is AgentReplyState.Editing -> {
                        OutlinedTextField(
                            value = state.draft,
                            onValueChange = { replyState = AgentReplyReducer.reduce(state, AgentReplyEvent.EditDraft(it)) },
                            label = { Text(stringResource(R.string.agent_reply_to, state.target.destinationLabel)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(onClick = {
                            val editing = AgentReplyReducer.reduce(replyState, AgentReplyEvent.Send)
                            if (editing is AgentReplyState.Pending) {
                                replyState = editing
                                scope.launch {
                                    replyState = when (val result = onSendReply(card, editing.target.expectedRevision, editing.draft)) {
                                        is AgentReplyResult.Acknowledged -> AgentReplyReducer.reduce(editing, AgentReplyEvent.Acknowledge(result.revision))
                                        is AgentReplyResult.Rejected -> AgentReplyReducer.reduce(editing, AgentReplyEvent.Reject(result.message, result.retryable))
                                        AgentReplyResult.Expired -> AgentReplyReducer.reduce(editing, AgentReplyEvent.Expire)
                                        AgentReplyResult.Unsupported -> AgentReplyReducer.reduce(editing, AgentReplyEvent.Reject("Reply is not supported.", retryable = false))
                                    }
                                }
                            }
                        }) { Text(stringResource(R.string.agent_send)) }
                    }
                    is AgentReplyState.Pending -> Text(stringResource(R.string.agent_reply_pending), style = MaterialTheme.typography.labelMedium)
                    is AgentReplyState.Acknowledged -> Text(stringResource(R.string.agent_reply_sent), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    is AgentReplyState.Rejected -> {
                        Text(state.message, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                        Button(onClick = { replyState = AgentReplyReducer.reduce(state, AgentReplyEvent.Retry) }) { Text(stringResource(R.string.agent_retry)) }
                    }
                    is AgentReplyState.Expired -> {
                        Text(stringResource(R.string.agent_reply_expired), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                        Button(onClick = { replyState = AgentReplyReducer.reduce(state, AgentReplyEvent.Retry) }) { Text(stringResource(R.string.agent_retry)) }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
            }
            if (card.stale) {
                Text(stringResource(R.string.agent_stale), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
