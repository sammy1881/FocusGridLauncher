package io.github.bonfiglioalessio.openlauncher.trellis.home

import org.junit.Assert.*
import org.junit.Test

class HomeListLayoutTest {
    @Test fun `favorites first and sections labelled`() {
        assertEquals(listOf(1, 2, 3), HomeListLayout.favoritesFirst(listOf(1, 2), listOf(3, 1)))
        assertEquals("Favorites", HomeListLayout.sectionHeaderFor(0, 2))
        assertEquals("All apps", HomeListLayout.sectionHeaderFor(2, 2))
    }
    @Test fun `empty sections detected`() { assertTrue(HomeListLayout.isEmptySection(0, 0)); assertFalse(HomeListLayout.isEmptySection(1, 0)) }
}
