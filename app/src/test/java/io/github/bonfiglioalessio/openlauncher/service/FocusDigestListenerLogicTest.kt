package io.github.bonfiglioalessio.openlauncher.service

import io.github.bonfiglioalessio.openlauncher.trellis.notification.NotificationFilterPolicy
import io.github.bonfiglioalessio.openlauncher.trellis.pro.ProFeatures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusDigestListenerLogicTest {
    @Test
    fun `listener filters only when the active profile opts in`() {
        assertTrue(NotificationFilterPolicy.shouldFilter(true, false, false, false, false, null))
        assertFalse(NotificationFilterPolicy.shouldFilter(false, false, false, false, false, null))
    }

    @Test
    fun `free users see latest five digest entries and pro sees all`() {
        val entries = (1..8).toList()
        assertEquals((1..5).toList(), ProFeatures.visibleDigestItems(isPro = false, entries))
        assertEquals(entries, ProFeatures.visibleDigestItems(isPro = true, entries))
    }
}
