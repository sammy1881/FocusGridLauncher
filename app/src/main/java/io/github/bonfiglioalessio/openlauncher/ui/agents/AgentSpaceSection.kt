package io.github.bonfiglioalessio.openlauncher.ui.agents

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentCardModel
import io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentReplyResult
import io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentSpaceFilter
import io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentSpacePolicy

/**
 * One space for every agent: all sources (notification apps + companion) in a single
 * summary, with filters, search, source grouping and Cancel All.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AgentSpaceSection(
    cards: List<AgentCardModel>,
    onPin: (AgentCardModel, Boolean) -> Unit,
    onHide: (AgentCardModel, Boolean) -> Unit,
    onToggleExpanded: (AgentCardModel) -> Unit,
    onOpen: (AgentCardModel) -> Boolean,
    onCancel: (AgentCardModel) -> Boolean,
    onCancelAll: (List<AgentCardModel>) -> Int,
    onSendReply: suspend (AgentCardModel, Long, String) -> AgentReplyResult,
    modifier: Modifier = Modifier,
) {
    if (cards.isEmpty()) return
    var filter by remember { mutableStateOf(AgentSpaceFilter.ALL) }
    var query by remember { mutableStateOf("") }
    val summary = AgentSpacePolicy.summary(cards)
    val visible = AgentSpacePolicy.sort(AgentSpacePolicy.filter(cards, filter, query))
    val cancellable = AgentSpacePolicy.cancellable(cards)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.agent_space_title),
                style = MaterialTheme.typography.titleMedium,
            )
            if (cancellable.isNotEmpty()) {
                TextButton(onClick = { onCancelAll(cancellable) }) {
                    Text(stringResource(R.string.agent_space_cancel_all, cancellable.size))
                }
            }
        }
        Text(
            text = stringResource(
                R.string.agent_space_summary,
                summary.active,
                summary.needsReply,
                summary.complete,
                summary.stale,
                summary.sourceCount,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AgentSpaceFilter.entries.forEach { f ->
                FilterChip(
                    selected = filter == f,
                    onClick = { filter = f },
                    label = { Text(stringResource(f.labelRes())) },
                )
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text(stringResource(R.string.agent_space_search)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (visible.isEmpty()) {
            Text(
                text = stringResource(R.string.agent_space_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            AgentSpacePolicy.groupBySource(visible).forEach { (sourceName, group) ->
                Text(
                    text = sourceName,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                group.forEach { card ->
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
    }
}

private fun AgentSpaceFilter.labelRes(): Int = when (this) {
    AgentSpaceFilter.ALL -> R.string.agent_space_filter_all
    AgentSpaceFilter.NEEDS_REPLY -> R.string.agent_space_filter_needs_reply
    AgentSpaceFilter.ACTIVE -> R.string.agent_space_filter_active
    AgentSpaceFilter.COMPLETE -> R.string.agent_space_filter_complete
    AgentSpaceFilter.STALE -> R.string.agent_space_filter_stale
}
