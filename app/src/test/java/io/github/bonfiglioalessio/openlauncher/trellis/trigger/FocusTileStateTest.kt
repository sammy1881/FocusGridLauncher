package io.github.bonfiglioalessio.openlauncher.trellis.trigger

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FocusTileStateTest {
    @Test
    fun `next profile cycles and wraps`() {
        assertEquals(2, FocusTileState.nextProfileId(listOf(1, 2, 3), 1))
        assertEquals(1, FocusTileState.nextProfileId(listOf(1, 2, 3), 3))
        assertEquals(1, FocusTileState.nextProfileId(listOf(1, 2, 3), null))
        assertEquals(1, FocusTileState.nextProfileId(listOf(1, 2, 3), 99))
    }

    @Test
    fun `empty allowed list has no next profile`() {
        assertNull(FocusTileState.nextProfileId(emptyList(), 1))
    }

    @Test
    fun `free users only cycle the first freeLimit profiles`() {
        assertEquals(listOf(1, 2), FocusTileState.allowedIds(listOf(1, 2, 3, 4), isPro = false, freeLimit = 2))
        assertEquals(listOf(1, 2, 3, 4), FocusTileState.allowedIds(listOf(1, 2, 3, 4), isPro = true, freeLimit = 2))
    }

    @Test
    fun `label truncates to fourteen characters`() {
        assertEquals("Very long prof", FocusTileState.labelFor("Very long profile name"))
        assertEquals("Short", FocusTileState.labelFor("Short"))
    }
}
