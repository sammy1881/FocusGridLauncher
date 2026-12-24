package io.github.bonfiglioalessio.openlauncher.trellis.home

import org.junit.Assert.*
import org.junit.Test

class HomeGesturePolicyTest {
    @Test fun `small swipes do not steal taps and unsupported actions are flagged`() {
        assertTrue(HomeGesturePolicy.stealsAppTap(4f)); assertFalse(HomeGesturePolicy.stealsAppTap(20f))
        assertTrue(HomeGesturePolicy.isUnavailable("torch", setOf("search")))
        assertFalse(HomeGesturePolicy.isUnavailable("search", setOf("search")))
    }
}
