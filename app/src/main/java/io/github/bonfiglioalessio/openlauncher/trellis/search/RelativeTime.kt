package io.github.bonfiglioalessio.openlauncher.trellis.search

/** Pure relative-time formatting for "Opened …" labels (unit tested). */
object RelativeTime {
    fun formatAgo(millis: Long, now: Long): String {
        val diff = now - millis
        if (diff < 60_000L) return "just now"
        val minutes = diff / 60_000L
        if (minutes < 60) return "$minutes min ago"
        val hours = minutes / 60
        if (hours < 24) return "$hours h ago"
        val days = hours / 24
        return if (days == 1L) "yesterday" else "$days d ago"
    }
}
