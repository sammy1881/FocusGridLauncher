package io.github.bonfiglioalessio.openlauncher.trellis.home

import org.junit.Assert.*
import org.junit.Test

class PopupContentPolicyTest {
    @Test fun `notifications need eligibility and access`() {
        assertTrue(PopupContentPolicy.showNotifications(true, true))
        assertFalse(PopupContentPolicy.showNotifications(true, false))
        assertTrue(PopupContentPolicy.showShortcuts(2)); assertFalse(PopupContentPolicy.showShortcuts(0))
    }
}
