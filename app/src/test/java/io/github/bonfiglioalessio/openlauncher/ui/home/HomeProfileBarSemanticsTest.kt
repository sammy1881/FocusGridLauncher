package io.github.bonfiglioalessio.openlauncher.ui.home

import io.github.bonfiglioalessio.openlauncher.trellis.model.ProfileIndicatorLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeProfileBarSemanticsTest {
    @Test fun `selected profile exposes selected state and every profile fits`() {
        assertEquals("Work, selected", ProfileIndicatorLayout.accessibilityName("Work", true))
        assertTrue(ProfileIndicatorLayout.visibleCount(2, 360) >= 2)
        assertTrue(ProfileIndicatorLayout.MIN_TOUCH_DP >= 48)
    }
}
