package io.github.bonfiglioalessio.openlauncher.trellis.notification

/** Only non-essential notifications in a filtering Focus profile are eligible for the digest. */
object NotificationFilterPolicy {
    private val exemptCategories = setOf(
        "call", "alarm", "event", "reminder", "transport", "service", "progress", "navigation", "stopwatch",
    )

    fun shouldFilter(
        profileFilteringEnabled: Boolean,
        isOwnNotification: Boolean,
        isOngoing: Boolean,
        isForegroundService: Boolean,
        isGroupSummary: Boolean,
        category: String?,
    ): Boolean {
        if (!profileFilteringEnabled || isOwnNotification || isOngoing || isForegroundService || isGroupSummary) return false
        return category?.lowercase() !in exemptCategories
    }
}
