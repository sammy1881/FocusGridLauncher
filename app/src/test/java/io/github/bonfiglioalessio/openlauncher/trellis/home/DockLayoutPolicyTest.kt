package io.github.bonfiglioalessio.openlauncher.trellis.home

import org.junit.Assert.*
import org.junit.Test

class DockLayoutPolicyTest {
    @Test fun `dock caps at four distinct actions`() {
        assertEquals(listOf("a", "b", "c", "d"), DockLayoutPolicy.dockActions(listOf("a", "b", "a", "c", "d", "e")))
        assertTrue(DockLayoutPolicy.showEmptySlots(listOf("a"), editMode = true))
        assertFalse(DockLayoutPolicy.showEmptySlots(listOf("a"), editMode = false))
    }
}
