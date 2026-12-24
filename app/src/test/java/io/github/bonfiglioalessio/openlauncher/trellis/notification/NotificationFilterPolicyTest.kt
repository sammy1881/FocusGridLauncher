package io.github.bonfiglioalessio.openlauncher.trellis.notification

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationFilterPolicyTest {
    @Test
    fun `filters ordinary notifications only when profile opted in`() {
        assertTrue(NotificationFilterPolicy.shouldFilter(true, false, false, false, false, null))
        assertFalse(NotificationFilterPolicy.shouldFilter(false, false, false, false, false, null))
        assertFalse(NotificationFilterPolicy.shouldFilter(true, true, false, false, false, null))
    }

    @Test
    fun `never filters protected notification flags or exempt categories`() {
        assertFalse(NotificationFilterPolicy.shouldFilter(true, false, true, false, false, null))
        assertFalse(NotificationFilterPolicy.shouldFilter(true, false, false, true, false, null))
        assertFalse(NotificationFilterPolicy.shouldFilter(true, false, false, false, true, null))
        listOf("call", "alarm", "event", "reminder", "transport", "service", "progress", "navigation", "stopwatch")
            .forEach { assertFalse(NotificationFilterPolicy.shouldFilter(true, false, false, false, false, it)) }
    }
}
