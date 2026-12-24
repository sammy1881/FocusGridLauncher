package io.github.bonfiglioalessio.openlauncher.trellis.home

import org.junit.Assert.*
import org.junit.Test

class FolderEditStateTest {
    @Test fun `add remove move and save guard`() {
        val state = FolderEditState(name = "Work").add("a|0").add("b|0").add("a|0")
        assertEquals(listOf("a|0", "b|0"), state.appKeys)
        assertTrue(state.canSave)
        assertEquals(listOf("b|0", "a|0"), state.move(0, 1).appKeys)
        assertEquals(listOf("b|0"), state.remove("a|0").appKeys)
        assertFalse(FolderEditState().canSave)
    }
}
