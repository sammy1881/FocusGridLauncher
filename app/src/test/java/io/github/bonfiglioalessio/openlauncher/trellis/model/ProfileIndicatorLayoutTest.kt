package io.github.bonfiglioalessio.openlauncher.trellis.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileIndicatorLayoutTest {
    @Test fun `two profiles fit inline`() {
        assertEquals(2, ProfileIndicatorLayout.visibleCount(2, 360))
        assertFalse(ProfileIndicatorLayout.showsOverflow(2, 360))
    }
    @Test fun `overflow beyond four or narrow width`() {
        assertEquals(4, ProfileIndicatorLayout.visibleCount(7, 999))
        assertTrue(ProfileIndicatorLayout.showsOverflow(7, 999))
        assertEquals(1, ProfileIndicatorLayout.visibleCount(3, 40))
    }
    @Test fun `accessibility name marks selected`() {
        assertEquals("Work, selected", ProfileIndicatorLayout.accessibilityName("Work", true))
        assertEquals("Personal", ProfileIndicatorLayout.accessibilityName("Personal", false))
    }
    @Test fun `touch target is at least 48dp`() { assertTrue(ProfileIndicatorLayout.MIN_TOUCH_DP >= 48) }
}
