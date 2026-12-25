package io.github.bonfiglioalessio.openlauncher.trellis.notification

/** Niagara-style Notification Summary: bundle non-urgent notifications ~every 6 hours. */
object NotificationSummaryPolicy {
    const val INTERVAL_MILLIS = 6L * 60 * 60 * 1000

    /** Urgent categories always deliver immediately. */
    fun isUrgent(category: String?, isOngoing: Boolean): Boolean =
        isOngoing || category == "call" || category == "alarm" || category == "msg"

    /** Hold a non-urgent notification until the next summary slot. */
    fun shouldHold(
        enabled: Boolean,
        category: String?,
        isOngoing: Boolean,
        isConversation: Boolean,
        excludeConversations: Boolean,
        includeSilent: Boolean,
        isSilent: Boolean,
        lastSummaryAtMillis: Long,
        nowMillis: Long,
    ): Boolean {
        if (!enabled) return false
        if (isUrgent(category, isOngoing)) return false
        if (isConversation && excludeConversations) return false
        if (isSilent && !includeSilent) return false
        return nowMillis - lastSummaryAtMillis < INTERVAL_MILLIS
    }

    fun nextSummaryAtMillis(lastSummaryAtMillis: Long): Long = lastSummaryAtMillis + INTERVAL_MILLIS
}
