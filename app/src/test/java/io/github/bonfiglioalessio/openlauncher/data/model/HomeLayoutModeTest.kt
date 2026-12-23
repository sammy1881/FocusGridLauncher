package io.github.bonfiglioalessio.openlauncher.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeLayoutModeTest {
    @Test
    fun `parses stored ids and falls back to list`() {
        assertEquals(HomeLayoutMode.LIST, HomeLayoutMode.fromId("list"))
        assertEquals(HomeLayoutMode.ICON_GRID, HomeLayoutMode.fromId(" icon_grid "))
        assertEquals(HomeLayoutMode.FOLDERS, HomeLayoutMode.fromId("folders"))
        assertEquals(HomeLayoutMode.LIST, HomeLayoutMode.fromId(null))
        assertEquals(HomeLayoutMode.LIST, HomeLayoutMode.fromId("garbage"))
        assertEquals(HomeLayoutMode.LIST, HomeLayoutMode.DEFAULT)
    }

    @Test
    fun `clamps grid columns between three and five`() {
        assertEquals(3, HomeLayoutMode.clampGridColumns(0))
        assertEquals(3, HomeLayoutMode.clampGridColumns(3))
        assertEquals(4, HomeLayoutMode.clampGridColumns(4))
        assertEquals(5, HomeLayoutMode.clampGridColumns(5))
        assertEquals(5, HomeLayoutMode.clampGridColumns(99))
    }
}
