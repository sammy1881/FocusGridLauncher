package io.github.bonfiglioalessio.openlauncher.trellis.summary

import io.github.bonfiglioalessio.openlauncher.trellis.model.FilteredNotification
import io.github.bonfiglioalessio.openlauncher.trellis.model.SummaryEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DaySummaryTest {
    private fun n(pkg: String, title: String?, text: String?, at: Long) =
        FilteredNotification(packageName = pkg, title = title, text = text, postedAt = at, profileId = 1)

    @Test fun summarize() {
        val items = listOf(
            n("com.a", "Delivery", "Your package is arriving today", 100),
            n("com.a", "Delivery update", "Package delayed", 200),
            n("com.b", "Sale", "Big sale starts now", 300)
        )
        val s = DaySummary.summarizeNotifications(items)
        assertEquals(3, s.count)
        assertEquals("com.a" to 2, s.topApps.first())
        assertEquals(100L, s.firstAt)
        assertEquals(300L, s.lastAt)
        assertTrue(s.keywords.contains("package"))
        assertTrue(!s.keywords.contains("now"))
    }
    @Test fun empty() {
        val s = DaySummary.summarizeNotifications(emptyList())
        assertEquals(0, s.count)
        assertTrue(s.topApps.isEmpty())
    }
    @Test fun focusScore() {
        assertEquals(100, DaySummary.focusScore(0, 0))
        assertEquals(5, DaySummary.focusScore(100, 100))
        assertEquals(90, DaySummary.focusScore(1, 1))
    }
    @Test fun dayAtGlance() {
        val g = DaySummary.dayAtGlance(
            listOf(SummaryEvent("Standup", 1000, 2000, null, false)),
            listOf(n("com.a", "Hi", "Hello", 1000)),
            mapOf("com.a" to 3_600_000L),
            now = 1000
        )
        assertTrue(g.lines.any { it.contains("Standup") })
        assertEquals(94, g.focusScore)
    }
}
