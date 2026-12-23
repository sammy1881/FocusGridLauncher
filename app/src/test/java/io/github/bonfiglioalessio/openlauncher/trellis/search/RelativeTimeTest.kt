package io.github.bonfiglioalessio.openlauncher.trellis.search

import org.junit.Assert.assertEquals
import org.junit.Test

class RelativeTimeTest {
    private val now = 1_700_000_000_000L
    @Test fun buckets() {
        assertEquals("just now", RelativeTime.formatAgo(now - 30_000, now))
        assertEquals("5 min ago", RelativeTime.formatAgo(now - 5 * 60_000, now))
        assertEquals("3 h ago", RelativeTime.formatAgo(now - 3 * 3_600_000, now))
        assertEquals("yesterday", RelativeTime.formatAgo(now - 26 * 3_600_000, now))
        assertEquals("3 d ago", RelativeTime.formatAgo(now - 3 * 86_400_000, now))
    }
}
