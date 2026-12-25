package io.github.bonfiglioalessio.openlauncher.trellis.home

/** Niagara-style Usage Breaker: remind after sustained foreground use of a tracked app. */
object UsageBreakerPolicy {
    data class Rule(val packageName: String, val limitMinutes: Int, val cooldownMinutes: Int = 60)

    fun shouldRemind(
        enabled: Boolean,
        rule: Rule?,
        foregroundMinutes: Int,
        lastRemindedAtMillis: Long,
        nowMillis: Long,
    ): Boolean {
        if (!enabled || rule == null) return false
        if (foregroundMinutes < rule.limitMinutes) return false
        val cooldownMillis = rule.cooldownMinutes.coerceAtLeast(0).toLong() * 60_000L
        return lastRemindedAtMillis <= 0L || nowMillis - lastRemindedAtMillis >= cooldownMillis
    }
}
