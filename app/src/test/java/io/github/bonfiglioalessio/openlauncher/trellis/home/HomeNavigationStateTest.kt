package io.github.bonfiglioalessio.openlauncher.trellis.home

import org.junit.Assert.*
import org.junit.Test

class HomeNavigationStateTest {
    @Test fun `returning from search preserves scroll position`() {
        assertEquals(5 to 120, HomeNavigationState.returnFromSearch(5, 120))
        assertEquals(0 to 0, HomeNavigationState.returnFromSearch(-1, -5))
    }
    @Test fun `no duplicate search control when dock or bottom bar supplies one`() {
        assertFalse(HomeNavigationState.shouldShowSearchButton(dockHasSearch = true, bottomBarHasSearch = false))
        assertFalse(HomeNavigationState.shouldShowSearchButton(dockHasSearch = false, bottomBarHasSearch = true))
        assertTrue(HomeNavigationState.shouldShowSearchButton(dockHasSearch = false, bottomBarHasSearch = false))
    }
}
