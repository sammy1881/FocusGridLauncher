package io.github.bonfiglioalessio.openlauncher.trellis.summary

import io.github.bonfiglioalessio.openlauncher.trellis.model.FilteredNotification
import io.github.bonfiglioalessio.openlauncher.trellis.model.SummaryEvent
import java.time.LocalDate
import java.time.ZoneId

/** On-device day summary engine — pure Kotlin, no network, no cloud model. */
object DaySummary {
    private val stopWords = setOf(
        "the", "a", "an", "and", "or", "of", "to", "in", "on", "for", "with", "from",
        "you", "your", "is", "are", "was", "were", "new", "get", "now", "at", "it", "this",
    )

    data class NotificationSummary(
        val count: Int,
        val topApps: List<Pair<String, Int>>,
        val keywords: List<String>,
        val firstAt: Long?,
        val lastAt: Long?,
    )

    data class DayGlance(
        val headline: String,
        val lines: List<String>,
        val focusScore: Int,
    )

    fun summarizeNotifications(items: List<FilteredNotification>): NotificationSummary {
        if (items.isEmpty()) return NotificationSummary(0, emptyList(), emptyList(), null, null)
        val top = items.groupBy { it.packageName }.mapValues { it.value.size }
            .entries.sortedByDescending { it.value }.take(3).map { it.key to it.value }
        val words = items.flatMap { (it.title.orEmpty() + " " + it.text.orEmpty()).split(Regex("[^A-Za-z0-9]+")) }
            .map { it.lowercase() }.filter { it.length >= 4 && it !in stopWords }
            .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(5).map { it.key }
        return NotificationSummary(
            count = items.size,
            topApps = top,
            keywords = words,
            firstAt = items.minOfOrNull { it.postedAt },
            lastAt = items.maxOfOrNull { it.postedAt },
        )
    }

    /** Focus score 0–100: fewer filtered notifications + fewer upcoming events = calmer day. */
    fun focusScore(notifCount: Int, upcomingCount: Int): Int =
        (100 - notifCount * 4 - upcomingCount * 6).coerceIn(5, 100)

    fun dayAtGlance(
        agendaEvents: List<SummaryEvent>,
        digest: List<FilteredNotification>,
        usageByPackage: Map<String, Long>,
        now: Long = System.currentTimeMillis(),
    ): DayGlance {
        val todayStart = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val todaysDigest = digest.filter { it.postedAt >= todayStart }
        val notif = summarizeNotifications(todaysDigest)
        val lines = ArrayList<String>()
        if (agendaEvents.isEmpty()) {
            lines.add("No events in the next 7 days — a clear runway.")
        } else {
            lines.add("Next: ${agendaEvents.first().title} — ${agendaEvents.size} event(s) this week.")
        }
        if (notif.count > 0) {
            lines.add("${notif.count} notification(s) filtered today.")
            if (notif.topApps.isNotEmpty()) {
                lines.add(
                    "Noisiest: ${notif.topApps.first().first.substringAfterLast('.')} (${notif.topApps.first().second})."
                )
            }
            if (notif.keywords.isNotEmpty()) {
                lines.add("Themes: ${notif.keywords.joinToString(", ")}.")
            }
        } else {
            lines.add("Inbox zero — nothing filtered today.")
        }
        val topUsage = usageByPackage.maxByOrNull { it.value }
        if (topUsage != null) {
            lines.add("Most used: ${topUsage.key.substringAfterLast('.')} (${topUsage.value / 60_000} min).")
        }
        val score = focusScore(notif.count, agendaEvents.size)
        val headline = when {
            score >= 80 -> "Calm day ahead."
            score >= 55 -> "A balanced day."
            else -> "Busy day — Trellis can help."
        }
        return DayGlance(headline, lines, score)
    }
}
