package io.github.bonfiglioalessio.openlauncher.trellis.notification

/** Why the digest displays what it does, derived without touching Android or the database. */
enum class DigestSetupState {
    /** Android notification access has not been granted to Trellis yet. */
    ACCESS_MISSING,
    /** Access is available but the active Focus profile has not enabled filtering. */
    FILTERING_OFF,
    /** Filtering is enabled but no eligible notification has been stored yet. */
    WAITING_FOR_ELIGIBLE,
    /** At least one filtered notification is stored. */
    HAS_ENTRIES,
}

data class DigestSetupInput(
    val hasNotificationAccess: Boolean,
    val profileFilteringEnabled: Boolean,
    val entryCount: Int,
)

object DigestSetupPolicy {
    fun state(input: DigestSetupInput): DigestSetupState = when {
        !input.hasNotificationAccess -> DigestSetupState.ACCESS_MISSING
        !input.profileFilteringEnabled -> DigestSetupState.FILTERING_OFF
        input.entryCount <= 0 -> DigestSetupState.WAITING_FOR_ELIGIBLE
        else -> DigestSetupState.HAS_ENTRIES
    }
}

/** Pure description of one notification considered for digest intake. */
data class DigestNotificationDescriptor(
    val notificationKey: String,
    val packageName: String,
    val isOwnNotification: Boolean = false,
    val isOngoing: Boolean = false,
    val isForegroundService: Boolean = false,
    val isGroupSummary: Boolean = false,
    val category: String? = null,
)

data class DigestIntakeDecision(
    val eligible: Boolean,
    val reason: DigestSkipReason,
)

enum class DigestSkipReason {
    NONE,
    ACCESS_MISSING,
    FILTERING_OFF,
    OWN_NOTIFICATION,
    ONGOING,
    FOREGROUND_SERVICE,
    GROUP_SUMMARY,
    EXEMPT_CATEGORY,
    AGENT_SOURCE,
    ALREADY_STORED,
}

/**
 * Decides whether a posted notification should enter the digest and, separately, whether the
 * notification may be cancelled. Cancellation is only allowed after storage succeeds.
 */
object DigestIntakePolicy {
    fun decide(
        hasAccess: Boolean,
        profileFilteringEnabled: Boolean,
        notification: DigestNotificationDescriptor,
        isAgentSource: Boolean = false,
    ): DigestIntakeDecision {
        val reason = when {
            !hasAccess -> DigestSkipReason.ACCESS_MISSING
            !profileFilteringEnabled -> DigestSkipReason.FILTERING_OFF
            isAgentSource -> DigestSkipReason.AGENT_SOURCE
            !NotificationFilterPolicy.shouldFilter(
                profileFilteringEnabled = true,
                isOwnNotification = notification.isOwnNotification,
                isOngoing = notification.isOngoing,
                isForegroundService = notification.isForegroundService,
                isGroupSummary = notification.isGroupSummary,
                category = notification.category,
                hasAccess = true,
            ) -> classifyRejection(notification)
            else -> DigestSkipReason.NONE
        }
        return DigestIntakeDecision(eligible = reason == DigestSkipReason.NONE, reason = reason)
    }

    /** Cancels the notification only when it was eligible and its digest row was persisted. */
    fun shouldCancelAfterStore(decision: DigestIntakeDecision, insertSucceeded: Boolean): Boolean =
        decision.eligible && insertSucceeded

    /**
     * Opt-in scan selection: only new, eligible keys, preserving exempt/ongoing notifications
     * and never re-storing keys already present in the digest.
     */
    fun scanCandidates(
        notifications: List<DigestNotificationDescriptor>,
        hasAccess: Boolean,
        profileFilteringEnabled: Boolean,
        existingKeys: Set<String>,
        agentPackages: Set<String> = emptySet(),
    ): List<DigestNotificationDescriptor> {
        if (!hasAccess || !profileFilteringEnabled) return emptyList()
        val seen = HashSet<String>()
        return notifications.filter { n ->
            n.notificationKey.isNotBlank() &&
                n.notificationKey !in existingKeys &&
                seen.add(n.notificationKey) &&
                decide(
                    hasAccess = true,
                    profileFilteringEnabled = true,
                    notification = n,
                    isAgentSource = n.packageName in agentPackages,
                ).eligible
        }
    }

    private fun classifyRejection(notification: DigestNotificationDescriptor): DigestSkipReason = when {
        notification.isOwnNotification -> DigestSkipReason.OWN_NOTIFICATION
        notification.isOngoing -> DigestSkipReason.ONGOING
        notification.isForegroundService -> DigestSkipReason.FOREGROUND_SERVICE
        notification.isGroupSummary -> DigestSkipReason.GROUP_SUMMARY
        else -> DigestSkipReason.EXEMPT_CATEGORY
    }
}
