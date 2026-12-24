package io.github.bonfiglioalessio.openlauncher.trellis.agents

/**
 * Maps notifications from user-selected agent apps into snapshots. Pure logic; Android
 * RemoteInput/PendingIntent handles are kept separately in memory by the notification adapter.
 */
object AgentNotificationAdapter {
    const val SOURCE_PREFIX = "notification:"

    fun sourceIdFor(packageName: String): String = SOURCE_PREFIX + packageName

    /**
     * Not every notification from a selected app is an agent update: we require ongoing,
     * progress, or a reply action so ordinary posts are not inferred as agents.
     */
    fun isAgentNotification(payload: AgentNotificationPayload): Boolean =
        payload.isOngoing || payload.progress != null || payload.progressIndeterminate || payload.hasReplyAction

    fun toSnapshot(payload: AgentNotificationPayload, nowMs: Long = payload.postTime): AgentSnapshot? {
        if (!isAgentNotification(payload)) return null
        val progress = when {
            payload.progressIndeterminate -> null
            payload.progress != null && (payload.progressMax ?: 0) > 0 ->
                AgentSnapshotLogic.normalizeProgress(payload.progress, payload.progressMax, false)
            else -> null
        }
        val status = when {
            progress != null && progress >= 1f -> AgentStatus.COMPLETE
            payload.hasReplyAction && !payload.isOngoing -> AgentStatus.WAITING_FOR_REPLY
            payload.progressIndeterminate || progress != null -> AgentStatus.WORKING
            else -> AgentStatus.WORKING
        }
        val summary = payload.summaryText?.takeIf { it.isNotBlank() }
            ?: payload.text?.takeIf { it.isNotBlank() }
            ?: payload.title?.takeIf { it.isNotBlank() }
            ?: payload.appLabel
        val actions = buildSet {
            add(AgentAction.OPEN)
            if (payload.hasReplyAction) add(AgentAction.REPLY)
        }
        return AgentSnapshot(
            sourceId = sourceIdFor(payload.packageName),
            agentId = payload.notificationKey,
            conversationId = payload.notificationKey,
            displayName = payload.title?.takeIf { it.isNotBlank() } ?: payload.appLabel,
            status = status,
            progress = progress,
            updatedAt = nowMs,
            revision = 1L,
            updateSummary = summary,
            actions = actions,
        )
    }
}
